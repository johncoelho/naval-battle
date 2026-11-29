-- Partida por turnos com amigo via link (#140). Entrega 1: banco e regras. Rode depois de schema.sql,
-- economy.sql (brt_today, config_int), safety.sql (blocked_between, suspended_until), test_accounts.sql
-- (is_qa_account, is_robot_account, device_checks), dobroes.sql (app_version_at_least), push.sql (push_tokens,
-- push_outbox, pg_net), push_check.sql (check_status) e push_segment.sql (push_outbox.min_version).
-- Idempotente. Migrações: `async_matches` (entrega 1), `async_status` (entrega 2) e `async_push`
-- (entrega 3: o arquivo inteiro, que pode rodar de novo sem perder nada).
--
-- Desenho do Tech Lead (comentário da #140, 25/11) e decisões do John (25/11): só o modo Clássico na
-- 1ª versão; expiração sem pg_cron (verificada ao abrir a partida e na rodada diária da esteira); sem
-- Play Install Referrer; sem recompensa; apagadas 30 dias depois do fim.
--
--  * Tabelas separadas de online_matches: o app antigo lê online_matches direto (partida rápida, convite
--    por código) e uma partida por turnos ali apareceria para ele como sala 'waiting'.
--  * Tudo por RPC (security definer). O cliente só lê async_matches e async_shots dos próprios jogos;
--    async_fleets não tem política nem grant: a frota do adversário nunca desce ao aparelho durante a
--    partida (só async_reveal, depois do fim). Isso fecha o "mar vazado" do online de hoje.
--  * Regra do tiro igual ao Match.act do app: acertou (ou afundou) joga de novo; errou, passa a vez.
--    Quem ENTRA atira primeiro (está online agora; quem criou pode estar offline). Cada tiro renova o
--    prazo de async_turn_hours (72 h) de quem fica com a vez. O teste AsyncRulesTest (commonTest)
--    segura a paridade com o Match; AsyncParityTest (JVM) confere tamanhos, alfabeto e config.
--  * Casual: nenhuma função daqui chama dobroes_apply, Elo, referral_settle, diário ou semanal.
--    Expirar não debita nada.
--  * Interruptor async_enabled: 'false' (nasce assim) | 'test' (só contas QA, allowed_players 'qa') |
--    'true' (todos). Ele barra criar, ver o convite e entrar; partida já em andamento segue até o fim
--    (desligar não deixa ninguém preso numa partida congelada).
--  * Expiração sem pg_cron: async_expire_row vence o prazo de uma partida; as RPCs a chamam antes de
--    responder (quem abre nunca vê partida vencida como viva). async_expire_due() e purge_async() são
--    da rodada diária da esteira (passo 0 da skill esteira, desde a entrega 3).
--  * Avisos por push (entrega 3, 0.49.1), pela fila de sempre (push_outbox + Edge `push`), em português
--    como os demais avisos do servidor e só para aparelhos com async_min_version ou mais nova
--    (push_user_tokens; o aparelho antigo da mesma conta não recebe aviso que não sabe abrir):
--      async_joined   quem criou: o amigo aceitou (não gasta o teto: o aviso de "sua vez" pode vir logo
--                     depois do 1º erro de quem entrou)
--      async_turn     o adversário errou e a vez passou; teto de 1 a cada async_push_gap_minutes (30)
--                     por partida e por destinatário (host_push_at/guest_push_at)
--      async_finished quem perdeu (frota afundada) ou quem venceu por desistência; ignora o teto
--      async_expired  quem esperava (o prazo do outro venceu) ou quem criou (convite sem resposta); ignora o teto
--      async_reminder quem tem a vez, quando falta menos de async_remind_hours (24) para o prazo; sai só da
--                     rodada diária (async_expire_due), uma vez por prazo
--    Sem pg_cron: o aviso de "expirou" sai quando alguém abre a partida ou na rodada diária (até um dia
--    de atraso); o estado mostrado é sempre o certo.
--  * Ordem de locks: async:<uid> (advisory, só ao criar e ao entrar) e depois a linha da partida.

insert into public.app_config (key, value) values
  ('async_enabled', 'false'),
  ('async_min_version', '0.49.1'),
  ('async_turn_hours', '72'),
  ('async_push_gap_minutes', '30'),
  ('async_max_active', '10'),
  ('async_max_open', '3'),
  ('async_tries_per_day', '20'),
  ('async_retention_days', '30'),
  ('async_remind_hours', '24')
on conflict (key) do nothing;

-- entrega 3: as RPCs (e os avisos) só para a versão que sabe abrir o push da partida por turnos
update public.app_config set value = '0.49.1' where key = 'async_min_version' and value = '0.49.0';

-- ------------------------------------------------------------------ tabelas

create table if not exists public.async_matches (
  id             uuid        primary key default gen_random_uuid(),
  code           text        not null unique check (code ~ '^[A-HJ-NP-Z2-9]{8}$'),
  host_id        uuid        not null references auth.users(id) on delete cascade,
  guest_id       uuid        references auth.users(id) on delete cascade,
  host_name      text        not null,
  guest_name     text,
  mode           text        not null default 'CLASSIC' check (mode in ('CLASSIC')),
  status         text        not null default 'open'
                             check (status in ('open', 'active', 'finished', 'expired', 'cancelled')),
  end_reason     text        check (end_reason in ('sunk_all', 'resign', 'timeout', 'invite_expired', 'cancelled')),
  turn_user      uuid,
  turn_deadline  timestamptz,
  shot_seq       integer     not null default 0,
  winner_id      uuid,
  timed_out_user uuid,
  host_push_at   timestamptz,
  guest_push_at  timestamptz,
  created_at     timestamptz not null default now(),
  updated_at     timestamptz not null default now(),
  finished_at    timestamptz,
  check (guest_id is null or guest_id <> host_id)
);
create index if not exists async_matches_host_idx on public.async_matches (host_id, status);
create index if not exists async_matches_guest_idx on public.async_matches (guest_id, status);
create index if not exists async_matches_due_idx on public.async_matches (turn_deadline)
  where status in ('open', 'active');
create index if not exists async_matches_finished_idx on public.async_matches (finished_at)
  where status in ('finished', 'expired', 'cancelled');

alter table public.async_matches enable row level security;
drop policy if exists "turnos: ler as minhas" on public.async_matches;
create policy "turnos: ler as minhas"
  on public.async_matches for select
  using (auth.uid() = host_id or auth.uid() = guest_id);
revoke all on public.async_matches from anon, authenticated;
grant select on public.async_matches to authenticated;

-- frota de cada lado no formato do FleetCodec unido por ';' ("CARRIER,0,0,H;BATTLESHIP,0,2,H;...").
-- RLS ligado e sem política: ninguém lê pela REST, nem o dono (a própria frota vem por async_state).
create table if not exists public.async_fleets (
  match_id   uuid        not null references public.async_matches(id) on delete cascade,
  user_id    uuid        not null references auth.users(id) on delete cascade,
  ships      text        not null,
  created_at timestamptz not null default now(),
  primary key (match_id, user_id)
);
alter table public.async_fleets enable row level security;
revoke all on public.async_fleets from anon, authenticated;

-- tiros em ordem (seq 1, 2, 3...). sunk_ship e sunk_cells ("x,y;x,y") só quando afundou: o acerto
-- comum não conta qual navio foi, igual ao jogo de hoje.
create table if not exists public.async_shots (
  match_id   uuid        not null references public.async_matches(id) on delete cascade,
  seq        integer     not null check (seq > 0),
  shooter_id uuid        not null,
  x          integer     not null check (x between 0 and 9),
  y          integer     not null check (y between 0 and 9),
  result     text        not null check (result in ('miss', 'hit', 'sunk')),
  sunk_ship  text,
  sunk_cells text,
  created_at timestamptz not null default now(),
  primary key (match_id, seq),
  unique (match_id, shooter_id, x, y)
);
alter table public.async_shots enable row level security;
drop policy if exists "turnos: ler os tiros das minhas" on public.async_shots;
create policy "turnos: ler os tiros das minhas"
  on public.async_shots for select
  using (exists (select 1 from public.async_matches am
                  where am.id = match_id and (auth.uid() = am.host_id or auth.uid() = am.guest_id)));
revoke all on public.async_shots from anon, authenticated;
grant select on public.async_shots to authenticated;

-- códigos errados por conta por dia (como referral_tries; só as funções escrevem)
create table if not exists public.async_tries (
  user_id uuid    not null references auth.users(id) on delete cascade,
  day     date    not null,
  n       integer not null default 0,
  primary key (user_id, day)
);
alter table public.async_tries enable row level security;
revoke all on public.async_tries from anon, authenticated;

-- ------------------------------------------------------------------ internas

-- interruptor: 'true' todos, 'test' só conta QA, qualquer outro valor ninguém
create or replace function public.async_allowed(p_user uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select case coalesce((select a.value from public.app_config a where a.key = 'async_enabled'), 'false')
           when 'true' then true
           when 'test' then public.is_qa_account(p_user)
           else false
         end;
$$;
revoke all on function public.async_allowed(uuid) from public, anon, authenticated;

-- maiúsculas, sem espaço nem hífen (o que foi digitado ou colado vira o formato do código)
create or replace function public.async_norm_code(p_code text)
returns text language sql immutable as $$
  select upper(regexp_replace(coalesce(p_code, ''), '[\s-]', '', 'g'));
$$;
revoke all on function public.async_norm_code(text) from public, anon, authenticated;

-- tamanho de cada navio (o mesmo de ShipClass no app; AsyncParityTest confere)
create or replace function public.async_ship_size(p_type text)
returns integer language sql immutable as $$
  select case p_type
           when 'CARRIER' then 5
           when 'BATTLESHIP' then 4
           when 'CRUISER' then 3
           when 'SUBMARINE' then 3
           when 'DESTROYER' then 2
         end;
$$;
revoke all on function public.async_ship_size(text) from public, anon, authenticated;

-- casas da frota (supõe o formato já conferido por async_fleet_valid)
create or replace function public.async_fleet_cells(p_fleet text)
returns table (ship text, cx integer, cy integer)
language sql immutable as $$
  select s.e[1],
         s.e[2]::integer + case when s.e[4] = 'H' then i.n else 0 end,
         s.e[3]::integer + case when s.e[4] = 'V' then i.n else 0 end
    from (select string_to_array(btrim(part), ',') as e
            from unnest(string_to_array(coalesce(p_fleet, ''), ';')) as part
           where btrim(part) <> '') s
   cross join lateral generate_series(0, public.async_ship_size(s.e[1]) - 1) as i(n);
$$;
revoke all on function public.async_fleet_cells(text) from public, anon, authenticated;

-- a mesma regra de Board.canPlace no app: os 5 navios, um de cada, dentro do 10x10, sem sobrepor
create or replace function public.async_fleet_valid(p_fleet text)
returns boolean language plpgsql immutable as $$
declare
  parts text[];
  n_cells integer;
  n_distinct integer;
begin
  select array_agg(btrim(part)) into parts
    from unnest(string_to_array(coalesce(p_fleet, ''), ';')) as part
   where btrim(part) <> '';
  if coalesce(array_length(parts, 1), 0) <> 5 then
    return false;
  end if;
  if exists (select 1 from unnest(parts) as p
              where p !~ '^(CARRIER|BATTLESHIP|CRUISER|SUBMARINE|DESTROYER),[0-9],[0-9],[HV]$') then
    return false;
  end if;
  if (select count(distinct split_part(p, ',', 1)) from unnest(parts) as p) <> 5 then
    return false;
  end if;
  select count(*), count(distinct (c.cx, c.cy)) into n_cells, n_distinct
    from public.async_fleet_cells(array_to_string(parts, ';')) c
   where c.cx between 0 and 9 and c.cy between 0 and 9;
  -- 5 + 4 + 3 + 3 + 2 = 17 casas, todas dentro e sem repetir
  return n_cells = 17 and n_distinct = 17;
end $$;
revoke all on function public.async_fleet_valid(text) from public, anon, authenticated;

-- Vence o prazo de uma partida, se for a hora. Devolve o status final (null = não existe).
-- Ativa sem tiro de quem tinha a vez: 'expired', 'timeout', timed_out_user = quem tinha a vez, sem
-- vencedor (casual, sem pontos). Convite sem convidado no prazo: 'expired', 'invite_expired'.
-- Avisa (async_expired, sem teto) quem esperava: o adversário de quem deixou vencer, ou quem criou o convite.
create or replace function public.async_expire_row(p_id uuid)
returns text language plpgsql security definer set search_path = public as $$
declare
  rm public.async_matches%rowtype;
begin
  select * into rm from public.async_matches am where am.id = p_id for update;
  if rm.id is null then
    return null;
  end if;
  if rm.status = 'active' and rm.turn_deadline <= now() then
    update public.async_matches am
       set status = 'expired', end_reason = 'timeout', timed_out_user = rm.turn_user, turn_user = null,
           finished_at = now(), updated_at = now()
     where am.id = p_id;
    perform public.async_notify(p_id,
      case when rm.turn_user = rm.host_id then rm.guest_id else rm.host_id end,
      'async_expired', 'Partida encerrada',
      'O prazo de ' || coalesce(case when rm.turn_user = rm.host_id then rm.host_name else rm.guest_name end, 'seu amigo')
        || ' acabou e a partida terminou sem vencedor.',
      false);
    return 'expired';
  elsif rm.status = 'open' and rm.turn_deadline <= now() then
    update public.async_matches am
       set status = 'expired', end_reason = 'invite_expired', turn_user = null,
           finished_at = now(), updated_at = now()
     where am.id = p_id;
    perform public.async_notify(p_id, rm.host_id, 'async_expired', 'Desafio expirado',
      'Ninguém aceitou seu desafio a tempo. Crie outro quando quiser.', false);
    return 'expired';
  end if;
  return rm.status;
end $$;
revoke all on function public.async_expire_row(uuid) from public, anon, authenticated;

-- vence as partidas de um jogador que já passaram do prazo (antes de listar ou contar limites)
create or replace function public.async_expire_mine(p_user uuid)
returns void language plpgsql security definer set search_path = public as $$
begin
  perform public.async_expire_row(am.id)
     from public.async_matches am
    where (am.host_id = p_user or am.guest_id = p_user)
      and am.status in ('open', 'active')
      and am.turn_deadline <= now();
end $$;
revoke all on function public.async_expire_mine(uuid) from public, anon, authenticated;

-- partidas abertas ou em andamento de um jogador (base do limite async_max_active)
create or replace function public.async_live_count(p_user uuid)
returns integer language sql stable security definer set search_path = public as $$
  select count(*)::integer from public.async_matches am
   where (am.host_id = p_user or am.guest_id = p_user) and am.status in ('open', 'active');
$$;
revoke all on function public.async_live_count(uuid) from public, anon, authenticated;

-- conta um código errado hoje
create or replace function public.async_bad_try(p_user uuid)
returns void language sql security definer set search_path = public as $$
  insert into public.async_tries (user_id, day, n) values (p_user, public.brt_today(), 1)
  on conflict (user_id, day) do update set n = public.async_tries.n + 1;
$$;
revoke all on function public.async_bad_try(uuid) from public, anon, authenticated;

create or replace function public.async_rate_limited(p_user uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select coalesce((select t.n from public.async_tries t where t.user_id = p_user and t.day = public.brt_today()), 0)
         >= public.config_int('async_tries_per_day', 20);
$$;
revoke all on function public.async_rate_limited(uuid) from public, anon, authenticated;

create or replace function public.async_suspended(p_user uuid)
returns boolean language sql stable security definer set search_path = public as $$
  select coalesce((select p.suspended_until > now() from public.profiles p where p.id = p_user), false);
$$;
revoke all on function public.async_suspended(uuid) from public, anon, authenticated;

-- ------------------------------------------------------------------ avisos (entrega 3)

-- Aparelhos de UMA conta que sabem abrir o aviso: versão do token (a maior da conta em device_checks na
-- mesma plataforma, a regra de push_segment_tokens da #117) >= p_min; versão desconhecida fica de fora.
-- A Edge `push` lê por aqui as linhas de push_outbox com user_id e min_version. Robô nunca recebe.
create or replace function public.push_user_tokens(p_user uuid, p_min text)
returns table (token text, platform text)
language sql stable security definer set search_path = public as $$
  select t.token, t.platform
    from public.push_tokens t
    left join lateral (
      select (array_agg(d.app_version order by string_to_array(d.app_version, '.')::int[] desc))[1] as v
        from public.device_checks d
       where d.user_id = t.user_id
         and d.platform = t.platform
         and d.app_version ~ '^[0-9]+(\.[0-9]+)*$'
    ) ver on true
   where t.user_id = p_user
     and t.platform in ('android', 'ios')
     and (t.check_status is null or t.check_status <> 'unregistered')
     and (p_min is null or (ver.v is not null and public.app_version_at_least(ver.v, p_min)))
     and not public.is_robot_account(p_user)
$$;
revoke all on function public.push_user_tokens(uuid, text) from public, anon, authenticated;
grant execute on function public.push_user_tokens(uuid, text) to service_role;

-- Enfileira um aviso para uma conta, só para os aparelhos com async_min_version ou mais nova, e chama a
-- Edge `push` (como queue_push). Sem aparelho que saiba abrir, não grava nada. Devolve se enfileirou.
-- Push nunca derruba a jogada que o disparou.
create or replace function public.async_queue_push(p_user uuid, p_kind text, p_title text, p_body text)
returns boolean
language plpgsql security definer set search_path = public, extensions as $$
declare
  v_min text := (select a.value from public.app_config a where a.key = 'async_min_version');
  v_id bigint;
begin
  if p_user is null or not exists (select 1 from public.push_user_tokens(p_user, v_min)) then
    return false;
  end if;
  insert into public.push_outbox (user_id, kind, title, body, min_version)
  values (p_user, p_kind, p_title, p_body, v_min)
  returning id into v_id;
  perform net.http_post(
    url     := 'https://cwtslesnthbenxswdcbv.supabase.co/functions/v1/push',
    body    := jsonb_build_object('id', v_id),
    headers := jsonb_build_object('Content-Type', 'application/json'),
    timeout_milliseconds := 30000
  );
  return true;
exception when others then
  return false;
end $$;
revoke all on function public.async_queue_push(uuid, text, text, text) from public, anon, authenticated;

-- Aviso de uma partida para um dos dois. p_gap = respeita o teto de async_push_gap_minutes (30) por
-- partida e por destinatário e marca a hora (host_push_at/guest_push_at); sem p_gap, envia sempre e não
-- mexe no teto. Devolve se enfileirou.
create or replace function public.async_notify(p_match uuid, p_to uuid, p_kind text, p_title text, p_body text,
                                               p_gap boolean)
returns boolean language plpgsql security definer set search_path = public as $$
declare
  rm public.async_matches%rowtype;
  last_at timestamptz;
begin
  select * into rm from public.async_matches am where am.id = p_match;
  if rm.id is null or p_to is null or (p_to <> rm.host_id and p_to is distinct from rm.guest_id) then
    return false;
  end if;
  if p_gap then
    last_at := case when p_to = rm.host_id then rm.host_push_at else rm.guest_push_at end;
    if last_at is not null
       and last_at > now() - make_interval(mins => public.config_int('async_push_gap_minutes', 30)) then
      return false;
    end if;
    update public.async_matches am
       set host_push_at = case when p_to = am.host_id then now() else am.host_push_at end,
           guest_push_at = case when p_to = am.guest_id then now() else am.guest_push_at end
     where am.id = p_match;
  end if;
  return public.async_queue_push(p_to, p_kind, p_title, p_body);
end $$;
revoke all on function public.async_notify(uuid, uuid, text, text, text, boolean) from public, anon, authenticated;

-- ------------------------------------------------------------------ RPCs

-- Cria o desafio com a frota de quem convida (posiciona antes de compartilhar, para o amigo jogar na hora).
-- status: ok | disabled | update_required | suspended | invalid_mode | invalid_fleet | limit
create or replace function public.async_create(p_fleet text, p_mode text default 'CLASSIC', p_app_version text default null)
returns table (status text, match_id uuid, code text)
language plpgsql security definer set search_path = public as $$
#variable_conflict use_column
declare
  uid uuid := auth.uid();
  c text;
  mid uuid;
  my_name text;
  alphabet constant text := 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';  -- 32 símbolos, sem 0/O/1/I
  bytes bytea;
  i integer;
  tries integer := 0;
begin
  if uid is null then
    raise exception 'async_auth';
  end if;
  if not public.async_allowed(uid) then
    return query select 'disabled'::text, null::uuid, null::text; return;
  end if;
  if not public.app_version_at_least(coalesce(p_app_version, ''),
                                     coalesce((select a.value from public.app_config a where a.key = 'async_min_version'), '0')) then
    return query select 'update_required'::text, null::uuid, null::text; return;
  end if;
  if public.async_suspended(uid) then
    return query select 'suspended'::text, null::uuid, null::text; return;
  end if;
  if coalesce(p_mode, 'CLASSIC') <> 'CLASSIC' then
    return query select 'invalid_mode'::text, null::uuid, null::text; return;
  end if;
  if not public.async_fleet_valid(p_fleet) then
    return query select 'invalid_fleet'::text, null::uuid, null::text; return;
  end if;

  perform pg_advisory_xact_lock(hashtext('async:' || uid::text));
  perform public.async_expire_mine(uid);
  if (select count(*) from public.async_matches am where am.host_id = uid and am.status = 'open')
       >= public.config_int('async_max_open', 3)
     or public.async_live_count(uid) >= public.config_int('async_max_active', 10) then
    return query select 'limit'::text, null::uuid, null::text; return;
  end if;

  select coalesce(p.username, '?') into my_name from public.profiles p where p.id = uid;
  loop
    tries := tries + 1;
    bytes := decode(replace(gen_random_uuid()::text, '-', ''), 'hex');
    c := '';
    -- 8 bytes do uuid v4 sem o 6 (o nibble alto é a versão, fixo em 4: daria só 16 símbolos); o 8 tem
    -- os 2 bits altos fixos da variante, mas os 5 baixos são aleatórios, então "% 32" fica uniforme
    foreach i in array array[0, 1, 2, 3, 4, 5, 7, 8] loop
      c := c || substr(alphabet, (get_byte(bytes, i) % 32) + 1, 1);
    end loop;
    begin
      insert into public.async_matches (code, host_id, host_name, mode, status, turn_deadline)
      values (c, uid, coalesce(my_name, '?'), 'CLASSIC', 'open',
              now() + make_interval(hours => public.config_int('async_turn_hours', 72)))
      returning id into mid;
      exit;
    exception when unique_violation then
      if tries >= 20 then raise exception 'async_code_collision'; end if;
    end;
  end loop;
  insert into public.async_fleets (match_id, user_id, ships) values (mid, uid, p_fleet);
  return query select 'ok'::text, mid, c;
end $$;
revoke all on function public.async_create(text, text, text) from public, anon;
grant execute on function public.async_create(text, text, text) to authenticated;

-- O que o link mostra antes de entrar ("Fulano te desafiou (Clássico)"). Código errado conta tentativa.
-- status: ok | not_found | taken | expired | self | joined | blocked | rate_limited | disabled
-- match_id só vem em self/joined (a partida é de quem pergunta).
create or replace function public.async_preview(p_code text)
returns table (status text, host_name text, mode text, match_id uuid)
language plpgsql security definer set search_path = public as $$
#variable_conflict use_column
declare
  uid uuid := auth.uid();
  c text := public.async_norm_code(p_code);
  rm public.async_matches%rowtype;
  st text;
begin
  if uid is null then
    raise exception 'async_auth';
  end if;
  if not public.async_allowed(uid) then
    return query select 'disabled'::text, null::text, null::text, null::uuid; return;
  end if;
  if public.async_rate_limited(uid) then
    return query select 'rate_limited'::text, null::text, null::text, null::uuid; return;
  end if;
  select * into rm from public.async_matches am where am.code = c;
  if rm.id is null then
    perform public.async_bad_try(uid);
    return query select 'not_found'::text, null::text, null::text, null::uuid; return;
  end if;
  st := public.async_expire_row(rm.id);
  if rm.host_id = uid then
    return query select 'self'::text, rm.host_name, rm.mode, rm.id; return;
  end if;
  if rm.guest_id = uid then
    return query select 'joined'::text, rm.host_name, rm.mode, rm.id; return;
  end if;
  if st in ('expired', 'cancelled') then
    return query select 'expired'::text, null::text, null::text, null::uuid; return;
  end if;
  if st <> 'open' or rm.guest_id is not null then
    return query select 'taken'::text, null::text, null::text, null::uuid; return;
  end if;
  if public.blocked_between(rm.host_id, uid) then
    return query select 'blocked'::text, null::text, null::text, null::uuid; return;
  end if;
  return query select 'ok'::text, rm.host_name, rm.mode, null::uuid;
end $$;
revoke all on function public.async_preview(text) from public, anon;
grant execute on function public.async_preview(text) to authenticated;

-- Aceita o desafio com a própria frota. O primeiro que entra vira o adversário (linha travada: dois
-- entrando juntos, só um vence). Quem entra atira primeiro. Reentrar de quem já é o convidado = ok.
-- status: ok | disabled | update_required | suspended | rate_limited | not_found | self | expired |
--         taken | blocked | invalid_fleet | limit
create or replace function public.async_join(p_code text, p_fleet text, p_app_version text default null)
returns table (status text, match_id uuid)
language plpgsql security definer set search_path = public as $$
#variable_conflict use_column
declare
  uid uuid := auth.uid();
  c text := public.async_norm_code(p_code);
  rm public.async_matches%rowtype;
  st text;
  my_name text;
begin
  if uid is null then
    raise exception 'async_auth';
  end if;
  if not public.async_allowed(uid) then
    return query select 'disabled'::text, null::uuid; return;
  end if;
  if not public.app_version_at_least(coalesce(p_app_version, ''),
                                     coalesce((select a.value from public.app_config a where a.key = 'async_min_version'), '0')) then
    return query select 'update_required'::text, null::uuid; return;
  end if;
  if public.async_suspended(uid) then
    return query select 'suspended'::text, null::uuid; return;
  end if;
  if public.async_rate_limited(uid) then
    return query select 'rate_limited'::text, null::uuid; return;
  end if;

  perform pg_advisory_xact_lock(hashtext('async:' || uid::text));
  select * into rm from public.async_matches am where am.code = c for update;
  if rm.id is null then
    perform public.async_bad_try(uid);
    return query select 'not_found'::text, null::uuid; return;
  end if;
  if rm.guest_id = uid then
    return query select 'ok'::text, rm.id; return;
  end if;
  if rm.host_id = uid then
    return query select 'self'::text, rm.id; return;
  end if;
  st := public.async_expire_row(rm.id);
  if st in ('expired', 'cancelled') then
    return query select 'expired'::text, null::uuid; return;
  end if;
  if st <> 'open' or rm.guest_id is not null then
    return query select 'taken'::text, null::uuid; return;
  end if;
  if public.blocked_between(rm.host_id, uid) then
    return query select 'blocked'::text, null::uuid; return;
  end if;
  if not public.async_fleet_valid(p_fleet) then
    return query select 'invalid_fleet'::text, null::uuid; return;
  end if;
  perform public.async_expire_mine(uid);
  if public.async_live_count(uid) >= public.config_int('async_max_active', 10) then
    return query select 'limit'::text, null::uuid; return;
  end if;

  select coalesce(p.username, '?') into my_name from public.profiles p where p.id = uid;
  update public.async_matches am
     set guest_id = uid, guest_name = coalesce(my_name, '?'), status = 'active', turn_user = uid,
         turn_deadline = now() + make_interval(hours => public.config_int('async_turn_hours', 72)),
         updated_at = now()
   where am.id = rm.id;
  insert into public.async_fleets (match_id, user_id, ships) values (rm.id, uid, p_fleet);
  -- quem criou fica sabendo (sem gastar o teto: o "sua vez" pode vir logo depois do 1º erro de quem entrou)
  perform public.async_notify(rm.id, rm.host_id, 'async_joined', 'Desafio aceito',
    coalesce(my_name, 'Seu amigo') || ' aceitou seu desafio. Toque para acompanhar a partida.', false);
  return query select 'ok'::text, rm.id;
end $$;
revoke all on function public.async_join(text, text, text) from public, anon;
grant execute on function public.async_join(text, text, text) to authenticated;

-- Um tiro. p_seq = shot_seq + 1 (o número do próximo tiro da partida). Reenvio do mesmo seq por quem
-- atirou devolve o tiro já gravado (idempotente: a rede caiu depois do servidor aceitar).
-- status: ok | not_found | expired | finished | not_your_turn | bad_seq | invalid_cell | already_fired
-- result: miss | hit | sunk (só em ok). match_status: open | active | finished | expired | cancelled.
create or replace function public.async_fire(p_match uuid, p_x integer, p_y integer, p_seq integer)
returns table (status text, result text, sunk_ship text, sunk_cells text, seq integer,
               my_turn boolean, turn_deadline timestamptz, match_status text, i_won boolean)
language plpgsql security definer set search_path = public as $$
#variable_conflict use_column
declare
  uid uuid := auth.uid();
  rm public.async_matches%rowtype;
  sh public.async_shots%rowtype;
  opp uuid;
  opp_fleet text;
  hit_ship text;
  ship_hits integer;
  res text;
  cells text;
  n_hit integer;
  st text;
  next_turn uuid;
begin
  if uid is null then
    raise exception 'async_auth';
  end if;
  select * into rm from public.async_matches am where am.id = p_match for update;
  if rm.id is null or (rm.host_id <> uid and rm.guest_id is distinct from uid) then
    return query select 'not_found'::text, null::text, null::text, null::text, null::integer,
                        null::boolean, null::timestamptz, null::text, null::boolean;
    return;
  end if;

  -- reenvio de um tiro já aceito
  if p_seq is not null and p_seq between 1 and rm.shot_seq then
    select * into sh from public.async_shots s where s.match_id = rm.id and s.seq = p_seq;
    if sh.shooter_id = uid then
      return query select 'ok'::text, sh.result, sh.sunk_ship, sh.sunk_cells, sh.seq,
                          rm.turn_user = uid, rm.turn_deadline, rm.status,
                          case when rm.winner_id is null then null else rm.winner_id = uid end;
      return;
    end if;
    return query select 'bad_seq'::text, null::text, null::text, null::text, null::integer,
                        rm.turn_user = uid, rm.turn_deadline, rm.status, null::boolean;
    return;
  end if;

  st := public.async_expire_row(rm.id);
  if st = 'expired' then
    return query select 'expired'::text, null::text, null::text, null::text, null::integer,
                        false, null::timestamptz, 'expired'::text, null::boolean;
    return;
  end if;
  if st <> 'active' then
    -- 'open' = ainda sem convidado: ninguém atira
    return query select case when st = 'open' then 'not_your_turn' else 'finished' end, null::text,
                        null::text, null::text, null::integer, false, null::timestamptz, st,
                        case when rm.winner_id is null then null else rm.winner_id = uid end;
    return;
  end if;
  if rm.turn_user is distinct from uid then
    return query select 'not_your_turn'::text, null::text, null::text, null::text, null::integer,
                        false, rm.turn_deadline, rm.status, null::boolean;
    return;
  end if;
  if p_seq is distinct from rm.shot_seq + 1 then
    return query select 'bad_seq'::text, null::text, null::text, null::text, null::integer,
                        true, rm.turn_deadline, rm.status, null::boolean;
    return;
  end if;
  if p_x is null or p_y is null or p_x not between 0 and 9 or p_y not between 0 and 9 then
    return query select 'invalid_cell'::text, null::text, null::text, null::text, null::integer,
                        true, rm.turn_deadline, rm.status, null::boolean;
    return;
  end if;
  if exists (select 1 from public.async_shots s
              where s.match_id = rm.id and s.shooter_id = uid and s.x = p_x and s.y = p_y) then
    return query select 'already_fired'::text, null::text, null::text, null::text, null::integer,
                        true, rm.turn_deadline, rm.status, null::boolean;
    return;
  end if;

  opp := case when rm.host_id = uid then rm.guest_id else rm.host_id end;
  select f.ships into opp_fleet from public.async_fleets f where f.match_id = rm.id and f.user_id = opp;

  select c.ship into hit_ship from public.async_fleet_cells(opp_fleet) c where c.cx = p_x and c.cy = p_y;
  if hit_ship is null then
    res := 'miss';
  else
    -- casas deste navio que eu já tinha acertado, mais esta
    select count(*) into ship_hits
      from public.async_fleet_cells(opp_fleet) c
      join public.async_shots s on s.match_id = rm.id and s.shooter_id = uid and s.x = c.cx and s.y = c.cy
     where c.ship = hit_ship;
    if ship_hits + 1 >= public.async_ship_size(hit_ship) then
      res := 'sunk';
      select string_agg(c.cx || ',' || c.cy, ';' order by c.cx, c.cy) into cells
        from public.async_fleet_cells(opp_fleet) c where c.ship = hit_ship;
    else
      res := 'hit';
    end if;
  end if;

  insert into public.async_shots (match_id, seq, shooter_id, x, y, result, sunk_ship, sunk_cells)
  values (rm.id, p_seq, uid, p_x, p_y, res,
          case when res = 'sunk' then hit_ship end, case when res = 'sunk' then cells end);

  select count(*) into n_hit
    from public.async_fleet_cells(opp_fleet) c
   where exists (select 1 from public.async_shots s
                  where s.match_id = rm.id and s.shooter_id = uid and s.x = c.cx and s.y = c.cy);

  if n_hit >= 17 then
    update public.async_matches am
       set shot_seq = p_seq, status = 'finished', end_reason = 'sunk_all', winner_id = uid,
           turn_user = null, turn_deadline = null, finished_at = now(), updated_at = now()
     where am.id = rm.id;
    perform public.async_notify(rm.id, opp, 'async_finished', 'Partida encerrada',
      coalesce(case when rm.host_id = uid then rm.host_name else rm.guest_name end, 'Seu amigo')
        || ' afundou toda a sua frota. Toque para ver o resultado.', false);
    return query select 'ok'::text, res, case when res = 'sunk' then hit_ship end, cells, p_seq,
                        false, null::timestamptz, 'finished'::text, true;
    return;
  end if;

  -- regra do Match.act: acertou (ou afundou) joga de novo; errou, passa a vez. Prazo novo a cada tiro.
  next_turn := case when res = 'miss' then opp else uid end;
  update public.async_matches am
     set shot_seq = p_seq, turn_user = next_turn,
         turn_deadline = now() + make_interval(hours => public.config_int('async_turn_hours', 72)),
         updated_at = now()
   where am.id = rm.id;
  -- a vez passou: avisa o adversário, no máximo 1 aviso a cada async_push_gap_minutes por partida
  if next_turn = opp then
    perform public.async_notify(rm.id, opp, 'async_turn', 'Sua vez',
      coalesce(case when rm.host_id = uid then rm.host_name else rm.guest_name end, 'Seu amigo')
        || ' errou o tiro. Agora é a sua vez de atirar.', true);
  end if;
  return query
    select 'ok'::text, res, case when res = 'sunk' then hit_ship end, cells, p_seq,
           next_turn = uid, am.turn_deadline, 'active'::text, null::boolean
      from public.async_matches am where am.id = rm.id;
end $$;
revoke all on function public.async_fire(uuid, integer, integer, integer) from public, anon;
grant execute on function public.async_fire(uuid, integer, integer, integer) to authenticated;

-- Estado da partida para quem joga: a linha (do meu ponto de vista), a MINHA frota e os tiros depois de
-- p_after_seq (0 = todos). server_now deixa o app calcular o prazo restante sem confiar no relógio dele.
-- status: ok | not_found
create or replace function public.async_state(p_match uuid, p_after_seq integer default 0)
returns table (status text, match_id uuid, match_status text, end_reason text, mode text,
               i_am_host boolean, opponent_name text, my_turn boolean, turn_deadline timestamptz,
               shot_seq integer, i_won boolean, i_timed_out boolean, code text, my_fleet text,
               shots jsonb, server_now timestamptz)
language plpgsql security definer set search_path = public as $$
#variable_conflict use_column
declare
  uid uuid := auth.uid();
  rm public.async_matches%rowtype;
begin
  if uid is null then
    raise exception 'async_auth';
  end if;
  select * into rm from public.async_matches am where am.id = p_match;
  if rm.id is null or (rm.host_id <> uid and rm.guest_id is distinct from uid) then
    return query select 'not_found'::text, null::uuid, null::text, null::text, null::text, null::boolean,
                        null::text, null::boolean, null::timestamptz, null::integer, null::boolean,
                        null::boolean, null::text, null::text, null::jsonb, now();
    return;
  end if;
  perform public.async_expire_row(rm.id);
  select * into rm from public.async_matches am where am.id = p_match;
  return query
    select 'ok'::text, rm.id, rm.status, rm.end_reason, rm.mode,
           rm.host_id = uid,
           case when rm.host_id = uid then rm.guest_name else rm.host_name end,
           rm.status = 'active' and rm.turn_user = uid,
           rm.turn_deadline, rm.shot_seq,
           case when rm.winner_id is null then null else rm.winner_id = uid end,
           rm.timed_out_user is not null and rm.timed_out_user = uid,
           rm.code,
           (select f.ships from public.async_fleets f where f.match_id = rm.id and f.user_id = uid),
           coalesce((select jsonb_agg(jsonb_build_object(
                       'seq', s.seq, 'mine', s.shooter_id = uid, 'x', s.x, 'y', s.y, 'result', s.result,
                       'ship', s.sunk_ship, 'cells', s.sunk_cells) order by s.seq)
                       from public.async_shots s
                      where s.match_id = rm.id and s.seq > coalesce(p_after_seq, 0)), '[]'::jsonb),
           now();
end $$;
revoke all on function public.async_state(uuid, integer) from public, anon;
grant execute on function public.async_state(uuid, integer) to authenticated;

-- Minhas partidas: abertas, em andamento e as encerradas nos últimos 7 dias. Minha vez primeiro.
create or replace function public.async_list()
returns table (match_id uuid, match_status text, end_reason text, mode text, i_am_host boolean,
               opponent_name text, my_turn boolean, turn_deadline timestamptz, shot_seq integer,
               i_won boolean, i_timed_out boolean, code text, updated_at timestamptz, server_now timestamptz)
language plpgsql security definer set search_path = public as $$
#variable_conflict use_column
declare
  uid uuid := auth.uid();
begin
  if uid is null then
    raise exception 'async_auth';
  end if;
  perform public.async_expire_mine(uid);
  return query
    select am.id, am.status, am.end_reason, am.mode, am.host_id = uid,
           case when am.host_id = uid then am.guest_name else am.host_name end,
           am.status = 'active' and am.turn_user = uid,
           am.turn_deadline, am.shot_seq,
           case when am.winner_id is null then null else am.winner_id = uid end,
           am.timed_out_user is not null and am.timed_out_user = uid,
           am.code, am.updated_at, now()
      from public.async_matches am
     where (am.host_id = uid or am.guest_id = uid)
       and (am.status in ('open', 'active') or am.finished_at > now() - interval '7 days')
     order by (am.status = 'active' and am.turn_user = uid) desc,
              case am.status when 'active' then 0 when 'open' then 1 else 2 end,
              am.updated_at desc;
end $$;
revoke all on function public.async_list() from public, anon;
grant execute on function public.async_list() to authenticated;

-- Desistir de uma partida em andamento: o adversário vence (sem pontos).
-- status: ok | not_found | not_active
create or replace function public.async_resign(p_match uuid)
returns table (status text)
language plpgsql security definer set search_path = public as $$
#variable_conflict use_column
declare
  uid uuid := auth.uid();
  rm public.async_matches%rowtype;
  st text;
begin
  if uid is null then
    raise exception 'async_auth';
  end if;
  select * into rm from public.async_matches am where am.id = p_match for update;
  if rm.id is null or (rm.host_id <> uid and rm.guest_id is distinct from uid) then
    return query select 'not_found'::text; return;
  end if;
  st := public.async_expire_row(rm.id);
  if st <> 'active' then
    return query select 'not_active'::text; return;
  end if;
  update public.async_matches am
     set status = 'finished', end_reason = 'resign',
         winner_id = case when rm.host_id = uid then rm.guest_id else rm.host_id end,
         turn_user = null, turn_deadline = null, finished_at = now(), updated_at = now()
   where am.id = rm.id;
  perform public.async_notify(rm.id, case when rm.host_id = uid then rm.guest_id else rm.host_id end,
    'async_finished', 'Partida encerrada',
    coalesce(case when rm.host_id = uid then rm.host_name else rm.guest_name end, 'Seu amigo')
      || ' desistiu da partida. A vitória é sua.', false);
  return query select 'ok'::text;
end $$;
revoke all on function public.async_resign(uuid) from public, anon;
grant execute on function public.async_resign(uuid) to authenticated;

-- Cancelar o próprio desafio que ninguém aceitou ainda.
-- status: ok | not_found | not_open
create or replace function public.async_cancel(p_match uuid)
returns table (status text)
language plpgsql security definer set search_path = public as $$
#variable_conflict use_column
declare
  uid uuid := auth.uid();
  rm public.async_matches%rowtype;
  st text;
begin
  if uid is null then
    raise exception 'async_auth';
  end if;
  select * into rm from public.async_matches am where am.id = p_match for update;
  if rm.id is null or rm.host_id <> uid then
    return query select 'not_found'::text; return;
  end if;
  st := public.async_expire_row(rm.id);
  if st <> 'open' then
    return query select 'not_open'::text; return;
  end if;
  update public.async_matches am
     set status = 'cancelled', end_reason = 'cancelled', turn_user = null,
         finished_at = now(), updated_at = now()
   where am.id = rm.id;
  return query select 'ok'::text;
end $$;
revoke all on function public.async_cancel(uuid) from public, anon;
grant execute on function public.async_cancel(uuid) to authenticated;

-- A frota do adversário, só depois do fim (finished ou expired).
-- status: ok | not_found | not_finished
create or replace function public.async_reveal(p_match uuid)
returns table (status text, opponent_fleet text)
language plpgsql security definer set search_path = public as $$
#variable_conflict use_column
declare
  uid uuid := auth.uid();
  rm public.async_matches%rowtype;
  st text;
begin
  if uid is null then
    raise exception 'async_auth';
  end if;
  select * into rm from public.async_matches am where am.id = p_match;
  if rm.id is null or (rm.host_id <> uid and rm.guest_id is distinct from uid) then
    return query select 'not_found'::text, null::text; return;
  end if;
  st := public.async_expire_row(rm.id);
  if st not in ('finished', 'expired') or rm.guest_id is null then
    return query select 'not_finished'::text, null::text; return;
  end if;
  return query
    select 'ok'::text, f.ships from public.async_fleets f
     where f.match_id = rm.id and f.user_id = case when rm.host_id = uid then rm.guest_id else rm.host_id end;
end $$;
revoke all on function public.async_reveal(uuid) from public, anon;
grant execute on function public.async_reveal(uuid) to authenticated;

-- Entrega 2 (0.49.0): o app pergunta se mostra a partida por turnos para esta conta e esta versão. Sem
-- esta função (migração não aplicada) ou com async_enabled='false' o app esconde botão, lista e selo.
-- Não conta tentativa nem grava nada. Migração: `async_status` (só este bloco).
create or replace function public.async_status(p_app_version text default null)
returns table (enabled boolean, version_ok boolean)
language plpgsql stable security definer set search_path = public as $$
declare
  uid uuid := auth.uid();
begin
  if uid is null then
    raise exception 'async_auth';
  end if;
  return query
    select public.async_allowed(uid),
           public.app_version_at_least(coalesce(p_app_version, ''),
             coalesce((select a.value from public.app_config a where a.key = 'async_min_version'), '0'));
end $$;
revoke all on function public.async_status(text) from public, anon;
grant execute on function public.async_status(text) to authenticated;

-- ------------------------------------------------------------------ rodada diária (esteira)

-- Vence todas as partidas com prazo passado (quem não abriu o app também) e avisa quem tem a vez com o
-- prazo acabando (async_reminder: falta menos de async_remind_hours). Devolve quantas venceram.
-- Só pelo SQL (rodada diária da esteira); nenhum cliente chama. O lembrete sai uma vez por prazo: depois
-- dele a hora do último aviso (host_push_at/guest_push_at) já cai dentro da janela; um tiro renova o
-- prazo e libera o próximo.
create or replace function public.async_expire_due(p_limit integer default 500)
returns integer language plpgsql security definer set search_path = public as $$
declare
  r record;
  n integer := 0;
  win interval := make_interval(hours => public.config_int('async_remind_hours', 24));
begin
  for r in
    select am.id, am.turn_user, am.host_id, am.host_name, am.guest_name
      from public.async_matches am
     where am.status = 'active'
       and am.turn_deadline > now() and am.turn_deadline <= now() + win
       and coalesce(case when am.turn_user = am.host_id then am.host_push_at else am.guest_push_at end,
                    '-infinity'::timestamptz) < am.turn_deadline - win
     order by am.turn_deadline
     limit greatest(coalesce(p_limit, 500), 1)
     for update skip locked
  loop
    update public.async_matches am
       set host_push_at = case when r.turn_user = am.host_id then now() else am.host_push_at end,
           guest_push_at = case when r.turn_user = am.guest_id then now() else am.guest_push_at end
     where am.id = r.id;
    perform public.async_notify(r.id, r.turn_user, 'async_reminder', 'Prazo acabando',
      'Sua jogada contra '
        || coalesce(case when r.turn_user = r.host_id then r.guest_name else r.host_name end, 'seu amigo')
        || ' vence em menos de ' || public.config_int('async_remind_hours', 24)
        || ' h. Depois disso a partida termina sem vencedor.', false);
  end loop;

  for r in
    select am.id from public.async_matches am
     where am.status in ('open', 'active') and am.turn_deadline <= now()
     order by am.turn_deadline
     limit greatest(coalesce(p_limit, 500), 1)
     for update skip locked
  loop
    if public.async_expire_row(r.id) = 'expired' then
      n := n + 1;
    end if;
  end loop;
  return n;
end $$;
revoke all on function public.async_expire_due(integer) from public, anon, authenticated;

-- Apaga as partidas encerradas há mais de async_retention_days (30) dias, com frotas e tiros (cascade),
-- e as tentativas de código com mais de 7 dias. Só pelo SQL (rodada diária da esteira).
create or replace function public.purge_async()
returns table (matches integer, tries integer)
language plpgsql security definer set search_path = public as $$
#variable_conflict use_column
declare
  n_m integer;
  n_t integer;
begin
  delete from public.async_matches am
   where am.status in ('finished', 'expired', 'cancelled')
     and am.finished_at < now() - make_interval(days => public.config_int('async_retention_days', 30));
  get diagnostics n_m = row_count;
  delete from public.async_tries t where t.day < public.brt_today() - 7;
  get diagnostics n_t = row_count;
  return query select n_m, n_t;
end $$;
revoke all on function public.purge_async() from public, anon, authenticated;
