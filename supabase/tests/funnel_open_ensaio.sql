-- Ensaio que desfaz tudo (#186, 0.49.5): contadores anônimos da abertura (supabase/funnel_open.sql).
-- Rode no SQL Editor do projeto cwtslesnthbenxswdcbv ANTES de aplicar a migração: cole o texto inteiro de
-- funnel_open.sql e este bloco na MESMA execução (funnel.sql já está no banco desde a 0.48.0). O raise no fim
-- cancela a transação inteira (catálogo, função, config e linhas) e devolve o resultado na mensagem de erro.
-- A tabela de contadores é esvaziada dentro do bloco (o rollback devolve tudo).
-- Usuários fictícios: u (normal), t (is_test), i (is_internal).
--
-- Resultado esperado (qualquer FALHOU reprova o ensaio):
--   anon_fn=ok auth_fn=ok              anon e authenticated executam log_funnel_open
--   anon_tab=negado                    anon continua sem ler funnel_counters
--   anon_grava=1 anon_ret=false        sem sessão grava em interno = false
--   anon_2=2                           a segunda chamada soma 1
--   fora=0                             par fora da lista, evento da #137, plataforma estranha ou nulo: nada gravado
--   erro_engolido=ok                   parâmetro nulo não levanta erro
--   p_interno=1                        p_interno = true grava em interno = true, mesmo sem sessão
--   sessao_teste=true sessao_interna=true sessao_normal=false   interno vem da conta da sessão
--   teto=3                             com o teto em 3, a 4ª e a 5ª chamada do dia são descartadas
--   backlog_normal=2/0                 conta normal no login_ok não move nada (first_open segue 2 não interno)
--   backlog_teste=1/1 welcome=0/1      conta de teste move 1 de cada item; linha zerada some (welcome 0 = sem linha)
--   backlog_lixo=ok                    item mal formado, data impossível, fora de 30 dias, futuro ou par fora: ignorado
--   backlog_max5=5                     só os 5 primeiros itens contam
--   nunca_negativo=ok                  item sem linha não interna não cria número negativo
--   sem_id=ok                          funnel_counters segue sem coluna de pessoa ou aparelho

do $$
declare
  u uuid := gen_random_uuid(); t uuid := gen_random_uuid(); i uuid := gen_random_uuid();
  hoje date := public.brt_today();
  ontem text := to_char(public.brt_today() - 1, 'YYYY-MM-DD');
  out text := ''; k integer; k2 integer; s text; bo boolean; x integer;
begin
  ---------------------------------------------------------------- cenário
  insert into auth.users (id, email)
    select u2, 'ensaio-' || u2 || '@ensaio.invalid' from unnest(array[u, t, i]) u2;
  update public.profiles set is_test = false where id = any (array[u, i]);
  update public.profiles set is_test = true where id = t;
  update public.profiles set is_internal = true where id = i;
  delete from public.funnel_counters;

  ---------------------------------------------------------------- direitos
  out := out || 'anon_fn=' || case when has_function_privilege('anon',
    'public.log_funnel_open(text,text,text,boolean,text[])', 'execute') then 'ok' else 'FALHOU' end || ' ';
  out := out || 'auth_fn=' || case when has_function_privilege('authenticated',
    'public.log_funnel_open(text,text,text,boolean,text[])', 'execute') then 'ok' else 'FALHOU' end || ' | ';
  perform set_config('request.jwt.claims', '', true);
  s := '';
  begin execute 'set local role anon'; perform 1 from public.funnel_counters limit 1; s := 'FALHOU-leu';
  exception when insufficient_privilege then s := 'negado'; when others then s := 'FALHOU(' || sqlstate || ')'; end;
  execute 'reset role';
  out := out || 'anon_tab=' || s || ' | ';

  ---------------------------------------------------------------- anon grava
  execute 'set local role anon';
  select public.log_funnel_open('first_open', 'app', 'android', false, null) into bo;
  execute 'reset role';
  select n into k from public.funnel_counters
   where day = hoje and event = 'first_open' and origin = 'app' and platform = 'android' and not interno;
  out := out || 'anon_grava=' || coalesce(k::text, 'nada') || ' anon_ret=' || bo || ' ';
  execute 'set local role anon';
  perform public.log_funnel_open('first_open', 'app', 'android', false, null);
  execute 'reset role';
  select n into k from public.funnel_counters
   where day = hoje and event = 'first_open' and origin = 'app' and platform = 'android' and not interno;
  out := out || 'anon_2=' || coalesce(k::text, 'nada') || ' | ';

  ---------------------------------------------------------------- fora da lista
  select count(*) into k from public.funnel_counters;
  execute 'set local role anon';
  perform public.log_funnel_open('first_open', 'welcome', 'android', false, null);
  perform public.log_funnel_open('login_ok', 'app', 'android', false, null);
  perform public.log_funnel_open('store_viewed', 'menu', 'android', false, null);
  perform public.log_funnel_open('first_open', 'app', 'windows', false, null);
  perform public.log_funnel_open('first_open; drop table x', 'app', 'android', false, null);
  execute 'reset role';
  select count(*) into k2 from public.funnel_counters;
  out := out || 'fora=' || (k2 - k) || ' | ';

  s := 'ok';
  begin
    execute 'set local role anon';
    perform public.log_funnel_open(null, null, null, null, null);
    perform public.log_funnel_open('first_open', null, 'android', null, null);
  exception when others then s := 'FALHOU(' || sqlstate || ')'; end;
  execute 'reset role';
  out := out || 'erro_engolido=' || s || ' | ';

  execute 'set local role anon';
  perform public.log_funnel_open('welcome_guest', 'welcome', 'ios', true, null);
  execute 'reset role';
  select n into k from public.funnel_counters
   where day = hoje and event = 'welcome_guest' and platform = 'ios' and interno;
  out := out || 'p_interno=' || coalesce(k::text, 'nada') || ' | ';

  ---------------------------------------------------------------- interno vem da sessão
  foreach s in array array['t', 'i', 'u'] loop
    perform set_config('request.jwt.claims', json_build_object('sub',
      case s when 't' then t when 'i' then i else u end, 'role', 'authenticated')::text, true);
    execute 'set local role authenticated';
    select public.log_funnel_open('welcome_login', 'welcome', 'ios', false, null) into bo;
    execute 'reset role';
    out := out || case s when 't' then 'sessao_teste=' when 'i' then 'sessao_interna=' else 'sessao_normal=' end || bo || ' ';
  end loop;
  out := out || '| ';

  ---------------------------------------------------------------- teto diário
  insert into public.app_config (key, value) values ('funnel_open_daily_cap', '3')
  on conflict (key) do update set value = '3';
  perform set_config('request.jwt.claims', '', true);
  execute 'set local role anon';
  for x in 1..5 loop perform public.log_funnel_open('guest_first_match_done', 'ai', 'android', false, null); end loop;
  execute 'reset role';
  select coalesce(sum(n), 0) into k from public.funnel_counters
   where day = hoje and event = 'guest_first_match_done' and platform = 'android';
  out := out || 'teto=' || k || ' | ';
  update public.app_config set value = '500' where key = 'funnel_open_daily_cap';

  ---------------------------------------------------------------- backlog
  -- cenário: first_open ontem n=2 (não interno), welcome_guest ontem n=1 (não interno)
  delete from public.funnel_counters;
  insert into public.funnel_counters (day, event, origin, platform, interno, n) values
    (hoje - 1, 'first_open', 'app', 'android', false, 2),
    (hoje - 1, 'welcome_guest', 'welcome', 'android', false, 1);

  -- conta normal: nada se move
  perform set_config('request.jwt.claims', json_build_object('sub', u, 'role', 'authenticated')::text, true);
  execute 'set local role authenticated';
  perform public.log_funnel_open('login_ok', 'guest', 'android', false,
    array['first_open/app@' || ontem, 'welcome_guest/welcome@' || ontem]);
  execute 'reset role';
  select coalesce(sum(n) filter (where not interno), 0), coalesce(sum(n) filter (where interno), 0) into k, k2
    from public.funnel_counters where day = hoje - 1 and event = 'first_open';
  out := out || format('backlog_normal=%s/%s | ', k, k2);

  -- anon com p_interno = true também não move (só conta de teste/interna)
  perform set_config('request.jwt.claims', '', true);
  execute 'set local role anon';
  perform public.log_funnel_open('login_ok', 'guest', 'android', true, array['first_open/app@' || ontem]);
  execute 'reset role';

  -- conta de teste: move 1 de cada
  perform set_config('request.jwt.claims', json_build_object('sub', t, 'role', 'authenticated')::text, true);
  execute 'set local role authenticated';
  perform public.log_funnel_open('login_ok', 'guest', 'android', false,
    array['first_open/app@' || ontem, 'welcome_guest/welcome@' || ontem]);
  execute 'reset role';
  select coalesce(sum(n) filter (where not interno), 0), coalesce(sum(n) filter (where interno), 0) into k, k2
    from public.funnel_counters where day = hoje - 1 and event = 'first_open';
  out := out || format('backlog_teste=%s/%s ', k, k2);
  select count(*) filter (where not interno), coalesce(sum(n) filter (where interno), 0) into k, k2
    from public.funnel_counters where day = hoje - 1 and event = 'welcome_guest';
  out := out || format('welcome=%s/%s | ', k, k2);

  -- lixo: nada muda
  delete from public.funnel_counters;
  insert into public.funnel_counters (day, event, origin, platform, interno, n) values
    (hoje - 31, 'first_open', 'app', 'android', false, 1),
    (hoje - 1, 'first_open', 'app', 'android', false, 1),
    (hoje - 1, 'store_viewed', 'menu', 'android', false, 1),
    (hoje - 1, 'login_ok', 'guest', 'android', false, 1);
  execute 'set local role authenticated';
  perform public.log_funnel_open('login_ok', 'welcome', 'android', false, array[
    'first_open/app@' || to_char(hoje - 31, 'YYYY-MM-DD'),
    'first_open/app@' || to_char(hoje + 1, 'YYYY-MM-DD'),
    'first_open/app@2026-13-45',
    'store_viewed/menu@' || ontem,
    'login_ok/guest@' || ontem]);
  perform public.log_funnel_open('login_ok', 'welcome', 'android', false, array[
    'first_open/app ' || ontem, 'FIRST_OPEN/app@' || ontem, null]);
  execute 'reset role';
  select count(*) into k from public.funnel_counters where day < hoje and interno;
  out := out || 'backlog_lixo=' || case when k = 0 then 'ok' else 'FALHOU(' || k || ')' end || ' | ';

  -- máximo de 5 itens
  delete from public.funnel_counters;
  insert into public.funnel_counters (day, event, origin, platform, interno, n)
    select hoje - d, 'first_open', 'app', 'android', false, 1 from generate_series(1, 7) d;
  execute 'set local role authenticated';
  perform public.log_funnel_open('login_ok', 'welcome', 'android', false,
    (select array_agg('first_open/app@' || to_char(hoje - d, 'YYYY-MM-DD') order by d) from generate_series(1, 7) d));
  execute 'reset role';
  select coalesce(sum(n), 0) into k from public.funnel_counters where day < hoje and interno;
  out := out || 'backlog_max5=' || k || ' | ';

  -- item sem linha não interna: nada negativo, nada criado
  delete from public.funnel_counters;
  execute 'set local role authenticated';
  perform public.log_funnel_open('login_ok', 'welcome', 'android', false, array['first_open/app@' || ontem]);
  execute 'reset role';
  select count(*) into k from public.funnel_counters where day < hoje or n < 0;
  out := out || 'nunca_negativo=' || case when k = 0 then 'ok' else 'FALHOU' end || ' | ';

  select not exists (
    select 1 from information_schema.columns
     where table_schema = 'public' and table_name = 'funnel_counters'
       and (column_name ~* '(user|email|name|apelido|nick|device|aparelho|hora|time)')) into bo;
  out := out || 'sem_id=' || case when bo then 'ok' else 'FALHOU' end;

  raise exception 'RESULTADO (rollback): %', out;
end $$;
