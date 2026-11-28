-- Ensaio que desfaz tudo (#140, entrega 1): partida por turnos com amigo (supabase/async.sql).
-- Rodar no SQL Editor do projeto cwtslesnthbenxswdcbv. Antes de aplicar a migração, cole o texto de
-- async.sql e este arquivo na mesma execução: o raise no fim cancela a transação inteira, DDL inclusive.
-- Depois da migração aplicada, basta este arquivo. Cria contas descartáveis dentro do bloco (nenhuma
-- conta real nem QA é tocada) e muda app_config só dentro da transação.
--
-- Aprovado = a mensagem final não tem "FALHOU". Cada item sai como "nome=valor"; quando o valor não é o
-- esperado sai "nome=FALHOU(obtido, esperado)". Os tiros usam as mesmas frotas e a mesma sequência do
-- AsyncRulesTest (commonTest), que roda a sequência pelo Match do app: o resultado tem de ser igual.
--   FA (quem cria): os 5 navios na horizontal a partir da coluna 0, linhas 0, 2, 4, 6 e 8
--   FB (quem entra): os 5 navios na vertical a partir da linha 0, colunas 0, 2, 4, 6 e 8
create or replace function pg_temp.as_user(u uuid) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', u, 'role', 'authenticated')::text, true);
$$;

create or replace function pg_temp.chk(nome text, obtido anycompatible, esperado anycompatible) returns text
language sql as $$
  select case when obtido is not distinct from esperado then nome || '=' || coalesce(obtido::text, 'null')
              else nome || '=FALHOU(' || coalesce(obtido::text, 'null') || ', ' || coalesce(esperado::text, 'null') || ')'
         end || ' | ';
$$;

do $$
declare
  fa constant text := 'CARRIER,0,0,H;BATTLESHIP,0,2,H;CRUISER,0,4,H;SUBMARINE,0,6,H;DESTROYER,0,8,H';
  fb constant text := 'CARRIER,0,0,V;BATTLESHIP,2,0,V;CRUISER,4,0,V;SUBMARINE,6,0,V;DESTROYER,8,0,V';
  a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); c uuid := gen_random_uuid();
  d uuid := gen_random_uuid(); e uuid := gen_random_uuid(); f uuid := gen_random_uuid();
  r record; out text := ''; v text; n int; i int; mid uuid; mid2 uuid; code text; code2 text;
  cred_a int; cred_b int; seqs text; cells_fa text[];
