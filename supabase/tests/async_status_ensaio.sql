-- Ensaio que desfaz tudo (#140, entrega 2): async_status (supabase/async.sql), a pergunta do app 0.49.0
-- "mostro a partida por turnos para esta conta e versão?". Rodar no SQL Editor do projeto
-- cwtslesnthbenxswdcbv. Antes da migração `async_status`, cole só o bloco da função async_status de
-- async.sql e este arquivo na mesma execução: o raise no fim cancela tudo, a função inclusive.
-- Contas descartáveis criadas dentro do bloco; app_config só muda dentro da transação.
-- Aprovado = a mensagem final não tem "FALHOU".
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
  a uuid := gen_random_uuid(); q uuid := gen_random_uuid();
  r record; out text := ''; ok boolean;
begin
  insert into auth.users (id, created_at) values (a, now()), (q, now());
  insert into public.allowed_players (user_id, source) values (q, 'qa');
  insert into public.app_config (key, value) values ('async_enabled', 'false'), ('async_min_version', '0.49.0')
    on conflict (key) do update set value = excluded.value;

  perform pg_temp.as_user(a);
  select * into r from public.async_status('0.49.0');
  out := out || pg_temp.chk('false_comum', r.enabled, false) || pg_temp.chk('false_versao', r.version_ok, true);

  update public.app_config set value = 'test' where key = 'async_enabled';
  select * into r from public.async_status('0.49.0');
  out := out || pg_temp.chk('test_comum', r.enabled, false);
  perform pg_temp.as_user(q);
  select * into r from public.async_status('0.49.0');
  out := out || pg_temp.chk('test_qa', r.enabled, true);

  update public.app_config set value = 'true' where key = 'async_enabled';
  perform pg_temp.as_user(a);
  select * into r from public.async_status('0.49.0');
  out := out || pg_temp.chk('true_comum', r.enabled, true);
  select * into r from public.async_status('0.48.9');
  out := out || pg_temp.chk('versao_antiga', r.version_ok, false);
  select * into r from public.async_status(null);
  out := out || pg_temp.chk('versao_nula', r.version_ok, false);
  select * into r from public.async_status('0.50.1');
  out := out || pg_temp.chk('versao_nova', r.version_ok, true);

  -- não grava nada: nem tentativa de código, nem partida
  out := out || pg_temp.chk('sem_tentativa', (select count(*) from public.async_tries where user_id = a), 0::bigint);
  out := out || pg_temp.chk('sem_partida', (select count(*) from public.async_matches where host_id = a), 0::bigint);

  -- sem conta (anon) não chama; authenticated chama
  out := out || pg_temp.chk('privilegio_anon', has_function_privilege('anon', 'public.async_status(text)', 'execute'), false);
  out := out || pg_temp.chk('privilegio_auth', has_function_privilege('authenticated', 'public.async_status(text)', 'execute'), true);

  perform set_config('request.jwt.claims', '', true);
  begin
    perform public.async_status('0.49.0');
    ok := false;
  exception when others then
    ok := sqlerrm like '%async_auth%';
  end;
  out := out || pg_temp.chk('sem_sessao_recusa', ok, true);

  raise exception 'RESULTADO (rollback): %', out;
end $$;
