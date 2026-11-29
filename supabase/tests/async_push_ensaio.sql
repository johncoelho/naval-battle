-- Ensaio que desfaz tudo (#140, entrega 3): avisos por push da partida por turnos (supabase/async.sql).
-- Rodar no SQL Editor do projeto cwtslesnthbenxswdcbv. Antes de aplicar a migração `async_push`, cole o
-- texto de async.sql e este arquivo na mesma execução: o raise no fim cancela a transação inteira, DDL e
-- a fila do pg_net inclusive (nenhum aviso sai de verdade). Depois da migração aplicada, basta este
-- arquivo. Cria contas e aparelhos descartáveis dentro do bloco e muda app_config só dentro da transação.
--
-- Aprovado = a mensagem final não tem "FALHOU" (mesmo formato do async_ensaio.sql).
--   A (cria): Android 0.49.1 e iPhone 0.49.0 (o iPhone antigo não pode receber)
--   B (entra): Android 0.49.1
--   C: sem aparelho
create or replace function pg_temp.as_user(u uuid) returns void language sql as $$
  select set_config('request.jwt.claims', json_build_object('sub', u, 'role', 'authenticated')::text, true);
$$;

create or replace function pg_temp.chk(nome text, obtido anycompatible, esperado anycompatible) returns text
language sql as $$
  select case when obtido is not distinct from esperado then nome || '=' || coalesce(obtido::text, 'null')
              else nome || '=FALHOU(' || coalesce(obtido::text, 'null') || ', ' || coalesce(esperado::text, 'null') || ')'
         end || ' | ';
$$;

create or replace function pg_temp.avisos(u uuid, k text) returns int language sql as $$
  select count(*)::int from public.push_outbox o where o.user_id = u and o.kind = k;
$$;

do $$
declare
  fa constant text := 'CARRIER,0,0,H;BATTLESHIP,0,2,H;CRUISER,0,4,H;SUBMARINE,0,6,H;DESTROYER,0,8,H';
  fb constant text := 'CARRIER,0,0,V;BATTLESHIP,2,0,V;CRUISER,4,0,V;SUBMARINE,6,0,V;DESTROYER,8,0,V';
  a uuid := gen_random_uuid(); b uuid := gen_random_uuid(); c uuid := gen_random_uuid();
  r record; out text := ''; v text; n int; i int; mid uuid; code text; cells_fa text[]; name_b text;
begin
  insert into auth.users (id, created_at) values (a, now()), (b, now()), (c, now());
  update public.profiles set username = 'ens-' || substr(id::text, 1, 8) where id in (a, b, c);
  select username into name_b from public.profiles where id = b;
  insert into public.push_tokens (token, user_id, platform) values
    ('ensaio-async-a-android-' || a, a, 'android'),
    ('ensaio-async-a-ios-' || a, a, 'ios'),
    ('ensaio-async-b-android-' || b, b, 'android');
  insert into public.device_checks (user_id, app_version, platform, test_lab) values
    (a, '0.49.1', 'android', false), (a, '0.49.0', 'ios', false), (b, '0.49.1', 'android', false);
  insert into public.app_config (key, value) values ('async_enabled', 'true'), ('async_min_version', '0.49.1'),
    ('async_push_gap_minutes', '30'), ('async_remind_hours', '24'), ('async_turn_hours', '72')
    on conflict (key) do update set value = excluded.value;

  ---------------------------------------------------------------- aparelhos que recebem
  out := out || pg_temp.chk('tokens_a_versao', (select count(*)::int from public.push_user_tokens(a, '0.49.1')), 1);
  out := out || pg_temp.chk('tokens_a_android', (select t.platform from public.push_user_tokens(a, '0.49.1') t), 'android');
  out := out || pg_temp.chk('tokens_a_sem_min', (select count(*)::int from public.push_user_tokens(a, null)), 2);
  out := out || pg_temp.chk('tokens_c', (select count(*)::int from public.push_user_tokens(c, '0.49.1')), 0);
  out := out || pg_temp.chk('fila_sem_aparelho', public.async_queue_push(c, 'async_turn', 't', 'b'), false);
  out := out || pg_temp.chk('fila_sem_aparelho_nada', (select count(*)::int from public.push_outbox where user_id = c), 0);

  ---------------------------------------------------------------- aceitou (async_joined)
  perform pg_temp.as_user(a);
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.0');
  out := out || pg_temp.chk('versao_049_barrada', r.status, 'update_required');
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.1');
  mid := r.match_id; code := r.code;
  out := out || pg_temp.chk('criar', r.status, 'ok');
  out := out || pg_temp.chk('criar_sem_aviso', (select count(*)::int from public.push_outbox where user_id in (a, b)), 0);
  perform pg_temp.as_user(b);
  select * into r from public.async_join(code, fb, '0.49.1');
  out := out || pg_temp.chk('entrar', r.status, 'ok');
  out := out || pg_temp.chk('aceitou_a', pg_temp.avisos(a, 'async_joined'), 1);
  select * into r from public.push_outbox where user_id = a and kind = 'async_joined';
  out := out || pg_temp.chk('aceitou_texto', position(name_b in r.body) > 0, true);
  out := out || pg_temp.chk('aceitou_min_version', r.min_version, '0.49.1');
  out := out || pg_temp.chk('aceitou_sem_teto', (select host_push_at from public.async_matches where id = mid), null::timestamptz);
  perform public.async_join(code, fb, '0.49.1');
  out := out || pg_temp.chk('reentrar_sem_aviso', pg_temp.avisos(a, 'async_joined'), 1);

  ---------------------------------------------------------------- sua vez (async_turn) e teto de 30 min
  -- B erra: vez de A, 1 aviso (o "aceitou" não gastou o teto)
  select * into r from public.async_fire(mid, 9, 9, 1);
  out := out || pg_temp.chk('t1_b_erra', r.result, 'miss');
  out := out || pg_temp.chk('vez_a_1', pg_temp.avisos(a, 'async_turn'), 1);
  select * into r from public.async_fire(mid, 9, 9, 1);
  out := out || pg_temp.chk('reenvio_sem_aviso', pg_temp.avisos(a, 'async_turn'), 1);
  -- A erra: vez de B, 1 aviso
  perform pg_temp.as_user(a);
  perform public.async_fire(mid, 9, 9, 2);
  out := out || pg_temp.chk('vez_b_1', pg_temp.avisos(b, 'async_turn'), 1);
  -- B erra de novo em menos de 30 min: A não recebe outro (ASYNC-07)
  perform pg_temp.as_user(b);
  perform public.async_fire(mid, 9, 8, 3);
  out := out || pg_temp.chk('teto_a', pg_temp.avisos(a, 'async_turn'), 1);
  -- o teto de A venceu, o de B não: A erra (B segue em 1) e B erra (A recebe o 2º)
  update public.async_matches set host_push_at = now() - interval '31 minutes' where id = mid;
  perform pg_temp.as_user(a);
  perform public.async_fire(mid, 9, 8, 4);
  out := out || pg_temp.chk('teto_b', pg_temp.avisos(b, 'async_turn'), 1);
  perform pg_temp.as_user(b);
  perform public.async_fire(mid, 9, 7, 5);
  out := out || pg_temp.chk('teto_vencido_a', pg_temp.avisos(a, 'async_turn'), 2);
  -- A acerta: segue com a vez, ninguém é avisado
  perform pg_temp.as_user(a);
  select * into r from public.async_fire(mid, 0, 0, 6);
  out := out || pg_temp.chk('t6_a_acerta', r.result || '/' || r.my_turn::text, 'hit/true');
  out := out || pg_temp.chk('acerto_sem_aviso', pg_temp.avisos(b, 'async_turn'), 1);

  ---------------------------------------------------------------- prazo acabando (rodada diária)
  update public.async_matches set turn_deadline = now() + interval '30 hours', host_push_at = now() - interval '2 days' where id = mid;
  perform public.async_expire_due(100);
  out := out || pg_temp.chk('lembrete_cedo', pg_temp.avisos(a, 'async_reminder'), 0);
  update public.async_matches set turn_deadline = now() + interval '10 hours' where id = mid;
  perform public.async_expire_due(100);
  out := out || pg_temp.chk('lembrete', pg_temp.avisos(a, 'async_reminder'), 1);
  out := out || pg_temp.chk('lembrete_so_quem_tem_a_vez', pg_temp.avisos(b, 'async_reminder'), 0);
  perform public.async_expire_due(100);
  out := out || pg_temp.chk('lembrete_uma_vez', pg_temp.avisos(a, 'async_reminder'), 1);
  out := out || pg_temp.chk('lembrete_segue_ativa', (select status from public.async_matches where id = mid), 'active');

  ---------------------------------------------------------------- expirou (async_expired): avisa quem esperava
  update public.async_matches set turn_deadline = now() - interval '1 minute' where id = mid;
  out := out || pg_temp.chk('expire_due', public.async_expire_due(100) >= 1, true);
  out := out || pg_temp.chk('expirou_b_avisado', pg_temp.avisos(b, 'async_expired'), 1);
  out := out || pg_temp.chk('expirou_a_sem_aviso', pg_temp.avisos(a, 'async_expired'), 0);
  perform pg_temp.as_user(b);
  perform public.async_state(mid, 0);
  out := out || pg_temp.chk('expirou_aviso_unico', pg_temp.avisos(b, 'async_expired'), 1);

  ---------------------------------------------------------------- desistiu (async_finished para quem venceu)
  perform pg_temp.as_user(a);
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.1');
  mid := r.match_id; code := r.code;
  perform pg_temp.as_user(b);
  perform public.async_join(code, fb, '0.49.1');
  perform pg_temp.as_user(a);
  select * into r from public.async_resign(mid);
  out := out || pg_temp.chk('desistir', r.status, 'ok');
  out := out || pg_temp.chk('desistiu_b_avisado', pg_temp.avisos(b, 'async_finished'), 1);
  out := out || pg_temp.chk('desistiu_a_sem_aviso', pg_temp.avisos(a, 'async_finished'), 0);

  ---------------------------------------------------------------- frota afundada (async_finished para quem perdeu)
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.1');
  mid := r.match_id; code := r.code;
  perform pg_temp.as_user(b);
  perform public.async_join(code, fb, '0.49.1');
  select array_agg(c2.cx || ',' || c2.cy order by c2.ship, c2.cx, c2.cy) into cells_fa from public.async_fleet_cells(fa) c2;
  i := 0;
  foreach v in array cells_fa loop
    i := i + 1;
    select * into r from public.async_fire(mid, split_part(v, ',', 1)::int, split_part(v, ',', 2)::int, i);
    exit when r.status <> 'ok' or r.result = 'miss';
  end loop;
  out := out || pg_temp.chk('fim', r.match_status || '/' || i, 'finished/17');
  out := out || pg_temp.chk('fim_a_avisado', pg_temp.avisos(a, 'async_finished'), 1);
  out := out || pg_temp.chk('fim_b_sem_aviso', pg_temp.avisos(b, 'async_finished'), 1);

  ---------------------------------------------------------------- convite sem resposta (async_expired para quem criou)
  perform pg_temp.as_user(a);
  select * into r from public.async_create(fa, 'CLASSIC', '0.49.1');
  mid := r.match_id;
  update public.async_matches set turn_deadline = now() - interval '1 minute' where id = mid;
  perform public.async_expire_due(100);
  out := out || pg_temp.chk('convite_vencido', (select end_reason from public.async_matches where id = mid), 'invite_expired');
  out := out || pg_temp.chk('convite_vencido_a_avisado', pg_temp.avisos(a, 'async_expired'), 1);

  ---------------------------------------------------------------- todos os avisos: conta e versão certas
  select count(*) into n from public.push_outbox o
   where o.user_id in (a, b) and (o.kind not like 'async\_%' or o.min_version is distinct from '0.49.1');
  out := out || pg_temp.chk('avisos_versao', n, 0);

  ---------------------------------------------------------------- direitos
  out := out || pg_temp.chk('privilegios_avisos',
    has_function_privilege('authenticated', 'public.push_user_tokens(uuid, text)', 'execute')
    or has_function_privilege('anon', 'public.push_user_tokens(uuid, text)', 'execute')
    or has_function_privilege('authenticated', 'public.async_queue_push(uuid, text, text, text)', 'execute')
    or has_function_privilege('authenticated', 'public.async_notify(uuid, uuid, text, text, text, boolean)', 'execute')
    or has_function_privilege('anon', 'public.async_notify(uuid, uuid, text, text, text, boolean)', 'execute'), false);
  out := out || pg_temp.chk('privilegio_edge', has_function_privilege('service_role', 'public.push_user_tokens(uuid, text)', 'execute'), true);

  raise exception 'RESULTADO (rollback): %', out;
end $$;