begin
  insert into auth.users (id, created_at) values (a, now()), (b, now()), (c, now()), (d, now()), (e, now()), (f, now());
  update public.profiles set username = 'ens-' || substr(id::text, 1, 8) where id in (a, b, c, d, e, f);
  insert into public.allowed_players (user_id, source) values (e, 'qa');
  insert into public.player_blocks (blocker_id, blocked_id) values (a, d);
  select credits into cred_a from public.profiles where id = a;
  select credits into cred_b from public.profiles where id = b;
  insert into public.app_config (key, value) values ('async_enabled', 'false'), ('async_min_version', '0.49.0')
    on conflict (key) do update set value = excluded.value;

  ---------------------------------------------------------------- interruptor e versão
  perform pg_temp.as_user(a);
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('flag_false', r.status, 'disabled');
  update public.app_config set value = 'test' where key = 'async_enabled';
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('flag_test_comum', r.status, 'disabled');
  perform pg_temp.as_user(e);
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('flag_test_qa', r.status, 'ok');
  update public.app_config set value = 'true' where key = 'async_enabled';
  perform pg_temp.as_user(a);
  select * into r from public.async_create(fa, 'CLASSIC', '0.48.8');
  out := out || pg_temp.chk('versao_antiga', r.status, 'update_required');
  select * into r from public.async_create(fa, 'CLASSIC', null);
  out := out || pg_temp.chk('versao_nula', r.status, 'update_required');

  ---------------------------------------------------------------- frota e modo validados no servidor
  select * into r from public.async_create(fa, 'TACTICAL', '0.49.0');
  out := out || pg_temp.chk('modo_tatico', r.status, 'invalid_mode');
  select * into r from public.async_create('CARRIER,0,0,H;BATTLESHIP,0,0,V;CRUISER,0,4,H;SUBMARINE,0,6,H;DESTROYER,0,8,H', 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('frota_sobreposta', r.status, 'invalid_fleet');
  select * into r from public.async_create('CARRIER,6,0,H;BATTLESHIP,0,2,H;CRUISER,0,4,H;SUBMARINE,0,6,H;DESTROYER,0,8,H', 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('frota_fora', r.status, 'invalid_fleet');
  select * into r from public.async_create('CARRIER,0,0,H;BATTLESHIP,0,2,H;CRUISER,0,4,H;SUBMARINE,0,6,H', 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('frota_4_navios', r.status, 'invalid_fleet');
  select * into r from public.async_create('CARRIER,0,0,H;BATTLESHIP,0,2,H;CRUISER,0,4,H;CRUISER,0,6,H;DESTROYER,0,8,H', 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('frota_repetida', r.status, 'invalid_fleet');
  select * into r from public.async_create('x;y;z', 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('frota_lixo', r.status, 'invalid_fleet');
  out := out || pg_temp.chk('frota_borda_ok', public.async_fleet_valid('CARRIER,5,9,H;BATTLESHIP,9,0,V;CRUISER,0,4,H;SUBMARINE,0,6,H;DESTROYER,0,8,H'), true);

  ---------------------------------------------------------------- criar, ver e entrar
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  mid := r.match_id; code := r.code;
  out := out || pg_temp.chk('criar', r.status, 'ok');
  out := out || pg_temp.chk('codigo_formato', code ~ '^[A-HJ-NP-Z2-9]{8}$', true);
  select * into r from public.async_matches where id = mid;
  out := out || pg_temp.chk('criada_open', r.status, 'open');
  out := out || pg_temp.chk('prazo_convite_72h', r.turn_deadline between now() + interval '71 hours 59 minutes' and now() + interval '72 hours 1 minute', true);
  select * into r from public.async_preview(code);
  out := out || pg_temp.chk('previa_propria', r.status, 'self');

  perform pg_temp.as_user(b);
  select * into r from public.async_preview(lower(substr(code, 1, 4)) || ' - ' || lower(substr(code, 5)));
  out := out || pg_temp.chk('previa_b', r.status || '/' || (r.host_name = (select username from public.profiles where id = a))::text, 'ok/true');
  out := out || pg_temp.chk('previa_sem_id', r.match_id, null::uuid);

  perform pg_temp.as_user(d);
  select * into r from public.async_preview(code);
  out := out || pg_temp.chk('previa_bloqueado', r.status, 'blocked');
  select * into r from public.async_join(code, fb, '0.49.0');
  out := out || pg_temp.chk('entrar_bloqueado', r.status, 'blocked');

  perform pg_temp.as_user(b);
  select * into r from public.async_join(code, fb, '0.48.8');
  out := out || pg_temp.chk('entrar_versao_antiga', r.status, 'update_required');
  select * into r from public.async_join(code, 'CARRIER,0,0,V', '0.49.0');
  out := out || pg_temp.chk('entrar_frota_ruim', r.status, 'invalid_fleet');
  out := out || pg_temp.chk('segue_open', (select status from public.async_matches where id = mid), 'open');
  select * into r from public.async_join(code, fb, '0.49.0');
  out := out || pg_temp.chk('entrar', r.status || '/' || (r.match_id = mid)::text, 'ok/true');
  select * into r from public.async_matches where id = mid;
  out := out || pg_temp.chk('entrou_active_vez_de_b', r.status || '/' || (r.turn_user = b)::text, 'active/true');
  select * into r from public.async_join(code, fb, '0.49.0');
  out := out || pg_temp.chk('entrar_de_novo', r.status || '/' || (r.match_id = mid)::text, 'ok/true');
  perform pg_temp.as_user(c);
  select * into r from public.async_preview(code);
  out := out || pg_temp.chk('previa_terceiro', r.status, 'taken');
  select * into r from public.async_join(code, fb, '0.49.0');
  out := out || pg_temp.chk('entrar_terceiro', r.status, 'taken');

  ---------------------------------------------------------------- leitura: só os dois, frota nunca
  perform pg_temp.as_user(c);
  execute 'set local role authenticated';
  select count(*) into n from public.async_matches where id = mid;
  execute 'reset role';
  out := out || pg_temp.chk('terceiro_le_partida', n, 0);
  perform pg_temp.as_user(b);
  execute 'set local role authenticated';
  select count(*) into n from public.async_matches where id = mid;
  execute 'reset role';
  out := out || pg_temp.chk('b_le_partida', n, 1);
  v := '';
  begin
    execute 'set local role authenticated';
    perform 1 from public.async_fleets where match_id = mid;
    v := 'leu';
  exception when insufficient_privilege then v := 'negado';
  end;
  execute 'reset role';
  out := out || pg_temp.chk('b_le_frota_rest', v, 'negado');
  v := '';
  begin
    execute 'set local role authenticated';
    insert into public.async_matches (code, host_id, host_name) values ('ABCDEFGH', b, 'x');
    v := 'gravou';
  exception when insufficient_privilege then v := 'negado';
  end;
  execute 'reset role';
  out := out || pg_temp.chk('b_grava_partida_rest', v, 'negado');
  v := '';
  begin
    execute 'set local role anon';
    perform 1 from public.async_matches limit 1;
    v := 'leu';
  exception when insufficient_privilege then v := 'negado';
  end;
  execute 'reset role';
  out := out || pg_temp.chk('anon_le_partidas', v, 'negado');
  select * into r from public.async_reveal(mid);
  out := out || pg_temp.chk('revelar_em_andamento', r.status || '/' || coalesce(r.opponent_fleet, 'null'), 'not_finished/null');
  select * into r from public.async_state(mid, 0);
  out := out || pg_temp.chk('estado_b_minha_frota', r.my_fleet, fb);
  out := out || pg_temp.chk('estado_b_minha_vez', r.my_turn, true);
  perform pg_temp.as_user(c);
  select * into r from public.async_state(mid, 0);
  out := out || pg_temp.chk('estado_terceiro', r.status, 'not_found');
  select * into r from public.async_fire(mid, 0, 0, 1);
  out := out || pg_temp.chk('tiro_terceiro', r.status, 'not_found');

  ---------------------------------------------------------------- tiros (mesma sequência do AsyncRulesTest)
  perform pg_temp.as_user(a);
  select * into r from public.async_fire(mid, 0, 0, 1);
  out := out || pg_temp.chk('a_fora_da_vez', r.status, 'not_your_turn');
  perform pg_temp.as_user(b);
  select * into r from public.async_fire(mid, 9, 9, 2);
  out := out || pg_temp.chk('b_seq_errado', r.status, 'bad_seq');
  select * into r from public.async_fire(mid, 10, 9, 1);
  out := out || pg_temp.chk('b_casa_fora', r.status, 'invalid_cell');
  -- 1: B erra na água de FA, a vez passa
  select * into r from public.async_fire(mid, 9, 9, 1);
  out := out || pg_temp.chk('t1_b_erro', r.status || '/' || r.result || '/' || r.my_turn::text, 'ok/miss/false');
  select * into r from public.async_fire(mid, 9, 9, 1);
  out := out || pg_temp.chk('t1_reenvio', r.status || '/' || r.result || '/' || r.seq::text, 'ok/miss/1');
  out := out || pg_temp.chk('t1_um_tiro_so', (select count(*)::int from public.async_shots where match_id = mid), 1);
  select * into r from public.async_fire(mid, 8, 8, 2);
  out := out || pg_temp.chk('b_depois_do_erro', r.status, 'not_your_turn');
  -- 2 a 4: A acerta o porta-aviões, acerta e afunda o destróier (acerto joga de novo)
  perform pg_temp.as_user(a);
  select * into r from public.async_fire(mid, 0, 0, 2);
  out := out || pg_temp.chk('t2_a_acerto', r.result || '/' || r.my_turn::text || '/' || coalesce(r.sunk_ship, 'null'), 'hit/true/null');
  select * into r from public.async_fire(mid, 8, 0, 3);
  out := out || pg_temp.chk('t3_a_acerto', r.result || '/' || r.my_turn::text, 'hit/true');
  select * into r from public.async_fire(mid, 8, 1, 4);
  out := out || pg_temp.chk('t4_a_afunda', r.result || '/' || r.sunk_ship || '/' || r.sunk_cells || '/' || r.my_turn::text, 'sunk/DESTROYER/8,0;8,1/true');
  select * into r from public.async_fire(mid, 8, 1, 5);
  out := out || pg_temp.chk('a_casa_repetida', r.status, 'already_fired');
  -- 5: A erra, a vez volta para B
  select * into r from public.async_fire(mid, 9, 9, 5);
  out := out || pg_temp.chk('t5_a_erro', r.result || '/' || r.my_turn::text, 'miss/false');
  select * into r from public.async_matches where id = mid;
  out := out || pg_temp.chk('vez_de_b_seq5', (r.turn_user = b)::text || '/' || r.shot_seq, 'true/5');
  perform pg_temp.as_user(b);
  select * into r from public.async_state(mid, 3);
  out := out || pg_temp.chk('estado_depois_do_3', jsonb_array_length(r.shots) || '/' || (r.shots -> 0 ->> 'result') || '/' || (r.shots -> 0 ->> 'mine'), '2/sunk/false');
  select string_agg(s.result, ',' order by s.seq) into seqs from public.async_shots s where s.match_id = mid;
  out := out || pg_temp.chk('sequencia', seqs, 'miss,hit,hit,sunk,miss');

  ---------------------------------------------------------------- prazo vencido: expira sem mexer em moeda
  update public.async_matches set turn_deadline = now() - interval '1 minute' where id = mid;
  perform pg_temp.as_user(a);
  select * into r from public.async_state(mid, 0);
  out := out || pg_temp.chk('expirou_a', r.match_status || '/' || r.end_reason || '/' || r.i_timed_out::text || '/' || coalesce(r.i_won::text, 'null'), 'expired/timeout/false/null');
  perform pg_temp.as_user(b);
  select * into r from public.async_state(mid, 0);
  out := out || pg_temp.chk('expirou_b', r.i_timed_out, true);
  select * into r from public.async_fire(mid, 1, 0, 6);
  out := out || pg_temp.chk('tiro_depois_de_expirar', r.status, 'expired');
  perform pg_temp.as_user(a);
  select * into r from public.async_reveal(mid);
  out := out || pg_temp.chk('revelar_depois', r.status || '/' || (r.opponent_fleet = fb)::text, 'ok/true');

  ---------------------------------------------------------------- partida até o fim
  perform pg_temp.as_user(a);
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  mid2 := r.match_id; code2 := r.code;
  perform pg_temp.as_user(b);
  perform public.async_join(code2, fb, '0.49.0');
  select array_agg(c2.cx || ',' || c2.cy order by c2.ship, c2.cx, c2.cy) into cells_fa from public.async_fleet_cells(fa) c2;
  i := 0;
  foreach v in array cells_fa loop
    i := i + 1;
    select * into r from public.async_fire(mid2, split_part(v, ',', 1)::int, split_part(v, ',', 2)::int, i);
    exit when r.status <> 'ok' or r.result = 'miss';
  end loop;
  out := out || pg_temp.chk('fim_17_tiros', i, 17);
  out := out || pg_temp.chk('fim_b', r.match_status || '/' || r.i_won::text || '/' || r.result, 'finished/true/sunk');
  select * into r from public.async_matches where id = mid2;
  out := out || pg_temp.chk('fim_linha', r.end_reason || '/' || (r.winner_id = b)::text || '/' || coalesce(r.turn_user::text, 'null'), 'sunk_all/true/null');
  perform pg_temp.as_user(a);
  select * into r from public.async_state(mid2, 0);
  out := out || pg_temp.chk('fim_a_perdeu', r.i_won, false);
  select * into r from public.async_fire(mid2, 0, 0, 18);
  out := out || pg_temp.chk('tiro_depois_do_fim', r.status, 'finished');

  ---------------------------------------------------------------- desistir, cancelar e convite vencido
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  mid2 := r.match_id; code2 := r.code;
  perform pg_temp.as_user(b);
  perform public.async_join(code2, fb, '0.49.0');
  perform pg_temp.as_user(a);
  select * into r from public.async_resign(mid2);
  out := out || pg_temp.chk('desistir', r.status, 'ok');
  select * into r from public.async_matches where id = mid2;
  out := out || pg_temp.chk('desistir_linha', r.status || '/' || r.end_reason || '/' || (r.winner_id = b)::text, 'finished/resign/true');
  select * into r from public.async_resign(mid2);
  out := out || pg_temp.chk('desistir_de_novo', r.status, 'not_active');

  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  mid2 := r.match_id; code2 := r.code;
  perform pg_temp.as_user(c);
  select * into r from public.async_cancel(mid2);
  out := out || pg_temp.chk('cancelar_outro', r.status, 'not_found');
  perform pg_temp.as_user(a);
  select * into r from public.async_cancel(mid2);
  out := out || pg_temp.chk('cancelar', r.status, 'ok');
  perform pg_temp.as_user(b);
  select * into r from public.async_join(code2, fb, '0.49.0');
  out := out || pg_temp.chk('entrar_cancelada', r.status, 'expired');

  perform pg_temp.as_user(a);
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  mid2 := r.match_id; code2 := r.code;
  update public.async_matches set turn_deadline = now() - interval '1 minute' where id = mid2;
  out := out || pg_temp.chk('expire_due', public.async_expire_due(100) >= 1, true);
  select * into r from public.async_matches where id = mid2;
  out := out || pg_temp.chk('convite_vencido', r.status || '/' || r.end_reason, 'expired/invite_expired');
  perform pg_temp.as_user(b);
  select * into r from public.async_preview(code2);
  out := out || pg_temp.chk('previa_vencida', r.status, 'expired');

  ---------------------------------------------------------------- limites, tentativas e suspensão
  update public.app_config set value = '1' where key = 'async_max_open';
  perform pg_temp.as_user(c);
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('limite_abertas_1', r.status, 'ok');
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('limite_abertas_2', r.status, 'limit');
  update public.app_config set value = '3' where key = 'async_max_open';
  update public.app_config set value = '1' where key = 'async_max_active';
  perform pg_temp.as_user(a);
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  code2 := r.code;
  perform pg_temp.as_user(c);
  select * into r from public.async_join(code2, fb, '0.49.0');
  out := out || pg_temp.chk('limite_ativas', r.status, 'limit');
  update public.app_config set value = '10' where key = 'async_max_active';

  update public.app_config set value = '3' where key = 'async_tries_per_day';
  perform pg_temp.as_user(f);
  for i in 1..3 loop
    select * into r from public.async_preview('ZZZZZZZ' || i::text);
  end loop;
  out := out || pg_temp.chk('codigo_errado', r.status, 'not_found');
  select * into r from public.async_preview(code2);
  out := out || pg_temp.chk('tentativas_esgotadas', r.status, 'rate_limited');
  select * into r from public.async_join(code2, fb, '0.49.0');
  out := out || pg_temp.chk('tentativas_entrar', r.status, 'rate_limited');
  update public.app_config set value = '20' where key = 'async_tries_per_day';

  update public.profiles set suspended_until = now() + interval '1 day' where id = f;
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('suspenso', r.status, 'suspended');

  ---------------------------------------------------------------- lista, retenção, moeda e direitos
  perform pg_temp.as_user(a);
  select count(*) into n from public.async_list();
  out := out || pg_temp.chk('lista_a', n >= 5, true);
  perform pg_temp.as_user(c);
  select count(*) into n from public.async_list() l where l.match_id = mid;
  out := out || pg_temp.chk('lista_terceiro_sem_a_partida', n, 0);

  update public.async_matches set finished_at = now() - interval '31 days' where id = mid;
  select * into r from public.purge_async();
  out := out || pg_temp.chk('purge', r.matches >= 1, true);
  out := out || pg_temp.chk('purge_apagou', (select count(*)::int from public.async_matches where id = mid)
                                      + (select count(*)::int from public.async_shots where match_id = mid)
                                      + (select count(*)::int from public.async_fleets where match_id = mid), 0);

  out := out || pg_temp.chk('moeda_igual', (select credits from public.profiles where id = a) = cred_a
                                       and (select credits from public.profiles where id = b) = cred_b, true);

  out := out || pg_temp.chk('privilegios_anon',
    has_function_privilege('anon', 'public.async_create(text, text, text)', 'execute')
    or has_function_privilege('anon', 'public.async_preview(text)', 'execute')
    or has_function_privilege('anon', 'public.async_join(text, text, text)', 'execute')
    or has_function_privilege('anon', 'public.async_fire(uuid, integer, integer, integer)', 'execute')
    or has_function_privilege('anon', 'public.async_state(uuid, integer)', 'execute')
    or has_function_privilege('anon', 'public.async_list()', 'execute')
    or has_function_privilege('anon', 'public.async_resign(uuid)', 'execute')
    or has_function_privilege('anon', 'public.async_cancel(uuid)', 'execute')
    or has_function_privilege('anon', 'public.async_reveal(uuid)', 'execute'), false);
  out := out || pg_temp.chk('privilegios_auth',
    has_function_privilege('authenticated', 'public.async_create(text, text, text)', 'execute')
    and has_function_privilege('authenticated', 'public.async_preview(text)', 'execute')
    and has_function_privilege('authenticated', 'public.async_join(text, text, text)', 'execute')
    and has_function_privilege('authenticated', 'public.async_fire(uuid, integer, integer, integer)', 'execute')
    and has_function_privilege('authenticated', 'public.async_state(uuid, integer)', 'execute')
    and has_function_privilege('authenticated', 'public.async_list()', 'execute')
    and has_function_privilege('authenticated', 'public.async_resign(uuid)', 'execute')
    and has_function_privilege('authenticated', 'public.async_cancel(uuid)', 'execute')
    and has_function_privilege('authenticated', 'public.async_reveal(uuid)', 'execute'), true);
  out := out || pg_temp.chk('privilegios_internas',
    has_function_privilege('authenticated', 'public.async_expire_due(integer)', 'execute')
    or has_function_privilege('authenticated', 'public.purge_async()', 'execute')
    or has_function_privilege('authenticated', 'public.async_expire_row(uuid)', 'execute')
    or has_function_privilege('authenticated', 'public.async_allowed(uuid)', 'execute')
    or has_function_privilege('authenticated', 'public.async_fleet_valid(text)', 'execute')
    or has_function_privilege('anon', 'public.async_expire_due(integer)', 'execute'), false);
  out := out || pg_temp.chk('privilegios_tabelas',
    has_table_privilege('authenticated', 'public.async_fleets', 'select')
    or has_table_privilege('authenticated', 'public.async_tries', 'select')
    or has_table_privilege('authenticated', 'public.async_matches', 'insert')
    or has_table_privilege('authenticated', 'public.async_matches', 'update')
    or has_table_privilege('authenticated', 'public.async_shots', 'insert')
    or has_table_privilege('anon', 'public.async_matches', 'select'), false);

  raise exception 'RESULTADO (rollback): %', out;
end $$;
