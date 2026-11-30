-- Ensaio que desfaz tudo (#185): purge_push_outbox() de supabase/push.sql.
-- Rodar no SQL Editor do projeto cwtslesnthbenxswdcbv. Antes de aplicar a migração, cole o texto da função
-- (fim de push.sql) e este arquivo na mesma execução: o raise no fim cancela a transação inteira, DDL inclusive.
-- Usa a conta QA01; nada fica gravado.
--
-- Aprovado = a mensagem final não tem "FALHOU". Esperado:
--   existem_31d_enviada=false, existem_31d_nao_enviada=false  (apagadas pelo teto de 30 dias)
--   existem_29d_enviada=true,  existem_29d_nao_enviada=true   (ficam)
--   apagadas_ok=true            (o retorno conta pelo menos as 2 linhas do teste; pode haver linhas reais antigas)
--   authenticated=insufficient_privilege, anon=insufficient_privilege
do $$
declare
  a uuid;
  i1 bigint; i2 bigint; i3 bigint; i4 bigint;
  r record; out text := ''; ok boolean;
begin
  select id into a from auth.users where email = 'aigamesfactory.qa01@gmail.com';
  if a is null then raise exception 'FALHOU: conta QA01 nao encontrada'; end if;

  insert into public.push_outbox (user_id, kind, title, body, created_at, sent_at)
    values (a, 'ensaio_purge', 't', 'b', now() - interval '31 days', now() - interval '31 days') returning id into i1;
  insert into public.push_outbox (user_id, kind, title, body, created_at, sent_at)
    values (a, 'ensaio_purge', 't', 'b', now() - interval '29 days', now() - interval '29 days') returning id into i2;
  insert into public.push_outbox (user_id, kind, title, body, created_at)
    values (a, 'ensaio_purge', 't', 'b', now() - interval '31 days') returning id into i3;
  insert into public.push_outbox (user_id, kind, title, body, created_at)
    values (a, 'ensaio_purge', 't', 'b', now() - interval '29 days') returning id into i4;

  select * into r from public.purge_push_outbox();
  out := out || format('apagadas_ok=%s | ', case when r.apagadas >= 2 then 'true' else 'FALHOU(' || r.apagadas || ')' end);

  ok := not exists (select 1 from public.push_outbox where id = i1);
  out := out || format('existem_31d_enviada=%s | ', case when ok then 'false' else 'FALHOU(true)' end);
  ok := not exists (select 1 from public.push_outbox where id = i3);
  out := out || format('existem_31d_nao_enviada=%s | ', case when ok then 'false' else 'FALHOU(true)' end);
  ok := exists (select 1 from public.push_outbox where id = i2);
  out := out || format('existem_29d_enviada=%s | ', case when ok then 'true' else 'FALHOU(false)' end);
  ok := exists (select 1 from public.push_outbox where id = i4);
  out := out || format('existem_29d_nao_enviada=%s | ', case when ok then 'true' else 'FALHOU(false)' end);

  set local role authenticated;
  begin
    perform public.purge_push_outbox();
    out := out || 'authenticated=FALHOU(executou) | ';
  exception when insufficient_privilege then
    out := out || 'authenticated=insufficient_privilege | ';
  end;
  reset role;

  set local role anon;
  begin
    perform public.purge_push_outbox();
    out := out || 'anon=FALHOU(executou) | ';
  exception when insufficient_privilege then
    out := out || 'anon=insufficient_privilege | ';
  end;
  reset role;

  raise exception 'RESULTADO (rollback): %', out;
end $$;
