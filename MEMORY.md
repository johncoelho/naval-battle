# Memória do projeto

O que precisa ser lembrado em **toda** sessão, do mais importante para o menos. Curto de propósito:
o detalhe mora no [README](README.md#especificação-técnica), no [HISTORY](HISTORY.md) e nas skills.
Atualizar quando surgir regra, preferência ou fato novo; apagar o que deixar de ser verdade.

## 1. Regras de ouro (nunca quebrar)

1. **Falar com o John em português do Brasil**, inclusive status e resumos.
2. **Todo push na `main` publica** (Play faixa Alpha + site; iPhone pelo TestFlight): subir `versionCode`/
   `versionName` e o `CFBundleShortVersionString` do iOS, e escrever as notas da Play
   (`composeApp/src/main/play/release-notes/pt-BR/default.txt`, ≤ 500, sem acento) **no mesmo commit**.
   Exceção: commit só de documentação/skills/`site/` leva `[skip ci]` na mensagem e não sobe versão (`site/`: depois `gh workflow run pages.yml --ref main`).
3. **Documentação anda com o código**: CHANGELOG sempre; README, HISTORY, MEMORY, docs/ e design
   system quando o assunto mudar. Nunca "depois".
4. **Camada nova na stack só com aprovação do John** (biblioteca, serviço, plugin, provedor, versão
   maior). Aprovada, entra no README → Especificação técnica e no HISTORY.
5. **UI nova segue o design system** ([Naval Battle Command HUD](https://claude.ai/artifact/LCZELzjB8RFDv2pdGo7HNg),
   skill `design-system`): tokens `Naval`/`NavalType`, componentes de `ui/Components.kt`, textos
   nas três línguas em `Strings.kt`. Componente ou token novo entra no código, no
   `docs/DESIGN_SYSTEM.md` e no artefato juntos.
6. **Nunca digitar senha nem logar por ele**; não criar contas; segredo nunca no repositório
   (`FCM_SERVICE_ACCOUNT` e conta de serviço da Play só em secrets). A chave anônima do Supabase é pública.
7. **Feedback de jogador só é aprovado/recusado com o OK do John** ("temos bugs?" = listar e propor).
8. **Nenhuma mecânica pode disfarçar o estado real de uma célula** do tabuleiro (lição da Imersão).
9. **Nenhuma recompensa ou compra de conteúdo aleatório** (ECA Digital, #49): prêmio é sempre valor e item
   conhecidos antes. A idade vinda da Play nunca sai do aparelho (só escolhe o tipo de anúncio).
10. **Banco: o arquivo em `supabase/` é a fonte da verdade**; mudança vai no arquivo e é aplicada como
   migração com o mesmo conteúdo, testada com bloco `do $$ … raise exception` que desfaz tudo.
11. **Nada vai à Apple sem o ensaio de revisão verde e a varredura do binário** (#118): a Apple lê o binário e roda os botões
   no iPad. Texto de Google Play/Android/beta só em `platformGatedText` (vazio no iPhone); notas de revisão só com o que o
   ensaio provou (skill `apple-review`). O Passe de Temporada é pago com dobrões e não é assinatura.

## 2a. Esteira de engajamento (v1, 0.35.0)

- **#41 treino contra a IA e #46 aviso de atualização** (0.35.0): QA PRT-01 a PRT-06 e UPD-10 a UPD-12 no
  `QA_TEST_PLAN`. Próximas: #43 (v2), #42, #44, #47, #45, #48. Contra a IA segue zero dobrões.
- **#48 Play Games** (0.41.0) entrou **desligada**. Falta o John configurar o Play Console (passo a passo em
  `docs/BUILD.md`) e colar o XML na #48; aí vem a versão de ativação (`pgsAppId` + `games-ids.xml`) e o QA PGS-02 a PGS-06.

## 2. Como o John quer trabalhar

- **Autonomia total no release:** do pedido à Play sem pedir licença (skill `dev-cycle`); ele só
  instala e testa. Verificar o CI de verdade antes de dizer que está no ar.
- Processo que se repete vira **skill** em `.claude/skills/`.
- Com ele presente na conversa: **disparar a rodada da esteira na hora** quando algo entra na Fila
  (ritmo do agendamento só se ele pedir).
- **Contas QA01/QA02:** ativas **só durante o teste** (`is_test = false` no início, `true` no fim,
  sempre); fora disso, fora do ranking. São contas válidas do beta: **nunca remover**.
- Quando algo depende dele: **comando pronto** num bloco de shell (botão Run), um por bloco, só para
  ele executar.
- "Bateria de testes completa" = `docs/QA_TEST_PLAN.md` (skill `qa-full-test`).
- Prévia para aprovação é **build local** (APK `.preview`), nunca branch (branch também publica).
- Navegador: painel embutido só para tarefa autônoma; o que ele acompanha vai no Chrome dele.
- Botões: título em cima à esquerda, legenda embaixo à direita, nunca lado a lado.
- Esteira agêntica (`docs/ESTEIRA.md`): **bug vai direto para a Fila e é resolvido logo**; melhoria
  só entra na Fila com aprovação dele (arrasta o cartão ou comenta "aprovado"). **Mudar regra que já
  está valendo é melhoria, nunca bug** — sempre com a aprovação dele.
- **Todo pedido que altere algo segue a skill `ciclo-agentico`** (04/11): issue + cartão antes, o principal (PM) delega e confere sem executar, e só devolve com Tech Lead, CI, QA e PO fechados. Quem depende de outro agente fica em **espera declarada** ("Aguardando <agente X> terminar para fazer <Y>"); o PM só age no meio do caminho se o John pedir no chat. Promover produção e flags: só com OK dele.
- Antes de fechar uma SPEC de melhoria, avisar se há bugs de jogador pendentes para incluir.

## 3. Assuntos em andamento

- **Lote 0.50.1 (156), 04/12: #195 (dica das habilidades cortada) + #196 (plural com 1 contato), no worktree `../nb-wt/lote-195-196` (branch `esteira/lote-195-196`), sem push na main até o APROVADO do Tech Lead.** Sem banco. Release: linha da 0.50.1 em `app_releases`. QA: BIG-12, IA-10 e regressão BIG-02/BIG-11.
- **Lote 0.50.2 (157), 05/12: #198 (telas de 320/360 dp com fonte grande), worktree `../nb-wt/issue-198` (branch `esteira/issue-198`), sem push até o APROVADO do Tech Lead.** Só `commonMain`, sem banco. QA: BIG-14 e regressão BIG-02/11/12.
- **#192 capturas EN/ES da App Store (04/12):** modo `capturas-loja` do `ios-qa.yml` **já na `main`** (`eae3346`, `[skip ci]`; OK do John em 04/12 só para este modo), run 47422841614 verde nesse commit, 8 capturas conferidas pelo PO. Falta: depois da #195 publicada, refazer as telas 1 a 3 em en-US e es-MX na versão que for enviada (a 4 pode ficar), QA (IOS-SIM-06, CAP-1 a CAP-7) e atestação do PO. Anexar na App Store Connect só com o OK do John; a ficha PT (#151) fica fora deste envio.

- **#140 partida por turnos.** Entregas 1 e 2 publicadas (0.48.9 e 0.49.0; migrações `async_matches` e `async_status` aplicadas), `async_enabled = 'false'`. **Entrega 3 (0.49.1, 147, 29/11), no worktree `../nb-wt/issue-140-e3` (branch `esteira/issue-140-e3`), sem push até o APROVADO do Tech Lead:** avisos (`async_joined`/`async_turn`/`async_finished`/`async_expired`/`async_reminder`), `screenForPushKind` → lista, Edge `push` com `push_user_tokens`, `async_expire_due()`/`purge_async()` no passo 0 da skill `esteira`, `async_min_version` → 0.49.1. **Ordem antes do push:** ensaio `supabase/tests/async_push_ensaio.sql` verde (com `async.sql` colado antes) → migração `async_push` (o `async.sql` inteiro) → deploy da Edge `push`; o PM/John aplica. QA: ASYNC-05, 07, 09, 26 a 30. **Pendências para ligar `'true'` (OK do John):** certificado v3.2 da Play no `assetlinks.json` do repo `johncoelho.github.io` (não deu para extrair do APK da Play nesta entrega; Play Console → Integridade do app, depois `adb shell pm get-app-links` num Android 17); ASYNC-23 verde no iPhone (Associated Domains ligada no App ID em 29/11; entitlement e `REQUIRED_ENTITLEMENTS` na 0.49.3); Segurança dos dados da Play e rótulo de privacidade da App Store conferidos.
- **Lote 0.48.6 (142), 24/11: #124 bandeira + #138 sequência de tiros na tela + #160 sessão vencida no online, no worktree `../nb-wt/lote-0.48.6` (branch `esteira/lote-0.48.6`), sem push até o APROVADO do Tech Lead.** **Banco antes do app:** o Release roda `supabase/tests/country_ensaio.sql` (junto de `country.sql`, com rollback) e aplica `supabase/country.sql` (migração `profiles_country_code`) ANTES do push. Release: linha da 0.48.6 em `app_releases`, conferir rótulo de privacidade da App Store e segurança de dados da Play (nacionalidade opcional, visível a outros jogadores). #112 sem código: só QA (BOT-18, BOT-32).
- **#65 compra de dobrões no iPhone, fatia 1 (servidor, 19/11), no worktree `../nb-wt/issue-65`, sem push/aplicação/deploy até o APROVADO do Tech Lead:** `supabase/dobroes_ios.sql`, Edges `dobroes-verify-ios` e `apple-iap-notifications`, `_shared/appstore.ts` (`deno test`), ensaio `dobroes_ios_ensaio.sql`. Tudo desligado (`real_billing_ios_enabled='false'`). Falta: aplicar migração e Edges, secrets `APPLE_IAP_*` (John entrega a chave), fatias 2 a 5.

- **#116 QA iOS no simulador (18/11), no worktree `../nb-wt/issue-116`, sem push até o APROVADO do Tech Lead:** `ios-qa.yml` (manual, macos-15) + Maestro 1.41.0 em `tools/ios-qa/` (aprovado pelo John; CI apenas). Depois do push: `gh workflow run ios-qa.yml --ref main`; a 1ª rodada vai pedir ajustes (toque por coordenada no tabuleiro, botão da tela de nomes, modelo do simulador, id do Maestro). Casos IOS-SIM-01 a 03.

- **Lote 0.45.0 (127) #112 + #113, bots prontos, no worktree `../nb-wt/issue-112` (revisado pelo Tech Lead, sem push até o OK final):** jornada do adversário virtual igual à humana (popup, VS nome, emotes, segurança local, revanche 30%, espera de 3 a 6 s, ajuste de dificuldade ~60% de vitória do jogador), recompensas pagas pelo servidor (`bot_rewards_enabled='false'` até o John ligar; tetos 500/dia com o online e 250/dia do bot) e sala fantasma (#113). **Ordem do servidor, antes do app:** `supabase/ghost_rooms.sql`, `supabase/bots.sql`, `supabase/weekly.sql` (cada uma com o ensaio de `supabase/tests/`). Os termos e a privacidade do adversário virtual estão no commit 0e8d791 da branch `esteira/bots-termos` e só vão ao ar ao ligar os bots/recompensas. Fora: aviso de rede/segundo plano na partida contra o bot, reserva dos 40 nomes no servidor. **0.45.1 (128, #114, P0):** o bot posiciona como a IA de sempre, sem "Passe o aparelho"; esta correção vai junto do lote.
- **#65 fatia 2 (app iPhone, 20/11) 0.46.0 (131), no worktree `../nb-wt/issue-65b`, sem push até o APROVADO do Tech Lead:** `StoreKitBridge.swift` + ponte Kotlin + `StoreKitFlow`; vitrine e aba Dobrões do iPhone **escondidas** até `real_billing_ios_enabled='true'`. Falta: aplicar `dobroes_ios_status.sql` (Release), 4 produtos e URLs de notificação no App Store Connect, QA em Sandbox (DOBIOS-21 a 24), conta de demonstração da revisão `beta_eligible`, ligar só com OK do John.
- **#122 (fatia da #65, 21/11) 0.47.0 (133), no worktree `../nb-wt/issue-122`, sem push até o APROVADO do Tech Lead:** `testTag` nos cartões, "Tentar de novo" com lista StoreKit vazia, Novidades neutras; capturas pelo alvo de UI `iosAppShots` (esquema `iosApp-Shots`, preço real da Apple) com portão "preço da Apple na vitrine" (ensaio 11: o `.storekit` do plano não entrou; decisão do PM de seguir com o preço real). Depois do push: Release roda o ios-qa `capturas-iap`, ios-release com `enviar=false` para conferir archive idêntico; ASC (4 produtos anexados à 0.47.0) e conta de revisão (`beta_gift_emails` + `beta_store_enabled` até a aprovação, decisão do John). **Só o John liga `real_billing_ios_enabled`.**
- **#131 (P1) 0.47.2 (135), idioma do aparelho, no worktree `../nb-wt/issue-131-idioma` (branch `esteira/issue-131-idioma`, sobre a `esteira/issue-118-0.47.1`), sem push até o APROVADO do Tech Lead:** `deviceLanguage()` expect/actual + `Lang.fromDevice`/`Lang.initial`; só sem `K_LANG` gravado; outro idioma vira inglês; `CFBundleLocalizations` no `Info.plist`. Só sobe depois da 0.47.1 entrar na `main` (rebase e versionCode maior + 1 se a ordem mudar). Push de convite segue em português (issue à parte).
- **#118 (P0, iPhone) 0.47.1 (134), em definitivo, no worktree `../nb-wt/issue-118-v2` (branch `esteira/issue-118-0.47.1`), sem push até o APROVADO do Tech Lead:** a Apple recusou a 0.47.0 (2.1(b) "Comprar Passe" sem resposta; 2.3.10 binário citando Google Play). Passe "Entrar com N dobrões" com popup de resultado; textos de Google Play/beta em `platformGatedText` (vazio no iPhone); `BinaryTextTest` + `tools/ios-forbidden-terms.txt`; varredura `strings` do binário (trava `IOS_SCAN_ENFORCE=true` ligada com OK do John no chat em 22/11, allowlist fechada pelo Tech Lead); ensaio `ios-qa.yml -f modo=ensaio-revisao` no iPad; skill `apple-review`. **Depois do push:** Release roda o ensaio e a varredura, Tech Lead fecha `tools/ios-binary-allowlist.txt`, e só então envia (notas de revisão do que o ensaio provou). **Swift ainda não rodou no CI; primeiro ensaio e varredura pendentes.** Ensaio com `-f estado=sem-saldo|com-saldo` (demo preparada por `tools/ios-qa/demo-estado.sql`; nunca ensaiar depois do envio). **P3 (issue à parte, o Suporte abre):** `LaunchNoticePopup` (só Android) com véu sem consumo de toque. **Pendente do John:** Paid Apps Agreement e produtos anexados; OK para ligar `IOS_REVIEW_GATE=on` depois do primeiro ensaio verde (a trava do binário, `IOS_SCAN_ENFORCE=true`, já está ligada com OK do John no chat em 22/11).
- **Lote 0.48.0 (136): #137 funil + #135 gancho + #136 avaliação + bugs #159, #162, #163, #164, no worktree `../nb-wt/lote-0480` (branch `esteira/lote-0.48.0`, sobre a `esteira/issue-131-idioma`), sem push até o APROVADO do Tech Lead** (John aprovou o lote e a linha da política em 22/11). **Ordem no banco antes do app:** o Release aplica `supabase/funnel.sql` (migração `funnel_counters`) depois do aval do Tech Lead e roda o ensaio `supabase/tests/funnel_ensaio.sql`; `select public.purge_funnel();` entra na rodada diária. Só sobe depois da 0.47.1 e da 0.47.2 (rebase; `versionCode` maior + 1 se a ordem mudar). Falta do Release: linha da 0.48.0 em `app_releases` com as três línguas (texto `RN_V0480`), preencher `notes_en`/`notes_es` das linhas publicadas (#163, dado) e conferir os rótulos de privacidade das lojas (Dados de uso / Atividade no app).
- **0.48.2 (138), 23/11: #118 portada sobre a main 0.48.1** (atalho da loja no Passe + ensaio iOS sem falso verde; branch `esteira/issue-118-0.48.2`, aguardando revisão do Tech Lead e ensaios verdes; a branch `esteira/issue-118-0.47.1` não é mesclada).
- **Lote 0.48.1 (137), 22/11: #118 (0.47.1) + #131 (0.47.2) + lote 0.48.0 + #165, #166, #138, num push só** (branch `esteira/lote-0.48.0`, rebase sobre a `main`; 134, 135 e 136 nunca vão à Play nem ao TestFlight, só a 137). Banco antes do app: `supabase/funnel.sql` (já aplicada). #124 (bandeira) foi para o lote 0.48.6 (texto da privacidade aprovado em 24/11). **0.47.1 não vai à Apple** até dois ensaios verdes (`sem-saldo` e `com-saldo`) no SHA da main; o último (278be4e) caiu em `season_join_cta` não tocável. Release: linha da 0.48.1 em `app_releases` (texto `RN_V0480`). Follow-up: compartilhar pela App Store quando o jogo estiver lá (`StoreLink`).
- **#105 bots LIGADOS (15/11):** `bots_enabled='true'`, `bot_percent=100` em produção, a pedido do John ("liga a 100%"), antes do fim do QA nos emuladores; 0.44.6 (126) na Alpha, produção em 0.43.6. Se o QA achar P0 do bot: voltar `bots_enabled` para `'false'` em `app_config` primeiro. Falta: frases dos bots na ficha da Play/App Store (precisa Chrome/login).
- **#105 adversário virtual (bot), 0.44.6, no worktree `../nb-wt/issue-105`, sem push nem migração até o APROVADO do Tech Lead:** servidor `supabase/bots.sql` (+ `tests/bots_ensaio.sql`, rodado em 15/11 pelo Tech Lead, verde, rollback conferido; re-rodado após a correção) e cliente (`BotRules`, `BotPersonas`, `Match.bot`, fluxo em `AppState`). `bots_enabled` fica `'false'`; ligar (primeiro `'test'` só QA) exige novo OK do John, pontos de bot na classificação que paga prêmio **já decididos pelo John (15/11): contam na `ranked_season_stats`**; textos de termos e privacidade **aprovados pelo John e aplicados em `site/` (15/11, commit local aguardando revisão do Tech Lead e push)**; resta só o OK de ligar `bots_enabled`. QA: BOT-01 a BOT-17 (`QA_TEST_PLAN` 11b). Rodada diária: `select public.purge_bots();`.
- **Lote 0.44.4 (#97 bloco B, registro diário de atividade), só servidor e docs, no worktree `../nb-wt/issue-97` (sem push nem migração até o APROVADO do Tech Lead):** `supabase/behavior.sql` (`activity_days`, `log_activity_day`, `purge_activity`, 3 views `behavior_*`) + `touch_presence` em `presence.sql`; ensaio `supabase/tests/behavior_ensaio.sql` verde (rollback). Ao aplicar: migrações `behavior_activity_days` e `presence_activity_day` (nesta ordem), ligar `select public.purge_activity();` na rodada diária da esteira, rodar `docs/medicao-retorno.sql` e avisar a data de `activity_series_start`. Não começar a #105 neste lote; `bot_matches` não existe.
- **Lote 0.44.2 (#95 relato do anúncio, #88 link de convite com origem, #94 roteiro), no worktree da esteira (sem push até o Tech Lead aprovar):** `ad_vales.client_outcome` + `ad_reward_report` em `supabase/ads.sql` (ensaio `report_*` verde em produção com rollback; **migração `ad_reward_report` aplicada em 14/11**), cliente chama em melhor esforço (`AdRules.reportCode`, `Cloud.adRewardReport`), ordem vale/anúncio inalterada (segunda volta só com dado: `docs/medicao-vales.sql`, `earned` + vencido = falha de SSV). Link de convite com `referrer=utm_source%3Dconvite…`; **site (botão de instalar, reembolso) fica de fora até o #92 do John; Install Referrer é camada nova, só com OK dele.** `docs/MEDICAO_SEMANAL.md`: `supabase db query --linked` aqui só roda com `SUPABASE_PROJECT_ID=cwtslesnthbenxswdcbv`; tarefa agendada da medição ainda não criada. QA: ADS-27, REF-08.
- **Lote 0.44.1 (#96 contas internas), só servidor e docs, no worktree da esteira (sem push até o Tech Lead aprovar):** `supabase/internal_accounts.sql` (`is_internal`, `is_internal_account`, `internal_accounts` vazia no repo, view privada `dobroes_purchases_com_origem`, `price_cents`) e `docs/medicao-semanal.sql` sem internas. Ensaio `internal_accounts_ensaio.sql` verde em 13/11 (rollback). **Pendente do John:** OK para aplicar a migração `internal_accounts`; depois, só no banco, a chave com o user_id dele, `refresh_all_internal(false)` = 1 e `(true)`. Reclassificar a linha de base e avisar o CMO seguem na #94. A medição semanal (#94) passa a excluir `is_test` e internas por `is_internal_account` (sai `beta_eligible`) e ganha `alerta_real_nao_marcada`. QA: MED-01 a MED-04.
- **Lote 0.44.3 (#85 WO, correção do sinal), no worktree da esteira (Tech Lead aprovou em 14/11):** `room_has_signal` e o teste barato do `online_heartbeat` passam a exigir sinal RECENTE (`app_config.walkover_fresh_seconds` = 30); só servidor, cliente intocado (a faixa do app 0.44.x segue sem aparecer: melhoria separada). **Migração `walkover_signal_fresh` aplicada em 14/11** (chave `walkover_fresh_seconds`=30 conferida, ensaio ON-23b/ON-23c ok); QA repete ON-23/ON-23b e só então ON-24 a ON-29.
- **Lote 0.44.0 (#85 vitória por ausência), no worktree da esteira (sem push até o Tech Lead aprovar):** `supabase/walkover.sql` + cliente (`WalkoverRules`, faixa, `claimWalkover`). **Ordem obrigatória: servidor primeiro** (aplicar a migração `walkover`, rodar `walkover_ensaio.sql` e `ranked_elo_ensaio.sql` com o rollback), depois o push do app. QA: ON-23 a ON-30; app antigo como quem ficou resolve sozinho (ON-29). Medir WO reincidente antes de pensar em penalidade. **Trade-off aceito:** anfitrião novo em segundo plano some da oferta em ~20 s (`quick_host_fresh_seconds`) e, se entrarem antes, tem 60 s para voltar (ranqueada: derrota cheia); plano B é subir a chave em `app_config` (ON-28b).
- **Lote 0.43.2 (#67), só código, publicado na 0.43.2; QA pendente ON-20 a ON-22 e refazer ON-06/ON-08:** partida online que travava com os dois em AGUARDE. `Match.act(coord, by)`/`canAct` validam quem joga, `fireShared` só envia jogada válida, e `replayNetworkMatch` (`game/NetworkReplay.kt`) reconstrói a partida pelo log da sala (ordem de `id`), chamado ao receber `ACT`/`ABIL` fora da vez e pelo vigia de 30 s (`shouldResync`); `PollCursor` consulta com piso e ids vistos. **Limitação aceita:** com app antigo do outro lado (0.42.2 em produção, 0.43.0/0.43.1) o novo se ressincroniza mas não corrige o antigo; a saída segue sendo "Encerrar". QA: ON-20 a ON-22 e refazer ON-06/ON-08.
- **Lote 0.43.6 (#80 fontes, #81 aviso pela App Store), só cliente, no worktree `nb-wt/lote-0.43.6` (sem push até o Tech Lead aprovar):** ver CHANGELOG. O Release só marca `ios_live` da 0.43.6 quando o `lookup` mostrar 0.43.6; o QA compara o Android antes (0.43.5) e depois (0.43.6) e confere o iPhone pela 0.43.6.
- **Lote 0.43.5 (#72, #73; #74 e #76 manutenção), só código no cliente:** carteira com `Mutex` + retry do presente de boas-vindas (3 s/10 s/30 s) e "Sair da conta" que só avisa por prêmio sem resposta ou `no_result` recente (10 min), com texto por causa (`SIGN_OUT_UNSAVED_SERVER`) e linha `NB-SIGNOUT` no logcat. QA: refazer WEL-05 (Google, e-mail), SGN-02 e **reproduzir o "Sem conexão" com rede ok colando a linha `NB-SIGNOUT` na #73** (causa de fundo não confirmada).
- **Correção 0.43.3 (#43), só código:** "%s" literal nos popups de boas-vindas (WEL-01/03/04 da 0.43.2); textos com dois valores usam `%1`/`%2`, `PlaceholderTest` varre todas as chaves. QA: refazer WEL-01, WEL-04 e WEL-05 vendo os números.

- **Lote 0.43.0 (#62, #14, #63), só código (sem push, sem deploy, sem Auth mexido):** aba Dobrões do iPhone chama as RPCs (era `Fail` no `Cloud.ios.kt`) e tem estado de falha (`doubloonAisleView`); push no iPhone pelo APNs (`AppDelegate`, `PushBridge`, Edge `push` com ramo `ios`); vincular Apple ID e Google (`Cloud.linkIdentity`, `data/AccountLinks.kt`, popup da 1ª autorização). **Pendente do John:** deploy da Edge `push` e teste (`push_outbox` para QA01 = `200`, iPhone = `ios:200`); "Allow manual linking" no Auth; decidir "Confirm email"; OK para o `ios-release.yml` exigir `aps-environment = production`. **Também:** criar uma chave APNs em Apple Developer > Keys e cadastrar `APNS_KEY_ID`/`APNS_KEY_P8` na Edge `push` (a chave atual nasceu só com Sign in with Apple, e o serviço não muda depois de criada; sem isso o teste do iPhone dá `ios:403:InvalidProviderToken`). QA: DOBIOS-01 a DOBIOS-03, PSH-IOS-01 a 07, APL-12 a APL-17 (iPhone pelo TestFlight).

- **Lote 0.42.3 (#66, #61, #64):** frota no dobrável pela altura medida (`stackedTargetSideDp`), campo do nome acompanha o nome salvo (`followSaved`) e **sair da conta volta o aparelho a convidado** (`AppState.signOut(force)`, `Profile.resetToGuest`, `ProfileKeys.KEEP_ON_SIGN_OUT`: chave nova de carreira é apagada por padrão; só o que é do aparelho entra na lista). QA: NOM-02, SGN-01 a SGN-04, BIG-11 (medir `FLEET_HEADER_DP`=50 e `ABILITY_STRIP_MIN_DP`=340 no QA01, hoje somados do código). Pendente de decisão: "Zerar carreira" ainda apaga idioma e som.

- **Nome repetido no sync (#59, 0.42.2):** merge e sync automático tratam `duplicate key username` com `nome-xxxx`/nome da nuvem (`data/NameSync.kt`); AUTH_UPLOADED só com o servidor aceitando. QA: NOM-01.

- **Denunciar, bloquear e filtro de nome (#58, 0.42.0):** migração `player_safety` (`supabase/safety.sql`) **aplicada em 26/10** (ensaio
  `supabase/tests/safety_ensaio.sql` verde antes; 0 nomes violavam, 166 perfis). Rodada diária da esteira: `select * from
  public.purge_moderation();` (12 meses) e `select * from public.reports_pending();` (propor ao John; nada aplicado sem o OK dele, exceto a
  troca automática de nome com 3 denunciantes). QA: SAF-01 a SAF-14. Falsos positivos a olhar depois do QA: `marica`, `pajero`, `niger`.

- **Política de privacidade e regras da comunidade (#57):** `site/privacy.html` (pt/en/es em âncoras) e `site/terms.html`
  prontas; a página só vale depois de publicada (`gh workflow run pages.yml --ref main`, conferir pela URL). Mudança só em
  `site/` leva `[skip ci]` e não sobe versão. O texto de denúncias já está lá, marcado "0.42.0": a #58 precisa cumpri-lo
  (nome, motivo, onde, data; só o desenvolvedor lê; 12 meses; filtro de nome; filtro e troca automática; demais denúncias assim que possível). **Pendente do John:**
  Apple (Privacidade do app: e-mail, conteúdo do usuário, jogo, ID do usuário, diagnóstico; Tracking não) e Segurança dos
  dados da Play (push, compras, ID do app e, com a #40, o ID de publicidade). A #40 só liga os anúncios com a página no ar.

- **Desafio da semana (#47, 0.40.0):** migração `weekly_challenge` (`supabase/weekly.sql`) a aplicar só depois do APROVADO
  do Tech Lead e antes de ligar o app novo na Play. QA: WEK-01 a WEK-06; `weekly_enabled` é o interruptor.

- **Pedido de avaliação na Play (#45, 0.39.0):** Play In-App Review 2.0.2 (aprovada em 25/10). Sem banco. QA: REV-01 a
  REV-04 (build `-PreviewFake=true` para o fluxo falso; APK `-PqaSign` para a lib real).
- **Convide um amigo (#44, 0.38.0):** migração `referral` (`supabase/referral.sql`) a aplicar só depois do APROVADO do
  Tech Lead e antes de ligar o app novo na Play. QA: REF-01 a REF-07, com `referral_allow_qa = 'true'` só durante o
  teste e `'false'` no fim (como o `is_test` das QA).

- **Aviso de retorno e prêmio de retorno (#42, 0.37.0):** migração `daily_return_bonus` (`supabase/daily.sql`) a
  aplicar só depois do APROVADO do Tech Lead e antes de ligar o app novo na Play. QA: RET-01 a RET-06 (relógio do
  emulador adiantado; `last_checkin` recuado 5 dias por SQL na conta QA).

- **Primeira partida guiada e presente (#43, 0.36.0):** migração `welcome_gift` (`supabase/welcome.sql`) a aplicar
  só depois do APROVADO do Tech Lead; ela fixa `welcome_gift_since` na hora da aplicação (só conta criada depois
  recebe). Aplicar antes de ligar o app novo na Play. QA: WEL-01 a WEL-06, com `welcome_gift_reset(uuid)` na conta QA.

- **R8, edge-to-edge e telas grandes (#37, 0.34.12):** release minificado, `navalSafeArea`, conteúdo em até 600 dp
  e batalha lado a lado em tablet. R8 quebra só no release: antes de promover, bateria no app da Play (R8-01 a
  R8-06, BIG-01 a BIG-09, EDGE-01 no `QA_TEST_PLAN`) e conferir o mapping no App bundle explorer. O aviso do SDK
  de anúncios saiu na #38 (0.34.13).

- **API de idade do AdMob e hash do Gradle (#53/#54, 0.34.14):** `setAgeRestrictedTreatment` no lugar de TFUA/TFCD
  (mapeamento em `AgeRules`) e `distributionSha256Sum` no wrapper. QA: ADS-26 com `-PageFake=child|teen|adult|unknown`
  em QA01/QA02 (anúncio de teste carrega e paga). Versão 0.34.14 (101).

- **Kotlin 2.3 e SDK de anúncios (#38, 0.34.13):** Kotlin 2.3.21, CMP 1.10.3, AGP 8.13.2, Gradle 8.14.3,
  `play-services-ads` 25.5.0. Só o `ios.yml` pega o Kotlin/Native: `iosSimulatorArm64Test` e a compilação do app verdes antes de
  promover; se o Xcode do runner quebrar o link, fixar o Xcode no `ios.yml` precisa do OK do John. Bateria completa
  no app da Play (anúncio premiado, compras, online no QA01/QA02) e a ação de edge-to-edge sumir do Release dashboard.

- **ECA Digital (#49, 0.34.7):** Play Age Signals 0.0.4 lê a faixa no primeiro toque em anúncio; menor e idade
  desconhecida = anúncio não personalizado (tratamento TEEN/CHILD, `npa`, PG/G). Gate `ads_min_app_version` pronto e **vazio**
  (migração `ads_min_version` aplicada; na virada da #40 o gate vira a versionName da #40).
  Falta o John conferir no Play Console: Classificação (IARC/ClassInd) e Público-alvo. QA: ADS-19 a ADS-21
  (`-PageFake=teen`).

- **Anúncio de teste no emulador (#32, 0.34.3):** conta de teste (`'test'`) recebe o bloco real só em emulador,
  para o SSV creditar no QA. Pré-requisito: colar o SSV nos 4 blocos (ver #29).
- **Anúncios premiados (#29, 0.34.0):** servidor (`supabase/ads.sql`, migração `ads_rewarded_ssv`),
  Edge `ads-reward` (versão 1, `verify_jwt` desligado) e app prontos. **Estado atual (04/11): anúncios reais ligados**
  (`ads_enabled = 'true'`, `ads_min_app_version = '0.43.1'`), `ads_test_emails` **vazia**: o John vê anúncio real
  (**não clicar no próprio anúncio**: clique inválido); contas QA seguem de teste por `is_test = true`. Falta (se ainda não feito): colar a URL `https://cwtslesnthbenxswdcbv.supabase.co/functions/v1/ads-reward`
  no SSV dos 4 blocos do AdMob; mensagem GDPR do UMP; QA com anúncio de teste (ADS-01 a ADS-18); Play Console ("Contém anúncios", ID de
  publicidade, Segurança dos dados) longe do pedido de produção; ligar só com o OK do John. SDK
  25.5.0 (Kotlin 2.3.21 desde a 0.34.13, #38). **Anúncios: E0 a E3 da #40** (0.43.1 publicada com `AD_ID` explícita e robôs fora; migração `ads_robot_off` aplicada, inerte com
  `'test'`; em E1: QA ADS-01 a ADS-25 com `'test'`, aguardando a revisão do AdMob para virar `'true'`). **E0 (John, console, antes do push):** "Contém anúncios"
  = sim, ID de publicidade, Segurança dos dados (ID de publicidade, localização aproximada, interações,
  diagnóstico; `ACCESS_ADSERVICES_*` incluídas), Público-alvo (se houver faixa abaixo de 13, parar), app do
  AdMob ligado à ficha publicada + `app-ads.txt`, mensagem GDPR do UMP. **E1** push e QA ADS-01 a ADS-25 com
  `'test'`. **E2** `ads_min_app_version` = gate = versionName da #40 publicada (se a versão mudar no push, atualizar gate, docs e ensaio) e depois `ads_enabled = 'true'`. **E3** promoção gradual
  (#39). Desligar: `ads_enabled = 'test'`.
- **Diagnóstico da conferência de compra (#27, 0.33.1):** Edge `dobroes-verify` registra etapa e motivo
  em Logs da Edge, sem segredo. Prova: log de `secret_ausente` após o deploy; a compra de teste (DOB-07)
  segue com o John (secret e licença).
- **iPhone com Prêmio Beta (#30, 0.33.4):** aba Dobrões no iPhone mostra só o Prêmio do testador;
  pacotes ocultos (sem Play). Pendente: John confirma no QA do DOB-11 que milhas com dobrões aparecem
  no iPhone (decisão: manter) e que não-testador segue com "chega em breve".
- **Loja beta de dobrões (#28, 0.33.3):** Prêmio Beta por RPC `claim_premio_beta` (sem Play, 6.500 1×/dia);
  vitrine paga para testador com `beta_store_enabled` (nasceu **desligada**; em produção está `'true'`, conferido em 25/10; desde 0.34.5 a vitrine só aparece para QA e o John; sem secret, pacote cobraria e não
  creditaria). Migração aplicada no banco; Edge `dobroes-verify` redeployada em 18/10 (versão 6, igual ao repositório). Gate:
  `dobroes_gate_licenca()` antes de tirar qualquer testador da licença (17 ainda sem 0.33.3 em 18/10).
- **Compras de dobrões pela Google Play (#15, 0.33.0):** servidor e app prontos (migração
  `dobroes_billing`, Edge `dobroes-verify`, Prêmio Beta, aba sem loja simulada). Os interruptores
  `real_billing_enabled` nasce **desligado**; `premio_beta_enabled` está **ligada** em produção (`'true'`,
  conferido em 18/10; já estava ligada antes do lote 0.33.3, quem ligou não se sabe pelo repo; o John
  confirma na issue #28). Venda para jogador comum só
  depois do saldo autoritativo no servidor (#15 parte e) e da produção na Play (≈ 23/10). Falta o
  John: os 4 produtos, a lista de licença, a conta de serviço de billing e o secret (ver pendências).
- **Conferência de instalação por push (#26, 0.33.2):** Edge `push-check` + `testers_install_report()`
  (só lista da Play). A `push` marca desinstalado em vez de apagar. **Pendente do John:** incluir o
  passo 0 (`select public.push_check_daily();`) na skill `esteira`; sem isso a conferência diária não
  roda sozinha (a edição foi negada, não tentar de novo). Falta o QA dos CHK-05 e CHK-06.
- **Push diário (15/10):** tarefa `push-diario-naval-battle`, 12h, 7 mensagens por dia da semana,
  travas de horário (11h–15h) e de uma vez por dia. Push manual: nunca à noite.
- **Esteira agêntica (10/10):** agentes em `.claude/agents/`, skill `esteira`, `docs/ESTEIRA.md`.
  Quadro: https://github.com/users/johncoelho/projects/1. Tarefa agendada `esteira-naval-battle`
  às 7h, 12h e 18h e `esteira-qa-naval-battle` às 7h, 12h e 18h (só com o app aberto). Primeira entrega: #7 na 0.30.3.
- **Base de conhecimento e qualidade (10/10):** CLAUDE.md, HISTORY.md, MEMORY.md, especificação técnica
  no README, design system no Claude Design, skills; testes de unidade (`commonTest`) e trava de
  release no CI (`tools/release-check.sh`).
- **iPhone na App Store (#56):** conta ativa, app criado no App Store Connect. Workflow `ios-release.yml` (sem fastlane; ensaio em 3 níveis em docs/BUILD.md).
  **Plano A (ad hoc pelo Xcode) foi recusado pelo SDK 26.5; o plano B é o padrão:** assinatura automática pela chave da API (exige 1 aparelho registrado no time:
  nome, plataforma iOS e UDID do iPhone) com queda para archive sem assinatura + `codesign` com as entitlements. Entrada `assinatura` do workflow escolhe. **Pendente do John:** chave da API (papel **Admin**) e os secrets
  `ASC_KEY_ID`, `ASC_ISSUER_ID`, `ASC_KEY_P8` (`APPLE_TEAM_ID` já é variável do repositório). Depois do primeiro `enviar=true`
  que der certo: `gh variable set IOS_APPSTORE_LIVE --body true`. O iPhone é só TestFlight (o `.ipa` sem assinatura saiu do pipeline em 04/11).
- **Entrar com a Apple (#13, P0):** código pronto no iPhone; sai com a #56 e a #58. Console feito em 26/10 (App ID e
  provedor Apple no Supabase com Client ID `br.com.navalbattle`, secret vazio). **Pendência do John:** (1) Apple Developer >
  Keys > "+" > nome `Naval Battle Sign in with Apple`, só Sign in with Apple, Primary App ID `br.com.navalbattle`; anotar o
  Key ID e baixar o `AuthKey_<KEYID>.p8` (download único, fora do repositório). (2) Secrets da Edge: `supabase secrets set
  --project-ref cwtslesnthbenxswdcbv APPLE_TEAM_ID=G25AHMZJ7Y APPLE_SIWA_KEY_ID=<KEYID> APPLE_SIWA_KEY_P8="$(cat AuthKey_<KEYID>.p8)"`
  (ou pelo painel). (3) **Deploy da Edge, ainda não feito:** `supabase functions deploy apple-revoke --project-ref
  cwtslesnthbenxswdcbv` (`verify_jwt` ligado). **Sem os secrets, a exclusão de conta Apple não revoga o token na Apple**
  (a Edge responde `not_configured` e a conta apaga do mesmo jeito). QA no iPhone pelo TestFlight da #56: APL-01 a APL-11;
  no build do `ios-release.yml`, `codesign` deve listar `com.apple.developer.applesignin`; erro 1000 = entitlement perdida (plano B da #13).
  O `ios-release.yml` já exige `com.apple.developer.applesignin` no build assinado (`REQUIRED_ENTITLEMENTS`).
- **Produção na Play (25/10):** versão 91 (0.34.4) em revisão, todos os países. **0.34.5 (#35)** em
  revisão (regra em §4). Aviso de lançamento (#36, ligar `launch_notice_enabled` quando a Play aprovar).
  CI publica só na Alpha; a promoção para a produção (#39) está pronta: `promote-production.yml` + `tools/play-rollout.sh`, 20% → 50% → 100% (docs/ESTEIRA.md). **Pendente do John:** `gh variable set PLAY_PRODUCTION_LIVE --body true` depois do *Published* da 91 (hoje `false`; permissões e Reporting API já feitas). Ação `vitals` no script (#51): lê falha/ANR por versionCode; só `ALARME` pausa.
- **Ligar a venda de dobrões (#93, P1):** seguir o **Roteiro da #93** em `docs/QA_TEST_PLAN.md` (a a i), começando
  por `bash tools/dobroes-prevoo.sh` (só leitura). Em 13/11: 0.44.0 na produção, Edge igual ao repo, secret presente,
  4 produtos e 6 migrações OK; **FALHA** no gate (11 testadores sem 0.33.3) e 138 contas sem carteira. Falta o QA
  (DOB-30 a DOB-55, DOB-14, prova do secret, DOB-02/03/22). `dobroes_open_all()` real e `real_billing_enabled = 'true'`
  **só com o OK do John na hora** (a decisão 8 de 25/10, "pode ligar sozinho", caiu); ligar a venda também espera a #92.
  Estorno não implementado (issue própria).
- **Medição semanal (#94):** `docs/medicao-semanal.sql`, só leitura, rodada com `SUPABASE_PROJECT_ID=cwtslesnthbenxswdcbv supabase db query --linked` (ver `docs/MEDICAO_SEMANAL.md`). Rotina semanal pronta em `tools/medicao-semanal.sh` (`--postar` comenta na #86, marcador guarda a semana anterior e as sequências dos gatilhos); a **tarefa agendada não foi criada**: aguarda dia e hora do John e as decisões 1 a 6 do PO (contar a compra interna, bruta/líquida, anúncio, alertas, quem avisa).

## 4. Decisões recentes (detalhe e porquê no HISTORY)

- 22/11 · Evento do funil é contador sem id (#137): novo evento = migração do catálogo (`funnel_catalog`) + `FunnelAction` + `FunnelTest`; coleta nova revisa `site/privacy.html`. Gancho do fim da 1ª partida (#135) sem recompensa nova e sem permissão de notificação no iPhone; pedido de avaliação nunca na 1ª partida (#136).
- 13/11 · Conta interna ≠ conta de teste (#96): `is_internal` / `is_internal_account` só para medição e relatório, nunca em regra de jogo; QA conta como interna pelo `allowed_players`; a lista `internal_accounts` vive só no banco.

- 25/10 · Brindes (#35, 0.34.5): grátis e Prêmio Beta só para QA01, QA02 e o John (`beta_eligible` =
  `'qa'` ou `app_config.beta_gift_emails`, e-mail só no banco); testadores ficam com o que ganharam.
- 25/10 · `is_test` só por robô da Google; todo jogador da loja vale (#35, 0.34.5): a lista deixa de
  decidir is_test e QA fica fora da passada. Depois do lançamento ninguém novo entra como `play`.
- 19/10 · Conta de teste ganha bloco real só em emulador (#32, 0.34.3): o exemplo não dispara o SSV.
- 18/10 · iPhone mostra só o Prêmio Beta (#30, 0.33.4): pacotes ocultos no iPhone, a aba não fecha mais.
  Aprovado pelo John na issue.
- 18/10 · Prêmio Beta sai da Play (#28, 0.33.3): RPC `claim_premio_beta`; a vitrine beta nasce desligada
  até o secret e os 4 produtos. Desvio do "já agora" da issue, aceito na rodada.
- 17/10 · Dobrões pela Google Play: biblioteca de billing aprovada; servidor decide e aparelho só
  aplica; loja simulada e limite de R$ 50/dia saem; Prêmio Beta (Tesouro, 1×/dia) só para testador de
  licença; iPhone sem pacotes (#15; o Prêmio entrou no iPhone em 18/10, #30).
- 17/10 · Conferência de instalação (#26, 0.33.2): a `push` marca desinstalado e não apaga token;
  reinstalar zera a marca. Conferência diária pelo passo 0 da `esteira` (sem pg_cron), **pendente** do
  John incluir o passo na skill. Só indicador.
- 12/10 · QA01/QA02 são conta de teste (ranqueada deles não vale pontos). Lista `allowed_players`
  **nunca no repositório** (público). (A regra "só testador registrado vale", de 12/10, saiu em 25/10.)
- 10/10 · Backlog inteiro no GitHub Issues; aqui só assuntos em andamento e decisões.
- 10/10 · Testes de unidade obrigatórios para regra de jogo; bug de lógica corrigido ganha teste.
- 10/10 · CI barra release incompleto (versão, iOS, notas, CHANGELOG).
- 10/10 · SPEC com critérios de aceite para feature média/grande; critérios viram casos de QA.
- 10/10 · Um lote por release: toda a Fila numa versão só (substituiu "uma versão por assunto").
- 10/10 · Ambiente de teste do banco (branch Supabase) adiado.
- 10/10 · Camada nova na stack só com aprovação do John.
- 09–10/10 · Ranqueada soma zero, força do adversário antes da partida, 3/dia contra o mesmo
  adversário; revanche online em sala nova.
- 08/10 · iPhone: Google login mantido (Apple depois), loja simulada mantida.
- 04/11 · iPhone só por TestFlight; `.ipa` sem assinatura removido do pipeline e do site.
- 07/11 · iPhone público na App Store (versão pública hoje: 0.43.6, pelo lookup do iTunes); TestFlight só para beta testers; site aponta para a loja (#81).
- 07/11 · Fontes Roboto/Roboto Mono embarcadas nas duas plataformas, um caminho só no `commonMain`, por manutenção (#80). `ios_live` = versão já na App Store (`lookup` do iTunes), não TestFlight (#81).

## 5. Pendências com o John

- **Aviso de lançamento (#36, 0.34.6):** pronto e **desligado** (`launch_notice_enabled = 'false'`); só Android
  (iPhone nunca mostra). Ligar só quando a Play aprovar a produção **e** a 0.34.6 estiver nela:
  `update public.app_config set value = 'true' where key = 'launch_notice_enabled';`. Medalha Beta Tester só
  conta como testador com `beta_ends_at` preenchido.
- Avisar quando a conta Apple ativar.
- **Loja beta (#28), antes de ligar a vitrine para testador:** (1) feito em 18/10: Edge `dobroes-verify` versão 6, igual ao repositório;
  (2) secret `PLAY_BILLING_SERVICE_ACCOUNT`; (3) os 4 produtos no Play Console; (4) gate
  `select * from public.dobroes_gate_licenca();` vazio antes de mudar a lista de licença para só QA01/QA02;
  (5) `premio_beta_enabled` já está `'true'` em produção (ligada antes do lote; o John confirma na issue #28);
  `beta_store_enabled` está `'true'` em produção (25/10; com a regra de 0.34.5 só QA e o John veem a vitrine); pacote real só depois de 2 e 3. Textos novos (aviso de cobrança para testador, "Pacotes pagos") aguardam o OK do John.
- **Dobrões (#15), antes de ligar o Prêmio ou a venda:** (1) criar no Play Console os 4 produtos
  `dobroes_bolsa`, `dobroes_bau`, `dobroes_cofre`, `dobroes_tesouro` (ativos, IDs exatos); (2) contas QA como
  **testadores de licença**, se faltarem; (3) permissões financeiras: o John concedeu
  ao `play-publisher-ci` (17/10 17:57); trocar por conta de serviço própria só para billing é o
  recomendado, aguarda decisão do John; (4) secret `PLAY_BILLING_SERVICE_ACCOUNT` ainda não cadastrado
  na Edge `dobroes-verify`. Depois: `update public.app_config set value = 'true' where key = 'premio_beta_enabled';`.
  Recomendações do Tech Lead aplicadas, aguardam OK do John: saldo no servidor antes da venda, conta
  de serviço só para billing. (iPhone sem pacotes: feito em 0.33.4, #30.)
- Novidades (#31, 0.34.1): tela com uma linha por minor (0.26.0 a 0.34.0). **Pendente do John:** a tela
  ler `app_releases` (melhoria; decidir se a linha passa a ser por patch). Sem OK, fica como está.
- **No dia da aprovação da produção:** gravar `beta_ends_at` com a data e hora da aprovação, horário de
  Brasília (junto com ligar `launch_notice_enabled`, #36, e tirar o Vietnã, #50). Decisão do John:
  `beta_ends_at` fica nulo até lá (hoje o gatilho ainda dá a medalha Beta Tester a conta nova).

## 6. Ambiente e armadilhas conhecidas

- **iOS: constante pública em `commonMain` vira propriedade no `ComposeApp.h`** e colide com macros C (`CHILD_MAX`, `PATH_MAX`, `NAME_MAX`…
  de `<limits.h>`). Só o `ios.yml` pega (o alvo iOS é pulado no Windows). Constante interna: `private`; nome de
  `const val` público: evitar `*_MAX`/`*_MIN` genéricos (0.34.8). Voltou na 0.34.10 (`OPEN_MAX`, macro do Darwin): o
  check de metadados (abaixo) **não pega colisão de nome com macro no `.h`**, só o `ios.yml`. Desde a 0.34.11 o
  `tools/release-check.sh` reprova constante pública (`val`/`var`/`const val` em CAIXA_ALTA, sem private/internal, em commonMain ou iosMain) cujo nome
  esteja em `tools/c-macros.txt`, seja `MAX`/`MIN` ou termine em `_MAX`/`_MIN`. A lista vem dos `#define` dos headers do
  NDK (limits, errno, signal, stdint, stdio, math...) mais nomes Darwin à mão; o iOS reclamou de outro nome: acrescentar lá.
- **API só da JVM no `commonMain` (`toSortedSet`, `String.format`, `java.*`, `synchronized`) só aparecia no CI do iOS**
  (0.34.9, `Wallet.kt`): antes se achava que o alvo iOS era pulado no Windows; na 0.42.1 se viu que `compileKotlinIosSimulatorArm64` compila
  de verdade aqui (só o link e os testes do simulador precisam do Mac) e o `release-check` o roda. **Lição (0.42.0, #13): NS_ENUM do
  Objective-C pode virar `Long` com constantes de topo (`ASAuthorizationAppleIDButtonTypeSignIn`) OU `enum class` (`ASAuthorizationAppleIDButtonStyle.…White`);
  conferir no `klib dump-metadata` (docs na skill `dev-cycle`). Pega local:
  `./gradlew :composeApp:compileCommonMainKotlinMetadata` (TMP=D:\tmp). Conferido: com `toSortedSet` falha
  (`Unresolved reference`), sem ele passa. Está na skill `dev-cycle` (§3) e no `tools/release-check.sh` (0.34.10).
- Backlog: [GitHub Issues](https://github.com/johncoelho/naval-battle/issues) — pendência nova vira issue, não linha aqui.
- `gh` logado como `johncoelho` (login feito pelo John): issues e acompanhamento do CI
  (`gh run watch`). Mudança em `.github/workflows` só com o OK do John, caso a caso.

- GitHub: sempre `johncoelho`. `git push` direto funciona (se travar, ver
  `git-credential-manager github list` por identidade duplicada).
- Gradle local no Windows: TMP/TEMP em `D:\tmp` + `JAVA_TOOL_OPTIONS` (ver docs/BUILD.md). Nunca
  `git checkout --` no `build.gradle.kts` durante a troca para `.preview`.
- AGP 9.x quebra KMP: não subir.
- Emuladores: QA01/QA02 (Play Store, contas de teste), Pixel_6 (sem loja). Ligar com
  `-feature -Vulkan`; desligar com `adb emu kill`. App `.preview` não loga com Google.
- Ficha da Play: asset novo sempre com nome novo, conferir pela URL.
- Supabase: projeto `cwtslesnthbenxswdcbv`; `apply_migration` pode pedir permissão explícita.
- Play: versão nova passa por revisão do Google (horas); o John avisa quando sai.
