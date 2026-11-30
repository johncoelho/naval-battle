-- Naval Battle · contadores anônimos da abertura e da tela de boas-vindas (issue #186, 0.49.5)
-- Rode no SQL Editor depois de funnel.sql (funnel_catalog, funnel_counters e as views do #137), economy.sql
-- (brt_today, config_int), test_accounts.sql e internal_accounts.sql. Idempotente. Migração no banco: `funnel_open`
-- (mesmo conteúdo). Aplicar ANTES de publicar o app 0.49.5: o app novo contra um banco sem esta migração recebe
-- 404 no RPC, guarda o evento como pendente e tenta de novo na próxima abertura (nada quebra).
-- Teste que desfaz tudo: supabase/tests/funnel_open_ensaio.sql (cole funnel.sql, este arquivo e o ensaio na MESMA
-- execução; o raise no fim cancela a transação inteira, DDL inclusive).
--
-- O problema: a Play contou 78 primeiras aberturas nas semanas de pico de novembro, mas só 44 perfis nasceram. O
-- perfil só nasce no login, e o login é opcional: quem joga como convidado não deixa rastro. Estes contadores separam
-- convidado de quem abriu e desistiu, SEM login e SEM identificador.
--
-- Mesmo modelo da #137 (sem tabela nova): uma linha por (dia, evento, origem, plataforma, interno) com `n` em
-- `funnel_counters`; as views (`funnel_eventos_semanais`, célula < 5 vira nula, interno fora) já mostram os eventos
-- novos. Sem user_id, sem aparelho, sem hora, sem texto livre (site/privacy.html, linha "Contadores de uso").
--
-- Eventos (cada um conta 1 vez por instalação; a regra fica no app, `data/Funnel.kt` → `OpenFunnel`):
--   first_open/app                         primeira abertura do app no aparelho (instalação nova)
--   welcome_guest/welcome                  1ª escolha na tela de boas-vindas: "Jogar como convidado"
--   welcome_login/welcome                  1ª escolha na tela de boas-vindas: "Entrar ou criar conta"
--   login_ok/{welcome,guest}               1º login que deu certo; origem = veio da boas-vindas ou já era convidado
--   guest_first_match_done/{ai,local,lan}  convidado terminou a 1ª partida (contra a IA, 2 no aparelho, rede local)
--
-- Gravação: `log_funnel_open` executa para anon (convidado, sem conta) e authenticated. Só aceita os pares acima (os
-- eventos da #137 continuam só pelo `log_funnel_event`, com sessão). Contra inflar pela chave pública: teto diário por
-- (dia, evento, plataforma) em `app_config.funnel_open_daily_cap` (500); passou do teto, descarta.
--
-- Conta de teste não infla:
--  * `interno` = `p_interno` (o aparelho já foi marcado como interno) OU conta da sessão de teste/interna.
--  * Aparelho do Test Lab não envia (regra do app).
--  * No `login_ok` com conta de teste ou interna, o servidor move 1 de cada item de `p_backlog` (`evento/origem@dia`
--    que esta instalação já enviou como não interno; no máximo 5 itens; dia nos últimos 30; `n` nunca negativo) de
--    `interno = false` para `interno = true`. O app recebe `true`, grava a marca local e os envios seguintes saem com
--    `p_interno = true`. Só conta de teste/interna move: anon e conta normal não mexem no passado.
--  * Erro é engolido; a função devolve o `interno` efetivo (o app só usa para a marca local).
--
-- Desfazer na produção:
--   drop function if exists public.log_funnel_open(text, text, text, boolean, text[]);
--   delete from public.funnel_catalog where event in ('first_open', 'welcome_guest', 'welcome_login', 'login_ok',
--     'guest_first_match_done');
--   delete from public.app_config where key = 'funnel_open_daily_cap';

insert into public.funnel_catalog (event, origin) values
  ('first_open', 'app'),
  ('welcome_guest', 'welcome'), ('welcome_login', 'welcome'),
  ('login_ok', 'welcome'), ('login_ok', 'guest'),
  ('guest_first_match_done', 'ai'), ('guest_first_match_done', 'local'), ('guest_first_match_done', 'lan')
on conflict do nothing;

insert into public.app_config (key, value) values ('funnel_open_daily_cap', '500')
on conflict (key) do nothing;

create or replace function public.log_funnel_open(
  p_event text, p_origin text, p_platform text, p_interno boolean, p_backlog text[]
)
returns boolean
language plpgsql security definer set search_path = public as $$
declare
  me uuid := auth.uid();
  conta boolean := false;
  interna boolean := coalesce(p_interno, false);
  hoje date := public.brt_today();
  abertura text[] := array['first_open', 'welcome_guest', 'welcome_login', 'login_ok', 'guest_first_match_done'];
  item text;
  m text[];
  dia date;
  tirou integer;
begin
  if p_platform is null or p_platform not in ('android', 'ios') or not (p_event = any (abertura)) then
    return interna;
  end if;
  if not exists (select 1 from public.funnel_catalog c where c.event = p_event and c.origin = p_origin) then
    return interna;
  end if;
  if me is not null then
    conta := coalesce((select p.is_test from public.profiles p where p.id = me), false)
             or public.is_internal_account(me);
  end if;
  interna := interna or conta;

  -- teto diário por (dia, evento, plataforma), somando interno e não interno
  if coalesce((select sum(c.n) from public.funnel_counters c
                where c.day = hoje and c.event = p_event and c.platform = p_platform), 0)
     >= public.config_int('funnel_open_daily_cap', 500) then
    return interna;
  end if;

  insert into public.funnel_counters (day, event, origin, platform, interno, n)
  values (hoje, p_event, p_origin, p_platform, interna, 1)
  on conflict (day, event, origin, platform, interno)
  do update set n = public.funnel_counters.n + 1;

  -- conta de teste ou interna no login: o que esta instalação já contou como não interno passa a interno
  if p_event = 'login_ok' and conta and p_backlog is not null then
    foreach item in array p_backlog[1:5] loop
      m := regexp_match(item, '^([a-z_]{1,32})/([a-z_]{1,32})@(\d{4}-\d{2}-\d{2})$');
      continue when m is null or not (m[1] = any (abertura)) or m[1] = 'login_ok';
      continue when not exists (select 1 from public.funnel_catalog c where c.event = m[1] and c.origin = m[2]);
      begin
        dia := m[3]::date;
      exception when others then
        continue;  -- data impossível: ignora o item, o login_ok já gravado fica
      end;
      continue when dia > hoje or dia < hoje - 30;
      update public.funnel_counters c set n = c.n - 1
       where c.day = dia and c.event = m[1] and c.origin = m[2] and c.platform = p_platform
         and not c.interno and c.n > 0;
      get diagnostics tirou = row_count;
      continue when tirou = 0;
      delete from public.funnel_counters c
       where c.day = dia and c.event = m[1] and c.origin = m[2] and c.platform = p_platform
         and not c.interno and c.n = 0;
      insert into public.funnel_counters (day, event, origin, platform, interno, n)
      values (dia, m[1], m[2], p_platform, true, 1)
      on conflict (day, event, origin, platform, interno)
      do update set n = public.funnel_counters.n + 1;
    end loop;
  end if;

  return interna;
exception when others then
  return interna;
end $$;
revoke all on function public.log_funnel_open(text, text, text, boolean, text[]) from public;
grant execute on function public.log_funnel_open(text, text, text, boolean, text[]) to anon, authenticated;
