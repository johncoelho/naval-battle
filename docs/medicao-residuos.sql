-- Resíduos de contas não marcadas nas medições (#187, follow-up da #96). SÓ LEITURA (um select):
-- nenhum insert, update, delete nem chamada que grave. Só totais: nunca user_id, e-mail nem apelido.
--
--   SUPABASE_PROJECT_ID=cwtslesnthbenxswdcbv supabase db query --linked -o table -f docs/medicao-residuos.sql
--
-- Mesmo filtro de docs/medicao-semanal.sql: "conta real" = fora is_test e fora de conta interna.
-- Tudo que aparece aqui é conta que as medições contam como jogador de fora; se for do time, é conta
-- não marcada (marcar é mudança de dado: skill `beta-testers` e OK do John, fora do dev).
--
-- Como ler (coluna `secao`):
--   razao_por_motivo    débitos (delta < 0) do razão `dobroes_ledger` por `reason`: lançamentos, contas, soma de
--                       dobrões e quantas dessas contas já tiveram compra `real`. Gasto sem compra real e fora do
--                       que a conta ganhou de graça é o sinal de conta do time ou de moeda grátis.
--   motivo_fora_vocab   `reason` (crédito ou débito) que nenhum SQL de `supabase/` grava: pega lançamento manual
--                       (o `demo_ajuste` da #187 não existe em nenhum arquivo). Vocabulário em `vocab` abaixo;
--                       motivo novo no banco entra nessa lista no mesmo commit.
--   versao_acima_da_loja  contas reais com `device_checks.app_version` acima da última versão publicada em
--                       `app_releases` (android_live / ios_live) da plataforma: só time ou build de teste tem versão
--                       que a loja ainda não oferece. `chave` = plataforma e versão.
-- `compras_real` só conta nas duas primeiras seções; `soma` é a soma de `delta` (negativa nos débitos).
with reais as (
  select p.id
    from public.profiles p
   where not coalesce(p.is_test, false) and not public.is_internal_account(p.id)
),
compraram as (
  select distinct dp.user_id from public.dobroes_purchases dp where dp.kind = 'real'
),
vocab(reason) as (values
  ('opening'), ('backfill'), ('bot'), ('online'), ('return'), ('referral'), ('weekly'), ('welcome'),
  ('welcome_reset'), ('checkin'), ('challenge'), ('feedback'), ('season_pass'), ('season_bonus'),
  ('season_end'), ('miles'), ('store_charge'), ('store_paint'), ('store_fleet'),
  ('refund:ios')
),
debitos as (
  select 'razao_por_motivo'::text as secao, l.reason as chave,
         count(*) as lancamentos, count(distinct l.user_id) as contas, sum(l.delta) as soma,
         count(distinct l.user_id) filter (where l.user_id in (select user_id from compraram)) as compras_real
    from public.dobroes_ledger l
    join reais r on r.id = l.user_id
   where l.delta < 0
   group by l.reason
),
fora_vocab as (
  select 'motivo_fora_vocab'::text as secao, l.reason as chave,
         count(*) as lancamentos, count(distinct l.user_id) as contas, sum(l.delta) as soma,
         count(distinct l.user_id) filter (where l.user_id in (select user_id from compraram)) as compras_real
    from public.dobroes_ledger l
    join reais r on r.id = l.user_id
   where l.reason not in (select reason from vocab)
     and l.reason not like 'purchase:%' and l.reason not like 'refund:%'
   group by l.reason
),
loja as (
  select 'android'::text as plataforma,
         (select string_to_array(a.version_name, '.')::int[] from public.app_releases a
           where a.android_live and a.version_name ~ '^[0-9]+\.[0-9]+\.[0-9]+$'
           order by string_to_array(a.version_name, '.')::int[] desc limit 1) as ultima
  union all
  select 'ios',
         (select string_to_array(a.version_name, '.')::int[] from public.app_releases a
           where a.ios_live and a.version_name ~ '^[0-9]+\.[0-9]+\.[0-9]+$'
           order by string_to_array(a.version_name, '.')::int[] desc limit 1)
),
acima as (
  select 'versao_acima_da_loja'::text as secao, d.platform || ' ' || d.app_version as chave,
         count(*) as lancamentos, count(distinct d.user_id) as contas, null::bigint as soma,
         null::bigint as compras_real
    from public.device_checks d
    join reais r on r.id = d.user_id
    join loja on loja.plataforma = d.platform
   where d.app_version ~ '^[0-9]+\.[0-9]+\.[0-9]+$'
     and loja.ultima is not null
     and string_to_array(d.app_version, '.')::int[] > loja.ultima
   group by d.platform, d.app_version
)
select secao, chave, lancamentos, contas, soma, compras_real from debitos
union all select secao, chave, lancamentos, contas, soma, compras_real from fora_vocab
union all select secao, chave, lancamentos, contas, soma, compras_real from acima
order by 1, 2;
