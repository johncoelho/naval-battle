# Histórico de alterações

Todas as mudanças relevantes do Naval Battle, da mais recente para a mais antiga.
Cada entrada aponta os commits que a compõem, para o versionamento servir de resgate.

Formato inspirado em [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/).
Atualizar este arquivo é obrigatório a cada versão compilada — ver
[docs/BUILD.md](docs/BUILD.md#regra-dos-artefatos).

---

## [0.50.2] — 2026-12-05 · Telas de 320/360 dp com fonte grande (#198)

App 0.50.2 (versionCode 157). Refs #198. **Sem dependência nova, sem mudança no servidor, só `commonMain`.**

### Corrigido
- **Batalha:** `ScreenTopBar` dava ao rótulo da esquerda e ao da direita a largura que sobrasse; com fonte 2x em
  360 dp "TURNO 01" quebrava uma letra por linha. A esquerda agora cede (`weight`, 1 linha, reticências) e a direita não
  quebra (`softWrap = false`); `HudLabel` ganhou `maxLines`, `softWrap` e `overflow` (padrões iguais aos de antes).
- **Batalha Tática no celular baixo com fonte grande:** o piso de 250 dp do alvo zerava a faixa de habilidades. Em
  `stackedTargetSideDp` o piso agora cede até sobrar um botão inteiro (70 dp × fonte), nunca abaixo de 160 dp; com
  fonte 1x nada muda (parâmetro `fontScale`, padrão 1).
- **Posicionamento:** o Confirmar (com Aleatório, Voltar e Desistir) fica fixo no rodapé; o que vem acima rola só
  quando não cabe. Com folga, a legenda da frota estica como antes.
- **Aviso de batalha** (`CalloutBanner`, "Flota en posición"): altura mínima de 56 dp (`heightIn`) em vez de fixa e
  legenda até 2 linhas com reticências.
- Casos novos em `BoardLayoutTest` (360x640 e 320x640, fonte 2x e 1x); BIG-14 no `QA_TEST_PLAN`.

## [0.50.1] — 2026-12-04 · Batalha Tática: dica inteira e aviso no singular (#195, #196)

App 0.50.1 (versionCode 156). Refs #195, #196. **Sem dependência nova, sem mudança no servidor.** Um commit por item.

### Corrigido
- **#195:** a dica abaixo das habilidades saía cortada no iPhone 16 Plus em EN e ES: era o último item da coluna de
  habilidades, que rola, e em meia largura passava de 2 linhas, com 1 reservada. A dica (`AbilityHint`) saiu da
  rolagem: no layout empilhado fica abaixo da faixa de frota e habilidades, na largura toda; no lado a lado, presa
  abaixo da lista. No celular a faixa passa a reservar 360 dp (`PHONE_ABILITY_STRIP_MIN_DP`), então o alvo cede até
  20 dp quando falta altura, com o mesmo piso de 250 dp; tablet e dobrável seguem com 340 dp. A instrução de mira usa
  o mesmo lugar. Exceção para tela baixa ou fonte grande (320x568, por exemplo): se acima da dica fixa não sobra um
  botão de habilidade inteiro, ela volta a ser o último item da lista que rola (`abilityHintFixed`). Casos novos em
  `BoardLayoutTest`; BIG-12 no `QA_TEST_PLAN`.
- **#196:** sonar e reconhecimento aéreo com exatamente 1 contato diziam "1 embarcações no setor", "1 vessels…" e
  "1 embarcaciones…". Chaves `CALL_SONAR_CONTACTS_ONE` e `CALL_RECON_CONTACTS_ONE` nos três idiomas, escolhidas por
  `tSonarContacts` e `tReconContacts`; 2 ou mais e nenhum contato seguem como antes. `ScanTextTest` e caso IA-10.

### Documentação
- `docs/BUILD.md`: o `sed` do APK `.preview` gerava `"…".preview` (build quebrado); agora troca o texto entre aspas.

## [Sem versão do app] — 2026-12-04 · Capturas EN/ES da App Store geradas no CI (#192)

Só CI, alvo de teste de UI, ferramentas e documentação; **sem versão do app, sem mudança no `composeApp/`, sem
dependência nova, sem banco** (commit `[skip ci]`). Refs #192 (parte da #126). Nada é enviado à Apple.

### Adicionado
- `ios-qa.yml`, modo **`capturas-loja`** (`gh workflow run ios-qa.yml -f modo=capturas-loja`): as 4 capturas de iPhone
  da App Store em **en-US e es-MX** no iPhone 16 Plus (1290x2796), como convidado e **sem conta nem segredo**. Telas:
  `1-sonar` (aviso da varredura de sonar, batalha tática contra a IA), `2-tiro-duplo` (aviso da barragem dupla),
  `3-navio-afundado` (navio da IA afundado) e `4-relatorio` (relatório de 2 jogadores no mesmo aparelho, Clássico, com
  a carta das duas frotas e "New match/Nueva partida": opção A do desenho, decidida pelo PO).
- Teste de UI `iosApp/iosAppShots/AppStoreShotsUITests.swift` (só roda com `CAPTURAS_LOJA=1`) e plano
  `iosApp/iosApp-Capturas.xctestplan` (configurações `en-US` e `es-MX`, plano não padrão do esquema `iosApp-Shots`).
  A grade é um Canvas: o teste não usa pixel fixo e se calibra pelos avisos dos tiros ("B4"). PNG sem canal alfa;
  cada captura tem o texto da tela varrido contra `tools/ios-forbidden-terms.txt` e contra textos em português.
- `tools/ios-qa/semear-capturas-loja.py`: grava antes da 1ª abertura só `lang`, `welcome_done`, `guided_done` e as
  etapas do funil anônimo (#186) já "enviadas" (+ `funnel_device_internal`); recusa plist com chave de conta. Depois
  de cada idioma o workflow prova no plist que o funil ficou intacto e que não surgiu `uid`/`token`.
- Portão no próprio run: 4 PNGs por idioma, 1290x2796, `hasAlpha: no`, md5 distintos e varredura OK, com
  `capturas-loja.md` no resumo do job. Artefato `ios-capturas-loja-<run>` (só PNGs e o `.md`, 30 dias) e diagnóstico
  separado `ios-capturas-loja-diag-<run>` (7 dias).

### Alterado
- `ios-qa.yml`: grupo de concorrência próprio para `capturas-loja` (disparar o modo não cancela um ensaio em
  andamento) e limite de 90 min só neste modo. Os modos `qa`, `capturas-iap` e `ensaio-revisao` seguem iguais; o
  título do run ("QA iOS (capturas-loja)") não confunde o portão do `ios-release.yml`.

## [0.50.0] — 2026-12-04 · Opção "Música na batalha" nos Ajustes (#170)

App 0.50.0 (versionCode 155). Refs #170. **Sem dependência nova, sem mudança no servidor.**

### Adicionado
- **#170:** em Ajustes, abaixo de "Trilha sonora", a escolha **Música na batalha**: **Combate** (padrão, trilha
  própria da partida e variante intensa no último navio, como antes) ou **Tema do menu** (a faixa do deque continua
  no posicionamento e na batalha sem recomeçar, sem variante intensa, no volume contido do combate; as ondas seguem
  por baixo). Com a trilha desligada, a escolha fica esmaecida e nada toca. Textos PT/EN/ES.
- Preferência só no aparelho (`music_battle`, `Profile.battleMusicIsTheme`), mantida ao sair da conta.
- `MusicPlayer.play(track, quiet)` (Android e iOS): o volume é aplicado antes do retorno antecipado, então a faixa
  que já toca muda de volume sem recomeçar. A escolha de faixa saiu do `App.kt` para `musicFor` (função pura).
- `BattleMusicTest` (8 casos), caso SET-18 no `QA_TEST_PLAN`, Novidades `RN_V0500`.

## [0.49.8] — 2026-12-03 · Cartão Carreira do relatório sem textos colados (#191)

App 0.49.8 (versionCode 154). Refs #191. **Sem dependência nova, sem mudança no servidor.**

### Corrigido
- **#191:** no relatório da partida (solo e online/bot), o ganho de XP e o "falta para a próxima patente" saíam
  colados ("+173 NESTA PARTIDAFALTAM…"). As duas linhas do cartão Carreira (essa e a de patente x total de XP)
  ficam lado a lado só quando cabem com 12 dp de vão; senão o segundo texto desce inteiro (`CareerLine`).
- `CareerPanelLayoutTest` (trava no fonte, sem biblioteca nova) e caso IA-09 no `QA_TEST_PLAN`.

## [0.49.7] — 2026-12-02 · Rótulo "Sua frota" contra o bot e ensaio iOS do Passe (#189, #167)

App 0.49.7 (versionCode 153). Refs #189, #167. **Sem dependência nova, sem mudança no servidor.** Um commit por item.

### Corrigido
- **#189:** no relatório contra o adversário virtual o rótulo da frota do jogador local saía "YOU'S FLEET" (EN),
  "Frota de Você" (PT) e "Flota de Tú" (ES). Chave própria `RESULT_FLEET_YOURS` ("Sua frota" / "Your fleet" /
  "Tu flota") e `Match.fleetLabel(side)`; `RESULT_FLEET_OF` fica só para apelido (adversário do bot, online, sala de
  amigo, mesmo aparelho e rede local não mudam). Os outros usos de `sideName` com `K.YOU` foram conferidos: só o
  rótulo de frota concordava com "de/'s". `FleetLabelTest` cobre PT, EN e ES.
- **#167:** `ReviewRehearsalUITests.swift` (ensaio de revisão da Apple, `season_join_cta`): o CTA do Passe com saldo
  espera até 30 s e, se falhar, a mensagem diz qual popup apareceu. Só teste de interface iOS; nada muda no app.
  O ensaio **não foi disparado**: precisa do OK do John.

## [0.49.6] — 2026-12-01 · Carta da batalha: cada frota no próprio tabuleiro (#188)

App 0.49.6 (versionCode 152). Refs #188. **Sem dependência nova, sem mudança no servidor.**

### Mudado
- **#188:** a seção Carta da batalha do resultado (online, bot, mesmo aparelho e rede local) deixa de sobrepor as duas
  frotas num mapa só: um tabuleiro por frota, a de quem está no aparelho primeiro, cada um com "Frota de <apelido>" na
  cor do comandante (texto que já existia nas três línguas). No da própria frota, os tiros recebidos; no do adversário,
  os tiros dados; navio afundado esmaece só no tabuleiro do dono. Lado a lado quando cada célula fica com 16 dp ou mais
  (vão de 12 dp; a partir de ~372 dp de tela), senão empilhados; nunca rolagem lateral. A legenda de quadradinhos saiu.
  Contra a IA continua sem carta.
- `ui/ResultLayout.kt`: `chartSideBySide` e `chartSides` (regra pura, `ResultLayoutTest`). `BoardView` perdeu
  `overlay`/`overlayTint` (sem outro chamador). `MatchTest` trava que acerto e água de cada tabuleiro batem com o
  comparativo (marcas de radar/sonar não contam).
- README (relatório online), `docs/DESIGN_SYSTEM.md` e `docs/QA_TEST_PLAN.md` (LOC-03, ON-31 a ON-34, BOT-36, BIG-13, IA-08).

---

## [0.49.5] — 2026-11-30 · Contadores anônimos da abertura, fichas EN/ES e .p8 fora do repositório (#186, #126)

App 0.49.5 (versionCode 151). Refs #186, #126. **Sem dependência nova.** Um commit por item.

### Adicionado
- **#186 (banco):** `supabase/funnel_open.sql` (migração `funnel_open`, aplicada pelo Release **antes** do app): o catálogo do
  funil (#137) ganha `first_open/app`, `welcome_guest/welcome`, `welcome_login/welcome`, `login_ok/{welcome,guest}` e
  `guest_first_match_done/{ai,local,lan}`; RPC `log_funnel_open(p_event, p_origin, p_platform, p_interno, p_backlog)`
  (`security definer`, execute para anon e authenticated, só esses pares, teto diário por dia/evento/plataforma em
  `app_config.funnel_open_daily_cap` = 500, erro engolido, devolve o `interno` efetivo). `interno` = `p_interno` ou conta da sessão de
  teste/interna; no `login_ok` de conta de teste/interna o servidor move 1 de cada item do backlog (`evento/origem@dia`, até 5, últimos
  30 dias, `n` nunca negativo) para `interno = true`. Mesma tabela e views da #137: sem tabela nova, sem `user_id`, aparelho, hora ou
  texto. Ensaio: `supabase/tests/funnel_open_ensaio.sql` (todos os itens ok, rollback conferido).
- **#186 (app):** `data/Funnel.kt` (`OpenSlot`, `OpenEvent`, regra pura `OpenFunnel`), `CloudApi.logFunnelOpen` (Android e iOS; sem
  sessão vai com a chave pública), marcas da instalação em `ProfileKeys.KEEP_INTS` (`funnel_open_*`, `funnel_device_internal`).
  Envio em `afterSplash` (1ª abertura), nos dois botões da boas-vindas (só a 1ª escolha), no login que deu certo (e-mail, conta nova,
  Google, Apple) e no fim da 1ª partida do convidado (IA, 2 no aparelho, rede local). Cada evento conta 1 vez por instalação; sem rede
  fica pendente e sai na próxima abertura ou no próximo fim de partida. Instalação antiga (com login, boas-vindas feita ou carreira) e
  aparelho do Test Lab não enviam. Teste: `OpenFunnelTest`.
- **#126:** `assets/store/listing-en-US.txt` e `assets/store/listing-es-419.txt` com o texto final aprovado pelo John em 30/11 (Google
  Play en-US/es-419 e App Store en-US/es-MX), no formato de `listing-pt-BR.txt`. Nada foi enviado às lojas: capturas (QA) e envio
  (Release) seguem.

### Alterado
- `site/privacy.html` (pt, en, es): a linha "Contadores de uso" cita os contadores da abertura, também para quem joga sem conta, com a
  data (30/11/2026), aprovada pelo John.
- `.gitignore`: `*.p8` e `assets/store/appleStore/*.p8` (a chave da API da Apple nunca vai ao repositório).

---

## [Sem versão do app] — 2026-11-30 · Medição: flag do iPhone e consulta de resíduos (#187)

Só documentação e ferramentas; **sem versão do app, sem migração, sem dependência** (commit `[skip ci]`). Refs #187.

### Alterado
- `docs/medicao-semanal.sql` e `tools/medicao-semanal.sh`: a medição passa a imprimir também `real_billing_ios_enabled`
  (iPhone) ao lado de `real_billing_enabled` (Android), "lidas do banco no momento da consulta". O valor `true` da
  Android que a #187 estranhou não era erro do script: a flag foi para `true` em 15/11 (#93) e os comentários da #96
  que diziam `false` são de 14/11.

### Adicionado
- `docs/medicao-residuos.sql` (só leitura, só totais): débitos do razão de contas reais por `reason`, `reason` fora do
  vocabulário de `supabase/` e contas reais com versão acima da publicada em `app_releases`, por plataforma.
- `docs/MEDICAO_SEMANAL.md`: passos novos (consulta de resíduos e leitura das duas flags).

---

## [0.49.4] — 2026-11-30 · Texto "2x Tiro" no modo Tático e purge do push_outbox (#183, #185)

App 0.49.4 (versionCode 150). Refs #183, #185. **Sem dependência nova.** Um commit por item.

### Alterado
- **#183 (texto):** `MODE_PICK_TACTICAL_BODY` (`i18n/Strings.kt`) cita "2x Tiro" (PT e ES) e "2x Shot" (EN), o mesmo rótulo do
  botão da barra "Habilidades táticas" (`ABILITY_DOUBLE`), no lugar de "barragem dupla" / "double barrage" / "doble andanada".
  O aviso `ABILITY_DOUBLE_FULL` fica como está.

### Banco
- **#185:** `purge_push_outbox()` em `supabase/push.sql` (só service role, rodada diária da esteira, passo 0) apaga os avisos
  de `push_outbox` com mais de 30 dias, **com ou sem `sent_at`** (linha que a Edge nunca recebeu também sai). Função nova,
  sem impacto no app. Ensaio com rollback: `supabase/tests/push_outbox_purge_ensaio.sql`. Migração `purge_push_outbox`
  com o mesmo conteúdo, aplicada pelo Release/Tech Lead depois do APROVADO.
- `site/privacy.html` (pt, en, es): a linha do token de push separa os prazos (token enquanto a conta existir; avisos
  enviados 30 dias) e ganha entrada no histórico de alterações.

### Documentação
- `HISTORY.md` (duas decisões), `README.md` (retenção do `push_outbox`), `.claude/skills/esteira/SKILL.md` (passo 0).

---

## Site — 2026-11-30 · Privacidade: push e compras no iPhone, avisos da partida por turnos (#184)

Sem App x.y.z (`[skip ci]`, sem subir versão): só `site/`. Refs #184. Sem mudar regra de retenção.

### Corrigido
- `site/privacy.html` (pt, en, es): tabela por plataforma diz que o iPhone recebe push (APNs, desde a 0.43.0, incluindo o convite
  diário para jogar e os avisos gerais; o aviso de nova versão não vai para o iPhone, e o
  lembrete diário segue local) e tem compra de dobrões pela App Store; a linha
  de push do Android cita o convite diário, os avisos gerais e os avisos da partida por turnos (#140).
- Linha "Token de push" vale para Android (FCM) e iPhone (APNs) e inclui os avisos guardados na fila (`push_outbox`:
  tipo, título, texto e data, apagados junto com a conta); os avisos `async_*` levam o nome de guerra do amigo.
- Linha de compras cobre Google Play e App Store (código da transação, ambiente, reembolso e diferença não coberta,
  identificador interno da conta passado à Apple como `appAccountToken`).
- "Quem recebe os dados" ganha a Apple (APNs e App Store); transferência internacional cita a Apple, também nos acordos
  de tratamento de dados.
- Entrada de 30/11/2026 no histórico de alterações da página e "Última atualização" nas três línguas.

---

## [0.49.3] — 2026-11-29 · Link do convite abre o app no iPhone (#140)

App 0.49.3 (versionCode 149). Refs #140. **Sem dependência nova, sem texto novo.** A capacidade Associated Domains foi
ligada no App ID `br.com.navalbattle` em 29/11; o perfil é gerado na hora pela assinatura automática (chave da API).

### Alterado
- **iPhone:** `iosApp.entitlements` ganha `com.apple.developer.associated-domains` com `applinks:johncoelho.github.io`;
  o link `https://johncoelho.github.io/naval-battle/j/?c=CODIGO8` abre o app direto (Universal Link).
- **CI (`ios-release`):** `REQUIRED_ENTITLEMENTS` exige também `com.apple.developer.associated-domains`; sem ela no `.ipa`
  assinado, nada vai à Apple.
- **Banco (só arquivo):** semente de `async_min_version` em `supabase/async.sql` alinhada ao valor real, `0.49.1`.

### Documentação
- `docs/QA_TEST_PLAN.md`: ASYNC-23 roda na 0.49.3; pendência (2) para ligar `async_enabled` vira "ASYNC-23 verde".
  README e MEMORY atualizados.

---

## [0.49.2] — 2026-11-29 · Replay da mira da IA à vista no resultado (#139)

App 0.49.2 (versionCode 148). Refs #139. **Sem dependência nova, sem texto novo** (os `BOT_REPLAY_*` e `BOT_BADGE` já
existiam em PT/EN/ES). O QA da 0.48.8 não achou o replay porque ele era o último bloco da coluna rolável, depois de
ranking, milhas e relatório de carreira; o código já gravava os tiros da IA.

### Alterado
- **Resultado da partida contra o adversário virtual:** o "Ver replay da mira" fica logo abaixo da carta da batalha
  (nova seção `ResultSection.REPLAY` em `ui/ResultLayout.kt`), sem rolar até o fim. Só online/bot, nunca em local ou solo.
- **Partida rápida e revanche:** montadas por `BotReplay.newBotMatch` (uma fábrica só), para o teste exercitar a mesma
  rota do app.

### Testes
- `BotReplayTest`: partida pela fábrica grava `aiShotLog.size == enemyShots > 0` e oferece o painel; revanche também;
  abandono do adversário e treino sem persona não oferecem. `ResultLayoutTest`: REPLAY só com `replay = true` e só online.

### Documentação
- `docs/DESIGN_SYSTEM.md` registra o selo e o replay (sem token nem componente novo); `docs/design-system/PENDENCIAS.md`
  anota que o artefato Claude Design precisa dos dois.

---

## [0.49.1] — 2026-11-29 · Partida por turnos com amigo: avisos e rodada diária (#140, entrega 3)

App 0.49.1 (versionCode 147). Refs #140. **Sem dependência nova. Nada aparece para o jogador comum:** tudo segue atrás
de `async_enabled = 'false'`. **Ordem antes do push:** ensaio `supabase/tests/async_push_ensaio.sql` verde (colado
depois de `async.sql`), migração `async_push` (o `supabase/async.sql` inteiro, idempotente; sobe `async_min_version`
para 0.49.1) e deploy da Edge `push`. **iPhone:** a entitlement de Associated Domains continua fora (o App ID ainda não
tem a capacidade); ASYNC-23 segue pendente.

### Adicionado
- **Avisos da partida por turnos** (`supabase/async.sql`), pela fila de sempre (`push_outbox` + Edge `push`), em
  português: "Desafio aceito" (`async_joined`, para quem criou), "Sua vez" (`async_turn`, quando o outro erra; no máximo
  1 a cada 30 min por partida e destinatário), "Partida encerrada" (`async_finished`, para quem perdeu a frota ou venceu
  por desistência; `async_expired`, para quem esperava o prazo do outro), "Desafio expirado" (`async_expired`, convite
  sem resposta) e "Prazo acabando" (`async_reminder`, 24 h antes do fim do prazo, pela rodada diária). Funções internas
  `async_notify`, `async_queue_push` e `push_user_tokens` (só a Edge lê); chave nova `async_remind_hours` = 24.
- **Edge `push`:** linha com `user_id` e `min_version` vai só aos aparelhos daquela conta com a versão mínima
  (`push_user_tokens`, mesma regra do aviso segmentado da #117).
- **App:** `screenForPushKind` leva os cinco avisos à lista "Partidas por turnos" (menos no meio do posicionamento ou
  da batalha por turnos); com o app aberto o aviso relê a lista, o selo e a batalha. `PushKindTest` e
  `AsyncParityTest` (kinds do SQL iguais aos do app).
- **Rodada diária:** `async_expire_due()` (vence, avisa e lembra) e `purge_async()` no passo 0 da skill `esteira` e do
  `docs/ESTEIRA.md`.
- **QA:** ASYNC-05 e ASYNC-07 detalhados, ASYNC-26 a ASYNC-30 e a lista de pendências para ligar `'true'`
  (certificado v3.2 no `assetlinks.json`, Associated Domains, Segurança dos dados da Play e rótulo da App Store).

## [0.49.0] — 2026-11-28 · Partida por turnos com amigo: links e telas (#140, entrega 2)

App 0.49.0 (versionCode 146). Refs #140. **Sem dependência nova. Nada aparece para o jogador comum:** tudo atrás de
`async_enabled` (segue `'false'`) e de `async_min_version` (0.49.0). **Banco antes do push:** migração `async_status`
(só o bloco da função `async_status` de `supabase/async.sql`), com o ensaio `supabase/tests/async_status_ensaio.sql`
verde; sem ela o app só esconde o recurso. **iPhone sem Universal Link nesta versão:** a entitlement de Associated
Domains volta na entrega 3, depois de a capacidade ser ligada no App ID `br.com.navalbattle` (junto com
`REQUIRED_ENTITLEMENTS` no `ios-release`); até lá o link abre a página `j/` e o "Abrir no app" (`navalbattle://`).

### Adicionado
- **Telas (commonMain, design system):** em Online, "Desafiar amigo por link" (posiciona a frota antes, na tela de
  posicionamento de sempre, e abre "Convite pronto" com o código e Compartilhar link) e "Partidas por turnos" (sua vez,
  vez do amigo, aguardando o convidado, encerradas nos últimos 7 dias, prazo restante e campo "Tenho um código de
  partida"); popup "Fulano te desafiou (Clássico)" com Aceitar e Agora não, e os avisos de cada recusa (indisponível,
  entrar na conta, atualizar, código errado, já tem adversário, venceu, bloqueado, limite); batalha por turnos com o mar do
  adversário e a sua frota (`BoardView`), "Sua vez" / "Acertou! Atire de novo" / "Vez de Fulano", Desistir com
  confirmação, Cancelar convite e a frota do adversário revelada no fim. Selo "Sua vez em N partida(s) por turnos" no
  botão Jogar online do deque. Textos em pt/en/es.
- **`AsyncPlay`** (estado e RPCs) e **`AsyncCodec`** (leitura das respostas e da data do Postgres, comum aos dois
  aparelhos); **`CloudApi.rpcRows`**, uma chamada genérica de RPC que devolve linhas (Android `org.json`, iPhone
  `NSJSONSerialization`), para a interpretação não ficar duplicada.
- **Links:** `DeepLinkInbox` (mesmo padrão do `PushInbox`). Android: `intent-filter` com `autoVerify` para
  `https://johncoelho.github.io/naval-battle/j` e outro para `navalbattle://j`; a `MainActivity` entrega o endereço na
  abertura e no `onNewIntent`. iPhone: esquema `navalbattle` no `Info.plist` e `.onOpenURL` /
  `.onContinueUserActivity` no `iOSApp.swift` (já prontos para o Universal Link da entrega 3). Sem conta, o código espera o login e o
  desafio abre sozinho depois.
- **Site:** `site/j/index.html` lê `?c=`, mostra o código, tenta o `intent://` no Android (com volta para a Play) e
  "Abrir no app" no iPhone; botões das lojas; pt/en/es pelo idioma do navegador; prévia fixa para o WhatsApp; sem cookie
  nem armazenamento. Política de privacidade (pt/en/es): linha da partida por turnos (30 dias depois do fim).
- **Repo `johncoelho/johncoelho.github.io`:** `.nojekyll`, `.well-known/assetlinks.json` (chave de assinatura do app
  da Play e chave de depuração do `-PqaSign`) e `.well-known/apple-app-site-association`
  (`G25AHMZJ7Y.br.com.navalbattle`, caminho `/naval-battle/j/*`).
- **Banco:** `async_status(p_app_version)` em `supabase/async.sql` (liberação para a conta e a versão, sem gravar nada).
- **Testes:** `AsyncCodecTest` (data ISO, liberação, criar/prévia/entrar, tiro, estado, lista, frota revelada, caixa do
  link) e `AsyncScreensTest` (Voltar do sistema, texto do fim, aviso de cada recusa).
- **Docs:** HISTORY (decisões da entrega 2 e do John em 28/11), QA_TEST_PLAN (ASYNC-16 a ASYNC-25; ASYNC-23 fica para a entrega 3), README, MEMORY e
  notas da Play.

---

## [0.48.9] — 2026-11-28 · Partida por turnos com amigo: banco e regras (#140, entrega 1)

App 0.48.9 (versionCode 145). Refs #140. **Sem dependência nova e sem mudança visível no jogo.** **Banco:** a migração
`async_matches` (mesmo conteúdo de `supabase/async.sql`) só é aplicada com o OK do John, depois do ensaio
`supabase/tests/async_ensaio.sql` verde, e antes do push (repositório e banco não divergem). O app 0.48.9 não chama as
RPCs novas.

### Adicionado
- **Banco (`supabase/async.sql`):** tabelas `async_matches`, `async_fleets` (RLS sem política e sem grant: a frota do adversário nunca desce ao aparelho durante a partida), `async_shots` e `async_tries`, separadas de `online_matches`; RPCs `async_create`, `async_preview`, `async_join`, `async_fire`, `async_state`, `async_list`, `async_resign`, `async_cancel` e `async_reveal`; `async_expire_due()` e `purge_async()` para a rodada diária. Código de 8 caracteres sem 0/O/1/I, frota validada no servidor, quem entra atira primeiro, acerto joga de novo e erro passa a vez, 72 h por jogada, reenvio idempotente pelo número do tiro, bloqueio e suspensão respeitados, limites de desafios abertos, partidas ativas e códigos errados por dia. Interruptor `async_enabled` nasce `'false'`; `async_min_version` = 0.49.0. Casual: sem dobrões, milhas, Elo, diário ou semanal. Push fica para a entrega 3.
- **Regras puras (`game/AsyncRules.kt`):** estados, motivos e respostas do servidor, forma do código, `AsyncLink` (só `https://johncoelho.github.io/naval-battle/j/?c=` e `navalbattle://j?c=`), validação da frota pelo `Board`, resolução do tiro, vez, prazo pelo relógio do servidor e marcas do tabuleiro.
- **Testes:** `AsyncRulesTest` (a mesma sequência de tiros do ensaio pelo `Match` e pelas regras novas dá os mesmos resultados e a mesma vez; partida inteira até 17 acertos; link; código; prazo) e `AsyncParityTest` (JVM: tamanhos dos navios, alfabeto, tamanho do código, estados, motivos, prazo e respostas iguais ao SQL).
- **Docs:** decisões do John de 25/11 no HISTORY, seção 11f (ASYNC-01 a ASYNC-15) no QA_TEST_PLAN, back-end no README.

---

## [0.48.8] — 2026-11-25 · Correção do teste do replay no iPhone (#139)

App 0.48.8 (versionCode 144). Refs #139. **Sem dependência nova, sem mudança no banco e sem mudança de jogo.**

### Corrigido
- `BotReplayTest.boardAtAplicaSoOsPrimeirosTirosEPreservaAFrota` falhava só no simulador iOS (CI da 0.48.7). Causa provável, ainda não confirmada no iOS: o teste comparava um `Set` com `marks.keys` do `SnapshotStateMap`, cuja visão de chaves provavelmente não tem `equals` de conjunto no Kotlin/Native; agora compara `marks.keys.toSet()`. A asserção é a mesma, o código do app não mudou. A confirmação vem do CI iOS da 0.48.8.

---

## [0.48.7] — 2026-11-25 · Selo "Adversário virtual" e replay da mira da IA (#139)

App 0.48.7 (versionCode 143). Refs #139. **Sem dependência nova, sem mudança no banco.** Item 5 do plano #132, aprovado pelo John em 22/11; a #119 (nome do bot igual na batalha e no resultado) já estava na `main` desde a 0.45.3.

### Adicionado
- **Selo "Adversário virtual" (#139):** contra o bot, a tela de resultado mostra um selo discreto abaixo da chamada de vitória/derrota e no placar da partida (coluna do bot, ao lado do nome, o mesmo da batalha). Decisão do John (22/11): **só no resultado e na classificação**; o popup "Adversário encontrado" não ganha o selo. "Classificação" = resultado + placar local da partida (decisão do PO em 25/11); o bot nunca vai ao ranking do servidor. Contra humano, treino com a IA sem persona e partida local, nenhum selo. PT/EN/ES.
- **Replay da mira (#139):** no resultado contra o bot, o botão "Ver replay da mira" mostra os tiros da IA em ordem sobre a frota do jogador (toca sozinho, um tiro a cada 450 ms; anterior, próximo, rever e fechar). Usa só os tiros já guardados na partida (`Match.aiShotLog`), sem mexer na IA, na dificuldade nem nos pontos. Não é oferecido em partida abandonada, por ausência ou em andamento. Texto sem afirmar o que a IA "enxerga".
- **Testes:** `BotReplayTest` (selo só contra o bot, log em ordem e coerente com o tabuleiro, replay só no fim e sem abandono, tabuleiro por passo e que a mira da IA, com as mesmas marcas, não muda conforme a frota do jogador).

## [Servidor] — 2026-11-24 · Coluna `app_releases.android_prod` (#178)

Refs #178. **Sem versão do app, sem dependência nova**; não mexe em `composeApp/`, `iosApp/` nem `gradle/` (commit com `[skip ci]`).

- **Banco:** `app_releases.android_prod boolean not null default false` (`supabase/releases.sql` e migração `app_releases_android_prod`, mesmo conteúdo), com backfill `version_code = 128` → `true`. Fica `true` só quando a versão chega a 100% na produção da Play; `android_live` segue = publicada na Alpha + aviso de versão. Aditiva: o app lê `app_releases` com `select` explícito e nenhum cliente enxerga a coluna; o gatilho `push_on_release` não olha para ela.
- **Ensaio:** `supabase/tests/app_releases_android_prod_ensaio.sql` (bloco que desfaz): coluna boolean not null default false, 128 = true e as demais false, insert sem a coluna cai em false, gatilho não dispara por `android_prod`.
- **Esteira:** o Release marca `android_prod = true` (só a versão, `where version_code = N`) depois do `advance` 100%; atualizados a skill `play-store-release`, `.claude/agents/release.md` e `docs/ESTEIRA.md`.

## [0.48.6] — 2026-11-24 · Bandeira de nacionalidade no perfil e a sequência de tiros na tela da Batalha do Dia (#124, #138, #160)

App 0.48.6 (versionCode 142). Refs #124, #138 e #160. **Sem dependência nova.** **Banco antes do app:** aplicar `supabase/country.sql` (migração `profiles_country_code`) e rodar o ensaio `supabase/tests/country_ensaio.sql` ANTES do push: o app novo manda `country_code` no upsert da carreira e, sem a coluna, o PostgREST recusaria o upsert inteiro.

### Corrigido
- **Sessão vencida no online (#160):** com o refresh token recusado (senha trocada, saída em outro aparelho, conta recriada), criar sala de amigo, partida rápida e entrar por código mostravam "Sem ligação" e o Placar abria vazio, sem saída. Agora `OnlineLink` usa `withSession` (renova e repete) nos três caminhos e repassa o `expired` no novo `LinkState.AUTH_EXPIRED`; um único `onSessionExpired()` fecha o link, para o `botWatch` e abre o Perfil com o aviso `K.AUTH_EXPIRED` (sem texto novo; a conta fica no aparelho). `authed()` (Placar e demais chamadas) leva ao mesmo aviso, uma vez só por refresh token (`SessionExpiryGate`, sem laço de login) e sem tirar o jogador de partida; falha de rede no refresh continua `FAILED`. O `OnlineLink` passou a receber a interface `OnlineRoomApi` (adaptador `CloudRoomApi`) para o teste usar um Cloud falso. Teste `OnlineLinkAuthTest` (7 casos). Sem servidor, banco nem dependência nova.

### Adicionado
- **Bandeira de nacionalidade no perfil (#124):** campo "Nacionalidade" no Perfil com lista fechada de 77 países e busca, "Prefiro não mostrar" primeiro e como padrão; sugere o país pela região do idioma do aparelho e só grava quando o jogador confirma (nunca pelo IP). Bandeira em emoji do sistema no "Adversário encontrado" (confronto "🇧🇷 x 🇦🇷", jogador deste aparelho primeiro), no placar e no adversário virtual (persona com bandeira coerente com o nome, parte sem). Sem bandeira, a tela fica igual à de antes. Servidor: `profiles.country_code`, lista `country_codes()`, gatilho que ignora código inválido sem erro e `opponent_profile`, `leaderboard_overall` e `leaderboard_season` com `country_code` no fim (o app antigo lê por nome). `game/Countries.kt`, `ui/CountryPicker.kt`, `CountriesTest` e `CountryParityTest`. Linha nova em `site/privacy.html` (pt, en, es), texto aprovado pelo John em 24/11. Código da branch `esteira/issue-124-bandeira`, rebaseado sobre a 0.48.5.
- **Batalha do Dia (#138):** a tela de resultado mostra a sequência de tiros em emoji (um por tiro, na ordem, 10 por linha, sem coordenada nem grade posicional), a mesma do texto compartilhado desde a 0.48.4 (`DailyBattle.emojiLines`). Registro antigo, sem sequência: nada aparece. Teste em `DailyBattleTest`, caso BDD-06d.

### Alterado
- Versão 0.48.6 (142) no Android e no iPhone; notas da Play; `RN_V0480` (Novidades) ganhou a bandeira no Perfil.
- **#112 (bot com espera curta e "Adversário encontrado"):** sem mudança de código neste lote; a correção está no app desde a 0.45.1 (`BotRules.waitMillis` sorteia 3 a 6 s; `OpponentFoundPopup` usa `botOpponentProfile`), falta só a validação do QA no aparelho (BOT-18, BOT-32).

## [0.48.5] — 2026-11-24 · Resultado da Batalha do Dia com o link da Play (#174)

App 0.48.5 (versionCode 141). Refs #174, #128 e #177. **Sem dependência nova.** Sem servidor, banco nem `app_config`; compatível com o app antigo (só texto local).

- **#174, link no compartilhamento (Android):** o texto do resultado da Batalha do Dia termina com o link da ficha da Play, depois de uma linha em branco, em todos os casos (inclusive registro antigo sem sequência). O `referrer` leva `utm_source=batalha_do_dia`, `utm_medium=organic` e `utm_campaign=batalha_do_dia`, codificados, para o Play Console mostrar as instalações vindas desse compartilhamento. `DailyBattle.shareText(record, lang, storeLink = "")` e `dailyBattleStoreLink` (`expect/actual` em `data/StoreLink*.kt`, junto do `storeInviteLink`); no iPhone o `actual` devolve vazio (o binário não leva link da Play, Apple 2.3.10) e o placar sai como na 0.48.4. Testes em `DailyBattleTest`.
- **Documentação:** `docs/QA_TEST_PLAN.md` ganha a seção 12g (Batalha do Dia, BDD-01 a BDD-09 e BDD-06b) e o caso BDD-06c; `HISTORY.md` registra as decisões de 23 e 24/11 (cargas táticas, resultado compartilhado, pedidos do marketing) e a do link.
- **#128, privacidade em EN/ES:** conferida, sem mudança no site. `site/privacy.html` já traz pt, en e es com as mesmas 15 seções; as URLs diretas são `privacy.html#en` e `privacy.html#es`. John aprovou a tradução fiel sem revisão jurídica. Só documentação (HISTORY e caso PRIV-01 no `docs/QA_TEST_PLAN.md`): nada de `site/` mudou, então não precisa de `pages.yml`.
- **#177, Novidades no iPhone (Apple 2.2 e 2.3.10):** os textos `RN_V0330` ("loja simulada") e `RN_V0320` ("contas de teste automáticas da revisão do Google") foram reescritos nas 3 línguas, sem "simulada", "teste" nem "Google"; vale também no Android (histórico antigo, sentido igual). `ReleaseNotesTest` ganha a trava contra esses termos.
- **Fora do lote:** #168 (alinhar hook e `factory.yaml` ao Contrato v1) não entrou nesta versão.

## [0.48.4] — 2026-11-24 · Batalha do Dia sem recompensa e com a sequência de tiros para compartilhar (#169)

App 0.48.4 (versionCode 140). Refs #169 (cobre a #138). **Sem dependência nova.** Sem servidor, banco nem `app_config`.

### Corrigido
- **Batalha do Dia não paga nada:** a tela de resultado deixou de chamar `registerMatch` e `recordDailyMatch` nessa partida (`DailyBattle.countsForCareer`). XP, patente, estatísticas de carreira, conquistas, desafio do dia, relatório de carreira e pedido de avaliação ficam de fora. Partidas da Batalha do Dia jogadas até a 0.48.3 continuam contadas (sem retroação).
- **Compartilhar traz a sequência de tiros:** depois do texto de antes (número do dia, resultado e tiros), uma linha em branco e um emoji por tiro na ordem jogada (🌊 erro, 🔥 acerto, 💥 afundado), 10 por linha. Sem coordenada, grade posicional, navio não atingido, link, apelido, e-mail ou id.

### Alterado
- `Match.playerShotLog`: resultado de cada tiro do jogador na ordem (tiro repetido não entra).
- Registro local `day_battle`: `dia:1:tiros:SEQ` (`M`/`H`/`S` por tiro). O registro de 3 partes da 0.48.1 a 0.48.3 continua valendo e compartilha sem a linha de emoji; sequência estragada só some, sem apagar o "já jogou hoje". Voltar para uma versão anterior lê o registro novo como "não jogou hoje" (só em downgrade).
- Testes: `DailyBattleTest` (registro com sequência e antigo, `sequenceOf`, texto com um emoji por tiro em PT/EN/ES sem letra nem número na grade, `countsForCareer`) e `MatchTest` (`playerShotLog`). QA: DAY-04 atualizado, DAY-10 a DAY-12 novos.
- Versão 0.48.4 (140) no Android e no iPhone; notas da Play.

## [0.48.3] — 2026-11-24 · Diário de bordo com Fechar sempre visível e ensaio da revisão corrigido (#118)

App 0.48.3 (versionCode 139). Refs #118. **Sem dependência nova.**

### Corrigido
- **Diário de bordo (`DailyPopup`):** o botão Fechar ficava no fim do cartão rolável; na janela compacta (iPad rodando o app de iPhone, 375x667) ele ficava abaixo da dobra e o revisor da Apple, que abre o Diário sozinho ao sair do Passe, ficava preso (só o toque no véu fecha, e ele é uma faixa de ~36 pt). Agora o conteúdo rola e o Fechar é um rodapé fixo. Sem mudança no Android além disso.

### Alterado
- **Ensaio de revisão (`ReviewRehearsalUITests.swift`):** a loja é reconhecida pelos ids `pack_dobroes_*`; os 4 pacotes são provados logo após o atalho do Passe; o 1º toque de compra e o atalho têm folga para a partida a frio do StoreKit; `limparAvisos` pula a Primeira Missão primeiro, fecha o Diário pelo véu, deixa o check-in por último e tem até 14 voltas.
- Versão 0.48.3 (139) no Android e no iPhone; notas da Play.
- Sem teste de unidade novo: a mudança é de layout (Compose), sem regra pura.

## [0.48.2] — 2026-11-23 · Atalho da loja no Passe do iPhone e ensaio sem falso verde (#118)

App 0.48.2 (versionCode 138). Refs #118. John decidiu em 23/11 seguir com a `main` (0.48.1) como base do iPhone; a branch `esteira/issue-118-0.47.1` não foi mesclada, só estas duas peças foram portadas. **Sem dependência nova.**

### Corrigido
- **Passe sem saldo no iPhone:** o `SeasonResultPopup` consulta `refreshIosSaleGate()` ao abrir um resultado `NoFunds`, para o atalho "Abrir a loja de Dobrões" aparecer mesmo quando a venda ainda não tinha sido consultada.

### Alterado
- **Ensaio de revisão (`ReviewRehearsalUITests.swift`):** toque por coordenada da janela (`tocarElemento`/`tocavel`, mantendo o diagnóstico da #167), passos obrigatórios (`obrigatorios`/`concluidos`), falha do XCUITest vira vermelho no `tearDown`, `fecharPasseForcado`, `retentarAtalho` e `OBRIGATORIOS:` no relatório.
- **`ios-qa.yml`:** a rodada só vale se o relatório traz `OBRIGATORIOS: OK` e `RESULTADO: VERDE`.
- Versão 0.48.2 (138) no Android e no iPhone; notas da Play ganharam o atalho do Passe.
- Sem teste de unidade novo: a mudança é um efeito de Compose sobre `refreshIosSaleGate()`, sem regra pura nova.

## [0.48.1] — 2026-11-22 · Batalha do Dia e duas correções (#165, #166, #138)

App 0.48.1 (versionCode 137). Refs #165, #166, #138. A #124 (bandeira) saiu do lote: espera o OK do John na linha nova da política de privacidade (branch `esteira/issue-124-bandeira`). **Publica junto a 0.47.1 (#118), a 0.47.2 (#131) e a 0.48.0**: as quatro entram na `main` num push só e a Play e o TestFlight recebem só esta (137); 134, 135 e 136 nunca são enviados. **Sem dependência nova.**

### Adicionado
- **Batalha do Dia (#138):** botão no menu com o mesmo mar para todo mundo no dia de Brasília (UTC-3 fixo), contra a IA, no Clássico; vence quem afunda com menos tiros. Uma tentativa por dia (entrar na batalha gasta a vez), gravada só no aparelho; depois o botão mostra o placar e compartilha só número do dia, resultado e tiros (sem grade, link ou dado pessoal). Sem servidor, sem prêmio novo, funciona offline. `game/DailyBattle.kt` (sorteio SplitMix64 próprio) e `DailyBattleTest`. Textos pt/en/es do Marketing (plano #132).

### Alterado
- Versão 0.48.1 (137) no Android e no iPhone; notas da Play cobrem tudo desde a 0.47.0 (Batalha do Dia, idioma do aparelho, Passe, gancho e véus), porque só esta versão chega à loja. `RN_V0480` (tela Novidades) ganhou a Batalha do Dia.

### Corrigido
- **#165** Os véus que ainda usavam `clickable(enabled = false) {}` deixavam o toque atravessar (um `clickable` desligado não consome o toque): saída da partida (`QuitOverlay`), painel do grito de guerra, convite recebido (`InviteBanner`), oferta de partida rápida (`QuickOfferBanner`), as três confirmações do Perfil (apagar carreira, sair sem salvar, "Já joga com Google?") e o véu da vitória na rede local (`VictoryCard`, que não tinha nada) passam a usar o `Modifier.consumeVeilTouch()` da #164. O relatório e o "jogar de novo" da rede local ficam por cima do véu e continuam respondendo.
- **#166** No iPhone, "Compartilhar o jogo" (Ajustes) e o "Chamar um amigo" do gancho sem código de convite chamavam o `shareStoreListing` do iOS, que é vazio: o toque não fazia nada. Regra pura `StoreLink.available(platform)` (só Android tem link de loja por enquanto): sem link, o botão dos Ajustes some e o "Chamar um amigo" só aparece com o código de convite carregado. Android igual.

## [0.48.0] — 2026-11-22 · Funil medido, gancho do fim da 1ª partida, pedido de avaliação e quatro correções (#137, #135, #136, #159, #162, #163, #164)

App 0.48.0 (versionCode 136). Refs #137, #135, #136, #159, #162, #163, #164 (plano de engajamento #132, aprovado pelo John em 22/11: "aprovo o lote 0.48.0 e a linha na política"). **Sem dependência nova.** **Banco: aplicar `supabase/funnel.sql` (migração `funnel_counters`) ANTES de publicar o app** (app novo contra banco sem a migração recebe 404 no RPC e ignora; nada quebra, mas o evento se perde). Sobe depois da 0.47.1 e da 0.47.2 (o `versionCode` se ajusta se a ordem mudar).

### Adicionado
- **Funil de uso, só contadores (#137):** `supabase/funnel.sql` com `funnel_catalog` (vocabulário fechado), `funnel_counters` (dia, evento, origem, plataforma, interno, n; **sem `user_id`, hora, aparelho nem texto**), RPC `log_funnel_event` (só `authenticated`; conta de teste ou interna cai em `interno` na gravação; erro engolido), `purge_funnel()` (365 dias, rodada diária) e três views só `service_role` (`funnel_eventos_semanais`, `funnel_convites_semanais`, `funnel_salas_fim_semanais`; semana de Brasília, célula menor que 5 anulada, sem linha de total; as duas últimas leem `referrals` e `online_matches` e valem para todas as versões, retroativas). Ensaio que desfaz tudo em `supabase/tests/funnel_ensaio.sql`. Cliente: `data/Funnel.kt` (`FunnelAction`, um par evento/origem por entrada, e `Funnel.log` que dispara sem esperar e engole erro), `CloudApi.logFunnelEvent` (Android e iPhone). Eventos: `store_viewed` (`AppState.openStore`, origem pelo chamador), `invite_shared` (cartão de convite, Ajustes e gancho), `first_match_end` (uma vez por aparelho), `hook_*`, `review_requested` e `push_opened` (Android, `kind` do toque).
- **Gancho do fim da 1ª partida contra o adversário virtual (#135):** cartão na tela de resultado com **Desafio de amanhã** (liga o lembrete diário que já existe e pede a permissão na hora, no Android), **Revanche agora** (o mesmo caminho da revanche de sempre) e **Chamar um amigo** (texto e código de convite de sempre, ou o link da loja sem conta). Vitória: Desafio, Revanche, Chamar amigo; derrota: Revanche, Desafio, Chamar amigo. Só quando a carreira tinha 0 partidas concluídas e o aparelho não exibiu o gancho (marca gravada ao exibir); abandono, partida contra humano e aparelho de teste não mostram. **Sem recompensa nova** e sem a palavra "bot" nos textos (pt, en, es). Convidado sem conta perde o desafio e mantém revanche e convite da loja. **No iPhone só Revanche e, com conta, Chamar amigo; nenhum pedido novo de permissão de notificação.** Um popup por vez: o cartão entra em `otherPopupShowing`. `game/FirstMatchHook.kt` (regras puras) + `FirstMatchHookTest`.
- Linha nova de **contadores de uso** em `site/privacy.html` (pt, en, es), com a data da política (22/11/2026) e o histórico de mudanças. Aprovada pelo John.

### Alterado
- **Pedido de avaliação (#136):** a 1ª vez vale com **2 vitórias seguidas OU 3 na carreira** (ou ao subir de patente), sempre com **2 ou mais partidas concluídas** (nunca na 1ª partida, que é do gancho); intervalo de 30 dias e teto de 3 mantidos; derrota zera a sequência (`review_win_streak` no Prefs, do aparelho). **iPhone:** `SKStoreReviewController` (sem biblioteca), **dormente até a App Store**: `StoreReview.supported` só é verdadeiro com o recibo de produção, então no TestFlight nada muda. Conta o pedido feito (`review_requested`).
- `BoardLayout`: no celular em retrato, no modo Tático, o alvo cede altura (piso de 250 dp) para a faixa de habilidades ter os 340 dp (#159).

### Corrigido
- **#159** 4ª habilidade (fumaça) cortada na batalha Tática em celular 1080x2400: o `ABILITY_STRIP_MIN_DP` (340 dp, #66) só valia para tela grande; agora vale também no celular em retrato.
- **#162** Selo ligado/desligado dos Ajustes quebrava em duas linhas em espanhol ("ACTIVA/DO"): o rótulo da esquerda ganhou `weight(1f)` e o selo `maxLines = 1`, `softWrap = false` (todas as linhas de `SettingsToggleRow`).
- **#163** Aviso de nova versão: as novidades de `app_releases` nunca mais caem em português para quem joga em inglês ou espanhol (`UpdatePrompt.releaseNotes`: en e es trocam entre si; sem nenhuma, só a versão). **A parte de dado (`notes_en`/`notes_es` preenchidos em toda linha publicada) é do Release.**
- **#164** O véu escuro de oito popups engolia o toque só no desenho: o toque fora do painel atravessava e acionava a tela de baixo. Novo `Modifier.consumeVeilTouch()` (`LaunchNoticePopup`, boas-vindas, feedback e recompensa de feedback, convite aceito, atualização, procurando adversário e adversário encontrado).

### Testes
- `FunnelTest`, `FirstMatchHookTest`, `ReviewPromptTest` ampliado, `BoardLayoutTest` (celular tático) e `UpdatePromptTest`. QA: FUN-01 a 06, HOOK-01 a 09, REV-01 a 05, SET-16, UPD-13 e 14, BIG-12. O ensaio SQL (`funnel_ensaio.sql`) é do Release rodar antes da migração.

## [0.47.2] — 2026-11-22 · O jogo abre no idioma do aparelho (#131)

App 0.47.2 (versionCode 135). Refs #131 (a #130 foi fechada como duplicada). **Sem dependência nova, sem banco.** Só vale para quem **não tem idioma gravado** (instalação nova ou que nunca trocou o idioma); quem escolheu nos Ajustes ou veio da nuvem com `lang_code` mantém a escolha. Quem nunca trocou o idioma passa a ver o do aparelho; conta antiga na nuvem com `lang_code = "pt"` continua em português ao entrar em aparelho em inglês, porque a nuvem manda (não é regressão). Sobe depois da 0.47.1.

### Corrigido
- Instalação nova abria sempre em português, também para jogador dos EUA e do México. Agora a primeira abertura usa o idioma do aparelho: `pt`, `en` e `es` direto (es-MX, es-419 e es-ES viram espanhol; pt-BR e pt-PT, português); **qualquer outro idioma abre em inglês**. O idioma detectado é gravado na hora, então a detecção nunca sobrescreve uma troca feita depois nos Ajustes.

### Adicionado
- `expect fun deviceLanguage()` (`i18n/DeviceLanguage.kt`): `Locale.getDefault()` no Android, `NSLocale.preferredLanguages` no iPhone. `Lang.fromDevice` e `Lang.initial` (função pura) escolhem o idioma; `Profile` usa só sem `K_LANG` gravado.
- `Info.plist`: `CFBundleLocalizations` (pt, en, es), para declarar os idiomas do jogo à Apple (o código lê o primeiro idioma da lista do usuário, sem filtro).
- `DeviceLanguageTest` (`commonTest`): pt, en, es, es-MX, es-419, es-Latn-MX, fr, zh-Hans-CN, vazio e nulo; idioma gravado manda sobre o aparelho. Casos SET-08 a SET-15 no `docs/QA_TEST_PLAN.md`.

### Fora do escopo
- Notificações push de convite e amizade seguem em português (texto gerado no banco); issue separada.

## [0.47.1] — 2026-11-22 · Em definitivo: Passe com resposta visível, nada de Google Play no binário do iPhone e ensaio de revisão (#118)

App 0.47.1 (versionCode 134). Refs #118. A Apple recusou a 0.47.0 (iPad Air 11" M3, iPadOS 27.2.1) por **2.1(b)** ("Comprar Passe" não respondia) e **2.3.10** (o binário citava Google Play). Causa raiz: só corrigíamos o que a Apple citava e nunca rodávamos o que o revisor roda. **Sem dependência nova, sem banco.** **Muda também no Android** (além do Passe): o aviso da compra de pacote (cancelada, pendente, falha) sai do fim da coluna rolável e fica fixo no pé da Loja; pacote sem preço da loja agora avisa "indisponível" ao toque; `FLEET_GHO_SUB` (pt) "baixa assinatura" virou "quase não aparecem no radar"; a medalha de testador some só no iPhone. Textos de Google Play/beta do Android idênticos (travados por teste). **Swift ainda não rodou no CI: o primeiro ensaio e a primeira varredura estão pendentes** (o `ReviewRehearsalUITests.swift` nunca foi compilado; o limiar de rótulos e as heurísticas se calibram no 1º run).

### Alterado
- **Passe de Temporada (todas as plataformas):** o botão agora é "Entrar com N dobrões" / "Join with N doubloons" / "Entrar con N doblones" (e o upgrade), com a linha "Pago com os dobrões do jogo. Sem cobrança em dinheiro e sem renovação." junto do preço; botão na largura toda; "Entrando…" enquanto cobra. Sai "Comprar passe".
- **Todo toque termina num popup** por cima de tudo e fora da coluna rolável (`SeasonResultPopup`): "Dobrões insuficientes" com "Abrir a loja de Dobrões" (no iPhone só com a venda aberta) e "Agora não"; "Sem conexão" e "Não deu certo" com "Tentar de novo"; confirmação de sucesso. Passe não carregado busca de novo e, se continuar nulo, mostra "Sem conexão". `seasonNotice` (linha no fim do cartão) saiu.
- **Auditoria de todo CTA de compra:** o aviso da compra de pacote (cancelada, pendente, falha) ficava no fim da coluna rolável da aba Dobrões e agora é fixo no pé da Loja; pacote sem preço da loja (cartão apagado) não respondia e agora avisa "indisponível"; sessão ausente no toque vira "não foi possível". Loja (cascos, camuflagens, habilidades) já respondia com o cartão de confirmação e o aviso fixo (`ui/StoreScreen.kt:249` e `:267`), e milhas com o aviso dentro do painel (`ui/MilesPopup.kt:128`).
- **Textos de Google Play, beta e teste fechado fora do `commonMain`:** `expect fun platformGatedText(PlatformGatedKey)` com o texto no `androidMain` e vazio no `iosMain`. Movidos: `LAUNCH_TITLE`, `LAUNCH_BODY_TESTER`, `LAUNCH_BODY_NEW`, `DOUBLOON_CHARGE_NOTICE`, `PREMIO_*`, `BADGE_TESTER*`. A medalha de testador some no iPhone (sem texto). `FLEET_GHO_SUB` (pt): "baixa assinatura" virou "quase não aparecem no radar" porque a lista veta a palavra "assinatura".

### Primeira missão não cobre mais o Passe (achado do ensaio no iPad)
- `GuidedOfferPopup` (a "Primeira missão", COMEÇAR/PULAR) era composto depois do `SeasonPopup`, então aparecia **por cima** do Passe de Temporada em quem nunca jogou (`profile.matches == 0` e `guided_done` só no aparelho, `ProfileKeys.K_GUIDED_DONE`: toda instalação limpa, como a do revisor, cai nela), e o véu dela não consumia o toque. Agora `guidedOfferVisible` (`game/GuidedMatch.kt`, `GuidedOfferVisibleTest`) esconde a missão enquanto o Passe, o fim de temporada, o aviso de ranqueada ou o resultado do Passe estão na tela (ela volta quando fecham), e o véu consome o toque. **Muda também no Android** (mesmo `commonMain`).

### Passe legível na janela de iPhone (375x667) e trava do binário
- `SeasonPopup.kt`: o `Overlay` lê a altura disponível (`BoxWithConstraints`); abaixo de 700 dp (`seasonBannerCompact`, `game/SeasonJoin.kt`, com teste) o `SeasonBanner` usa 120 dp de altura em vez de 16:9 (~211 dp numa janela de 375), para o CTA "Entrar com N dobrões" e a linha "pago com dobrões" aparecerem sem rolar. O CTA **não** foi fixado no rodapé (exigiria reestruturar os ramos premium, joined e free). Tela alta segue 16:9; **muda também no Android**: telefones com altura útil abaixo de 700 dp também ganham o banner compacto do Passe (efeito desejado: o CTA aparece sem rolar). Vale também para o banner do fim de temporada.
- **Trava ligada:** `IOS_SCAN_ENFORCE=true` (variável de repositório, conferida em 22/11; ligada com OK do John no chat em 22/11): a varredura `tools/ios-binary-scan.py` reprova o build do `ios.yml` e do `ios-release.yml` com achado fora da allowlist. Texto em `docs/ESTEIRA.md` e na skill `apple-review`.
- Pendência P3, issue à parte (o Suporte abre): o `LaunchNoticePopup` (só Android) tem o mesmo véu sem consumo de toque que a "Primeira missão" tinha.

### Nomes que vão para o binário (varredura do 1º relatório, #118)
- `AndroidOnlyKey`/`androidOnlyText` viraram `PlatformGatedKey`/`platformGatedText`; `Aviso.SoAndroid` virou `Aviso.PlatformGated`; `DOUBLOON_BETA_CHARGE`, `BADGE_BETA_TESTER` e `_DESC` viraram `DOUBLOON_CHARGE_NOTICE`, `BADGE_TESTER` e `BADGE_TESTER_DESC`; `DobroesStoreStatus.beta` virou `tester` (a chave JSON `"beta"` do servidor não muda); `premioState` perdeu o valor padrão `platform = "android"`; `AdRules` testa `"sdk built for"` (era `"android sdk built for"`). A varredura passou a aprovar só o trecho casado pela allowlist, deduplicar e listar tudo.

### Adicionado
- `game/SeasonJoin.kt` (`SeasonResult`, `seasonJoinPrice`, `seasonJoinPrecheck`, `seasonJoinOutcome`) e `SeasonJoinTest`.
- `tools/ios-forbidden-terms.txt` (lista única, um regex por linha) e `BinaryTextTest` (JVM, lê a lista): nenhuma chave `K`, sem exceção, casa a lista. Substitui o `IosVisibleTextTest`, que isentava as chaves "só Android" e todas as `LAUNCH_*`. `PlatformGatedTextTest` (iPhone vazio, Android preenchido) e `PlatformGatedTextAndroidTest` (o texto do Android não mudou).
- **Varredura do binário** (`tools/ios-binary-scan.py`, `tools/ios-binary-allowlist.txt`): `strings -a` no executável e no `Info.plist`, em `ios.yml` e `ios-release.yml`. Começou em modo relatório (`continue-on-error` enquanto `IOS_SCAN_ENFORCE` não fosse `true`, para nunca quebrar a `main`); **desde 22/11 a trava está ligada**, e achado fora da allowlist reprova o build; `IOS_SCAN_ENFORCE=true` liga o reprovar.
- **Ensaio de revisão** com `-f estado=sem-saldo|com-saldo` (demo preparada por `tools/ios-qa/demo-estado.sql`, rodado a mão; o Passe exige "Dobrões insuficientes" com o atalho que abre a aba Dobrões, ou "Tudo certo"; qualquer outro resultado é falha; milhas só no `sem-saldo`; tela varrida com poucos rótulos é falha) (`ios-qa.yml`, modo `ensaio-revisao`, simulador de iPad; `iosApp/iosAppShots/ReviewRehearsalUITests.swift`): toca os 4 pacotes, o Passe, as milhas e os botões de preço; cada toque exige resposta em até 10 s; varre o texto das telas contra a lista. Saída: PNGs e `ensaio-revisao.md`. Ensaio vermelho = não enviar. Nunca digita; a folha de login do Apple ID nunca é fotografada.
- **Portão no `ios-release.yml`** (`IOS_REVIEW_GATE`: `off`, `warn` padrão, `on`): só envia com ensaio verde no mesmo SHA. **Entra como aviso** e exige os dois ensaios (`sem-saldo` e `com-saldo`) no mesmo SHA; ligar `on` depende do OK do John depois do primeiro ensaio verde.
- Skill `apple-review` (checklist do Release) e `tools/release-check.sh` exigindo a lista, a allowlist, o scan e o `BinaryTextTest`.

## Site — 2026-11-22 · Páginas de destino /baixar/en e /baixar/es (#123, item 10)

Sem App x.y.z (`[skip ci]`, sem subir versão): só `site/`. A Meta não aceita link direto do App Store em campanha de Tráfego, então os anúncios EN/ES vão para estas páginas.

### Adicionado
- `site/baixar/en/index.html` (inglês dos EUA) e `site/baixar/es/index.html` (espanhol neutro latino): mesmo desenho, tokens e botões da `/baixar`; `lang`, `<title>`, descrição e Open Graph por idioma; redirecionam iPhone para a App Store e Android para a Play. Política de privacidade existente linkada no rodapé.
- Origem da campanha: além dos `utm_*`, repassam `src` como referrer da Play; sem `src` na URL, usam `meta-en` / `meta-es`. Sem cookie, sem armazenamento, sem pixel.

### Alterado
- `site/baixar.html`: `canonical` e `hreflang` entre pt-BR, en, es e x-default.

## CI — 2026-11-21 · Capturas com o preço real da Apple (#122)

Sem App x.y.z (`[skip ci]`, sem subir versão): só teste e docs. O ensaio 11 do `ios-qa` mostrou que o `xcodebuild test` não aplica a StoreKit Configuration do plano `iosApp-Shots`: a vitrine veio com $0.99, $1.99, $3.99 e $7.99 (produtos do App Store Connect na loja dos EUA do simulador). Decisão do PM: seguir com o preço real do StoreKit, que é o que a Apple precisa ver.

### Alterado
- `StoreShotsUITests.swift`: o portão exige os 4 pacotes (Bolsa, Baú, Cofre, Tesouro do Almirante) cada um com preço formatado como moeda; falha se a lista vier vazia, sem preço ou com "Tentar de novo". Mantém a barra de "beta", "android", "google play" e "restaurar", as 5 capturas e o 1290x2796.
- Docs: `QA_TEST_PLAN` (IOS-SIM-04), `BUILD.md`, `tools/ios-qa/README.md`, HISTORY e MEMORY.

## [0.47.0] — 2026-11-21 · iPhone: ajustes da compra de dobrões e capturas com o StoreKit Configuration de verdade (#122, fatia da #65)

App 0.47.0 (versionCode 133). Refs #122, #65. **Sem dependência nova** (StoreKit 2 e Edges já aprovados em 18/11). Android: nada visível. Flags desligadas: `real_billing_ios_enabled` não muda; quem liga é o John.

### Adicionado
- `DoubloonStore.kt`: `Modifier.testTag("pack_<id>")` em cada cartão de pacote (alvo estável para o teste de UI). Lista StoreKit vazia no iPhone mostra "Dobrões indisponíveis agora…" **e o botão "Tentar de novo"**, que relê a lista (`loadDobroesStore()`); decisão pura `tentarDeNovoLista(platform, produtos)` em `game/StoreView.kt`. No Android segue só o aviso.
- Novidades: `RN_V0470` (pt, en, es), neutra: sem iPhone, compra, beta nem Android. Notas da Play neutras.
- Testes: `StoreViewTest` (botão só no iPhone com 0 produtos), `StoreKitFlowTest` (lista com 0, 3 e 4 produtos); `IosVisibleTextTest` já varre o texto novo.

### CI / tools (QA iOS, sem tocar o app da loja)
- **Alvo de UI `iosAppShots` dentro de `iosApp.xcodeproj`** (só acréscimos no `project.pbxproj`; o esquema `iosApp` e o archive do `ios-release` não mudam) com esquema compartilhado **`iosApp-Shots`** e plano `iosApp/iosApp-Shots.xctestplan` (pt-BR, região BR, `tools/ios-qa/NavalIAP.storekit` como StoreKit Configuration). O teste usa `XCUIApplication()` sem bundle id para o Xcode injetar a configuração no processo do app (antes ela ficava num projeto à parte e não valia para o app instalado).
- **Portão antes de qualquer captura:** o teste espera na vitrine os 4 pacotes, cada um com o preço do StoreKit (ver "CI — 21/11" acima: o `.storekit` do plano não é aplicado e vale o preço real da Apple); lista vazia ou sem preço falha e despeja a árvore, sem credenciais. Também barra "beta", "android", "google play" e "restaurar" na vitrine.
- `ios-qa.yml` (modo `capturas-iap`): `xcodebuild test -scheme iosApp-Shots -testPlan iosApp-Shots` no simulador, sessão da conta de revisão semeada por `tools/ios-qa/semear-sessao.py` (login pela API, sem digitar), laço único de avisos (FECHAR do Diário, VALEU, AGORA NÃO, ENTENDI, alerta do sistema) trazido da branch `esteira/issue-65-shots`. Sai o bloco de `QA_STOREKIT`/StoreKitTest/rpath e o roteiro `captura-iap.yaml`. `QAStoreKit` do `iOSApp.swift` fica como plano B.
- `NavalIAP.storekit` ganha en-US e es (mesmos IDs).

### Docs
- QA: DOBIOS-28 a 35, IOS-SIM-04 com o portão, DOBIOS-21/22/27 na 0.47.0; `QA_IPHONE.md` (DOBIOS-01 e a nota da #65 estavam velhas); `BUILD.md`, README e HISTORY.

## [Docs/esteira] — 2026-11-21 · PM não executa: tabela de papéis na esteira

Só docs: sem versão do app, sem banco, sem flag, sem workflow. [skip ci].

### Adicionado
- `docs/ESTEIRA.md`: seção "Quem faz o quê (PM não executa)" com papel, o que faz e exemplos; o que o PM faz, o que não faz mesmo sendo pequeno e a única exceção (consulta de estado só leitura).
- Trava técnica: `.claude/settings.json` (hook `PreToolUse`) + `.claude/hooks/pm-guard.py` negam ao agente principal `gh workflow run`, `gh run download`, `git push`, `supabase db query` de escrita (SQL só leitura passa), `functions deploy|secrets|db push|db reset`, `gradlew` e edição em `composeApp/`, `iosApp/`, `supabase/`, `site/`, `.github/` e `tools/`; subagentes livres (`agent_id` no payload), falha aberta, `NB_PM_GUARD=off` desliga.
- `.claude/skills/ciclo-agentico/SKILL.md`: "Mapa de papéis" e a checagem "qual agente faz isso? delegue". `CLAUDE.md` aponta para a tabela.
---

## Banco — 2026-11-20 · Aba Dobrões do iPhone abre por conta para a revisão da Apple (#65, Plano B)

Sem App x.y.z, só `supabase/` e docs (`[skip ci]`, sem subir versão). Refs #65.

### Banco
- `dobroes_store_status().real_ios_enabled` passa a ser `flag real_billing_ios_enabled = 'true'` **OU** (`beta_eligible` **E** `beta_store_on()`). A conta de demonstração da revisão, as contas QA e a do John veem a aba e compram em Sandbox; o público continua sem a aba até o John ligar a flag. Nada muda no app (0.46.0 lê a coluna pelo nome) nem no Android. Arquivo `supabase/dobroes_ios_review.sql` (idempotente, rollback no cabeçalho), espelhado em `dobroes.sql` e `dobroes_ios_status.sql`. Ensaio `tests/dobroes_ios_review_ensaio.sql`.

## CI — 2026-11-20 · Capturas de revisão da compra no simulador do iPhone (#65, #118)

Sem App x.y.z (`[skip ci]`, sem subir versão): o binário da loja não muda. A Apple pede uma captura de revisão por produto (`dobroes_bolsa`, `dobroes_bau`, `dobroes_cofre`, `dobroes_tesouro`) com a compra do app **no iOS**; o John não tem iPhone e gravação do Android ou montagem violaria a 2.3.10. Caminho legítimo: capturas reais do app no simulador do runner macOS.

### Adicionado
- `ios-qa.yml` ganha o input `modo` (`qa` padrão, `capturas-iap`). No modo novo: iPhone 16 Plus (1290x2796, 6,7 pol), pt-BR, barra de status padrão, login com a conta de demonstração (secrets `IOS_REVIEW_EMAIL` e `IOS_REVIEW_PASSWORD`), `tools/ios-qa/captura-iap.yaml` e artefato só com PNGs (sem vídeo, junit nem debug, para não guardar a senha digitada).
- `tools/ios-qa/NavalIAP.storekit`: os 4 produtos com os preços da vitrine (R$ 4,90, 9,90, 24,90, 49,90), lidos por uma sessão do StoreKitTest ligada só quando o build é compilado com `QA_STOREKIT` (`iOSApp.swift`, compilado fora de qualquer build da loja).

---

## Site — 2026-11-20 · Página de download `/baixar` (#120)

Sem App x.y.z, só `site/` (`[skip ci]`, sem subir versão). Novo `site/baixar.html` (`https://johncoelho.github.io/naval-battle/baixar`), destino dos anúncios: iPhone/iPad (user agent iOS) vai direto para a App Store; Android vai para a Play repassando os `utm_*` da URL como `referrer` codificado (mesmo formato dos anúncios T01/T02); desktop e sem JavaScript veem os dois botões. Página leve (HTML e CSS inline, sem imagem, fonte externa, cookie, pixel nem coleta de dado).

## [0.46.1] — 2026-11-20 · iPhone: binário sem referência a Android nem Google Play (Apple 2.3.10)

App 0.46.1 (versionCode 132). A Apple recusou a 0.45.3 (build 41) por 2.3.10 (metadados imprecisos: "remova referências a Android e Google Play" do binário). O número é 0.46.1 e não 0.45.4 porque a `main` já está na 0.46.0. **Sem dependência nova.**

### Corrigido
- Novidades (0.41.0, 0.39.0, 0.27.0), vínculo com Google ("jogue em outros aparelhos") e aviso de compra pendente (o texto geral agora diz "a loja") reescritos sem citar Android nem Google Play, nas três línguas.
- Texto de convite de amigo: no iPhone o link passa a ser o da App Store; o endereço da Play ficou só no Android (`expect val storeInviteLink`, `StoreLink.android.kt` e `StoreLink.ios.kt`), então o binário do iPhone não leva mais `play.google.com`.
- `IosVisibleTextTest` agora também barra "android", "google play", "play store", "play games", `play.google` e "da/na Play" em todo texto que o iPhone pode mostrar; ficam de fora só os textos filtrados por plataforma (Prêmio Beta, aviso de cobrança da Play, aviso de lançamento, medalha de testador).
- Android: nada muda na tela (textos neutros) e o link do convite segue com a origem `convite`.

## [0.46.0] — 2026-11-20 · iPhone: ponte StoreKit 2 e fluxo de compra, vitrine desligada (#65, fatia 2)

App 0.46.0 (versionCode 131). Refs #65. O servidor (fatia 1) já está no ar e desligado. **Sem dependência nova** (StoreKit 2 é do sistema; sem SPM nem pod). A 0.45.3/130 fica reservada ao #119.

### Adicionado
- **`iosApp/iosApp/StoreKitBridge.swift`** (`StoreKitDriver`, ~120 linhas): `Product.products(for:)` (preço local), `purchase(options: [.appAccountToken(uuid)])` com o id da conta, `Transaction.updates` e `Transaction.unfinished`, `finish()` só quando o Kotlin manda. Sem regra de negócio. Registrada no `AppDelegate`; arquivo no `project.pbxproj` à mão (referência, grupo e build phase).
- **Ponte no padrão do `PushBridge`** (`iosMain/StoreKitBridge.kt`): interface `StoreKitNative` (o Swift implementa) e callbacks `onItem`/`onDone`, sem closures; `NativeStoreKitPort` vira `suspend`.
- **Fluxo no `commonMain`** (`data/StoreKitFlow.kt`): `StoreKitFlow` mapeia compra, cancelamento e pendente (Ask to Buy) e guarda o id da transação de cada JWS; `verifyThenSettle` só finaliza com `finish = true` do servidor. `StoreBilling` (iOS) deixa de ser vazio; ganha `settle(token)` (Android: nada).
- **`dobroesVerify` no iPhone** chama a Edge `dobroes-verify-ios` (`signed_transaction`); `DobroesVerifyResult` ganha `finish`.
- `dobroes_store_status()` devolve `real_ios_enabled` (`supabase/dobroes_ios_status.sql`, espelhado em `dobroes.sql`; app antigo ignora, app novo lê ausente como falso). Ensaio `tests/dobroes_ios_status_ensaio.sql`.
- Texto neutro de compra pendente no iPhone (`DOUBLOON_PENDING_IOS`, sem "Google Play"). Novidades da 0.46.0 (`RN_V0460`).

### Segurança da exposição
- **Nada aparece no iPhone por padrão.** A aba Dobrões e qualquer botão de compra só existem com `real_billing_ios_enabled = 'true'` no servidor **e** a ponte StoreKit registrada (`dobroesAisleDisponivel(platform, iosVendaAberta)`, `vitrineIosVisivel`). A loja do iPhone pergunta à `dobroes_store_status` ao abrir. A vitrine beta e o aviso de cobrança da Play (`DOUBLOON_CHARGE_NOTICE`) ficam só no Android. As compras sem finalizar só são repetidas com a venda aberta. Com a flag desligada a 0.46.x se comporta como a 0.45.2.

### Testes
- `StoreKitFlowTest` (7 casos, ponte falsa): compra devolve JWS e passa a conta como `appAccountToken`; cancelado, pendente e falha não viram compra; só finaliza com `finish = true`; `billing_off` e rede fora deixam aberta; transação de sessão anterior é creditada e finalizada; `finish` falho repete. `StoreViewTest` cobre o portão do iPhone. `IosVisibleTextTest` segue verde.
- **Não testado aqui:** o Swift só compila no Mac (CI do iPhone) e a compra só roda em Sandbox/TestFlight (DOBIOS-21 a 24).

---

## [0.45.3] — 2026-11-20 · Bot: partida e resultado protegidos de mensagens atrasadas (#119)

App 0.45.3 (versionCode 130). Só `commonMain`, sem servidor, sem dependência nova. Achado do QA na 0.45.1: nome do adversário diferente entre batalha e resultado, e resultado sem Revanche e Denunciar ou bloquear. Não reproduzido no código: o nome vem sempre de `Match.bot` (imutável) e as duas capturas do QA têm horários diferentes (partidas distintas). Causas plausíveis (não confirmadas) corrigidas: (1) `onLine` aceitava linha de protocolo (ex.: QUIT atrasado da sala fechada) na partida do bot, que virava abandono e `opponentQuit`, trocando o resultado e escondendo Revanche; agora `BotRules.acceptsNetworkLine` ignora; (2) `startBotMatch` podia abrir por cima de uma partida já aberta durante a chamada de rede; agora `openAfterStart` exige nenhuma partida em andamento. Testes de regressão em `BotRulesTest`; caso BOT-17b no QA_TEST_PLAN.

---

## [0.45.2] — 2026-11-20 · iPhone: sem texto de beta e sem aba Dobrões (#118)

App 0.45.2 (versionCode 129). Só `commonMain`, sem servidor, sem dependência nova. A Apple recusou a 0.44.6 (build 33) por **2.2 Beta Testing** e **2.1(b) IAP não encontrado**; diagnóstico do Tech Lead na issue.

### Corrigido
- **P0 (#118), 2.2:** removida a linha "Ranqueada entre amigos liberada no teste fechado" do convite de amigo (`ModePicker`, chave `MODE_PICK_RANKED_BETA` apagada nas três línguas), para todos. O **Prêmio Beta** não aparece no iPhone (`premioState` ganha o parâmetro `platform`; `AppState.premioView` passa `platformName`); no Android segue para os testadores.
- **P0 (#118), 2.1(b):** a aba **Dobrões** da loja não existe no iPhone (`dobroesAisleDisponivel`), até a compra por StoreKit (#65). Não há mais "A compra de dobrões chega em breve". O saldo continua no topo da loja e dos menus, sem botão de compra. `openStore(3)` no iPhone cai em Cascos. Android intocado.

### Testes
- Novidades antigas (`RN_V0280`, `RN_V0330`, `RN_V0390`, `RN_V0410`) reescritas sem "beta", "teste fechado" nem "Google Play", neutras para todos.
- `StoreViewTest`: iPhone nunca vê o Prêmio nem a aba; Android sim. Novo `IosVisibleTextTest`: nenhum texto do app (exceto os exclusivos do Android, o aviso de lançamento, e a medalha Beta Tester; as Novidades entram na varredura) cita "beta", "teste fechado" ou "Google Play".

---

## [Banco e Edge] — 2026-11-19 · Compra de dobrões no iPhone, fatia 1 (servidor), tudo desligado (#65)

Refs #65. Sem versão do app, sem mudança em `composeApp/`, `iosApp/` nem `site/`; `[skip ci]`. John aprovou (18/11) com a stack. **Nada foi aplicado, implantado nem enviado**: migração, Edges e secrets só depois do APROVADO do Tech Lead.

### Adicionado
- **`supabase/dobroes_ios.sql`:** `dobroes_purchases` ganha `store` (`play` por padrão), `environment` e `refunded_at`; `app_config.real_billing_ios_enabled = 'false'`; `apply_dobroes_purchase_ios` (só `service_role`; PK `ios:<transactionId>`; Production `real`, Sandbox só `beta_eligible` + vitrine beta como `test`, senão `sandbox_refused`); `apply_dobroes_refund_ios` (debita até zerar, nunca negativo; diferença em `dobroes_refund_shortfall`). `apply_dobroes_purchase` do Android não foi tocada. Bloco de rollback no próprio arquivo.
- **Edge `dobroes-verify-ios`** (`verify_jwt` ligado): lê só o `transactionId` do JWS, reconsulta a App Store Server API (Production, 404 cai na Sandbox) e devolve `{ status, doubloons, finish }`. A cadeia x5c não é validada (decisão no HISTORY).
- **Edge `apple-iap-notifications`** (`verify_jwt` desligado): `REFUND`/`REVOKE` reconsultam a API e só estornam com `revocationDate` confirmado; `TEST` e demais tipos respondem 200; erro passageiro responde 5xx.
- **`supabase/functions/_shared/appstore.ts`** (lógica pura) e `appstore_test.ts` (15 testes de `deno test`): JWT ES256, leitura do JWS, avaliação da transação, decisão de `finish`, consulta com fetch falso.
- **`supabase/tests/dobroes_ios_ensaio.sql`:** ensaio que desfaz tudo (DOBIOS-10 a 18). **`docs/QA_TEST_PLAN.md`:** DOBIOS-10 a 20.
- Secrets só por nome: `APPLE_IAP_KEY_ID`, `APPLE_IAP_ISSUER_ID`, `APPLE_IAP_KEY_P8`. Documentação em README, BUILD, HISTORY e MEMORY.

---

## [Banco e Edge] — 2026-11-18 · Push segmentado por versão: convite só para 0.45.0+ e aviso "atualize" (#117)

Refs #117. Sem versão do app, sem mudança em `composeApp/`, `iosApp/` nem `site/`; `[skip ci]`. John aprovou no chat (18/11) a Opção A do Tech Lead (sem mudar o app). **Nada foi enviado**; a migração e o deploy da Edge `push` só depois do APROVADO do Tech Lead.

### Adicionado
- **`supabase/push_segment.sql`:** `push_outbox` ganha `min_version`, `max_version_excl` e `platform` (nulos = sem filtro); `push_segment_tokens(min, max_excl, plataforma)` escolhe os tokens pela maior versão da conta em `device_checks` na plataforma do token; `queue_push_segment`; `push_broadcast` ganha os três parâmetros (a chamada de 3 argumentos segue valendo). Versão desconhecida (token sem conta ou conta sem registro): **fora** do convite (`min_version`), **dentro** do "atualize" (`max_version_excl`). Contas robô/Test Lab nunca recebem aviso segmentado.
- **`tools/push-atualize-0451.sql`:** envio único "Atualize o Naval Battle" / "Mais adversários esperando você na partida rápida." (`new_version`, só Android, versão < 0.45.0 ou desconhecida), **não executado**: janela 11h-15h de Brasília, 1 push por dia (não soma ao `daily_invite`), sem repetir em 7 dias.
- **`supabase/tests/push_segment_ensaio.sql`:** ensaio que desfaz tudo; sem enviar. Contagem real em 18/11: convite 1 token Android, atualização 241 (49 robôs/Test Lab excluídos); sem sobreposição.

### Alterado
- **Edge `push`:** linha sem `user_id` com algum filtro lê os tokens de `push_segment_tokens`; erro na seleção não envia nada (`segment error`). Sem filtro, o caminho de sempre.
- **`tools/push-convite-partida-rapida.sql`:** agora `push_broadcast(..., '0.45.0', null, 'android')` (antes ia a todos os tokens); trava de 1 push por dia inclui `quick_match_invite` e `new_version`.

---

## [Site] — 2026-11-18 · Privacidade cita convites para jogar (#117)

Refs #117. Só `site/` e `tools/`; sem versão do app, sem banco, sem flag. [skip ci]. OK explícito do John para mexer na política.

### Alterado
- **`site/privacy.html` (pt/en/es):** a linha de notificações push passa a listar "convites para jogar uma partida rápida"; data de atualização 18/11/2026.

### Adicionado
- **`tools/push-convite-partida-rapida.sql`:** envio único preparado, **não executado** (exige OK do John na hora e a 0.45.1 na produção), com travas de janela 11h-15h, sem duplicar o `daily_invite` do dia e 7 dias entre envios. *(Corrigido na entrada "Push segmentado" abaixo: não vai mais para todos os tokens, só para Android com 0.45.0+ conhecida.)*

---

## [CI] — 2026-11-18 · QA do iPhone no simulador, runner macOS (#116)

Só CI, `tools/` e docs; sem versão do app, sem banco, sem mudança em `composeApp/`, `iosApp/` ou `site/`. [skip ci].

### Adicionado
- **`.github/workflows/ios-qa.yml`** (manual, `macos-15`, `contents: read`, sem segredo): compila o app para o simulador (`-sdk iphonesimulator -arch arm64`), cria e liga o simulador em en-US, instala, roda o roteiro do Maestro (versão fixa 1.41.0) gravando vídeo e sobe prints, vídeo e junit como artefato (`if: always()`, 7 dias).
- **`tools/ios-qa/`:** `vs-ia.yaml` (convidado, vs. IA, Clássico, posicionamento, Confirmar, 1 tiro e resposta da IA; `assertNotVisible` de "Passe o aparelho" em 3 pontos) e `local-controle.yaml` (controle positivo no modo local).
- **Casos IOS-SIM-01 a IOS-SIM-03** em `docs/QA_TEST_PLAN.md` e nota em `docs/QA_IPHONE.md` sobre o que o simulador cobre.

### Alterado
- **README → Especificação técnica, `docs/BUILD.md`, `HISTORY.md` e `MEMORY.md`:** Maestro registrado como ferramenta de CI (fora do app e do build da loja), aprovada pelo John em 18/11. Primeiro ensaio no runner ainda por fazer.

---

## [Processo] — 2026-11-16 · Rotina da medição semanal: tabela, variação e gatilhos (#94)

Refs #94. Só `tools/` e docs: sem versão do app, sem banco, sem flag, sem workflow. [skip ci]. A tarefa agendada continua **não criada** (falta o dia e a hora do John).

### Adicionado
- `tools/medicao-semanal.sh`: roda `docs/medicao-semanal.sql` (só leitura, numa pasta temporária por causa do project-ref) e monta o comentário da semana com a tabela (semana fechada, anterior e variação), a seção **GATILHO** (aviso ao PO) e um marcador com DAU/WAU/MAU e as sequências dos gatilhos de WAU >= 60 (2 semanas) e DAU >= 30 (4 semanas). `--postar` comenta na #86; sem ele só imprime. Só agregados.
- `docs/MEDICAO_SEMANAL.md`: seção "Rotina semanal" descreve o script, o marcador e os gatilhos.

---

## [Loja] — 2026-11-16 · Ficha da Play alinhada à copy aprovada (#87)

Refs #87. Só `assets/store/listing-pt-BR.txt`: sem versão do app, sem banco. [skip ci]. **Não aplica nada na Play Console nem na App Store**: o arquivo é a fonte versionada do texto; quem cola na ficha é o John (login dele).

### Alterado
- Descrição curta (78 caracteres, limite 80) e descrição completa (2537 caracteres, limite 4000) trocadas pela copy aprovada pelo John em 14/11: abre com as habilidades (sonar, barragem dupla, reconhecimento aéreo, fumaça), Tático antes de Clássico, seção "Jogue com amigos" e a frase final sobre anúncios premiados, compras no app e dobrões sem valor em dinheiro. Contagem conferida por script.
- Capturas da ficha registradas na ordem 1-sonar, 2-barragem-dupla, 3-navio-afundado, 4-revanche-v2 (sha256 da 4 no arquivo); a captura 4 antiga não sobe. Os PNG ficam no repositório privado do marketing, não aqui.

### Pendente (não é do time de código)
- John aplica a ficha e as 4 capturas no Play Console; só depois o QA confere pela URL pública e o Release registra data e hora na issue (linha de base de conversão de 13/11, reavaliar em 30 dias). App Store: texto só preparado, sem publicar sem o OK dele.

---

## [0.45.1] — 2026-11-16 · Adversário virtual: sem "Passe o aparelho" (#114)

App 0.45.1 (versionCode 128). Sem servidor, sem dependência nova.

### Corrigido
- **P0 (#114):** na 0.45.0 a partida rápida contra o adversário virtual abria a tela local "Passe o aparelho" (`HandoffScreen`) depois de posicionar a frota: a fase ficava em posicionamento durante a "espera do bot" e o `PlacementScreen` a tratava como o segundo comandante do modo local. Por decisão do John o adversário virtual posiciona "como uma IA normal": `Match.confirmPlacement` abre a batalha na hora (como a IA de sempre), sem fase intermediária. Removidos `Match.beginBotBattle`, `AppState.beginBotBattleSoon` e `BotRules.placementMillis`. Rede humana e modo local seguem iguais. Revanche contra o bot usa a mesma tela e fica corrigida junto. Teste de regressão em `BotRulesTest`.

---

## [0.45.0] — 2026-11-16 · Partida rápida: jornada completa, sala fantasma e recompensas (#112, #113)

App 0.45.0 (versionCode 127). Lote único (uma revisão do Google): jornada do adversário virtual (#112), sala fantasma (#113), revanche e recompensas. **Servidor primeiro**, na ordem: `supabase/ghost_rooms.sql` (migração `ghost_rooms`), `supabase/bots.sql` (migração `bots_rewards`: recompensas, `bot_rematch_start`, milha e versão mínima) e `supabase/weekly.sql` (migração `weekly_bot`), cada uma depois do ensaio com rollback (`supabase/tests/ghost_rooms_ensaio.sql`, `bots_rewards_ensaio.sql`, `bots_ensaio.sql`). Chaves novas nascem desligadas (`bot_rewards_enabled = 'false'`); `bots_enabled` segue como está. Sem dependência nova. Pedido do John: "a gente visa engajamento; demorar e ocultar as telas da experiência completa não nos ajuda". Auditoria do Tech Lead: `scratchpad/auditoria-jornada-bot.md`.

### Corrigido
- **Sala fantasma (#113, P0):** o app (todas as versões) busca sala de partida rápida lendo a tabela direto, mais antiga primeiro, e entra com `join_online_match`, sem olhar idade nem presença do anfitrião; uma sala `waiting` esquecida (QA02: criada em 11/11, entrou em 16/11) virava sempre a primeira e dava vitória por ausência falsa. Servidor: a política `sala online: ler` e o `join_online_match` só aceitam sala rápida viva (criada há menos de 10 minutos e anfitrião presente), a `sweep_empty_rooms` fecha as `waiting` esquecidas (rápida > 10 minutos, código ou convite > 2 dias) e uma limpeza única fecha as que já existem. Vale também para o app antigo.
- **Espera de 3 a 6 s (sorteada a cada busca)** em vez de 30 s (casual) e 45 s (ranqueada); piso de 3 s. `bot_wait_seconds*` do `app_config` viram só TETO. A tela de busca é a mesma da busca por humano.
- **Tela "Adversário encontrado" também contra o adversário virtual**, casual e ranqueada: nome da persona, retrato, patente e pontos (os do adversário sorteado pelo servidor), mesmo layout da online, sem rótulo, com "Ações de segurança" (denúncia e bloqueio ficam no aparelho; persona bloqueada não volta). Cabeçalho "VS nome", botão de emotes e resposta do adversário (só emote ou frase pronta), revanche, "voltar ao convés" e medalhas como na online.
- **Cancelar a busca durante a chamada ao servidor não abre a partida** (a linha fecha com `bot_match_report(id, false)`).
- **Posicionamento:** o adversário "termina de posicionar" em 2 a 6 s; o ritmo de jogadas ganha pausas longas ocasionais.

### Adicionado
- **Ajuste suave de dificuldade** (`BotRules.catchUpError`; John: tendência a dar a vitória ao jogador): empatado ou atrás em navios, o adversário erra um pouco mais a mira (tiro aleatório válido; teto 60%); adiante, mira normal. Simulação de 700 partidas por nível: 57% a 63% de vitória do jogador (teste exige 55% a 72%).
- **Revanche com o adversário virtual:** espera 2 a 6 s e, em 30% das vezes, ele topa (`bot_rematch_start`: mesma modalidade, mesmas cotas, 1 milha); nas outras, "o adversário saiu". Compatível com o 0.44.6 (`bot_match_start` não mudou de assinatura).
- **Recompensas da partida contra o adversário virtual** (desenho do Tech Lead, opção B; John: "ok aos quatro"): a partida custa 1 milha (debitada no servidor), paga dobrões e milha de vitória como a online, conta XP, partidas, tiros, sequência, desafio do dia, medalhas e conquistas, e entra no desafio da semana. Tetos: 500 dobrões por dia somando online e bot, 250 por dia só do bot, `bot_max_per_day` 10, `bot_ranked_daily_limit` 3. O servidor confere: vitória exige 17 acertos, 17 turnos e 75 s; derrota só paga com 30 s; vitória implausível não paga. Convite de amigo NÃO conta partida contra bot. A ranqueada segue a 50% do Elo, teto 16 por partida e 10 na vida. Chave própria `bot_rewards_enabled` (desligada: o app mostra o mesmo "limite do dia"). Bot só para app 0.45.0 ou mais (versão antiga cai no treino). View `behavior_bot_farm` (service_role) só sinaliza contas suspeitas.
- **Teto diário unificado nos dois sentidos:** `award_online_match` também soma o que o bot já pagou no dia (`reason in ('online','bot')`; cópia em `bots.sql`, a mesma função de `dobroes_saldo.sql`); trava por jogador (`botmatch:`) em `bot_match_start` e `bot_rematch_start`; sair durante a revanche fecha a linha do servidor.
- RPCs `award_match_any` e `award_win_miles_any` (o app usa uma porta só para partida humana e contra o adversário virtual), `bot_match_stats`, `award_bot_match`, `award_bot_win_miles`, `bot_rematch_start`.
## [Site] — 2026-11-15 · Termos e privacidade: o adversário virtual passa a render recompensas (#105)

Só `site/` e docs; sem versão do app, sem banco. [skip ci]. **Não publicar ainda:** o site só vai ao ar (push + `gh workflow run pages.yml --ref main`) quando os bots forem ligados com recompensas (app 0.45.0, `bot_rewards_enabled`). Decisão do John no chat (15/11/2026, "ok aos quatro").

### Alterado
- **`site/terms.html` (pt/en/es):** o item "não há dobrões, milhas, desafios, conquistas nem prêmios contra o adversário virtual" foi reescrito: as partidas rendem dobrões, milhas, desafios, conquistas, experiência e estatísticas como as demais online, com limites por conta e por dia, sem prometer valores. Ranqueada segue com pontos reduzidos e limitados. Novos itens: não contam para recompensa de convite de amigo; o servidor confere e pode negar recompensa de resultado incoerente. "Dobrões, milhas e prêmios" cita as recompensas. Seção nova "Mudanças nestes termos" com a linha de 15/11/2026. Mantida a divulgação do adversário virtual (sem "IA" nem "jogadores simulados").
- **`site/privacy.html` (pt/en/es):** linha do adversário virtual com os campos novos de `bot_matches` (tiros, acertos, navios afundados, turnos, dobrões e milhas pagos), finalidade (pagar recompensas e pontos, limites, antifraude, medição), base legal (contrato para recompensas e pontos; legítimo interesse para limites e antifraude) e retenção de 90 dias mantida; entrada nova no histórico de mudanças.
- Rascunho local `docs/rascunhos/105-...md` (não versionado) com as frases revisadas das fichas da Play e da App Store.

## [Site] — 2026-11-15 · Termos e privacidade do adversário virtual (#105)

Só `site/` e docs; sem versão do app, sem banco. [skip ci]; publicar com `gh workflow run pages.yml --ref main` depois do push. Textos aprovados pelo John no chat; as consoles (ficha da Play, notas da App Store) ficam por conta do Release.

### Adicionado
- **`site/terms.html` (pt/en/es):** seção "Adversário virtual e pontos" (nem toda partida online é contra pessoa; sem dobrões, milhas, desafios, conquistas nem prêmios contra ele; na ranqueada os pontos contam, com variação reduzida e limites por conta; ele não tem conta nem aparece no ranking; o servidor confere os pontos) e frase em "Dobrões, milhas e prêmios" sobre a classificação da temporada incluir esses pontos.
- **`site/privacy.html` (pt/en/es):** linha "Partidas contra o adversário virtual" na tabela de dados com conta (conta, modo, nível, nome fictício do adversário, força sorteada, horários, resultado e pontos, versão do app; 90 dias com apagamento diário, pontos ficam no ranking), frase de apoio, nota de que abrir o app conta igual no registro diário e entrada no histórico de mudanças.

### Alterado
- Data de atualização das duas páginas: 15/11/2026. O rascunho foi ajustado ao `supabase/bots.sql` real: a tabela também guarda a persona (validada, até 40 caracteres, sempre de lista do jogo) e a força sorteada.

## [Processo] — 2026-11-15 · Manutenção diária e decisão dos pontos de bot

Só docs e processo; sem versão do app, sem banco. [skip ci].

### Alterado
- **Skill `esteira` e `docs/ESTEIRA.md` (passo 0):** a manutenção diária passa a incluir `select public.purge_activity();` (#97) e `select public.purge_bots();` (#105), ao lado de `purge_moderation()`.
- **`HISTORY.md` e `MEMORY.md`:** registrada a decisão do John de que pontos de ranqueada contra bot contam na `ranked_season_stats`; a pendência dele cai, sobra o texto de termos e privacidade e o OK explícito para ligar `bots_enabled`.

## [0.44.6] — 2026-11-15 · Adversário virtual na partida rápida, desligado (#105)

App 0.44.6 (versionCode 126). **Nada muda para o jogador enquanto `bots_enabled` estiver `false` (padrão).** Servidor primeiro: `supabase/bots.sql` (migração `bots_server`, mesmo conteúdo) vem ANTES do app novo e só depois do APROVADO do Tech Lead. Ligar a chave e publicar os textos de termos e privacidade exigem novo OK do John no chat. Sem dependência nova.

### Adicionado
- **Servidor (`supabase/bots.sql`):** `bots_enabled` (kill switch, criada com `'false'`; `'test'` liga só as contas QA, `'true'` liga para todos dentro de `bot_percent`), `bots_on_for(uid)`, tabela `bot_matches` (RLS sem política, só RPC e service_role, 90 dias), `cancel_quick_room` (A1: fecha a sala `waiting` sem corrida com quem entra; `joined` = partida humana), `bot_match_start` (A2: o servidor emite a partida, grava `started_at`, sorteia o rating do bot (até `bot_rating_spread` do jogador) e calcula o nível pelo histórico), `record_ranked_bot_result` + `apply_ranked_bot_side` (A4: Elo só do jogador, mesma fórmula K=32 da `apply_ranked_side`, que NÃO foi tocada; `bot_ranked_delta_pct` 50 % e teto `bot_ranked_max_delta` 16; vitória só depois de `bot_ranked_min_seconds` 75; relato idempotente), `bot_match_report` (casual), `bot_wait_info` (esperas e cotas para o app), `purge_bots()` e a view `behavior_dias_so_bot` (ponto de encaixe da #97). Cotas contadas no INÍCIO (A3): 3 ranqueadas/dia, 10 na vida da conta, 10 no total por dia; ranqueada aberta há mais de 30 min fecha como derrota. Teto de adulteração: 10 x 16 = 160 pontos de Elo por conta.
- **App:** `game/BotRules.kt` (níveis, ritmo humano com mínimo de 1,2 s, provocações só da lista fechada, regras de quando o bot entra), `game/BotPersonas.kt` (40 nomes fictícios, passam no `NameFilter`), `Ai` com chance de erro por nível, `Match.bot` (nome da persona no lugar de "Inimigo"), fluxo em `AppState` (espera lida do servidor, `cancel_quick_room`, `bot_match_start`, relato), 5 chamadas novas em `CloudApi` (Android e iOS). Resultado: XP só (sem carreira, desafio, conquista, dobrão ou milha); a ranqueada mostra os pontos que o servidor aceitou.
- **Testes:** `BotRulesTest` (nível, ritmo, A1 "só `cancelled` libera o bot", degradação com chave desligada ou servidor antigo, personas, erro da IA, partida inteira); ensaio SQL `supabase/tests/bots_ensaio.sql` (bloco que desfaz). QA: `BOT-01` a `BOT-17` em `docs/QA_TEST_PLAN.md` (seção 11b).

### Pendências antes de ligar
- Aplicar `bots_server` em produção (APROVADO do Tech Lead) e rodar `bots_ensaio.sql` na mesma execução com rollback. Ensaio rodado em 15/11 pelo Tech Lead, verde, com rollback conferido; re-rodado após a correção (sala casual no bloco "salas", persona validada no servidor).
- Decisão do John: pontos de bot entram ou não na classificação que paga prêmio da temporada; textos de termos e privacidade (tabela 5g da #105) e ficha das lojas.

## [Testes] — 2026-11-15 · Ensaio de dobrões alinhado à regra da #35

Só `supabase/tests/` e docs; sem versão do app, sem banco. [skip ci].

### Alterado
- **`supabase/tests/dobroes_ensaio.sql`:** QA01 entra como `source = 'qa'` (desde a #35 só `qa` é elegível em `beta_eligible`). O gate DOB-20 passa a ser ensaiado com QA02 como `manual` (`gate_antes=1`, `gate_depois=0`) e uma linha só com e-mail como `play` (`gate_play=1`), e confirma `gate_qa=0`: QA fica fora do `dobroes_gate_licenca()`. Rodado no banco no bloco que desfaz, todos os resultados esperados bateram.
- **`docs/QA_TEST_PLAN.md` (DOB-14 e DOB-20):** nota de que QA não entra no gate e do caveat do "Not now" da folha da Play.

## [0.44.5] — 2026-11-15 · Comparativo da vitória online sempre visível (#103)

App 0.44.5 (versionCode 125). Só interface: sem texto, token, componente, dependência nem banco novos.

### Corrigido
- **Tela de resultado online (#103):** o Comparativo (tiros, acertos, precisão, navios) ficava depois do mapa da partida, no fim da rolagem; com o anúncio de dobrar dobrões no rodapé a janela encolhe e ele saía da tela. Agora vem logo depois da manchete, antes do mapa. Modo local e contra a IA seguem como estavam; rodapé e botão do anúncio não mudam.
- A ordem dos blocos agora está em `resultSections` (`ResultLayout.kt`) e é travada por `ResultLayoutTest`.

## [0.44.4] — 2026-11-14 · Registro diário de atividade (#97, bloco B)

App 0.44.4 (versionCode 124). Só servidor e docs: nenhum código do app mudou, nenhuma biblioteca nova e nenhuma tela nova; o app antigo e o novo seguem iguais. Banco: `supabase/behavior.sql` e a `touch_presence` de `supabase/presence.sql` (migrações `behavior_activity_days` e `presence_activity_day`; ensaio `supabase/tests/behavior_ensaio.sql` verde em produção com rollback, aplicação só depois do APROVADO do Tech Lead).

### Adicionado
- **`activity_days` (conta x dia, só `user_id` e `day`):** gravada pela `touch_presence` na primeira batida do dia (Brasília), em melhor esforço (erro engolido, a presença nunca cai). RLS sem política, `revoke all` de anon e authenticated, só service_role lê. Grava todas as contas; teste e internas saem na leitura (#96).
- **Views privadas** `behavior_ativos_diarios`, `behavior_ativos_semanais` e `behavior_retorno_semanal` (D1/D7/D30 por coorte semanal, com `completa_dN`): `security_invoker`, só service_role, sem `user_id`, e toda célula com menos de 5 contas sai nula (`activity_min_cell`). O retorno_dN também sai nulo quando quem voltou ou quem não voltou é menor que 5: taxa nula com coorte preenchida = célula pequena, não erro.
- **`purge_activity()`:** retenção de 90 dias, chamada na rodada diária da esteira (como `purge_moderation`). Apagar a conta apaga o histórico (cascata).
- **`docs/medicao-retorno.sql`** e coluna `serie_atividade_desde` em `docs/medicao-semanal.sql`; `docs/MEDICAO_SEMANAL.md` explica a série, o aviso de início e o que D1 mede.
- **Privacidade:** linha nova no inventário de `site/privacy.html` (pt, en, es).

### Conhecido
- D1 mede "abriu o app com conta e com rede" (a partida contra a IA conta, porque durante ela o ponto sai como `in_match`; convidado e aparelho sem rede o dia todo não aparecem). Partidas contra bot (#105) ficam à parte quando `bot_matches` existir; o ponto de encaixe está em `behavior.sql`.
- A série real começa no dia seguinte ao da aplicação (`activity_series_start`); coortes anteriores seguem só com a medição aproximada.

Ajustes internos de medicao e estabilidade do servidor, para entender melhor como o jogo e usado e melhorar o app. Nada muda no jogo, nas partidas, na loja nem nos premios.

## [Site] — 2026-11-14 · Reembolso e termos de uso

Só `site/`; sem versão do app, sem banco. [skip ci] (publica pelo `pages.yml` à mão). Parte do site do #88 e item 4 do #92.

### Alterado
- **`terms.html` (pt, en, es):** seção nova "Reembolso" (política da Play: 48 h pelo app, depois a Google ou o desenvolvedor analisa; sem promessa sobre o saldo, porque o estorno ainda não está implementado). Título, descrição e h1 passam a "Termos de uso e regras da comunidade"; data de atualização 14/11/2026. Contato mantido em `joncqs@gmail.com`.
- **Rodapé de `index.html`:** "Regras da comunidade" vira "Termos de uso e regras da comunidade" (`beta.html` não tem o link).

## [0.44.3] — 2026-11-14 · Vitória por ausência: sinal por recência (bug da #85)

App 0.44.3 (versionCode 123). Só servidor: nenhum código do app mudou e nenhuma biblioteca nova. Banco: `supabase/walkover.sql` (migração `walkover_signal_fresh`, mesma assinatura e mesmos `revoke`; **aplicada em produção em 14/11** depois do APROVADO do Tech Lead, com o ensaio ON-23b/ON-23c conferido). O app antigo e o novo seguem iguais.

### Corrigido
- **WO nunca resolvia com convidado que entrou e sumiu (#85, ON-23 reprovado na 0.44.1):** o `HELLO|` e a primeira batida do join chegam 0,2 s depois do `joined_at`, e `room_has_signal` contava qualquer presença ou mensagem posterior à entrada, então o convidado dava "sinal" para sempre (o teste barato do `online_heartbeat` também nunca disparava). Agora o sinal tem de ser **recente**: presença ou mensagem do comandante nos últimos `walkover_fresh_seconds` (chave nova em `app_config`, padrão 30 s = 10 batidas de 3 s, piso de 6 s) e posterior ao `joined_at`. O teste barato do `online_heartbeat` vira `other_seen is null or other_seen < now() - fresh`. `resolve_walkover` e `sweep_empty_rooms` herdam. Os 60 s, a regra de pontos e o protocolo `QUIT|WO`/`DROP|WO` ficam como estavam.

### Conhecido
- A faixa "Adversário não entrou" e a contagem do app 0.44.x seguem sem aparecer (`WalkoverRules.hasSignal` do cliente tem o mesmo defeito); quem ficou vence do mesmo jeito pelo `online_heartbeat` e o app já trata o `QUIT|WO`. Ajuste do cliente fica em issue de melhoria separada.

### Testes
- `supabase/tests/walkover_ensaio.sql` ampliado (ON-23b, ON-23c, w3c, w3d, w3e, w16b, w16c e config ausente; w3, w3_msg, w6 e w6b reescritos com tempos frescos). Rodado em produção com rollback total: o ensaio novo contra o banco antigo reproduz o bug (`on23b=signal`, sala `active`); com o arquivo novo, todos os casos antigos e novos passam. `ranked_elo_ensaio.sql` com o mesmo resultado de antes. QA_TEST_PLAN: ON-23b.

## [0.44.2] — 2026-11-14 · Relato do anúncio no aparelho e link de convite com origem

App 0.44.2 (versionCode 122). Duas mudanças pequenas de app, nenhuma biblioteca nova. Banco: `supabase/ads.sql` (migração `ad_reward_report`, **aplicada em produção em 14/11** depois do APROVADO do Tech Lead, com o ensaio `report_*` conferido; coluna e RPC novas e aditivas, o app antigo segue igual). Não muda limite, valor, `ads_enabled`, `ads_min_app_version` nem a ordem vale/anúncio.

### Adicionado
- **Relato do desfecho do anúncio (#95):** `ad_vales.client_outcome` (`earned`, `closed_early`, `unavailable`) e a RPC `ad_reward_report(p_vale, p_outcome)` (security definer, só `authenticated`, só o dono, só vale `pending`, grava uma vez). O app chama em melhor esforço logo depois do `show()` (`Cloud.adRewardReport`, mapeamento em `AdRules.reportCode`). Serve só para medir: `earned` + vencido = falha de SSV; `closed_early`/`unavailable` vencidos = abandono ou sem preenchimento. Consulta em `docs/medicao-vales.sql`. App antigo não chama: o vale fica com `client_outcome` nulo.
- **Roteiro da medição semanal (#94):** `docs/MEDICAO_SEMANAL.md` (medidas, aproximações, gatilhos, rotina) e registro de que `supabase db query --linked` neste checkout só funciona com `SUPABASE_PROJECT_ID=cwtslesnthbenxswdcbv`. A tarefa agendada ainda não foi criada.

### Alterado
- **Link de convite com origem (#88, só a parte do app):** o link da Play do texto de compartilhamento do #44 leva `&referrer=utm_source%3Dconvite%26utm_medium%3Dorganic`, para o Play Console mostrar as instalações por origem. Só o canal: o link não leva o código nem quem convidou. Botão de instalar e política de reembolso do site **não entram** (dependem do #92).

### Testes
- `AdRulesTest.desfechoRelatadoAoServidor`, `ReferralTest.linkDoConviteTemAOrigemEMaisNada`; ensaio `supabase/tests/ads_ensaio.sql` com os casos `report_*` (rodado em produção com rollback total, a coluna e a função não ficaram lá). QA_TEST_PLAN: ADS-27, REF-08.

## [0.44.1] — 2026-11-13 · Contas internas fora da medição

App 0.44.1 (versionCode 121). Só servidor e documentação; nenhum código do app mudou e nenhuma biblioteca nova. Banco: `supabase/internal_accounts.sql` (migração `internal_accounts`, **ainda não aplicada**: aguarda o OK do John; só colunas, funções, gatilhos e uma view novos, o app antigo segue igual).

### Adicionado
- **Contas internas (#96):** `profiles.is_internal` (o cliente não muda: gatilho `profiles_guard_is_internal`) e o predicado único `is_internal_account(id)` = `is_internal` OU conta QA em `allowed_players`. Só medição e relatório: nenhuma regra de jogo lê a coluna. A marca vem de `app_config.internal_accounts` (vazia no repositório, preenchida só no banco) e só soma: gatilho de perfil novo (`refresh_internal`) e passada `refresh_all_internal(false|true)`.
- **View privada `dobroes_purchases_com_origem` (#96):** cada compra com apelido, kind, produto, dobrões, `valor_brl`, data, `interna` e `teste`; sem e-mail, `purchase_token` nem `order_id`; `revoke` de public/anon/authenticated, só `service_role`.
- **`dobroes_products.price_cents` (#96):** preço de tabela (490/990/2490/4990), fonte única da view e da medição.

### Alterado
- **`docs/medicao-semanal.sql` (#94/#96):** conta interna passa de `beta_eligible` para `is_internal_account` (pega a QA mesmo com `is_test = false` e a conta do dono pela lista própria); `sem_interna` exclui `is_test` e internas de todas as colunas e `com_interna` vira só comparação; receita por `price_cents` (sai a lista fixa de preços); coluna nova `alerta_real_nao_marcada` (compra real de conta não interna nos últimos 7 dias).

### Testes
- `supabase/tests/internal_accounts_ensaio.sql` (bloco que desfaz), rodado em produção em 13/11 com rollback total: passada 1/1/0, conta nova da lista nasce interna, view t/t/f a R$ 4,90, anon e authenticated negados, `service_role` lê, trava, `is_test_user` inalterado, e na semana fechada da medição só o jogador normal entra (perfis +1, compra real +1, R$ 4,90, alerta 1). QA_TEST_PLAN: MED-01 a MED-04.

## [Sem versão do app] — 2026-11-13 · Medição semanal do público e da receita (#94)

Refs #94. Só leitura: sem mudança de banco, de flag nem de código; commit `[skip ci]`, sem versão do app. A rotina semanal que posta na #86 ainda não existe (depende das decisões do John na issue).

### Adicionado
- **`docs/medicao-semanal.sql`** (query do Game Designer com as 6 correções do Tech Lead): 4 linhas (escopo `sem_interna`/`com_interna` x semana `fechada`/`anterior`), só agregados, sem `user_id`, apelido nem e-mail. Semana fechada de segunda a domingo em `America/Sao_Paulo` (`w1 = date_trunc('week', now() at time zone 'America/Sao_Paulo')`, `w0 = w1 - 7 dias`) aplicada a novos, compras por `kind`, receita (bruta, líquida x 0,85 e acumulada), vales (`created_at`), gastos no razão e partidas finalizadas (`updated_at`). Conta interna = `public.beta_eligible(id)` (antes: "quem comprou `kind = 'real'`"). DAU/WAU/MAU, retorno e push com sufixo `_agora` ("no momento da consulta": `last_seen_at` guarda só a última visita); push ativo exclui `check_status = 'unregistered'`. Colunas novas: `compras_real_externas` (semana e acumulada), `real_billing_enabled` e `alertas` (WAU ≥ 60, DAU ≥ 30, compra real externa, vales < 80%). Cabeçalho com o contorno do project-ref. Primeira rodada (13/11, semana 02 a 08/11, sem interna): 36 perfis, DAU/WAU/MAU agora 1/15/32, 22 novos, 2 partidas finalizadas, 18 contas com push ativo, receita R$ 0,00 (a compra de 18/10 é interna).

## [Sem versão do app] — 2026-11-13 · Pré-voo e roteiro para ligar a venda de dobrões (#93)

Refs #93. Sem mudança de banco, de flag nem de código Kotlin; commit `[skip ci]`, sem versão do app. Nada foi ligado: `real_billing_enabled` segue `'false'` e `dobroes_open_all()` não rodou.

### Adicionado
- **`tools/dobroes-prevoo.sh` + `tools/dobroes-prevoo.sql`** (só leitura): uma linha OK/FALHA/INFO por conferência e saída 1 se houver FALHA. Banco: valor das 3 flags, contagem do `dobroes_gate_licenca()`, contas sem carteira com `credits > 0`, divergência `credits` x último `balance_after` do razão, os 4 produtos, as 6 migrações `dobroes_*` e a última linha de `app_releases` (`android_live`, 0.34.9+). Edge `dobroes-verify` baixada numa pasta temporária (`mktemp -d`, nunca no repositório) e comparada com `supabase/functions/dobroes-verify/index.ts`. Secret `PLAY_BILLING_SERVICE_ACCOUNT`: só presente/ausente. O CLI roda num workdir temporário com `supabase/.temp/project-ref` (o `--linked` lê o projeto dali). Primeira rodada (13/11): 2 FALHAS esperadas (gate com 11 testadores, 138 contas sem carteira), o resto OK.
- **`docs/QA_TEST_PLAN.md` → Roteiro da #93**: passos a) a i) (pré-voo, DOB-30 a DOB-55, DOB-14 só servidor, prova do secret pela etapa gravada, DOB-02/03/22 de licença, `dobroes_open_all()` real com OK do John, DOB-18, ligar `real_billing_enabled` com OK do John e a #92, conferência do dia seguinte), com a evidência de cada passo e as duas notas do Tech Lead (licença grava `kind = 'test'`; estorno não implementado).

---

## [0.44.0] — 2026-11-09 · Vitória por ausência: o adversário aceita e não entra

App 0.44.0 (versionCode 120). Banco: `supabase/walkover.sql` (aplicar **antes** do app, "servidor primeiro"; só colunas e RPCs novas mais substituições com a mesma assinatura, o app antigo continua funcionando). Nenhuma biblioteca nova.

### Adicionado
- **Vitória por ausência (#85):** a sala `active` guarda `joined_at` (a entrada). Passados 60 s (`app_config.walkover_seconds`) sem sinal do adversário (presença `host/guest_seen_at` ou linha em `online_messages` depois da entrada), quem ficou vence: `resolve_walkover` grava a sala `abandoned` com `winner_id`, `walkover = true`, as duas flags `*_result_recorded` e as linhas `QUIT|WO` (sender = o ausente) e `DROP|WO` (sender = quem ficou). Sem cron: o `online_heartbeat` de quem ficou (a cada 3 s, app antigo também) resolve quando o prazo vence, e o app novo chama a RPC ao zerar a contagem. Reconexão antes da trava da sala cancela o WO (resultado único sob `for update`).
- **Ranqueada (decisão do John, 09/11):** quem ficou ganha o Elo normal e o ausente leva derrota cheia (soma zero, força de antes), com no máximo 1 WO pontuado por par por dia (`ranked_wo_daily_pair_limit`); sem XP, dobrões, milha de vitória nem desafio (regra da #6). Conta de teste ou sem passe: vitória sem pontos. Casual e sala de amigo: vitória no histórico, sem pontos nem prêmios. Sem penalidade extra a reincidente.
- **Milha devolvida** a quem ficou, uma vez por sala (`mile_ledger` ganha o tipo `refund`).
- **Faixa no posicionamento (`ui/WalkoverBanner.kt`):** "Adversário não entrou · Vitória por ausência em Ns" com contagem, a partir de 15 s sem sinal (`game/WalkoverRules.kt`). Resultado: "Vitória por ausência" para quem ficou e "Você não entrou a tempo · Derrota por ausência" para o ausente (`Match.abandon(walkover)`, `Match.lostByAbsence`). Textos `WO_*` nas três línguas.
- **Sala fantasma na origem:** o anfitrião passa a bater presença já em `waiting` (`OnlineLink.startWaitingBeat`) e `find_quick_offer` esconde a sala cujo anfitrião sumiu há mais de 20 s (`quick_host_fresh_seconds`); presença nula (app antigo) segue a regra de 10 minutos. Salas `active` sem sinal de ninguém por 2x o prazo viram `abandoned` sem vencedor (`sweep_empty_rooms`, dentro de `find_quick_offer`).

### Alterado
- `record_ranked_result` passa a usar `apply_ranked_side` (o miolo do Elo extraído, sem mudar a conta). O relato repetido (`accepted = false`) agora devolve os pontos gravados na sala em vez de 0, para o ausente que volta ver o que perdeu. Ensaio do Elo (`supabase/tests/ranked_elo_ensaio.sql`): baseline de produção medido antes (s1 +16/-16, s2 -24/+24, soma zero ok, 4ª do dia 0); o "depois" roda na aplicação do servidor (ver pendências).
- `online_heartbeat` e `join_online_match` substituídos (mesma assinatura); `find_quick_offer` ganha o filtro de presença.

### Testes
- `WalkoverRulesTest` (contagem, presença nula, reconexão, nunca na batalha, faixa, textos sem "KO"), `MatchTest` (WO no posicionamento: sem combate, derrota por ausência). SQL: `supabase/tests/walkover_ensaio.sql` e `ranked_elo_ensaio.sql` (bloco que desfaz). QA_TEST_PLAN: ON-23 a ON-30, ON-15 e ADS-05 revisados.

## [0.43.6] — 2026-11-07 · Fontes embarcadas e aviso de atualização pela App Store

App 0.43.6 (versionCode 119). Só cliente: sem mudança de banco (só o comentário de `supabase/releases.sql`), de protocolo nem de stack (nenhuma biblioteca nova).

### Alterado
- **Fontes embarcadas (#80):** Roboto (400, 700, 800, 900) e Roboto Mono (400, 500, 700), TTF estáticos com subset Latin (~0,38 MB), em `composeResources/font`, lidas por `design/Fonts.kt` (`LocalNavalFonts`, fornecido pelo `NavalTheme`). `NavalType` deixa de usar `FontFamily.SansSerif`/`Monospace` e lê as famílias do tema; o `Text` sem estilo (`bodyLarge`) também. Antes o iPhone resolvia as famílias do sistema para outras métricas e o HUD ficava achatado. No Android a sans quase não muda (já era Roboto); o mono passa do mono do sistema para o Roboto Mono. Licenças (OFL 1.1) em `composeResources/files/licenses/`.
- **Atualização no iPhone pela App Store (#81):** `data/StoreLinks.kt` (`itms-apps://apps.apple.com/app/id6827258132`, reserva `https://apps.apple.com/app/id6827258132` quando não há App Store, como no simulador). O botão do popup passa a ser "Atualizar na loja" nas duas plataformas, a dica do iPhone diz "Atualize pela App Store." (pt/en/es) e `UPDATE_POPUP_SITE` saiu. `ios_live` passa a valer "essa versão já está na App Store" (conferido pelo `lookup` do iTunes), não "foi ao TestFlight".
- Documentação alinhada: DESIGN_SYSTEM (tipografia), README (recursos e `ios_live`), BUILD, QA_IPHONE (grupo H), QA_TEST_PLAN, ESTEIRA, skills `dev-cycle` e `play-store-release`, agente `release`, comentário de `supabase/releases.sql`.

### Testes
- `StoreLinksTest` e `UpdateTextTest` (`commonTest`).

## [Site] — 2026-11-07 · iPhone no site: App Store e TestFlight em botões (#82)

Só site: sem mudança de app, de banco nem de stack (commit `[skip ci]` + `pages.yml`).

### Alterado
- **Site:** a seção do iPhone em `index.html` ganha dois botões visíveis: "Baixar na App Store" (principal, para o público geral) e "Sou testador: entrar no beta (TestFlight)" (secundário), cada um com uma frase de quem deve usar. O botão do topo (hero) passa a usar o mesmo endereço da App Store. O FAQ "Tenho iPhone" de `beta.html` ganha os mesmos botões. Âncoras `#ios` e `#baixar` preservadas. `studio/index.html` não tem seção de download (só texto), então ficou como está.

## [Site] — 2026-11-07 · Site do iPhone aponta para a App Store (#81)

Só site: sem mudança de app, de banco nem de stack (commit `[skip ci]` + `pages.yml`).

### Alterado
- **Site:** a seção do iPhone em `index.html` e o botão do topo ("Baixar na App Store") levam à [App Store](https://apps.apple.com/br/app/naval-battle-classic/id6827258132); o TestFlight ficou numa linha discreta só para quem quer testar versões antes. `beta.html` (FAQ "Tenho iPhone") idem. A âncora `#ios` (aberta pelo aviso de atualização do app antigo) e `#baixar` seguem funcionando.

## [0.43.5] — 2026-11-04 · Presente de boas-vindas no login e "Sair da conta" sem aviso falso

App 0.43.5 (versionCode 118). Só cliente: sem mudança de banco, de protocolo nem de stack.

### Corrigido
- **Presente de boas-vindas só na reabertura (#72):** `ensureWallet` devolvia falso na hora quando outra chamada já abria a carteira (o login com o Google dispara `checkFeedbackRewards`/`checkSeasonEnd`, que pegavam a trava primeiro), e o pedido do presente ficava pendente sem tentar de novo. Agora a abertura usa `Mutex` (quem chega espera e reconfere), o pedido tenta mais 3 vezes com o app aberto (3 s, 10 s, 30 s, `welcomeRetryDelayMs`), o resgate também roda ao voltar do segundo plano e uma trava impede dois pedidos ao mesmo tempo (a resposta `already` não apaga o popup do primeiro). Sair no meio cancela a sequência.
- **"Progresso não sincronizado / Sem conexão" com a rede ok (#73):** a mesma espera da carteira vale para o reenvio de prêmios na saída; prêmio online a que o servidor respondeu `no_result` há mais de 10 minutos (sala sem vencedor registrado) deixou de travar toda saída (o recente continua segurando, porque `award_online_match` só paga a ranqueada quando o reenvio acontece depois do vencedor); o aviso diz a causa certa: `SIGN_OUT_UNSAVED_WARN` só quando a falha foi de rede (`CloudResult.Fail.network`, `IOException` no Android e erro de transporte no iOS) e a nova `SIGN_OUT_UNSAVED_SERVER` (pt/en/es) quando o servidor não aceitou. A fila `online_awards_pending` ganhou um campo opcional de idade (lê 6 ou 7 campos). Antes de avisar, `signOut` escreve uma linha `NB-SIGNOUT` no logcat (carreira salva, erro do save, tamanho da fila, status por sala, carteira) para o QA reproduzir e colar na issue; a causa de fundo ainda precisa dessa confirmação.

### Manutenção (sem mudança de app)
- **#74:** plano de testes e ensaios do QA (ADS-02/03/04 e `supabase/tests/ads_ensaio.sql` com vitória online, WEL-05, REF-05, SAF-02, WEK-02, `safety_ensaio.sql` com `moderation_push_log` vazio no bloco).
- **#76:** regra de modelo e esforço por demanda em `.claude/skills/esteira/SKILL.md` e `docs/ESTEIRA.md`; Tech Lead com `sonnet` como padrão.

## [0.43.4] — 2026-11-04 · iPhone só pelo TestFlight: `.ipa` e Sideloadly saem do pipeline

App 0.43.4 (versionCode 117). Sem mudança de banco, de protocolo nem de stack.

### Alterado
- **CI:** `ios.yml` só roda os testes no simulador e compila o app (sem assinatura); não empacota nem publica mais o `.ipa` (artefato e release `latest` removidos) e as permissões caíram para leitura. O verde dele **não** libera mais `ios_live`: só depois do `ios-release.yml` verde com envio ao TestFlight daquela versão (sem envio fica `false`, para o iPhone não receber aviso de atualização que não existe). O texto da release `latest` (`android.yml`) fala só do APK de teste do Android.
- **Site:** a seção do iPhone em `index.html` agora tem o passo a passo do TestFlight e o botão "Abrir no TestFlight" para o link público https://testflight.apple.com/join/PvGjjszH (grupo externo "iPhone", sem cadastro nem convite), sem botão de `.ipa`, passo a passo do Sideloadly nem consulta à API da release; `beta.html` aponta para o mesmo link e deixa claro que o formulário é só do Android/Play.
- **App:** aviso de atualização do iPhone (`UPDATE_POPUP_IOS_HINT`) diz "Atualize pelo app TestFlight" e o botão virou "Como atualizar" (abre a mesma página do jogo, que explica o TestFlight); comentários de código sem `.ipa`/Sideloadly.
- **Documentação:** README, docs/BUILD.md, docs/ESTEIRA.md, docs/QA_TEST_PLAN.md (INST-07), CLAUDE.md, MEMORY.md, skills `dev-cycle` e `play-store-release`, comentários de `supabase/releases.sql` e `launch_notice.sql` (só comentário). Entradas antigas do CHANGELOG e do HISTORY ficam como história.

---

## [0.43.3] — 2026-11-02 · Avisos de boas-vindas mostram dobrões e milhas (#43)

App 0.43.3 (versionCode 116). Refs #43. Só cliente: sem mudança de banco, de protocolo nem de stack.

### Corrigido
- **"%s" literal nos popups de boas-vindas (#43, achado pelo QA na 0.43.2):** "Primeira missão" (`GUIDED_OFFER_BODY`), "Crie sua conta para receber…" (`GIFT_GUEST`) e o presente depois do login (`GIFT_GOT`) usavam `%s` duas vezes, mas `t(key, a, b)` só troca `%1` e `%2`; os textos agora usam `%1`/`%2` nos três idiomas. O servidor já creditava certo (+150 dobrões, +5 milhas). Nenhuma outra chave tinha o defeito.
- **Teste de regressão:** `i18n/PlaceholderTest` renderiza todas as chaves nos três idiomas com argumentos de exemplo e reprova `%s`/`%N` sobrando, `%s` usado mais de uma vez e mistura de `%s` com `%1`/`%2`.

---

## [0.43.2] — 2026-11-01 · Partida online não trava mais com os dois em AGUARDE (#67)

App 0.43.2 (versionCode 115). Refs #67. Só cliente: sem mudança de banco, de protocolo nem de stack.

### Corrigido
- **Os dois aparelhos discordavam de quem joga (#67):** quatro furos somados. (1) `Match.act` não sabia quem mandou a jogada e aplicava um `ACT` fora da vez como tiro do outro lado, no tabuleiro errado, trocando a vez (o 35 x 36 do relato). (2) `fireShared` e `useAbilityShared` enviavam antes de conferir a vez, e o disparo automático do relógio podia sair junto com um toque. (3) A consulta pedia só `id > último` e o `id` é `identity` (a ordem do número não é a ordem em que a linha fica visível), então uma linha de número menor que aparecia depois nunca era lida. (4) Sem saída quando os dois esperam.
- **A. Quem joga é validado:** `Match.act(coord, by)` ignora a jogada de quem não tem a vez (IA e modo local seguem com `by = null`); `Match.canAct(side, coord)` diz se a jogada vale (batalha, vez, casa livre ou habilidade armada). A rede sempre passa `by`.
- **B. Só sai jogada válida:** `fireShared` e `useAbilityShared` só enviam se `canAct`/`abilityAvailable`; o relógio confere a vez logo antes do disparo automático.
- **C. Ressincronização pelo log da sala:** `replayNetworkMatch` (`game/NetworkReplay.kt`) reconstrói a partida repassando `FLEET`/`ABIL`/`ACT` em ordem de `id` com a mesma regra de A; os dois aparelhos chegam ao mesmo estado. `OnlineLink.requestResync()` é atendido pelo laço de consulta (baixa o log inteiro, paginado, com a fila de envio vazia) e a partida reconstruída troca a atual; se uma jogada nossa saiu depois do download, o log é descartado e pedido de novo. Dispara na hora ao receber `ACT`/`ABIL` fora da vez e pelo vigia (`shouldResync`): em batalha, sem a vez e sem linha do adversário há 30 s, fora de queda de rede, pausa e contagem de queda, no máximo a cada 15 s. Sem texto novo na tela.
- **D. Consulta com sobreposição:** `PollCursor` consulta a partir de um piso duas consultas atrás (~2,4 s) e descarta os `id` já vistos, então a linha que aparece atrasada é entregue uma vez só.

- **Revisão do Tech Lead:** no resync, as linhas do adversário ainda não entregues que o replay não usa (PAUSE, RESUME, QUIT, DROP, TAUNT, REMATCH) seguem para `onLine` em ordem de `id` (`PollCursor.unseen`); e o `match` só é trocado quando o reconstruído difere do atual (`sameBattleState`), sem repetir som e animação à toa.

### Compatibilidade
- Formato das linhas e banco inalterados. **Limitação aceita:** com o app antigo (0.42.2 em produção, 0.43.0/0.43.1) do outro lado, o aparelho novo descarta a jogada fora da vez e se ressincroniza, mas o antigo mantém o comportamento de hoje; se só o antigo estiver dessincronizado, o novo pode continuar esperando (o vigia repete a cada 15 s sem efeito) e a saída é "Encerrar", como antes.
- Recompensa e ranqueada usam os números da partida reconstruída; nenhuma regra de pontos muda.

### Testes
- `MatchByTest` (act por lado, `canAct`), `NetworkReplayTest` (Clássico e Tático, os dois lados, fora da vez ignorado, cenário 35 x 36, vigia), `PollCursorTest`. QA: ON-20 a ON-22; refazer ON-06 e ON-08.

## [0.43.1] — 2026-11-01 · Anúncios premiados prontos para todos: AD_ID de volta, robôs fora (#40)

App 0.43.1 (versionCode 114). Refs #40. Refeita sobre a 0.43.0 (o commit da 0.36.1 foi reaplicado; nada do push APNs, do vínculo de conta nem dos Dobrões do iPhone muda).

### Alterado
- **Manifesto:** sai a remoção da `AD_ID` (`tools:node="remove"`), entra a permissão explícita `com.google.android.gms.permission.AD_ID`; as `ACCESS_ADSERVICES_*` continuam vindo do `play-services-ads`. A declaração "ID de publicidade = Sim" no Play Console fica para imediatamente antes do push.
- **Robôs da Play sem anúncio:** `ads_on_for` (migração `ads_robot_off`, `supabase/ads.sql`, já aplicada e inerte com `ads_enabled = 'test'`) exclui contas `is_test` quando o interruptor é `'true'`, exceto QA. No app, `AdRules.offerAds(supported, enabled, testLab)` esconde o botão e "Privacidade dos anúncios" em aparelho do Test Lab, e `watchAd` barra o toque.
- **Gate da virada:** `ads_min_app_version` passa a ser `0.43.1` (versionName da #40) na hora de ligar; `ads_enabled` e `ads_min_app_version` não mudam agora.

### Testes
- `AdRulesTest` (offerAds); `supabase/tests/ads_ensaio.sql` com os casos `teste_*`, `qa_is_test_on`, `robo_off`, `comum_true`, `gate_0430` e `gate_0431`. QA: ADS-22 a ADS-25.

## [0.43.0] — 2026-11-01 · iPhone: aba Dobrões, push pelo APNs e vínculo Apple ID + Google (#62, #14, #63)

App 0.43.0 (versionCode 113). Refs #62, #14, #63. Linha nova na tela Novidades (`RN_V0430`).

### Corrigido
- **Aba Dobrões do iPhone ficava em "Abrindo o cofre…" (#62):** o `Cloud.ios.kt` ainda devolvia `Fail` em `dobroesStoreStatus` e `dobroesClaimPremio` (resto da 0.33.3; a 0.33.4 só mexeu no `commonMain`), então `dobroesStatus` ficava nulo para sempre, para testador e não testador. Agora o iPhone chama as RPCs `dobroes_store_status`, `claim_premio_beta`, `dobroes_pending` e `dobroes_ack` como o Android (booleano com `(x as? Boolean) ?: false`); `dobroesVerify` segue `Fail` (só Play) e a vitrine segue escondida (`billing.available = false`). Não testador vê `K.DOUBLOON_CLOSED`; testador vê o Prêmio Beta (e o aviso "+N" do crédito).
- **Carregamento eterno também no Android:** `doubloonAisleView` (função pura em `game/StoreView.kt`) decide `SIGN_IN | LOADING | FAILED | CLOSED | PREMIO | JA_PEGOU | VITRINE`; falha de rede liga `dobroesLoadFailed` e a aba mostra `K.DOUBLOON_LOAD_FAILED` com "Tentar de novo".

### Adicionado
- **Push no iPhone pelo APNs, sem SDK (#14):** `AppDelegate` em `iOSApp.swift` (`UIApplicationDelegateAdaptor`) recebe o token do APNs, o aviso com o app aberto (só relê, como no Android) e o toque (`PushInbox.open`). `PushMessaging.ios.kt` pede o registro (`UIApplication.registerForRemoteNotifications`, extensão do cinterop) e espera o token pelo `PushBridge` (10 s); `isApnsToken` valida. `aps-environment = development` no entitlements (o export da App Store troca para `production` pelo perfil). Edge `push` (arquivo no repositório; **deploy pendente com o John**): envia ao `api.push.apple.com` (HTTP/2 por ALPN, JWT ES256 com `APPLE_TEAM_ID` e a chave `APNS_KEY_ID`/`APNS_KEY_P8` (reserva: `APPLE_SIWA_KEY_ID`/`APPLE_SIWA_KEY_P8`, só se essa chave tiver APNs ligado), cache por janela de 30 min), marca `check_status = 'unregistered'` em 410 e 400 `BadDeviceToken`, não marca 403/429/`DeviceTokenNotForTopic` e não manda `new_version` ao iPhone. Caminho do Android (FCM) igual. Sem mudança de SQL.
- **Vincular Apple ID e Google na mesma conta (#63):** `Cloud.linkIdentity` (`POST /auth/v1/token?grant_type=id_token` com a sessão no cabeçalho e `link_identity: true`; duas provas, sem fusão de contas). Perfil: linha "Logins da conta" e botões "Vincular Apple ID" / "Vincular Google" no iPhone (Android só mostra a linha). Na 1ª autorização da Apple sem conta aberta, popup "Já joga Naval Battle com Google?" antes de trocar o token por sessão: **Sim** entra com o Google e vincula a Apple com o mesmo token; **Não** segue o login da Apple de sempre. `CloudResult.Fail` ganha `code` (o `error_code` do GoTrue); `linkFailureText` escolhe o texto (`identity_already_exists`, `manual_linking_disabled`, token vencido, rede). Sem SQL.

### Testes
- `StoreViewTest` (estados da aba), `PushTokenTest`, `PushKindTest` (kinds que só abrem o jogo) e `AccountLinksTest`. QA: DOBIOS-01 a DOBIOS-03, PSH-IOS-01 a PSH-IOS-07 e APL-12 a APL-17 (iPhone, TestFlight).

### Pendente com o John (nada disto foi feito pela esteira)
- Criar uma chave APNs em Apple Developer > Certificates, IDs & Profiles > Keys e cadastrar os segredos `APNS_KEY_ID` e `APNS_KEY_P8` na Edge `push` (a chave atual foi criada só com Sign in with Apple e o serviço de uma chave não muda depois de criada; sem isso o teste do iPhone dá `ios:403:InvalidProviderToken`).
- Deploy da Edge `push` (`verify_jwt = false`) e teste real: uma linha de `push_outbox` para a QA01 (Android, esperado `200`) e outra para o iPhone (`ios:200`).
- Supabase > Authentication > "Allow manual linking" (sem isso o vínculo devolve `manual_linking_disabled`).
- Decisão: ligar "Confirm email" no Auth (fecha a tomada de conta por pré-cadastro), em issue própria.
- `ios-release.yml` fora do lote: exigir `aps-environment` = `production` na conferência de entitlements depende do OK dele.

## [0.42.3] — 2026-11-01 · Sair da conta volta a convidado, nome no Perfil e frota no dobrável (#64, #61, #66)

App 0.42.3 (versionCode 112). Refs #64, #61, #66.

### Corrigido
- **Sair da conta (#64):** o aparelho volta a ser de um convidado novo. `AppState.signOut(force)` sobe antes a carreira e a fila de prêmios online; sem conseguir (sem rede), devolve `UNSAVED` e o Perfil mostra "Progresso não sincronizado" com **Tentar de novo**, **Sair mesmo assim** e **Cancelar**, sem apagar nada. Ao sair, `profile.signOut()` vem antes de `profile.resetToGuest()` (o `autoSync` não sobe a carreira zerada para a conta antiga) e só ficam as chaves do aparelho (`ProfileKeys.KEEP_ON_SIGN_OUT`: idioma, som, música, lembrete, avisos já vistos, compras já entregues, faixa etária e cota de avaliação); nome, avatar, insígnia, XP, estatísticas, itens, cartuchos, missões do dia e dobrões vão a zero ("Convidado", 0 dobrões, itens padrão). `clearAccountState()` zera amigos, badges, convite, passe, milhas, diário, desafio da semana, anúncios, vitrine e a fila de prêmios (também usado ao excluir a conta). O merge com a nuvem descarta a resposta se a conta mudou no meio do caminho. Texto novo nas três línguas (`SIGN_OUT_*`) e `AUTH_SIGNED_OUT` atualizado.
- **Campo do nome de guerra (#61):** o campo copiava o nome só ao montar a tela; o login com Google dentro do Perfil mudava o nome salvo e o campo ficava vazio. `followSaved` (`ui/NameDraft.kt`) faz o campo acompanhar o nome salvo enquanto o jogador não o editou (o campo do nome da conta também). Ao sair da conta, o campo volta a vazio sozinho.
- **Frota própria no dobrável (#66):** o alvo empilhado deixava ~157 dp para o tabuleiro da frota (e as habilidades do Tático rolavam) porque `boardLayout` usava constantes estimadas. `stackedTargetSideDp` usa a altura **medida** da área abaixo do topo (`BoxWithConstraints` na faixa empilhada): a frota mantém 200 dp de tabuleiro (cabeçalho de 50 dp à parte) e, no Tático, as habilidades inteiras quando a janela comporta; piso de 160 dp para o alvo. Celular e tablet lado a lado sem mudança.

### Testes
- `NameDraftTest`, `SignOutRulesTest` (inclui `GuestCareer.DEFAULT`), `ProfileKeysTest` e novos casos do `BoardLayoutTest`. QA: NOM-02, SGN-01 a SGN-04 e BIG-11 com medida objetiva.

## [0.42.2] — 2026-10-27 · Nome de guerra repetido não trava mais a sincronização da carreira (#59)

App 0.42.2 (versionCode 111). Refs #59.

### Corrigido
- Um convidado que escolheu um nome já usado por outra conta e depois entrava (Google, e-mail ou Apple) numa conta de carreira virgem subia esse nome no merge e colidia no `unique` de `profiles.username`. A falha era ignorada, o app mostrava "carreira enviada" e toda sincronização seguinte repetia o mesmo upsert e falhava: XP e estatísticas ficavam só no aparelho.
- O merge e a sincronização automática agora tratam a recusa por nome repetido (`duplicate key ... username`): tentam `nome-xxxx` (início do id, corte em 18) e por fim o nome que a conta já tem na nuvem, gravam o nome aceito no perfil local e a carreira sobe. Outras falhas (rede, sessão) nunca renomeiam.
- "Carreira enviada" só aparece quando o servidor aceitou; senão o app mostra "Conectado. Não consegui sincronizar agora." O `lastPushed` só avança com o servidor aceitando (antes avançava mesmo na falha, e a sincronização não tentava de novo).

### Técnico
- `data/NameSync.kt` novo (`isUsernameTaken`, `nameSyncCandidates`, `saveProfileWithNameFallback`), reaproveitando `appleNameCandidates`; `CloudResult.Fail` ganha `usernameTaken`, preenchido nos dois `call` (Android e iOS). `NameSyncTest` com 10 testes. Sem banco: o servidor segue decidindo (filtro de nome e unicidade); o upsert do `safety.sql` não trata o conflito, só o nome ofensivo.

## [Infra] — 2026-10-27 · iPhone na App Store: plano B de assinatura do archive (#56)

Sem versão do app (só `.github/workflows/ios-release.yml` e docs; commit com `[skip ci]`). Refs #56. O ensaio `enviar=false` (run 40451463779) falhou no archive:
`Ad Hoc code signing is not allowed with SDK 'iOS 26.5'` (Xcode 26.6). Autorizado pelo John mexer no workflow.

### Infra
- Archive com assinatura automática gerenciada pela chave da API (`CODE_SIGN_STYLE=Automatic`, `DEVELOPMENT_TEAM`, `-allowProvisioningUpdates` + `-authenticationKey*`), mantendo as
  entitlements do projeto; sem aparelho registrado no time o Xcode não gera o perfil, e então cai para archive sem assinatura + `codesign` (ferramenta) com
  `iosApp.entitlements`, que o export re-assina com o certificado de distribuição. Entrada nova `assinatura` (`automatica` | `sem-assinatura`) no disparo manual. A chave `.p8` é
  gravada num passo próprio antes do archive e apagada no `always()`. Removidos `CODE_SIGN_IDENTITY=-`, `CODE_SIGN_STYLE=Manual` e o perfil vazio.
- docs/BUILD.md, HISTORY e MEMORY com a decisão e com o que cada saída exige.

## [0.42.1] — 2026-10-27 · Correção do build do iPhone: botão Entrar com a Apple (#13)

App 0.42.1 (versionCode 110). Refs #13. Sem banco, sem mudança no jogo. A 0.42.0 saiu na Play, mas o `ios.yml` falhou no Mac.

### Correção
- `AppleSignInButton.ios.kt`: `ASAuthorizationAppleIDButtonType` é `Long` no Kotlin/Native, com constantes de topo, então
  `ASAuthorizationAppleIDButtonType.ASAuthorizationAppleIDButtonTypeSignIn` não existia (`Unresolved reference`). Agora é a constante de topo
  `ASAuthorizationAppleIDButtonTypeSignIn`. O estilo é `enum class` de verdade e segue `ASAuthorizationAppleIDButtonStyle.ASAuthorizationAppleIDButtonStyleWhite`.
- Conferi todos os nomes Apple do `iosMain` do lote com o compilador: `compileKotlinIosSimulatorArm64`, `compileTestKotlinIosSimulatorArm64` e
  `compileKotlinIosArm64` compilam no Windows (as klibs de plataforma estão no `~/.konan`). O `tools/release-check.sh` passa a rodar o do simulador, e a
  skill `dev-cycle` e o MEMORY ganham a lição (NS_ENUM vira `Long` com constantes de topo ou `enum class`; conferir com `klib dump-metadata`).

## [Site] — 2026-10-26 · Política de privacidade e regras da comunidade (#57)

Sem versão do app (só `site/`, commit com `[skip ci]` e publicação com `gh workflow run pages.yml --ref main`). Refs #57.

### Site
- `site/privacy.html` reescrita em pt, en e es (âncoras `#pt`, `#en`, `#es`): resumo por plataforma, inventário de dados com
  finalidade, base legal (LGPD art. 7º), quem recebe e retenção, anúncios premiados (Android, opcionais, quando disponíveis),
  Supabase na região Canadá, transferência internacional, direitos do titular e exclusão de conta pelo app, menores (ECA
  Digital), denúncias e bloqueio (a partir da 0.42.0), compras e push; revisão do Tech Lead aplicada (sem prazo fixo de 24 h, nome do Google vira nome de guerra público, tipos de push).
- `site/terms.html` nova: regras da comunidade e termos de uso nas três línguas; rodapé do `site/index.html` linka as duas páginas.

## [0.42.0] — 2026-10-26 · Denunciar e bloquear jogadores, Entrar com a Apple e pipeline da App Store (#58, #13, #56)

App 0.42.0 (versionCode 109). Lote de três itens, nesta ordem de integração: #56 (infra do iPhone), #58 (segurança entre jogadores, com a migração
`player_safety` já aplicada no banco) e #13 (Entrar com a Apple). Refs #58, #13, #56.

### #58 · Denunciar, bloquear e filtro de nome de guerra

`player_safety` (`supabase/safety.sql`), aplicada no banco em 26/10, antes de ligar o app novo na Play.

#### Banco
- Tabelas `player_blocks`, `player_reports` (motivo `name|abuse|cheat|other`, contexto `ranking|search|friends|match|result`, sem texto livre),
  `name_terms` e `name_allow` (lista de termos pt/en/es com exceções), `name_resets` (`on delete cascade`) e `moderation_push_log`;
  `profiles.suspended_until`. RLS ligado; denúncias e listas sem política (ninguém lê pelo app).
- Filtro de nome no servidor (`name_is_offensive`: minúsculas, acento, leet, separador, letra repetida; termo de 5+ letras vale como pedaço, menor só como
  palavra inteira; exceções contra Scunthorpe). **Nunca dá erro**: no `profiles` o nome ofensivo mantém o anterior (insert vira
  `Comandante-xxxxxx`), e as cópias do cliente (`online_matches`, `friendships`, `ranked_season_stats`) usam o nome do perfil. O app antigo grava a carreira
  inteira num upsert só, e um erro ali perderia o XP. Nome trocado à força não volta por 30 dias.
- Bloqueio nos dois sentidos, todo no servidor (vale para o app antigo): política de leitura das salas, `join_online_match`, `find_quick_offer`, criar sala com
  convite, pedido de amizade e `search_commander`. `block_player` desfaz a amizade e encerra as salas mirando um no outro. O ranking não esconde bloqueado;
  só o **suspenso** sai (`leaderboard_*`, `my_rank`, `season_trophies`).
- `report_player` (`ok|already|limit|self|invalid`, 10 por dia, `already` = mesmo motivo contra o mesmo jogador no dia), troca automática do nome com 3 denunciantes
  distintos (fora `is_test`) em 7 dias, e push ao John no máximo 1 por hora com texto fixo. O e-mail do aviso fica só no banco (`moderation_notify_emails`, copiado de `ads_test_emails` por SQL).
- Moderação pelo SQL do Supabase: `reports_pending()` e `review_report(jogador, 'dismiss'|'reset_name'|'suspend', dias)`; `purge_moderation()` apaga denúncias e
  trocas de nome com mais de 12 meses (rodada diária da esteira, sem pg_cron).
- `drop view public.leaderboard` (nunca usada por nenhuma versão do app; ignorava o RLS de `profiles`).
- Termo curto (`word`) também vale contra um segundo conjunto de palavras, sem leet: dígito, símbolo e a troca de minúscula para maiúscula separam
  (`Fuck1`, `Puta1`, `FuckBoy`, `PorraLouca` reprovam; `Hancock`, `Dickens`, `Fagundes` e `Temporada` passam). Mesmo conjunto em `NameFilter.tokensPlain`.
- Nomes atuais que violam: 0 de 166 contas na conferência, então a troca em massa da migração não muda nada.
- Ensaio que desfaz tudo: `supabase/tests/safety_ensaio.sql`.

#### App
- Popup compartilhado de Denunciar / Bloquear (`ui/PlayerSafetyPopup.kt`) no ranking, na busca, nos amigos, em "adversário encontrado" e no resultado
  da partida online; em Ajustes, lista de bloqueados com Desbloquear e links para a política de privacidade, as Regras da comunidade e o contato
  (abre a política do site, sem e-mail no app). Cadastro mostra "Ao criar a conta você aceita as Regras da comunidade".
- `game/NameFilter.kt` (mesma regra e lista do servidor) filtra o nome ao criar conta e ao trocar no Perfil (`set_username`), e mascara nome de adversário vindo de app antigo.
  Aviso único "Seu nome foi trocado" quando o servidor troca à força.
- "Fale conosco" abre a seção Contato da política (`privacy.html#contato-<língua>`); a página aceita a âncora dentro da seção.
- Provocação desconhecida deixa de aparecer (antes o código cru ia para a tela e um cliente alterado mandava texto livre).
- Textos em pt, en e es; sem prazo de 24 h nos textos.
- Testes: `NameFilterTest`, `PlayerSafetyTest`, `TauntTest` e `NameTermsParityTest` (JVM, compara com o `safety.sql`).

### #13 · Entrar com a Apple no iPhone

#### App
- iPhone: botão oficial **Entrar com a Apple** acima do Google (App Store 4.8), com a dica "Já tem carreira? Escolha COMPARTILHAR MEU E-MAIL". Mesmo e-mail verificado cai na mesma carreira; "ocultar meu e-mail" cria conta separada e a Conta mostra "E-mail oculto pela Apple".
- Nome da Apple só se o convidado não tinha nome e a carreira da nuvem é nova (`appleInitialName`), aplicado depois da fusão; nome repetido ganha sufixo `nome-xxxx` e, se ainda assim o servidor recusar, a conta fica com o nome da nuvem. A sessão segue com o nome que já está na nuvem (não "Comandante", que repetido quebraria o `unique` de `profiles.username`). Android não muda (`AppleAuth.supported = false`, botão ausente).
- Excluir conta com identidade Apple reautentica na Apple (cancelar cancela a exclusão) e chama a Edge `apple-revoke`; a conta é apagada mesmo se a revogação falhar.
- `afterIdTokenLogin` compartilhado com o Google; `CloudApi.signInWithApple`, `authProviders`, `revokeApple`; `DeleteAccountResult`. 5 textos novos em pt/en/es. Testes: `AppleAccountTest`.
- iOS: `iosApp.entitlements` com `com.apple.developer.applesignin` e `CODE_SIGN_ENTITLEMENTS` no target; sha256 e base64url movidos para `CryptoUtils.ios.kt`.

#### Servidor
- Edge Function nova `apple-revoke` (`verify_jwt` ligado, WebCrypto, sem biblioteca). **Não implantada**: os secrets `APPLE_TEAM_ID`, `APPLE_SIWA_KEY_ID` e `APPLE_SIWA_KEY_P8` são do John. Sem eles a Edge responde `{revoked:false, reason:"not_configured"}`, registra no log e a exclusão de conta Apple não revoga o token na Apple.

---

### #56 · Pipeline do iPhone para a App Store

#### Infra
- Workflow novo `.github/workflows/ios-release.yml` (autorizado pelo John na #56), **só com `xcodebuild`, sem fastlane**: archive Release
  com assinatura ad hoc local (plano A; entitlements do projeto) e exportação assinada pela assinatura em nuvem da Apple, com a chave da API do App Store Connect
  (`-allowProvisioningUpdates` + `-authenticationKey*`). Envio ao TestFlight pelo próprio export (`destination = upload`). Build = número do run.
- Ensaio em três níveis, job verde nos três: sem secrets só o archive; com secrets e `enviar=false` gera o `.ipa` assinado (artefato de 7 dias);
  `enviar=true` sobe para o TestFlight. Disparo automático depois do `ios.yml` verde só com a variável `IOS_APPSTORE_LIVE=true`.
- `Info.plist`: `ITSAppUsesNonExemptEncryption = false` e `CFBundleVersion = $(CURRENT_PROJECT_VERSION)`; scheme compartilhado `iosApp` e `iosApp/ExportOptions.plist`.
- `ios.yml` e o `.ipa` do Sideloadly não mudam. A chave `.p8` vive só num arquivo temporário do runner (modo 600), apagado no fim.
- Passo a passo e secrets do John em docs/BUILD.md, "iPhone na App Store".

## [0.41.0] — 2026-10-26 · Conquistas e placar do Google Play Games, desligados (#48)

App 0.41.0 (versionCode 108). Refs #48. Sem banco.

### App
- Play Games Services v2 (`com.google.android.gms:play-services-games-v2` 21.0.0, aprovado pelo John em 25/10), só em `androidMain`. **Entra inerte**: com `pgsAppId` (gradle.properties) e `res/values/games-ids.xml` vazios o SDK nem inicia, sem login do Play Games e sem atalho no Perfil. Ativação numa versão seguinte, só com os IDs do Play Console (docs/BUILD.md).
- 7 conquistas (Primeira vitória, Batismo de fogo, Frota intacta, Semana no convés, Caçador de cascos, Veterano da ranqueada, Capitão de Corveta) e o placar "Ranqueada: melhor pontuação" (espelho dos pontos da temporada; o placar real segue no Supabase). Quem já jogava recebe pela carreira (vitórias, navios afundados, patente, sequência do diário) ao autenticar.
- `game/Achievements.kt` (regra pura, constantes `private const val`) com `AchievementsTest`; `expect object GameServices` (Android real, iPhone vazio); atalho "Conquistas" no Perfil só com `supported`. Novidades da 0.41.0 nas três línguas.
- R8: `assembleRelease -PqaSign` sem regra faltando; o APK minificado abre e joga no emulador com os IDs vazios.

## [0.40.0] — 2026-10-26 · Desafio da semana (#47)

App 0.40.0 (versionCode 107). Refs #47. Banco: migração `weekly_challenge` (`supabase/weekly.sql`).

### App
- Diário de bordo ganha o bloco **Desafio da semana** abaixo do desafio do dia: missão, barra de progresso, prêmio fixo
  (◆250 + 5 milhas) à vista, **Resgatar** e o tempo até a segunda-feira. O cartão do menu mostra o semanal quando o diário
  do dia está todo feito, e o chip "prêmio esperando" também acende com a meta da semana batida.
- O progresso é do servidor (o aparelho não informa nada): `weekly_status` é lido junto com o diário (ao abrir, ao voltar
  do segundo plano e depois de partida). `game/WeeklyChallenge.kt` (texto da missão, fração, `canClaim`, desfecho),
  contrato novo `weeklyStatus`/`claimWeekly` em `Cloud` (Android e iOS), textos nas três línguas, Novidades da 0.40.0.
  Testes `WeeklyChallengeTest`.

### Banco
- Semana de segunda 00h a domingo 23h59 de Brasília (`brt_week_start()`). Missão em rodízio fixo pelo número da semana,
  igual para todos e sem sorteio: `ONLINE_PLAY_5` (5 partidas online com combate dos dois lados, mesma prova do
  `award_online_match`), `CHECKIN_5` (check-in em 5 dias da semana) e `RANKED_WIN_3` (3 ranqueadas vencidas, com combate dos dois lados e sem `result_conflict`).
- `weekly_claims` (RLS, só leitura do que é seu), `weekly_status()` e `claim_weekly()` (`ok | already | not_done |
  no_wallet | not_eligible`; grava o valor realmente pago, milhas até o `miles_cap`). Pago por
  `dobroes_apply(..., 'weekly', <segunda>)`, **fora** do teto de 500/dia; conta `is_test` não recebe. Locks
  `weekly:<uid>` -> `dobroes:<uid>` -> perfil. Índices novos `online_matches (host_id, created_at)` e `(guest_id, created_at)`.
- `app_config`: `weekly_enabled`, `weekly_doubloons` (250), `weekly_miles` (5). Ensaio `supabase/tests/weekly_ensaio.sql`.
  App antigo não vê o semanal; nada do diário muda.

### Documentação
- README (jogo e especificação), HISTORY, MEMORY, `docs/QA_TEST_PLAN.md` (WEK-01 a WEK-06), `docs/DESIGN_SYSTEM.md`.

---

## [0.39.0] — 2026-10-26 · Pedido de avaliação na Play (#45)

App 0.39.0 (versionCode 106). Refs #45. Sem banco.

### App
- Play In-App Review (`com.google.android.play:review-ktx` 2.0.2, aprovada pelo John em 25/10): ao voltar ao menu depois de uma vitória que seja a 3ª da carreira (ou depois dela, se o momento passou) ou que suba de patente, o app pede a avaliação da Play sem sair do jogo. Nunca depois de derrota, nunca dentro da partida e nunca com outro popup na tela; sem pergunta prévia (política da Google).
- Limites: 1 pedido a cada 30 dias e 3 na vida da instalação (marcas locais `review_last_ask`, `review_ask_count`, gravadas antes do pedido). Aparelho do Firebase Test Lab nunca pede. A Google aplica a cota dela e pode não mostrar nada; o jogo segue igual.
- `game/ReviewPrompt.kt` (regra pura, constantes `private const val`), `expect object StoreReview` (Android real, iPhone sem pedido), testes `ReviewPromptTest`. `-PreviewFake=true` usa o `FakeReviewManager` no debug (`BuildConfig.REVIEW_FAKE`; o release fixa `false`).
- Novidades da 0.39.0 nas três línguas. R8: `assembleRelease -PqaSign` compila; a lib usa as regras de consumidor da AAR.
## [0.38.0] — 2026-10-26 · Convide um amigo (#44)

App 0.38.0 (versionCode 105). Refs #44. Banco: migração `referral` (`supabase/referral.sql`).

### App
- Amigos → cartão **Convidar amigo**: código de 6 caracteres (sem 0/O/1/I), **Compartilhar** (seletor do aparelho com texto,
  link da Play e código) e **Tenho um código de convite**. Sem link mágico: a Install Referrer API seria dependência nova.
- Popups "Convite aceito" (amizade criada na hora), "◆100 pela 1ª partida online com convite" e "Seu convite rendeu"
  (lido em `referral_status` ao abrir o menu, marcado com `referral_ack`). O app pede `referral_settle` depois de cada
  recompensa online; o aparelho nunca credita.
- Contrato novo `shareText(text)` (`data/UpdateChecker.kt`; Android `ACTION_SEND`, iOS `UIActivityViewController`).
  `game/Referral.kt` (código, texto do compartilhamento, status), `ui/ReferralCard.kt`, `ui/ReferralPopup.kt`, textos
  nas três línguas, Novidades da 0.38.0. Teste `ReferralTest`.

### Banco
- `referral_codes`, `referrals` (RLS: só leitura do que é seu) e `referral_tries`. RPCs `referral_my_code`,
  `referral_redeem` (`ok | invalid | self | already | too_old | not_eligible | disabled | too_many`), `referral_settle`
  (`paid | pending | none | already | not_eligible | no_wallet`), `referral_status` e `referral_ack`.
- Pago por `dobroes_apply(..., 'referral', ...)`, fora do teto online. Quem convida: 1 prêmio por dia (Brasília) e 10 no
  total; acima disso a amizade fica e só o convidado recebe. Convidado com conta de até 7 dias; `is_test` e QA não contam
  (QA com `referral_allow_qa`). Locks `referral:<uid>` (do menor para o maior uuid) antes de `dobroes:<uid>`.
- `app_config`: `referral_enabled`, `referral_doubloons_inviter`, `referral_doubloons_invitee`, `referral_daily_limit`,
  `referral_total_limit`, `referral_new_account_days`, `referral_bad_tries_per_day`, `referral_allow_qa`.
- Ensaio `supabase/tests/referral_ensaio.sql` (desfaz tudo).

## [0.37.0] — 2026-10-26 · Aviso de retorno (2 e 5 dias) e prêmio de retorno (#42)

App 0.37.0 (versionCode 104). Refs #42. Banco: migração `daily_return_bonus` (`supabase/daily.sql`).

### App
- Aviso de retorno por notificação LOCAL (sem servidor de push, também no iPhone), só com conta e "Lembrete diário"
  ligado. 2 dias sem abrir: o lembrete das 19h troca o texto. 5 dias: um aviso às 12h e o das 19h daquele dia não sai.
  No máximo 1 aviso de retorno a cada 7 dias; em carência do prêmio o aviso sai sem prometer prêmio. Depois do dia 5,
  nada até o jogador abrir o app.
- `game/ReturnReminder.kt` (plano puro), `DailyReminder` recebe o plano e os textos (Android guarda o plano e o
  receiver escolhe o texto; iOS agenda os pedidos já com o texto de cada dia). Marcas locais `last_open_day`,
  `last_return_notice_day`, `last_return_bonus_day`. Linha "Prêmio de retorno" no Diário de bordo.
- Textos nas três línguas, Novidades da 0.37.0, testes `ReturnReminderTest`.

### Banco
- `daily_claims.kind` aceita `'return'`. `daily_checkin()` paga ◆100 + 3 milhas quando o último check-in foi há 5 dias
  ou mais (carência de 30 dias, `dobroes_apply` com `reason = 'return'`, fora do teto de 500/dia, conta `is_test` não
  recebe, sem carteira só registra e paga as milhas). `daily_checkin` e `daily_status` ganham colunas (`return_*`),
  o app antigo lê por chave. `app_config`: `daily_return_days`, `daily_return_cooldown_days`, `daily_return_doubloons`,
  `daily_return_miles`.
- Ensaio `supabase/tests/daily_return_ensaio.sql` (desfaz tudo).

## [0.36.0] — 2026-10-26 · Primeira partida guiada e presente de boas-vindas (#43)

App 0.36.0 (versionCode 103). Refs #43. Banco: migração `welcome_gift` (`supabase/welcome.sql`).

### App
- Popup "Primeira missão" no menu para quem tem 0 partidas e nunca fez nem pulou a guiada. Partida Clássica contra a
  IA no nível fácil (`Ai(easy = true)`: tiro aleatório, sem perseguir acerto nem sonar), dicas em 4 passos
  (`GuidedTip`) e "Pular" sempre visível. A dica não realça casa nem altera célula.
- Presente de ◆150 + 5 milhas ao terminar ou pular, pago pelo servidor; o app só pede (`claimWelcomeGift`) e mostra o valor
  devolvido. Convidado: o app guarda `welcome_pending` e resgata no primeiro login. Ajustes → "Rever partida guiada".
- `game/GuidedMatch.kt` (passos puros), `ui/GuidedOverlay.kt`, `ui/WelcomeGiftPopup.kt`, textos nas três línguas,
  Novidades da 0.36.0. Testes `GuidedMatchTest` e `WelcomeGiftTest`.

### Banco
- `welcome_gifts` (RLS, só leitura da própria linha), `claim_welcome_gift()` (`ok | already | not_eligible | no_wallet`,
  `dobroes_apply` com `reason = 'welcome'`, fora do teto online) e `welcome_gift_reset(uuid)` (administrador, só QA).
  `app_config`: `welcome_gift_enabled`, `welcome_gift_doubloons`, `welcome_gift_miles`, `welcome_gift_since`.
- Ensaio `supabase/tests/welcome_ensaio.sql` (desfaz tudo).

## [0.35.0] — 2026-10-26 · Treino contra a IA na partida rápida e aviso de atualização (#41, #46)

App 0.35.0 (versionCode 103). Refs #41, #46. Sem mudança de banco, de RPC nem de contrato de rede.

### Adicionado
- **Treino contra a IA enquanto a partida rápida procura (#41).** Aos 20 s em `SEARCHING`/`HOSTING` de partida
  rápida o diálogo de espera ganha "Treinar contra a IA enquanto procuramos". A sala segue aberta e abre-se uma
  partida normal contra a IA, com a faixa fixa "Treino contra a IA · procurando adversário" (nunca nome, patente
  ou avatar de jogador) e o botão "Parar de procurar" (fecha a sala; o treino vira partida comum). Quando alguém
  entra: aviso "Adversário encontrado" por 3 s e troca para o posicionamento online; o treino é descartado (sem
  XP, estatística ou desafio do dia) e as mensagens que chegam nos 3 s são repetidas na partida online. Milha só
  gasta na online; contra a IA continua zero dobrões. Sair do treino para o menu fecha a sala. Regras puras em
  `game/QuickPractice.kt` (`QuickPracticeTest`).

### Corrigido
- **Aviso de atualização (#46).** O "Depois" era um booleano da sessão: quem o tocava numa versão não via a
  seguinte até matar o app. Agora `dismissedUpdateVersion` guarda a versão dispensada e o popup volta com versão
  maior; a consulta no retorno ao app tem intervalo mínimo de 5 min. Regras em `game/UpdatePrompt.kt`
  (`UpdatePromptTest`).

---

## [0.34.14] — 2026-10-26 · API de idade do AdMob e hash do Gradle (#53, #54)

App 0.34.14 (versionCode 101). Refs #53, #54. Sem mudança de banco, de RPC, de contrato de rede nem de regra de
idade.

### Alterado
- **#53, anúncio: `setAgeRestrictedTreatment`.** Os setters obsoletos `setTagForUnderAgeOfConsent` e
  `setTagForChildDirectedTreatment` do `RequestConfiguration` saem; entra o tratamento único do SDK 25.5.
  O mapeamento vai para `AgeRules` (commonMain, testável): `AdAgeTreatment` e `AdAudience.treatment` no lugar de
  `childDirected`; `underAgeOfConsent` passa a ser derivado (só o adulto fica sem marca). Adulto UNSPECIFIED (explícito,
  a config do SDK é global), adolescente e desconhecido TEEN (`npa=1`, PG), criança CHILD (`npa=1`, G). O
  `setTagForUnderAgeOfConsent` do UMP e o `setMaxAdContentRating` ficam. Teste novo das 4 faixas.
- **#54, build: `distributionSha256Sum`** no `gradle-wrapper.properties` (hash oficial do Gradle 8.14.3, que a
  `main` já usava). O wrapper recusa distribuição adulterada ou corrompida, local e no CI. Verificado com
  `GRADLE_USER_HOME` limpo: hash certo baixa e imprime 8.14.3; hash errado falha com "Verification of Gradle
  distribution failed". Nenhum workflow mudou.

---

## [Sem versão de app] — 2026-10-25 · Banco: anon sem EXECUTE em 6 RPCs antigas (#52)

Só banco e docs, commit `[skip ci]` (nada publicado). Sem versão de app nem de `app_releases`.

### Banco
- `daily_checkin()`, `claim_daily_challenge(text, integer)`, `join_season(text)`, `claim_season_end()`,
  `buy_miles(integer)` e `claim_feedback(uuid)` tinham só `revoke all ... from public`, o que não tira o
  grant explícito que o Supabase dá a `anon`. Agora `from public, anon` no arquivo (`daily`, `season`,
  `economy`, `feedback`), com o revoke logo depois do `create` do `buy_miles` (o arquivo faz `drop` + `create`).
  Migração `revoke_anon_rpcs_antigas` com só as 6 linhas. `authenticated` e `service_role` mantêm o grant.
- Sem efeito para o jogador: as 6 já recusavam `auth.uid()` nulo por dentro e o app só as chama com sessão.
- Ensaio novo `supabase/tests/anon_grants_ensaio.sql` (desfaz tudo). Antes: `anon` executava as 6. Depois:
  nenhuma, e a chamada REST com a chave anônima devolve 401 / `42501` nas 6.

---

## [0.34.13] — 2026-10-25 · Kotlin 2.3 e SDK de anúncios 25.5 (#38)

App 0.34.13 (versionCode 100). Refs #38. Sem mudança de banco, de RPC nem de contrato de rede. Sobe a
stack (aprovado pelo John em 25/10; README → Especificação técnica e HISTORY).

### Alterado
- **Kotlin 2.1.0 → 2.3.21**, **Compose Multiplatform 1.7.3 → 1.10.3** (Material3 1.9.0, `iosX64` mantido),
  **AGP 8.7.3 → 8.13.2**, **Gradle 8.11.1 → 8.14.3** (wrapper regerado), **`play-services-ads` 25.2.0 → 25.5.0**
  (tira a `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` obsoleta que a Play apontava; entra `hsdp` 2.0.1 transitivo).
  `kotlinx-coroutines` sobe junto, via Compose. Firebase BOM, Billing, UMP e Age Signals ficam como estavam.
- `compose.runtime/foundation/material3/ui/...` (atalhos obsoletos no CMP 1.10) viram coordenadas do catálogo
  (`gradle/libs.versions.toml`); `-Xexpect-actual-classes` silencia o aviso Beta repetido pelo Kotlin 2.3;
  `quadraticBezierTo` → `quadraticTo` em `DoubloonArt`. Sem mudança de regra nem de tela.
- Verificado: 151 testes JVM verdes, `compileCommonMainKotlinMetadata` e `assembleRelease` (R8) sem aviso novo
  do R8; release minificado no Pixel_6 (convidado, partida contra a IA, loja, ajustes) sem FATAL.

---

## [0.34.12] — 2026-10-25 · R8, edge-to-edge e telas grandes (#37)

App 0.34.12 (versionCode 99). Refs #37. Sem mudança de banco, de RPC nem de contrato de rede.

### Adicionado
- **Telas grandes (tablet, dobrável, Chromebook):** o manifesto não trava mais a orientação
  (`resizeableActivity="true"`); a `MainActivity` pede retrato só quando o menor lado é menor que 600 dp,
  então o celular fica igual. O conteúdo fica centralizado com no máximo `Naval.contentMaxWidth` (600 dp),
  popups incluídos; a batalha em paisagem põe alvo, frota própria e habilidades lado a lado
  (`boardLayout`, `BoardLayoutTest`). O modo 2 jogadores não gira quando a tela já é horizontal.
- `configChanges` ampliado (`smallestScreenSize|density|keyboard|navigation`): dobrar, desdobrar ou dividir a
  janela não recria a Activity, e a partida em andamento não se perde.
- O posicionamento limita o tabuleiro pela altura (`placementBoardSideDp`), e a batalha empilhada (dobrável
  aberto, tablet em retrato ou janela dividida) reserva o anúncio e 200 dp para a frota. Os painéis de sair e de
  falas também respeitam a largura máxima; a batalha lado a lado para em 1100 dp.
- Opção `-PqaSign`: assina o `assembleRelease` com a chave de depuração, só para o QA instalar o release
  minificado no emulador (docs/BUILD.md). O CI tem o keystore e nunca passa por ela.

### Alterado
- **R8 ligado no release** (`isMinifyEnabled` e `isShrinkResources`) com `composeApp/proguard-rules.pro`
  (keep do Age Signals 0.0.4 e do Credential Manager). O `mapping.txt` vai dentro do `.aab` e a Play o extrai
  no envio; `.github/workflows` não mudou. `res/raw/sfx_miss.wav` (sem uso) sai do pacote.
- **Edge-to-edge:** todas as telas e popups usam `Modifier.navalSafeArea()` (barras do sistema +
  recorte da câmera, sem o teclado, que o Android e o iOS já tratam) no lugar de `WindowInsets.systemBars`.
- `androidx.activity:activity-compose` 1.9.3 → 1.10.1 (minor).

---

## [0.34.11] — 2026-10-25 · Correção do build do iPhone: `OPEN_MAX` é macro do Darwin (#34)

App 0.34.11 (versionCode 98). Refs #34. Só código/ferramenta, sem banco.

### Corrigido
- O CI do iOS da 0.34.10 falhou no `ComposeApp.h` (`@property (readonly) int32_t OPEN_MAX`): `OPEN_MAX` é macro do
  `<limits.h>` do Darwin e o `Wallet` tinha uma constante pública com esse nome. Renomeada para `OPEN_LIMIT`; a
  `OnlineAwardQueue.MAX` virou `MAX_PENDING` (`MAX` é macro do Foundation). Nenhuma mudança de comportamento. Terceira
  falha de iOS do dia (`CHILD_MAX` na 0.34.8, `toSortedSet` na 0.34.9, `OPEN_MAX` aqui).

### Processo
- **Trava de colisão com macro C/Darwin no `tools/release-check.sh`**, quando o push mexe no `commonMain`/`iosMain`: reprova
  `val`/`var`/`const val` público (com ou sem anotação) em CAIXA_ALTA cujo nome esteja em `tools/c-macros.txt` (728 nomes: `#define` de limits, errno,
  signal, stdint, stdio, stdlib, unistd, math, float... do NDK Android 26.1 e clang 17, mais nomes Darwin acrescentados à
  mão), seja `MAX`/`MIN` ou termine em `_MAX`/`_MIN`. Testada nos dois sentidos (falha com `OPEN_MAX` e `MAX`, passa
  depois). Os metadados do `commonMain` (0.34.10) não pegam esse tipo de erro. Lição no MEMORY §6 e na skill `dev-cycle`.

---

## [0.34.10] — 2026-10-25 · Correção do build do iPhone: `toSortedSet` (#34)

App 0.34.10 (versionCode 97). Refs #34. Só código/ferramenta, sem banco.

### Corrigido
- O CI do iOS da 0.34.9 falhou no `Wallet.kt` (`Unresolved reference 'toSortedSet'`): `toSortedSet` é API só da JVM
  e não existe no `commonMain` (Kotlin/Native). Trocado por `sorted()` (mesma ordem; o conjunto já não repete). O
  `WalletTest` cobre. Busca no `commonMain`/`commonTest` por outras APIs só da JVM: nenhuma.

### Processo
- **`compileCommonMainKotlinMetadata` pega esse erro sem Mac** (confirmado: com `toSortedSet` falha, sem ele passa;
  `compileKotlinIosSimulatorArm64` é pulado no Windows). Entrou na skill `dev-cycle` (§3) e no
  `tools/release-check.sh`, que o roda quando o push mexe no `commonMain`/build (no CI Linux e no Windows com
  `TMP=D:\tmp`; `RELEASE_CHECK_SKIP_METADATA=1` pula). Lição no MEMORY §6.

---

## [0.34.9] — 2026-10-25 · Saldo de dobrões no servidor (#34)

App 0.34.9 (versionCode 96). Refs #34. Banco: `supabase/dobroes_saldo.sql` (migração `dobroes_saldo`,
**aplicada**, inerte: nenhuma carteira aberta), mais o texto novo de `daily_checkin`, `claim_daily_challenge`,
`join_season`, `claim_season_end`, `buy_miles`, `claim_feedback` e `ad_reward_start`. Ensaio que desfaz
tudo: `supabase/tests/dobroes_saldo_ensaio.sql`. Parte (e) do #15; destrava a venda aberta, que segue
desligada (`real_billing_enabled = 'false'`).

### Mudou para o jogador
- **Contra a IA não rende mais dobrões** em nenhum resultado, derrota inclusa (decisão do John, 25/10):
  vira treino, com XP e estatísticas. A tela de resultado mostra a nota de treino, e o botão de dobrar a
  vitória só existe em partida online.
- **Dobrões vêm de**: partida online (o servidor confere a sala e paga), Diário, desafio, passe/temporada,
  compra, Prêmio Beta, anúncio e feedback. Textos da loja ajustados nas três línguas.
- **Compras (pintura, casco, cartucho), passe e milhas pedem internet**: o servidor cobra e entrega, sem
  débito no aparelho. Sem rede ou sem saldo, nada muda.

### Segurança do saldo
- **Carteira por conta** (`dobroes_wallets`) com razão (`dobroes_ledger`, `unique (conta, motivo, ref)`):
  `profiles.credits` só muda por RPC. Com a carteira aberta, o cliente que grava `credits`, `owned` ou
  `fleets` direto é **ignorado** (gatilho `profiles_guard_credits`, sem erro, para o app antigo seguir
  dando 200). Conta sem carteira (legado) funciona exatamente como antes.
- **Abertura** (`dobroes_open`, na primeira entrada do 0.34.9 com a conta): saldo = o **maior** entre o do
  servidor e o do aparelho, até 200.000 (`dobroes_open_max`); compras pendentes entram uma vez e as que o
  aparelho já somou só ganham a entrega (sem soma dupla). O convidado leva a carteira local uma vez.
  `dobroes_open_all()` (só administrador) abre as que sobrarem: **não foi rodada**.
- **Entradas no servidor**: check-in, desafio, fim de temporada, feedback, passe (dobrões extras e pintura da
  estação), compra real/vitrine/Prêmio/anúncio (gatilho em `dobroes_purchases`) e `award_online_match`
  (mesma fórmula do XP, 3 por adversário/dia, teto diário `dobroes_online_daily_cap` = 500, os dois lados
  precisam ter jogado, ranqueada usa o `winner_id` do servidor). **Saídas**: `join_season`, `buy_miles`
  e `dobroes_buy` (preços em `store_items`, oferta do dia recalculada no servidor).
- Anúncio "dobrar vitória": com carteira, `ai:` é recusado e o valor sai do crédito da sala no razão.

### Revisão do Tech Lead (volta 1)
- `buy_miles` e `claim_season_end` pegam o advisory `dobroes:<uid>` antes de `miles_refresh` (sem deadlock com
  `dobroes_apply`); as 3 tabelas novas ficam com `revoke all` para anon/authenticated e `grant select` só
  onde a policy precisa (migração `dobroes_saldo_volta1`); `award_online_match` reaplicada com padrão 500.
- `dobroes_buy(p_kind, p_item, p_request)`: o cartucho usa um id de idempotência gerado no aparelho e guardado
  até a resposta; reenviar o mesmo id não cobra de novo (a assinatura de 2 argumentos saiu, a RPC é nova).
- Loja: segundo toque durante a compra é ignorado e o botão fica desabilitado. Resultado online: `limit`
  mostra o aviso das 3 partidas por adversário; teto diário mostra texto novo (pt/en/es), sem "+0" mudo.
- Ensaio cobre `claim_feedback` (com e sem carteira), o pedido idempotente do cartucho e os privilégios das tabelas.

### App
- `game/Wallet.kt` (abertura, fila de recompensa online reenviada na abertura, IA = 0), `Profile` sem
  `spendCredits`/`grantCredits` (saldo só por `setServerBalance`; `snapshot()` não leva dobrões; `reset()` e
  sair da conta não zeram a carteira), `Cloud` com `dobroesOpen`, `dobroesBalance`, `dobroesBuy` e
  `awardOnlineMatch` (Android e iOS). Ordem na entrada: renovar sessão, fusão da carreira, abrir a carteira,
  reenviar recompensas online, conferir pendentes.
- Testes novos: `WalletTest`, `StoreCatalogTest` (preços iguais ao seed de `store_items`); `AdRulesTest` e
  `PendingCreditsTest` ajustados.

### Ensaio (bloco que desfaz tudo, antes de aplicar)
Saída colada na issue #34. Cobre abertura sem perder nem duplicar, débito sem saldo recusado, IA pagando 0,
`award_online_match` com limites e o app antigo gravando `credits` (aceito no legado, ignorado com carteira).

---

## [0.34.8] — 2026-10-25 · Correção do build do iPhone (#49)

App 0.34.8 (versionCode 95). Refs #49.

### Corrigido
- O CI do iOS da 0.34.7 falhou no `xcodebuild`: a constante `CHILD_MAX` do `AgeRules` vira propriedade no
  `ComposeApp.h` e colide com a macro `CHILD_MAX` do `<limits.h>`. `CHILD_MAX`, `TEEN_MAX`, `ADULT_MIN` e
  `CHECK_VALID_MS` agora são `private`, fora da API exportada para o iOS. Nenhuma mudança de comportamento.

---

## [Sem versão do app] — 2026-10-26 · Ação `vitals` na promoção da produção (#51)

Refs #51. Sem mudança de banco nem de código Kotlin; commit `[skip ci]`, sem versão do app.

### Adicionado
- **`tools/play-rollout.sh vitals <versionCode>`** (só leitura, sem edição): lê `crashRateMetricSet` e `anrRateMetricSet` na Play Developer Reporting API (escopo `playdeveloperreporting`, janela de 3 dias) e imprime uma linha por dia, `vitals: <VEREDITO>` e `vitals_json`, mais tabela no resumo do run. Veredito `ALARME` (falha percebida > 1,09% ou ANR percebido > 0,47% com ≥ 100 usuários no dia), `OK`, `POUCOS_USUARIOS` ou `SEM_DADOS`. Sai com 0 se leu e com 1 só se a leitura falhou. `dry_run=true` roda o autoteste do veredito, sem API.
- **`promote-production.yml`**: opção `vitals` no `action`, descrições novas e `vitals` fora do grupo de escrita da concurrency (como o `status`). `android.yml`, `ios.yml` e `pages.yml` intocados.

### Corrigido (revisão do Tech Lead, volta 1)
- `vitals` falha fechada: métrica ausente (falha, ANR ou `distinctUsers`) num dia com dados e atualidade DAILY ausente viram erro (exit 1); a janela usa a menor atualidade de `crashRateMetricSet` e `anrRateMetricSet`; linhas de outro versionCode são recusadas; autoteste compara no jq (compatível com jq 1.7); `grep -E 'vitals(_json)?: '` no Release.

### Alterado
- `.claude/agents/release.md`, `docs/ESTEIRA.md`, skill `play-store-release` e README: o Release lê o `vitals` antes de cada `advance`; só `ALARME` pausa.

---

## [Sem versão do app] — 2026-10-25 · Promoção para a produção com liberação gradual (#39)

Commit `[skip ci]`, sem subir versão: só `.github/`, `tools/` e documentação (o `android.yml` não muda).
Refs #39. Sem mudança de banco nem de código Kotlin.

### Adicionado
- **Workflow `promote-production.yml`** (só manual) e **`tools/play-rollout.sh`** (openssl, curl e jq; Play
  Developer API v3, edições): ações `promote` (20%), `advance` (50% e 100%), `halt`, `resume` e `status`,
  com `dry_run` (`edits.validate` sem commit). O versionCode é sempre explícito; `concurrency` impede duas
  edições de produção ao mesmo tempo; conflito de edição tenta de novo até 3 vezes.
- **Travas do `promote`:** variável `PLAY_PRODUCTION_LIVE` = `true` (criada `false`), versionCode num release
  concluído da Alpha, maior que todo versionCode da produção, notas e nome copiados da Alpha.
- **Etapa "Em produção" no quadro** (entre Liberado para testes e Concluído; id `b8c48711`): o QA aprovado vai
  para ela e a issue continua aberta; a 100% o Release move para Concluído e fecha.
- Agentes `qa` e `release`, skills `esteira` e `play-store-release` e `docs/ESTEIRA.md` com o fluxo
  Alpha → QA → 20% → 50% → 100%, o halt automático e os gatilhos (falha > 1,09%, ANR > 0,47%, P0).

### Revisão do Tech Lead (volta 1)
- `promote`: trava 3 e recusa em 50% ou mais agora param se a leitura falhar; `attempt` roda com `set -e`;
  `advance` a 100% manda só o release concluído; `halt` sem versionCode pausa o único em andamento.
  Workflow: `status` fora do grupo de concurrency, `persist-credentials: false`, só na `main`.
- Vitals (falha e ANR por versionCode) ficam para a #51; até lá o halt vem da P0 e do log de diagnóstico.

### Pendente do John
- Só `PLAY_PRODUCTION_LIVE = true` depois do *Published* da produção 91 (permissões e Reporting API já feitas).

---

## [0.34.7] — 2026-10-25 · ECA Digital: faixa etária da Play e anúncio não personalizado para menor (#49)

App 0.34.7 (versionCode 94). Refs #49. Banco: `supabase/ads.sql` (chave `ads_min_app_version`, nasce vazia; migração `ads_min_version`, a aplicar na publicação).

### Adicionado
- **Faixa etária da loja (Android):** Play Age Signals API (`age-signals` 0.0.4, beta, dependência aprovada
  pelo John em 25/10). Lida só no primeiro toque num botão de anúncio (o aviso da Play, se aparecer, vem
  nesse momento; nada na abertura do app) e guardada por 24 h no aparelho como faixa (ADULT, TEEN, CHILD
  ou UNKNOWN) com a hora, nunca a idade nem o `installId`.
- **Anúncio por faixa:** adulto segue personalizado. Adolescente, criança e **idade desconhecida** (não
  compartilhou, fora do Brasil, erro ou sem resposta, app fora da Play) recebem anúncio **não
  personalizado**: `tag_for_under_age_of_consent`, `npa=1` e classificação máxima PG; criança também com
  `tag_for_child_directed_treatment` e classificação G. As marcas valem antes do `MobileAds.initialize`,
  de cada carregamento e do UMP (que não mostra formulário para menor, inclusive em "Privacidade dos anúncios").
- **Falha não é guardada:** erro ou tempo esgotado na leitura valem UNKNOWN só naquele anúncio e a Play é
  consultada de novo no próximo toque. O pedido de acesso (que abre o aviso da Play) espera até 60 s; só a
  consulta da faixa tem 5 s, então o anúncio nunca abre por cima do aviso.
- **A idade não sai do aparelho** (os termos da API proíbem uso em publicidade, perfilamento e analytics):
  não vai para a rede de anúncios, o servidor nem o log.
- **Build de prévia/debug com faixa falsa:** `-PageFake=child|teen|adult|unknown` troca o manager pelo
  `FakeAgeSignalsManager` da lib; no release `AGE_FAKE` é sempre vazio.
- **Servidor:** `app_config.ads_min_app_version` (vazia = sem exigência) e `ads_version_ok(uid)` dentro de
  `ads_on_for`: com a chave preenchida, o app Android abaixo da versão deixa de receber anúncio. **Não
  ligado** (decisão pendente do John: ligar com `0.34.7` quando a versão estiver no ar).
- Testes: `AgeRulesTest` (faixas, anúncio de cada faixa, validade de 24 h) e casos `gate_*` em
  `supabase/tests/ads_ensaio.sql`.

### Inalterado
- iPhone (sem anúncio nem leitura de idade). Nenhuma recompensa ou compra de item aleatório (regra registrada).

---

## [0.34.6] — 2026-10-25 · Aviso de lançamento na entrada do jogo (#36)

App 0.34.6 (versionCode 93). Refs #36. Banco: `supabase/launch_notice.sql` (migração `launch_notice`).

### Adicionado
- **Aviso de lançamento** ("Naval Battle Classic chegou à Google Play!"): popup no deque, uma vez por
  conta (a marca fica no servidor, vale em outro aparelho; convidado usa marca local). Duas variações:
  agradecimento ao testador do beta (dobrões e brindes continuam; a partir de agora tudo é pago) e
  boas-vindas ao jogador novo. Textos em pt/en/es; "Entendi" fecha, o voltar do sistema faz o mesmo.
  Aparece depois do popup de atualização, antes de temporada, recompensa de feedback e Diário; nunca
  em partida nem por cima de convite de amigo.
- **Só Android** (decisão do John, 25/10): no iPhone o aviso não aparece, com nenhum texto. O app no iOS
  nem consulta o servidor, e a RPC devolve `enabled = false` para a plataforma `ios`.
- **Interruptor** `app_config.launch_notice_enabled`, nasce `'false'` (não ligado): liga quando a Play
  aprovar a produção e a 0.34.6 estiver nela, sem versão nova.
- **Banco:** tabela `launch_notice_seen` (RLS sem política), `launch_was_beta_tester` (lista
  play/manual/qa por e-mail de login ou `user_id`, aparelho iPhone, ou medalha Beta Tester com conta
  criada antes de `beta_ends_at`; com `beta_ends_at` vazio a medalha não conta), `launch_notice_status`
  e `launch_notice_ack`. Não usa `beta_eligible()`. Ensaio: `supabase/tests/launch_notice_ensaio.sql`.
- Testes: `LaunchNoticeTest` (regra de decisão e textos nas três línguas).

### Compatibilidade
- App antigo não chama as RPCs: não vê o aviso e nada quebra. Funções novas, nenhuma assinatura mudou.

## [0.34.5] — 2026-10-25 · Produção: todo jogador da loja vale; brinde só para QA e o John (#35)

App 0.34.5 (versionCode 92). Refs #35. Só banco (regra de `is_test` e de brinde); sem mudança de Kotlin.

### Alterado
- **Quem vale como jogador** (#35): com `allowlist_enforced = 'true'`, `profiles.is_test` passa a ser
  só robô: conta com e-mail de login no padrão `nome.00000@gmail.com` (robôs da revisão do Google) ou
  com o aparelho dizendo `firebase.test.lab`. Todo o resto vale (ranking, partida rápida, recompensas).
- **Lista de testadores não decide mais `is_test`**: `allowed_players` (play/manual) segue só para o
  gate da licença e a conferência de instalação.
- **Brinde só para QA01, QA02 e o John** (decisão do John, 25/10): `beta_eligible()` passa a ser conta
  `allowed_players.source = 'qa'` ou e-mail da chave nova `app_config.beta_gift_emails` (valor só no
  banco, como `ads_test_emails`). Vale para o Prêmio Beta (`claim_premio_beta`), a vitrine beta
  (`dobroes_store_status`, `apply_dobroes_purchase`) e o Prêmio legado pela Play. Testador antigo e
  conta nova recebem `not_beta` e a aba sem Prêmio nem vitrine. Ninguém perde saldo, itens nem a
  medalha Beta Tester já ganhos. Migração `brindes_so_qa_e_john`.
- **Contas QA** (`allowed_players.source = 'qa'`) ficam fora da regra automática: `is_test` delas segue
  o processo manual do QA.
- **`allowlist_on()`** só lê o interruptor `allowlist_enforced`; não exige mais linha `play`.
- `refresh_all_is_test(p_apply)` mantém o formato de retorno e usa o novo critério.
- Função `is_allowed_player` removida (era a regra antiga de `is_test`).

### Testes
- Ensaio que desfaz tudo: `supabase/tests/allowlist_ensaio.sql` (robô nasce teste, conta comum nasce
  jogador, lista da Play não muda `is_test`, QA intacta, nenhuma divergência depois).
- Ensaio que desfaz tudo: `supabase/tests/brindes_ensaio.sql` (QA 2/2 e John 1/1 com brinde; 14
  testadores antigos e conta nova sem; `claim_premio_beta` = `not_beta` para testador antigo e
  `premio` para QA; medalhas e Prêmios já pagos iguais).
- Passada de produção `refresh_all_is_test(true)` rodada em 25/10: 0 viraram teste, 0 voltaram a
  jogador (15 jogadores, 122 teste); contas QA intactas.

## [0.34.4] — 2026-10-20 · Milhas: texto do popup corrigido (#33)

App 0.34.4 (versionCode 91). Refs #33. Só app: sem banco, sem Edge, sem mudança de regra nem de
preço. Corrige texto de interface.

### Corrigido
- **"COMPRAR %1 MILHAS" no popup de milhas** (#33): a função que monta o texto só trocava `%s`, e a
  frase de compra usava `%1`. Agora a frase usa `%s` e mostra o tamanho do pacote (ex.: "COMPRAR 5
  MILHAS") nos três idiomas.
- **"Você tem 1 milhas"** (#33): saldo de exatamente 1 usa a forma no singular ("Você tem 1 milha",
  "You have 1 mile", "Tienes 1 milla"). Zero e demais valores seguem o plural.

### Alterado
- `tMilesBalance(miles)` em `i18n/Strings.kt`: escolhe singular ou plural para o saldo. Usada no popup
  de milhas e no cartão de dobrões da loja.
- Nova chave `K.MILES_BALANCE_ONE` (pt/en/es).

### Testes
- `MilesTextTest` (commonTest): compra com o número do pacote nos três idiomas (sem `%` sobrando), saldo
  1 no singular, zero e plural para os demais.

## [0.34.3] — 2026-10-19 · Anúncio de teste credita no emulador (#32)

App 0.34.3 (versionCode 90). Refs #32. Só app: sem banco, sem Edge, sem mudança no jogo dos jogadores
(anúncios seguem desligados em produção).

### Corrigido
- **Anúncio premiado de conta de teste não creditava** (#32): no QA a conta de teste sempre recebia o
  bloco de exemplo do Google, que não dispara a confirmação no servidor (SSV), então o vale ficava
  `pending`. Agora, com `ads_enabled = 'test'`, a conta de teste recebe o bloco real do lugar **só em
  emulador** (o Google trata emulador como aparelho de teste, sem clique real). Aparelho físico com
  conta de teste segue com o exemplo. Debug, `.preview` e a produção (`'true'`) não mudam.

### Alterado
- `AdRules.unitFor` recebe `emulator`; `AdRules.isEmulatorBuild` com os sinais de emulador do Android
  (Genymotion incluído). Na dúvida, não é emulador.
- `RewardedAds.runsOnEmulator`: `expect/actual`. Android lê `android.os.Build`; iOS devolve falso.
  Sem dependência nova.

### Testes
- `AdRulesTest`: 16 casos, incluindo a matriz de unidade (debug, produção, conta de teste em emulador e
  em aparelho) e os sinais de emulador e de aparelho comum.

### Commits
- Correção (Refs #32) e versão 0.34.3, nesta mesma entrada.

## [0.34.2] — 2026-10-18 · Correção do teste de Novidades no iPhone (#31)

App 0.34.2 (versionCode 89). Refs #31. Só testes: nenhuma mudança no jogo nem na tela.

### Corrigido
- **CI do iPhone reprovava** `ReleaseNotesTest.primeiraLinhaEhAMinorInstalada` (0.34.1): no simulador o
  teste roda dentro do host do XCTest, e `NSBundle.mainBundle` não é o app, então a versão lida caía
  em "0". A checagem da minor continua valendo no Android (versão do `BuildConfig`) e no
  `tools/release-check.sh` (Info.plist igual ao versionName). A lista não mudou.

### Commits
- Correção do teste (Refs #31) e versão 0.34.2, nesta mesma entrada.

## [0.34.1] — 2026-10-18 · Tela Novidades completa (#31)

App 0.34.1 (versionCode 88). Refs #31. Só app: sem banco, sem Edge, sem mudança no jogo.

### Corrigido
- **Novidades parada na 0.25.0** (#31): a tela não ganhou linha nas minors 0.26.0 a 0.34.0. Agora
  mostra uma linha por minor, de 0.34.0 até 0.26.0, com os textos de `app_releases` em pt, en e es.
  Os textos da lista são fixos no app; ler `app_releases` pela tela segue como melhoria pendente.

### Alterado
- `i18n/Strings.kt`: chaves `RN_V0260` a `RN_V0340` (pt/en/es).
- `ui/ReleaseNotesScreen.kt`: nove linhas em ordem decrescente; a lista ficou `internal` para o teste.
- Skills `dev-cycle` e `play-store-release`: minor nova leva a linha em Novidades.

### Testes
- `ReleaseNotesTest` (novo): primeira linha é a minor instalada, toda chave RN tem pt/en/es, versões
  em ordem decrescente sem repetição. Caso SET-07 no `docs/QA_TEST_PLAN.md`.

### Commits
- `d31d570` Novidades: linhas de 0.26.0 a 0.34.0 e teste da lista (0.34.1)
- `5671500` Skills: minor nova leva linha em Novidades (0.34.1)
- `82ea65b` Docs: caso SET-07 da tela Novidades e decisão no HISTORY (0.34.1)

## [0.34.0] — 2026-10-18 · Anúncios premiados opcionais (preparação, desligados)

App 0.34.0 (versionCode 87). Refs #29. Banco: migração `ads_rewarded_ssv`. Edge nova `ads-reward`
(versão 1, `verify_jwt` desligado). **Tudo atrás de `app_config.ads_enabled = 'false'`**: nesta
versão nenhum botão aparece e o SDK não inicia.

### Adicionado
- **Anúncio premiado em quatro lugares** (só se o jogador tocar): (A) "Dobrar dobrões" no resultado de
  uma vitória contra a IA ou online que rendeu dobrões (até 150, 2 por dia); (B) "Dobrar check-in"
  (+25, o bônus de 300 do 7º dia não dobra) e (C) "Dobrar desafio" (+50) no Diário, 1 por dia cada;
  (D) "Ganhar 1 milha" no aviso de milhas com saldo zero (2 por dia, sem passar do teto). Teto geral
  de 6 anúncios e 375 dobrões por conta e dia (Brasília). Nada de intersticial, banner nem anúncio na
  abertura ou na partida.
- **Servidor decide o prêmio** (`supabase/ads.sql`): `ad_reward_start` grava um vale (15 min) com o
  valor decidido no servidor; o Google confirma pela verificação no servidor (SSV) na Edge
  `ads-reward`, que confere a assinatura ECDSA sobre a query crua (DER para r‖s, chaves de
  `verifier-keys.json` em cache) e chama `apply_ad_reward` (só `service_role`). Crédito uma vez por
  `transaction_id` e por vale, limites conferidos de novo sob o lock `dobroes:<uid>`. Dobrões entram
  por `dobroes_purchases` com `kind = 'ad'` (token `ad:<transaction_id>`) e `dobroes_pending`, o
  mesmo caminho do Prêmio Beta; a milha soma no perfil sem passar de `miles_cap`. Limite contado
  na aplicação: fechar o anúncio não gasta.
- `ads_status(plataforma)`: o que cada lugar ainda pode hoje; iPhone sempre desligado. Conta QA
  (`allowed_players.source = 'qa'`) e e-mails de `app_config.ads_test_emails` (valor só no banco)
  usam a unidade de teste do Google; debug e `.preview` também, sempre.
- Ajustes → **"Privacidade dos anúncios"** reabre o consentimento do Google (UMP), só com o anúncio
  ligado. O UMP aparece antes do primeiro anúncio, nunca na abertura.
- Permissão `com.google.android.gms.permission.AD_ID`, que o SDK injeta, **removida do manifest**
  (`tools:node="remove"`) enquanto o anúncio está desligado: ligar exige versão nova que a devolva e a
  declaração de ID de publicidade atualizada na Play.
- Componente `AdButton` (o `SecondaryButton`, com "Carregando anúncio…" e "Confirmando o prêmio…" na
  legenda), sem token novo. Textos `AD_*` nas três línguas.

### Stack (aprovada pelo John em 18/10)
- `com.google.android.gms:play-services-ads` **25.2.0** e `com.google.android.ump:user-messaging-platform`
  4.0.0, só no `androidMain`, atrás de `RewardedAds` (`expect/actual`; iPhone vazio). A aprovação
  citava a 25.5.0, mas a 25.3.0 em diante traz metadata Kotlin 2.3 e o projeto está no Kotlin 2.1.0:
  a 25.2.0 é a maior que compila sem subir Kotlin nem AGP e sem desligar a checagem de metadata.

### Testes
- `AdRulesTest` (elegibilidade da vitória, teto de 150 e 205, referência, unidade de teste, avisos,
  `Match.wonByAbsence`, `Match.localId`) e `PendingCreditsTest` (token `ad:` repetido soma uma vez).
- Ensaio que desfaz tudo `supabase/tests/ads_ensaio.sql`: callback repetido soma uma vez; vale de
  outra conta, vencido, usado ou inventado não credita; teto de 150 e de 375; 3ª vitória, 2º check-in
  e 3ª milha bloqueados; milha só com saldo zero; iPhone desligado; sala online inexistente recusada.

## [Não lançado] — 2026-10-18 · Correção: compra de dobrões em conta de licença

Sem mudança de app e sem banco. Refs #28.

### Correções
- Compra de dobrões em conta de licença volta a creditar: Edge `dobroes-verify` redeployada
  (versão 6, código igual ao do repositório). A versão 5 em produção não tinha `origem` nem
  `p_origin`, e a compra de teste de pacote caía no caminho legado (`premio_only`): nada era
  creditado. Deploy com `supabase functions deploy`; diff do código implantado vazio.

## [0.33.4] — 2026-10-18 · iPhone vê só o Prêmio Beta na aba Dobrões

App 0.33.4 (versionCode 86). Refs #30. Só app: sem banco, sem Edge, sem secret.

### Mudado
- **iPhone: aba Dobrões só com o Prêmio Beta** (#30, aprovado pelo John na issue): o testador de
  licença vê o cartão "Pegar o Prêmio" (6.500 dobrões, 1× por dia, pelo servidor). Os pacotes pagos
  ficam ocultos no iPhone, sempre (sem a Play não há venda). A aba não fecha mais no iPhone.
- Não-testador no iPhone vê "A compra de dobrões chega em breve.", sem pacote.
- Milhas náuticas compradas com dobrões aparecem no iPhone (não são pacote pago; a confirmar).
- O Prêmio chega ao aparelho por `dobroes_pending` também no iPhone; a repetição das compras da
  Play (`purchasedTokens`) só roda com a Play.

### Testes
- `./gradlew :composeApp:testDebugUnitTest` verde: `StoreViewTest` (iPhone nunca vê vitrine) e
  `PendingCreditsTest` (token `premio:` somado uma vez, mesmo repetido pelo servidor).
- `tools/release-check.sh` verde.

## [0.33.3] — 2026-10-18 · Prêmio Beta pelo servidor e vitrine beta (desligada)

App 0.33.3 (versionCode 85). Refs #28. Mudança no banco (`supabase/dobroes.sql`, migração
`dobroes_premio_beta`: `claim_premio_beta`, `apply_dobroes_purchase` com `p_origin`,
`dobroes_store_status` com `vitrine_beta`, `dobroes_gate_licenca`, `beta_store_enabled` nascendo
`false`) e na Edge `dobroes-verify` (repassa `origem`). **Edge redeployada** (versão 6, igual ao repositório, 18/10; ver Correções).

### Mudado
- **Prêmio Beta sem a Play** (#28): o botão "Pegar o Prêmio" chama o servidor e não abre mais a
  folha da Play. 6.500 dobrões, 1× por dia (dia de Brasília), idempotente. Só testador de licença,
  com `premio_beta_enabled` ligado.
- **Aba Dobrões em duas partes** (#28): Prêmio e vitrine paga. Testador vê o Prêmio e, quando a vitrine
  beta for ligada, os pacotes pagos com um aviso de cobrança. Jogador comum continua só com a venda real.
- **Pacotes pagos para testador: DESLIGADOS** (#28). Desvio do pedido "já agora" da issue: o
  `beta_store_enabled` nasce `false` porque, sem o secret `PLAY_BILLING_SERVICE_ACCOUNT`, um pacote pago
  cobraria e não creditaria. O John liga depois do secret e dos 4 produtos.
- **Prêmio não depende da Play listar o produto** (#28): o Prêmio nunca consulta a Play. Com o Prêmio
  desligado no servidor ou fora da conta de testador, aparece "Prêmio indisponível agora." (texto novo).
- Textos novos em pt, en e es: "Pacotes pagos" e o aviso de cobrança para testador (a aprovar pelo John).

### Corrigido
- Compra de teste da vitrine (origem `vitrine`) credita o pacote; o caminho antigo do Prêmio pela Play
  fica só para apps 0.33.0 a 0.33.2 (sem origem), e sai quando eles saírem.

### Testes
- `./gradlew :composeApp:testDebugUnitTest` verde: `StoreViewTest` reescrito, `DoubloonPackTest` sem o
  critério da Play.
- Banco: `supabase/tests/dobroes_ensaio.sql` (bloco que desfaz) executado no projeto de produção em
  18/10: 23 trechos batem com o esperado (todos os 23 do cabeçalho do arquivo), cobrindo DOB-13 a
  DOB-20, e DOB-21 só no lado do servidor (Prêmio, vitrine, legado, estados da Play, compra real com as
  flags, gate da licença e comparação de versão). O bloco termina em `raise exception` de propósito, e
  a resposta da ferramenta é esse aviso com o `RESULTADO`; nada ficou gravado. Achado do ensaio e
  corrigido nesta versão: `dobroes_gate_licenca` não listava quem tinha só `user_id` em
  `allowed_players` (migração `dobroes_gate_licenca_fix`). DOB-12 segue manual (aparelho).
- Casos novos no `docs/QA_TEST_PLAN.md` (DOB-16 a DOB-21, LOJA-06).
- Estado de produção em 18/10 (conferido, não alterado): `premio_beta_enabled` = `'true'`, `beta_store_enabled`
  = `'false'`, `real_billing_enabled` = `'false'`. A flag do Prêmio já estava ligada antes deste lote; quem
  ligou não se sabe pelo repositório, e o John confirma na issue #28.

### Documentação
- README (loja, compras e roadmap), HISTORY (decisões de 18/10), MEMORY (assunto e pendências).
- Pendência de versionamento: o cabeçalho desta lista usava `0.75.2` (numeração de outra coisa). A entrada
  nova segue a versão do app, como o `release-check` exige; o John decide a numeração.

## [0.75.2] — 2026-10-17 · Conferência de instalação e marca em vez de apagar

App 0.33.2 (versionCode 84). Refs #26. Mudança no banco (migração `push_check_daily`, função
`push_check_daily()`, `register_push_token` redefinida) e nas Edges `push` e `push-check`. Nenhuma
tela nova; o app só recebe a versão.

### Mudado
- **Conferência diária (PENDENTE)** (#26): `push_check_daily()` foi criada e testada, mas a
  conferência diária só roda depois que o John incluir o passo 0 (`select public.push_check_daily();`)
  na skill `esteira`. Até lá ninguém a dispara sozinho; a conferência segue manual (skill
  `beta-testers`). Quando rodar: na primeira rodada do dia (a partir das 8 h de Brasília) dispara; na
  seguinte devolve o resumo (contagens e nomes de usuário, nunca e-mail). Se algum aparelho não
  responder em 2 h, o resumo sai marcado como incompleto. Sem pg_cron e sem workflow novo.
- **Desinstalado é marcado, não apagado** (#26): a Edge `push`, num envio real, marca o token como
  `unregistered` (404/UNREGISTERED) em vez de apagar a linha; os envios seguintes pulam esse token.
  O histórico que o relatório usa fica preservado.
- **Reinstalar zera a marca**: `register_push_token` limpa `check_status` e `checked_at` quando o
  aparelho volta com um token que estava `unregistered`. Token `ok` ou `erro` não é mexido.
- **Edge `push-check`**: não reconfere tokens já `unregistered` e confere em lotes de 10, para caber
  no timeout de 60 s do `pg_net`. Falha de rede vira `erro`, nunca `desinstalado`.

### Documentação
- README (Back-end: marca de desinstalado e conferência diária pendente), HISTORY (decisão de 17/10),
  skill `beta-testers`, `docs/ESTEIRA.md` (passo 0 pendente), `docs/QA_TEST_PLAN.md` (CHK-05 e
  CHK-06, com o ensaio em `supabase/tests/push_check_daily_ensaio.sql`).
- Pendente do John: incluir o passo 0 (`select public.push_check_daily();`) na skill `esteira`.

## [0.75.1] — 2026-10-17 · Diagnóstico das falhas da conferência de compras

App 0.33.1 (versionCode 83). Refs #27. Mudança só no servidor (Edge Function `dobroes-verify`);
o app não muda.

### Mudado
- **Falha da conferência registrada** (#27): a Edge `dobroes-verify` escreve uma linha JSON em
  Logs da Edge por falha, com a etapa e o motivo (`secret_ausente`, `secret_invalido`,
  `chave_privada`, `oauth`, `rede`, `compra_api`). Nunca entra segredo, chave, token de acesso,
  token da compra, corpo de resposta da Google nem mensagem de erro.
- **Falha de rede na compra**: a Edge responde 502 `play_error` em vez de estourar 500 sem registro.
- Resposta ao app inalterada.

### Documentação
- README (Especificação técnica: padrão de log das Edges), HISTORY (decisão de 17/10),
  `docs/BUILD.md` (seção Dobrões: padrão de log).

## [0.75.0] — 2026-10-17 · Compras de dobrões pela Google Play e Prêmio Beta

App 0.33.0 (versionCode 82). Refs #15, #26. Mudança no app (Kotlin) e no banco (migrações
`dobroes_billing` e `push_check`, Edge Functions `dobroes-verify` e `push-check`).

### Mudado
- **Aba Dobrões pela Google Play** (#15): a loja simulada e o limite de R$ 50/dia saíram. A
  compra usa a folha da Play (Google Play Billing, `com.android.billingclient:billing` 9.1.0,
  aprovada pelo John). O preço mostrado é o que a própria Play devolve.
- **Prêmio Beta** (#15): quem está na lista de testadores de licença vê um pacote de 6.500
  dobrões por dia (Tesouro), sem cobrança. Uma vez por dia, dia de Brasília.
- **Servidor decide, aparelho aplica**: a Edge `dobroes-verify` confere a compra na API da Play e
  o banco credita uma vez por token. O aparelho soma o que o servidor devolve e confirma com
  `dobroes_ack`; compras pendentes são conferidas de novo ao abrir a aba, ao voltar ao app e ao
  abrir a conta.
- **Venda para jogador comum fechada**: o interruptor `real_billing_enabled` nasce desligado. Só
  liga depois do saldo autoritativo no servidor (#15 parte e) e da produção na Play.
- **iPhone**: a aba Dobrões fica fechada (StoreKit é issue própria).
- **Conferência de instalação** (#26): a Edge `push-check` pede ao FCM uma validação sem entrega
  para cada aparelho Android e grava se o app está instalado. Relatório (`testers_install_report`)
  só com a lista da Play.

### Banco
- `supabase/dobroes.sql` (`dobroes_billing`): produtos, compras por token, Prêmio Beta, interruptores,
  `apply_dobroes_purchase` (só `service_role`), `dobroes_pending` e `dobroes_ack`.
- `supabase/economy.sql`: `buy_beta_pack` vira `store_retired` (o app antigo recebe o erro e não credita).
- `supabase/push_check.sql` (`push_check`): colunas `checked_at` e `check_status` em `push_tokens`,
  chave `push_check_key`, `push_check_run()` e `testers_install_report()`.

### Documentação
- README (Especificação técnica: biblioteca de billing na stack, Edges novas, conferência de
  instalação e compras), HISTORY (decisões de 17/10), `docs/QA_TEST_PLAN.md` (DOB-01 a DOB-11 e
  CHK-01 a CHK-04), skill `beta-testers` (licença e conferência).

### Pendente do John (não bloqueia a publicação)
- Criar no Play Console os produtos `dobroes_bolsa`, `dobroes_bau`, `dobroes_cofre` e
  `dobroes_tesouro` (ativos, IDs exatos).
- Testadores de licença: a lista "Testadores fechados" já está marcada (17/10). Conferir se as contas QA também estão.
- Permissões financeiras: o John concedeu ao `play-publisher-ci` (17/10 17:57). Trocar por conta de
  serviço própria só para billing (só "Ver informações financeiras" e "Gerenciar pedidos") é o
  recomendado e aguarda decisão do John. Cadastrar o JSON como secret `PLAY_BILLING_SERVICE_ACCOUNT`
  na Edge `dobroes-verify` ainda está pendente.

## [0.74.2] — 2026-10-13 · Site: Android só pela Play Store

App 0.32.2 (versionCode 81). Refs #25. Sem mudança no app (Kotlin): só site, documentação e versão.

### Mudado
- **Android só pela Play Store oficial** (#25, pedido do John): o site (`site/index.html`) não tem mais
  o botão "Baixar o APK direto", os passos de instalação do APK nem a nota da compilação de depuração.
  O botão do topo leva à página de beta tester (inscrição no teste fechado) e o texto da seção Baixar
  diz que o Android é instalado só pela Play.
- O script de "Última compilação" passa a mostrar só o `.ipa`; o selo do topo fica fixo em
  "Android em teste fechado · iOS em beta".
- `site/beta.html`: a dúvida "Já tenho o APK antigo do site instalado" avisa que o site não oferece mais o APK.
- **iPhone igual**: seção `#ios` com o `.ipa` do Sideloadly mantida até o TestFlight.
- Fora do escopo: o CI continua gerando o APK na release `latest` (mexer no `android.yml` precisa do OK do John).
- Documentação: README (como instalar), `docs/BUILD.md` (site), HISTORY e caso INST-07 no `docs/QA_TEST_PLAN.md`.

## [0.74.1] — 2026-10-12 · Só testador registrado vale como jogador

App 0.32.1 (versionCode 80). Refs #23. Sem mudança no app (Kotlin): só banco, documentação e versão.

### Mudado
- **Quem decide `profiles.is_test`** (#23): a 0.32.0 marcava pela `firebase.test.lab`, mas os robôs da
  revisão do Google chegaram sem a marca e com Gmail comum. Decisão do John: vale como jogador
  (ranking, partida rápida, recompensas) só quem tem o e-mail de login na lista "Testadores fechados"
  da Play, quem já abriu o app no iPhone (`device_checks.platform = 'ios'`) ou quem é exceção manual
  por perfil. O resto fica `is_test = true`. Com a regra ligada, a marca vale nos dois sentidos: quem
  entra na lista volta a valer com os pontos que já tinha.
- **Banco** (`supabase/test_accounts.sql`, migração `allowlist_players_structure`): tabela
  `allowed_players` (só estrutura; RLS sem política e sem grant, ninguém lê pelo app), interruptor
  `app_config.allowlist_enforced` (nasce `'false'`), `allowlist_on` (exige o interruptor **e** a lista
  da Play carregada), `is_allowed_player`, `refresh_is_test`, `refresh_all_is_test(p_apply)` (ensaio ou
  passada; recusa rodar com a regra desligada), gatilho `profiles_classify_test` (conta nova já nasce
  classificada) e `report_device_check` reclassificando pela lista quando a regra está ligada
  (`test_lab` vira só diagnóstico). Desligado, tudo funciona como na 0.32.0.
- Contas QA (`aigamesfactory.qa01/qa02`) ficam como conta de teste (`source = 'qa'`): pareiam entre si
  na partida rápida, e a ranqueada entre elas deixa de gravar pontos.
- A lista de e-mails **não está no repositório** (público): é carregada direto no banco e mantida pelo
  passo novo da skill `beta-testers`, que também deixou de citar a tabela `beta_testers` (apagada).
- Testado antes no banco com bloco que desfaz tudo (8 cenários com dados fictícios: testador da
  lista, Android fora da lista, iPhone, exceção manual, QA × QA, volta a valer sem perder pontos,
  interruptor desligado ou sem lista, cliente sem acesso à tabela e à marca).

---

## [0.74.0] — 2026-10-11 · Contas de teste do Google fora do ranking e da partida rápida

App 0.32.0 (versionCode 79). Refs #23 (itens 1 e 2; a limpeza das contas antigas, item 3, segue
pendente da lista conferida pelo John).

### Adicionado
- **Detecção do aparelho de teste** (#23): a cada envio à Play, os testes automáticos da revisão do
  Google (Firebase Test Lab) criavam contas que entravam no ranking e na partida rápida. O Android lê
  `firebase.test.lab` (`data/DeviceCheck.kt`, contrato `isTestLabDevice`) e relata ao servidor uma vez
  por conta e versão (`report_device_check`, guardado em `Profile.deviceCheckSent`); o iPhone relata
  sempre falso, como base de comparação. Sem texto nem tela nova.
- **Banco** (`supabase/schema.sql`, `supabase/test_accounts.sql`, migração
  `test_accounts_out_of_ranking_and_quick_match`): `profiles.is_test` (só o servidor marca, num
  sentido só; gatilho `profiles_guard_is_test` impede o cliente de marcar ou desmarcar),
  `is_test_user`/`my_is_test` e a tabela `device_checks` como log de diagnóstico (conta, versão,
  plataforma e a marca; nada do aparelho).

### Mudado
- Conta de teste fica fora de `leaderboard_overall`, `leaderboard_season`, `my_rank`,
  `season_trophies` e `claim_season_end` (posição e total também a ignoram); `record_ranked_result`
  com conta de teste de qualquer lado não grava nada, e a posição na temporada que ela devolve
  também ignora contas de teste (migração `record_ranked_result_skip_test_accounts`).
- Partida rápida **separa** (não bloqueia) conta de teste de jogador real: política "sala online:
  ler", `join_online_match` e `find_quick_offer`. Vale também para a busca do app antigo. Convite por
  código e de amigo não mudam; contra a IA nada muda.
- Testado antes no banco com bloco que desfaz tudo (7 cenários: marca num sentido só, trava do
  cliente, placares, salas, ranqueada A × T, recompensa de temporada e A × B com soma zero).

---

## [0.73.2] — 2026-10-10 · Animação mais fluida no Android (menu e tabuleiro)

App 0.31.3 (versionCode 78). Refs #22.

### Corrigido
- **Animação travada no Android** (#22, relato de jogador): o desenho fazia trabalho demais a cada
  quadro. Nenhuma mudança visual, de regra, de banco ou de rede.
  - **Menu (`SeaFormation`)**: cada onda criava um degradê novo por coluna de 6 px no corpo e outro
    na espuma, a cada quadro (centenas de shaders por quadro no Android). Agora os dois degradês são
    criados uma vez por tamanho (`drawWithCache`) e só transladados por coluna, com o fade no alfa da
    pintura (mesma conta). O borrifo no casco é sorteado uma vez por navio, na mesma ordem do
    `Random` antigo, em vez de a cada quadro.
  - **Tabuleiro (`BoardView`)**: o `Canvas` único virou uma pilha de camadas na mesma ordem de pintura
    — fundo (abismo e anéis, cacheado), varredura do radar (desenhada uma vez e girada por
    `graphicsLayer`), carta (grade e navios), cortina de fumaça, marcas e efeitos. A varredura não
    redesenha mais grade, navios e marcas a cada quadro, e a fumaça não redesenha mais os 5 navios.
- Medição no emulador Pixel_6 (20 s no menu, `dumpsys gfxinfo`): percentil 99 de 38 → 29 ms e
  *Slow issue draw commands* de 2 → 0; na partida, percentil 99 de 25 → 23 ms.
- Código: `markVisibleDuringRecon` e `shakePattern` (BoardView) e `sprayParticles` (MenuScreen)
  viraram funções puras testadas (`commonTest/ui/BoardRenderRulesTest.kt` e `SeaWaveSprayTest.kt`):
  a leitura do reconhecimento continua só acendendo depois do avião e tiros nunca são ocultados.

---

## [0.73.1] — 2026-10-10 · Arte dos navios: torre da linha sem empilhar e mastro dentro do casco

App 0.31.2 (versionCode 77). Refs #21.

### Corrigido
- **Superestrutura da linha de casco** (#21): a torre da linha (pagode da Imperial, bloco da
  Atlântica, facetada da Fantasma) era desenhada **por cima** da ilha da classe, num ponto que não
  coincidia com ela — sobravam bordas da ponte e o mastro da classe como traço solto. Agora ela
  **substitui** a ilha do encouraçado, do cruzador e do destróier, centrada nela e na mesma pegada
  (não encosta em torre de canhão, reparo antiaéreo nem tubo de torpedo).
- **Chaminés**: as da linha (Imperial 2, Atlântica 1, mais larga) **substituem** as da classe em vez
  de somar (o destróier Imperial chegava a ter 4 encavaladas). A Padrão e a Fantasma ficam com as da
  classe — a Fantasma mantém a silhueta comprada; só a duplicação saiu.
- **Porta-aviões**: não recebe mais torre nem chaminé da linha no meio do convés de voo (caíam sobre
  a pista). Submarino sem mudança.
- **Mastro** (todas as linhas, inclusive a Padrão): as três linhas finas que passavam do costado e
  saíam sobre a água viraram um pé de mastro com sombra e **uma** verga curta e encorpada, sempre
  dentro do casco (≤ 0,62 da meia-boca). No máximo um mastro por navio; a torre facetada não tem.
- Código: `superstructurePlan(type, line)` decide ilha, mastro e chaminés e é testado nas 20
  combinações (`commonTest/design/ShipLayoutTest.kt`); `drawShip` não chama mais
  `drawTower`/`drawFunnels`. Na Padrão, ilha e chaminés ficam nas mesmas posições de antes (teste de
  regressão); só o mastro mudou.

---

## [0.73.0] — 2026-10-10 · Criar senha para conta só Google

App 0.31.1 (versionCode 76). Refs #9.

### Adicionado
- **Criar senha** (#9): conta que entrou só com o Google vê **Criar senha** no Perfil (legenda
  "Para entrar também com e-mail e senha") em vez de "Trocar senha", que pedia uma senha atual que
  ela nunca teve. O cartão pede só a nova senha e a confirmação (mínimo 6) e usa o mesmo
  `PUT /auth/v1/user`; depois disso o botão volta a ser "Trocar senha". Sem rede ou erro, segue
  "Trocar senha", como antes.
- Servidor (`supabase/account.sql`, migração `account_has_password`): RPC
  `account_has_password()` (security definer, só a linha do próprio usuário, só um booleano). A
  lista de provedores do Auth não serve porque não ganha `email` quando a conta OAuth cria senha.
- App: `CloudApi.accountHasPassword`, `AppState.hasPassword`/`createPassword`, função pura
  `passwordAction()` com teste em `commonTest`; textos `AUTH_CREATE_PASSWORD`,
  `AUTH_CREATE_PASSWORD_SUB` e `AUTH_PASSWORD_CREATED` nas três línguas.

---

## [0.72.0] — 2026-10-10 · Amigo online, aceitar na busca e lote de correções

App 0.31.0 (versionCode 75). Refs #10, #8, #20, #6, #19.

### Adicionado
- **Push "amigo online"** (#19): quando um amigo passa de fora para online, quem está com o jogo
  fechado recebe "<nome> está online · Chame para uma batalha."; o toque abre a tela de Amigos.
  Opção **Avisar quando um amigo ficar online** nos Ajustes (padrão ligado, inativa sem convites).
  Servidor (`supabase/presence.sql`, migração `friend_online_push`): coluna
  `profiles.friend_online_push`, tabela `friend_online_push_log`, chaves `friend_online_pair_hours`
  (3) e `friend_online_daily_cap` (5) e `touch_presence(text, boolean, boolean)` (o terceiro
  argumento nulo, do app antigo, não muda a opção). Android lê o `kind` do push tocado
  (`MainActivity`, `PushInbox.opened`). iPhone só depois do APNs (#14).
- **Aceitar pedido direto na busca de amigos** (#20): `pendingRequestFrom()` só oferece Aceitar
  para pedido `pending` recebido; guarda contra duplo toque.

### Alterado
- **Vitória sem combate não rende carreira** (#6): partida online em que o vencedor não deu tiro
  nem usou habilidade conta no histórico, mas não paga XP, dobrões, milha nem desafio do dia, e
  não gasta uma das 3 partidas recompensadas contra o adversário. Aviso `RESULT_NO_COMBAT` no
  resultado. O servidor também barra a milha (`award_win_miles` em `supabase/economy.sql`,
  migração `award_win_miles_requires_combat`). Ranqueada segue a regra de abandono.

### Corrigido
- **Rede local**: botão **Cancelar** no painel "Anunciando na rede" (#10).
- **Online**: o relógio do turno seguia correndo sem conexão e a jogada saía sozinha (#8). A batida
  de presença podia ficar presa até ~30 s na rede e segurava o cálculo de "sem conexão"; agora ela
  roda num job próprio e o estado é recalculado a cada segundo. Funções puras `isOffline()` e
  `turnTick()` com testes.

### Testes
- `OfflineRuleTest`, `TurnTickTest`, `PushKindTest`, casos novos em `FriendRelationTest` e
  `MatchTest`. QA_TEST_PLAN: ON-08 (ajustado), ON-15, ON-16, LAN-01 (ajustado), FR-03d, FR-10 a
  FR-13, SET-06.

---

## [0.71.1] — 2026-10-10 · Busca de amigos mostra quem já é amigo

App 0.30.3 (versionCode 74). Refs #7.

### Corrigido
- **Busca de amigos**: qualquer amizade (inclusive aceita) aparecia como "Pedido enviado" no resultado.
  Agora o cartão mostra o estado real vindo do servidor — **Amigo** (verde), **Pedido enviado**,
  **Pedido recebido** (quando a pessoa buscada já te pediu) ou **Adicionar** — e acompanha a releitura de 20s da
  tela, então o aceite do outro lado aparece sem buscar de novo. O "Adicionar" otimista (`sentTo`) só
  vale até o servidor responder.
- Lógica em função pura (`data/FriendRelation.kt`) com testes em `commonTest`; textos novos
  `FRIENDS_ALREADY` e `FRIENDS_REQUEST_RECEIVED` nas três línguas.

---

## [0.71.0] — 2026-10-10 · Testes automatizados e trava de release

App 0.30.2 (versionCode 73). Sem mudança para o jogador.

### Adicionado
- **Testes de unidade** em `composeApp/src/commonTest` com `kotlin.test` (aprovado pelo John): 17 testes
  de tabuleiro (posicionamento, tiros, varredura, fumaça, aleatório sem sobreposição), regras de turno
  (acertou joga de novo, turno por rodada, tiro repetido), habilidades (barragem perdoa um erro e não
  se gasta num acerto, recarga, cartucho, habilidade do navio afundado), abandono, lado do adversário
  em rede e codec da frota. Ligação no CI (JVM no `android.yml`, simulador no `ios.yml`) pronta, mas
  **pendente**: o token do GitHub desta máquina não tem o escopo `workflow`, então o John aplica a
  mudança dos workflows.
- **Trava de release** (`tools/release-check.sh`, a ser o primeiro passo do `android.yml`): push que mexe no
  app sem `versionCode` maior, iOS alinhado, notas da Play novas (≤ 500, sem acento) ou CHANGELOG com
  `App <versão>` falha antes de compilar.
- `.gitattributes`: scripts `.sh` sempre com fim de linha LF.

### Processo
- Skill `dev-cycle`: modelo de SPEC com critérios de aceite, uma versão por assunto, testes no passo de
  verificação e checklist de fechamento.
- Backlog passa a viver no GitHub Issues; `MEMORY.md` reorganizado em assuntos em andamento, decisões
  recentes e pendências.

---

## [0.70.0] — 2026-10-10 · Base de conhecimento, design system e skills

Sem versão nova do app (commit só de documentação, `[skip ci]`).

### Adicionado
- **`CLAUDE.md`**: porta de entrada que o Claude Code lê em toda sessão — o que ler, regras
  inegociáveis, tabela de skills e como manter a base de conhecimento.
- **`HISTORY.md`**: linha do tempo das decisões do projeto desde 12/09, com o porquê de cada uma e os
  artefatos de SPEC/design aprovados.
- **`MEMORY.md`**: memória do projeto versionada (antes só existia na máquina do John), por relevância:
  regras de ouro, jeito de trabalhar, estado atual, pendências, backlog, armadilhas.
- **Design system no Claude Design** — [Naval Battle Command HUD](https://claude.ai/artifact/LCZELzjB8RFDv2pdGo7HNg):
  20 cores, 7 estilos de texto, espaçamento e cantos tirados de `design/Theme.kt`, README de uso,
  10 componentes com prévia (rendições estáticas dos Composables) e as capturas reais. Fonte
  versionada em `docs/design-system/` (`build.py` + `project/`).
- **Skills novas**: `dev-cycle` (pedido → publicação), `design-system`, `supabase-change`,
  `feedback-triage`, `beta-testers`.

### Mudado
- **README → Especificação técnica** substitui Arquitetura/Base de dados/Build: stack completa e atual
  (Firebase, In-App Update, Play Publisher, compileSdk 36), 11 contratos `expect/actual`, padrões de
  código, back-end, release, qualidade e a **governança da stack** (camada nova só com aprovação do John).
  `docs/STACK.md` vira ponteiro para ela.
- `docs/DESIGN_SYSTEM.md` alinhado ao código (`muted` #939F88, `UnderlineTab`, atalho do deque, padrão
  de popup, cantos retos) e ao artefato.
- Commit só de documentação passa a levar `[skip ci]` e não sobe versão (antes todo push publicava).

---

## [0.69.0] — 2026-10-10 · Saída do adversário no posicionamento

App 0.30.1 (versionCode 72). Achados da segunda rodada da bateria de testes
(`docs/QA_TEST_PLAN.md`), com a 0.30.0 instalada pela Play nos emuladores QA01/QA02.

### Corrigido
- **Adversário sai no posicionamento**: o `QUIT` encerrava a partida, mas só a tela de
  batalha leva ao relatório — quem ainda posicionava a frota ficava preso numa partida
  já encerrada. Agora vai direto para o relatório.
- O relatório diz "O adversário desistiu da partida" quando foi isso (antes, "A ligação
  com o adversário caiu").
- A espera da revanche online mostrava o código da sala antiga.

### Conferido na 0.30.0 (Play)
- Revanche online em sala nova: sala antiga `finished`, nova `active`, 1 milha cobrada
  de cada lado; na ranqueada, a revanche pontuou (1016/984 → 1031/969).
- Ranqueada soma zero: ±16 na primeira, ±15 na revanche.
- Convite recusado, cabeçalho "VS." de quem entra e campo do feedback — corrigidos.

---

## [0.68.0] — 2026-10-09 · Ranqueada soma zero e revanche em sala nova

App 0.30.0 (versionCode 71). Banco: migração `ranked_zero_sum_order_fix_pair_limit`.

### Mudado
- **Ranqueada soma zero** (`record_ranked_result`, `supabase/online.sql`): o vencedor
  ganha exatamente o que o perdedor perde. Saíram o bônus de desempenho (batia no teto
  de 5 pontos em qualquer vitória), o piso de +5 e o alívio da derrota — juntos
  injetavam ~+6 pontos por partida no placar.
- **Revanche online em sala nova**: quem abriu a sala cria uma sala de código nova e
  manda o id pela antiga (`Protocol.ROOM`); o outro lado entra por ela. Antes a revanche
  reaproveitava a sala, não cobrava milha, não pagava a milha da vitória e, na
  ranqueada, não valia pontos (o servidor aceita um relato por sala).

### Corrigido
- **Pontuação dependia de quem relatava primeiro**: o segundo calculava o Elo contra os
  pontos do adversário já atualizados (+21/−15 em vez de +21/−16). Cada lado agora grava
  o que levou da sala (`host/guest_delta_s/o`) e o segundo desconta.

### Adicionado
- **Limite por adversário**: só as 3 primeiras ranqueadas do dia (Brasília) contra o
  mesmo adversário valem pontos (`ranked_daily_pair_limit` em `app_config`); da 4ª em
  diante a partida não conta no placar e o relatório avisa.

---

## [0.67.0] — 2026-10-09 · Bateria de testes completa e correções

App 0.29.1 (versionCode 70).

### Adicionado
- `docs/QA_TEST_PLAN.md`: roteiro fixo de testes de ponta a ponta (SPEC de QA), com o app
  instalado pela Play Store nos emuladores QA01 e QA02 (contas Google de teste), casos de
  dois aparelhos primeiro, limpeza do servidor e formato de relatório. Skill
  `.claude/skills/qa-full-test` aponta para ele.

### Corrigido
- **Feedback**: a caixa de texto só abria o teclado tocando na primeira linha — agora o
  campo ocupa a caixa inteira (era o "não deixa escrever" relatado pelos testadores).
- **Convite recusado**: quem convidou ficava em "Aguardando aceitar…" para sempre; agora a
  espera para e a tela Online mostra "Convite recusado".
- **Cabeçalho da partida online**: quem entrava na sala via o próprio nome em "VS.".
- **Barragem dupla** era gasta mesmo quando o primeiro tiro acertava (acerto já dá outro
  tiro); agora só é consumida num erro.
- **Amigos**: pedido recebido com o jogo aberto ou minimizado não acendia o selo do deque,
  e o "Pedido enviado" não virava amigo com a tela aberta. Push com o jogo aberto agora
  relê as amizades (`PushInbox`), a volta do segundo plano também, e a tela de Amigos relê
  a lista a cada 20s.
- **Notificação**: tocar nela com o jogo minimizado reabria o app pela abertura
  (`launchMode="singleTask"`).
- **Radar**: o rastro da varredura estava à frente da linha; agora a borda acesa lidera e o
  rastro apaga por onde já passou (tabuleiro e abertura).

---

## [0.66.0] — 2026-10-08 · Excluir conta pelo app

App 0.29.0 (versionCode 69).

### Adicionado
- **Perfil → Excluir conta**, com confirmação ("Excluir para sempre" / "Manter conta"). Apaga
  o usuário no servidor (`delete_my_account` em `supabase/account.sql`) e, em cascata,
  perfil, amizades, partidas, passes, ranking, feedbacks e tokens de push; a carreira do
  aparelho volta ao começo e o jogo segue como convidado. Exigência da App Store (regra
  5.1.1) para a publicação no iPhone.
- `assets/social/`: artes de divulgação do beta (post 1080×1350 e Stories 1080×1920).

### Decisões para o iPhone (App Store)
- Login com Google mantido por enquanto; "Entrar com a Apple" fica para depois.
- Loja de dobrões simulada mantida igual no iPhone durante o beta.

---

## [0.65.0] — 2026-10-07 · Página de beta tester

App 0.28.3 (versionCode 68) — sem mudança no jogo; a versão sobe porque todo push publica.

### Adicionado
- **`site/beta.html`**: página só para virar beta tester, em três passos numerados —
  cadastrar o e-mail da Google Conta, aguardar a liberação e instalar pela Play Store. "Ver
  minha situação" consulta `beta_status` (novo em `supabase/beta_waitlist.sql`) e mostra
  Não encontrado / Na fila / Liberado; liberado, o botão de instalar acende. A página lembra
  o e-mail usado no aparelho. Dúvidas comuns (conta errada na Play, APK do site, iPhone,
  feedback).
- Site: atalho "Beta tester" no menu e o quadro Android leva à página nova (o formulário
  antigo dizia que a Play mandava convite por e-mail, o que não acontece).

---

## [0.64.0] — 2026-10-07 · Amigos mais direto

App 0.28.2 (versionCode 67).

### Alterado
- **Cartão do amigo**: embaixo do nome agora vai a **patente** (vem do XP em `friend_presence`);
  o status fica só à direita, numa informação: botão Jogar (online), "Em partida", "Sem
  convites" ou há quanto tempo saiu ("há 3 h"). Antes "Offline" aparecia duas vezes.
- **Busca de comandante** com botão **Buscar** (e o Enter do teclado) e linha de status:
  "Digite pelo menos 2 letras", "Buscando…", "N comandantes encontrados" ou "Nenhum
  comandante encontrado". O resultado continua aparecendo enquanto digita.

---

## [0.63.0] — 2026-10-07 · Em partida, convites opcionais e partida rápida um por vez

App 0.28.1 (versionCode 66).

### Adicionado
- **"Em partida"** na lista de Amigos: quem está jogando aparece como "Em partida agora" e não
  pode ser convidado até acabar. Fechar ou minimizar o jogo avisa na hora que saiu (antes o
  amigo ficava "online" até 2 minutos). Presença com três estados em `supabase/presence.sql`.
- **Ajustes → Receber convites de amigos** (ligado por padrão). Desligado: nenhum balão de
  convite em tela nenhuma, nenhum push de convite, e os amigos veem "não está aceitando
  convites".

### Alterado
- **Partida rápida um comandante por vez** (`supabase/quick_offer.sql`): o balão de "Disponível
  para partida rápida" vai para um só disponível, com a sala reservada por 60s. Aceitou, a sala
  some para todos; recusou ou deixou passar (o balão fecha sozinho em 50s), vai para o próximo
  e nunca volta para quem recusou.

---

## [0.62.0] — 2026-10-07 · Amigos online e ranqueada entre amigos

App 0.28.0 (versionCode 65).

### Adicionado
- **Amigos online** (`supabase/presence.sql`): o app bate o ponto de presença a cada minuto
  enquanto está aberto (`touch_presence`) e a lista de Amigos lê `friend_presence`. Quem foi
  visto há até 2 minutos aparece com bolinha verde e "Online agora", no topo da lista; os
  outros mostram "Visto há X min/h/dias" ou "Offline". Contador "N online" na seção.
- **Convite só para quem está online**: o botão Jogar (e o Convidar no perfil do amigo) só
  aparece para amigos online — convite para quem está fora nunca seria visto.
- **Ranqueada entre amigos no teste fechado**: na escolha de modo do convite, Casual ou
  Ranqueada além de Clássico/Tático. Controlada pela chave `friend_ranked_enabled` em
  `app_config` (ligada agora; desligar no lançamento). Sem adesão à temporada, abre o aviso
  da temporada em vez de criar a sala.

### Corrigido
- **Feedback sem conta** não tinha saída: agora mostra "Entrar ou criar conta", que leva ao
  login do Perfil.

---

## [0.61.0] — 2026-10-07 · Push genérico

App 0.27.1 (versionCode 64).

### Alterado
- **Permissão de notificação pedida ao chegar no menu**, para todos (antes só na tela de
  Amigos). O push não é só de amizade.
- **Push sem conta**: todo aparelho Android registra o token, anônimo até entrar na conta;
  sair da conta devolve o aparelho ao anonimato em vez de apagá-lo. Canal renomeado para
  "Avisos do jogo".

### Adicionado
- **Avisos gerais** (`supabase/push_broadcast.sql`): `select public.push_broadcast('Título',
  'Texto')` no SQL do painel manda para todos os aparelhos — novidades, eventos, qualquer
  assunto.
- **Aviso de versão nova**: `update app_releases set notify = true where version_name = 'X'`
  numa versão já publicada no Android manda "Versão X disponível" com as novidades. Fica
  desligado por padrão para correções pequenas não virarem spam.

---

## [0.60.0] — 2026-10-07 · Push de verdade no Android

App 0.27.0 (versionCode 63).

### Adicionado
- **Notificações push no Android** (Firebase Cloud Messaging, projeto Firebase "Naval Battle",
  `naval-battle-c6d36`, sem Analytics), mesmo com o jogo fechado:
  - pedido de amizade recebido;
  - pedido de amizade aceito;
  - convite de amigo para partida;
  - adversário entrou na sua partida rápida.
  Com o jogo aberto não aparece notificação (os balões do jogo já avisam). Canal "Convites e
  amigos"; a permissão é pedida ao abrir a tela de Amigos.
- **Servidor** (`supabase/push.sql`): tokens por conta (`push_tokens`, gravados por
  `register_push_token` ao entrar/voltar ao app e apagados ao sair da conta), fila
  `push_outbox` e gatilhos em `friendships` e `online_matches` que chamam a Edge Function
  `push` (`supabase/functions/push`) via `pg_net`. A função só envia o que está na fila, uma
  vez, pela API HTTP v1 do FCM; o segredo `FCM_SERVICE_ACCOUNT` fica no Supabase.
- `composeApp/google-services.json` (configuração pública do app, com o pacote da loja e o
  `.preview`); sem ele o build continua funcionando e o push fica desligado.

### Observação
- iPhone segue só com o lembrete local: push lá exige conta paga da Apple (APNs).

---

## [0.59.0] — 2026-10-07 · Notificações testáveis

App 0.26.2 (versionCode 62).

### Adicionado
- **Ajustes → Testar notificação**: dispara uma notificação do jogo em 5 segundos (pede a
  permissão na hora, se faltar, e espera a resposta). Serve para confirmar em cada aparelho
  que o lembrete diário consegue chegar.
- **Aviso de notificações bloqueadas** nos Ajustes, com botão para a tela de notificações do
  app no sistema. "Ainda não perguntado" não conta como bloqueio.

### Corrigido
- **Android: lembrete diário sumia depois de reiniciar o celular ou atualizar o app** (o
  sistema apaga os alarmes nos dois casos). Agora o receptor escuta `BOOT_COMPLETED` e
  `MY_PACKAGE_REPLACED` e refaz o próximo lembrete com o último texto agendado.

### Observação
- O lembrete continua sendo notificação **local** (sem servidor) e só sai às 19h nos dias em
  que o check-in ainda não foi feito — quem abre o jogo todo dia antes disso não o recebe.
  Push de verdade (convites com o app fechado) é o próximo passo, pelo Firebase no Android.

---

## [0.58.0] — 2026-10-07 · Voltar do Android, loja e site atualizados

App 0.26.1 (versionCode 61).

### Corrigido
- **Botão "voltar" do Android fechava o jogo de qualquer tela.** Agora volta para onde o botão
  Voltar da tela levaria (menu, Ajustes, origem do feedback) e fecha a escolha de modo; dentro da
  partida não faz nada, para um gesto sem querer não derrubar a batalha. No menu segue saindo do
  app. `ui/SystemBack.kt` (no iPhone não há equivalente).
- **Texto encavalado no painel "Sua frota"** do combate tático: o rótulo e "5 / 5 Navios à tona ·
  Precisão" ficavam na mesma linha, em meia largura. Agora empilhados.
- **Aviso do sonar contraditório**: dizia "Contato no sonar — Setor sem contato". O título virou
  "Varredura de sonar".

### Loja e site
- Ficha da Play: descrição curta e completa reescritas conforme o jogo atual (sem a Imersão do
  Submarino, com temporada, amigos, diário de bordo e 2 jogadores na horizontal), 7 capturas novas
  com legenda (`assets/store/screenshot-0*.png`, texto em `assets/store/listing-pt-BR.txt`).
- Trailer de 1 minuto com cenas reais e a trilha "Naval Battle" (`assets/store/promo-video-1080p.mp4`).
- Site: telas novas, trailer, cartões do Diário de bordo e Amigos e o modo 2 jogadores na horizontal.
- Materiais da loja reunidos em `assets/store/` (antes parte em `docs/store/`).

---

## [0.57.0] — 2026-10-07 · Abertura nova e temporada no iPhone

App 0.26.0 (versionCode 60).

### Alterado
- **Tela de abertura nova** ("Frota navegando", escolhida no Claude Design): a frota do jogo
  (encouraçado, porta-aviões e cruzador) em perspectiva 3D sobre a carta de tiro, com torres
  girando e esteira; radar varrendo e acendendo contatos; tiros caindo na água com splash; um
  acerto em chamas no encouraçado; marca entrando por cima e a barra com as frases de convés.
- Frota da tela inicial maior (no iPhone ficava pequena no meio do quadro).

### Corrigido
- **iPhone: ranqueada travada em "Ranqueada exige a temporada" e "Ver temporada" sem ação.** O
  passe só era carregado na abertura e na volta do segundo plano; quem entrava na conta com o app
  aberto ficava sem passe — e o iPhone nunca avisava a volta do segundo plano. Agora a temporada
  carrega ao entrar na conta, o iPhone avisa primeiro/segundo plano (`MainViewController`) e
  "Ver temporada" busca o passe na hora se ainda não chegou. O texto do aviso não fica mais com o
  nome da temporada em branco.

---

## [0.56.0] — 2026-10-07 · Ícone novo

App 0.25.0 (versionCode 59).

### Alterado
- **Ícone do app novo** ("Acerto no casco", escolhido no Claude Design): cruzador e destróier do
  próprio jogo em perspectiva 3D sobre a carta de tiro, com radar, tiros na água, contatos
  inimigos e o acerto em chamas. Android: ícone adaptativo (`drawable-xxxhdpi/ic_launcher_art.png`
  na camada da frente, do tamanho da área visível da máscara; o vetor antigo fica como ícone
  monocromático dos temas do Android 13+). iPhone: `AppIcon-1024.png`. Para a ficha da Play:
  `docs/store/icon-512.png` (e o original em `docs/store/icon-1024.png`).

---

## [0.55.1] — 2026-10-07 · Frota viva na tela inicial

App 0.24.1 (versionCode 58).

### Alterado
- **Frota da tela inicial animada:** torres de canhão girando devagar, cada uma no seu tempo;
  no porta-aviões, a cada 18s um caça decola pela proa (cresce e a sombra se afasta) e outro
  pousa por trás, freando nos cabos; **esteira de bolhas** saindo da popa e se espalhando, e
  **onda de proa** abrindo para trás, rente ao casco. Só no deque — no tabuleiro os navios
  ficam parados (`drawShip(animSeconds = …)`).

### Corrigido
- Saem os "chifres" em V na frente das embarcações: era a espuma de proa desenhada abrindo
  para a frente (`bowWash`), em navios parados no tabuleiro.

---

## [0.55.0] — 2026-10-07 · Dois jogadores na horizontal

App 0.24.0 (versionCode 57). Inclui a 0.23.2, que não chegou a sair (queda do GitHub Actions).

### Alterado
- **Dois jogadores no mesmo aparelho, na horizontal:** um quadro para cada comandante, com o
  nome no topo, frota restante, precisão e o relógio na vez dele. Só o quadro da vez fica
  aceso e tocável; sem tela de passar o aparelho entre turnos. A coluna do meio mostra de
  quem é a vez (seta para o lado dele, nome na cor dele, acende quando troca), o turno,
  **⇄ Inverter** lados e Sair. No Tático, habilidades embaixo de cada quadro. O anúncio do
  tiro virou uma linha embaixo do quadro (o balão cobria a carta). O conteúdo gira em
  Compose — funciona igual no Android e no iPhone.
- **Posicionamento (todos os modos):** painel "Sua frota" com cada navio em escala, nome e
  tamanho — a linha de nomes quebrava "DESTRÓIER" letra por letra e deixava um vão.
- Ondas do deque: borda de espuma definida na frente da onda; saem os dois riscos fixos nas
  pontas dos navios.

### Corrigido
- Mesmo aparelho: o topo dizia "vez do jogador 1" enquanto a parte de baixo já mostrava o
  outro — agora tudo troca junto, depois da animação.
- Mesmo aparelho: no último tiro a tela escurecia sem mensagem; agora o quadro do vencedor
  segue aceso e aparece "Vitória de Fulano" no centro antes do relatório.

---

## [0.54.2] — 2026-10-07 · Ondas do mar passando pela frota

App 0.23.2 (versionCode 56).

### Alterado
- As cristas soltas da 0.23.1 (pareciam minhocas) viraram **ondas de verdade**: de tempos em
  tempos (7–12s) uma onda nasce acima do quadro e desce devagar (15–21s) pela tela inteira,
  sempre no mesmo sentido — faixa de água mais clara com **espuma em degradê** na crista,
  variando ao longo dela e no tempo. Ao encostar no casco, levanta um **borrifo** a partir da
  borda real do navio; a espuma escorre pelas pontas e o navio sobe enquanto ela passa.

---

## [0.54.1] — 2026-10-07 · Mar mais calmo no deque

App 0.23.1 (versionCode 55).

### Alterado
- As linhas de onda contínuas da 0.23.0 (cansativas, pulsando como onda de rádio) viraram
  **cristas curtas e apagadas que atravessam a tela devagar e se desfazem**, com os navios
  num balanço lento e pequeno, cada um no seu tempo.

---

## [0.54.0] — 2026-10-07 · Modo vira etapa do fluxo e deque reorganizado

App 0.23.0 (versionCode 54).

### Alterado
- **Clássico/Tático saiu do deque e virou etapa do fluxo:** vs. IA, 2 jogadores, Rede local e
  "Jogar" na lista de amigos abrem "Escolha o modo", com dois cartões explicativos (o Tático
  mostra os ícones das 4 habilidades) e o último modo usado marcado. No Online, o modo fica
  na própria tela, junto de Casual/Ranqueada. O "?" do deque saiu.
- **Deque reorganizado:** a frota inteira em formação, com **ondas passando** e cada navio
  subindo e descendo com a crista que passa sob ele, ocupa o espaço livre (antes, vãos
  vazios entre os blocos); Jogar online, as outras formas de jogar e os atalhos ficam juntos
  no pé da tela. "Trocar ›" da frota virou **"Estaleiro ›"**.

### Corrigido
- Rede local: quem entra joga no modo de quem abriu a partida (antes cada aparelho usava o
  próprio modo e as partidas podiam divergir).

---

## [0.53.1] — 2026-10-06 · Atalho de Feedback no lugar do Perfil

App 0.22.1 (versionCode 53).

### Alterado
- O 4º atalho do deque era Perfil, que já abre pelo avatar do topo; agora é **Feedback**
  (enviar bug ou ideia, que rende dobrões quando aprovado).

---

## [0.53.0] — 2026-10-06 · Oferta do dia e deque ajustado

App 0.22.0 (versionCode 52).

### Adicionado
- **Oferta do dia na loja:** uma camuflagem por dia com 30% de desconto, igual para todos,
  em rodízio pela data — destaque no topo das camuflagens. O atalho Loja do deque ganha o
  selo "-30%" e abre direto nesse corredor.

### Alterado
- Barra até a próxima patente agora ocupa a largura toda, com o texto inteiro ("Capitão de
  Corveta em 1020 XP") — na coluna do nome ele cortava.
- Os blocos do deque se espalham pela altura da tela (sobrava uma faixa vazia embaixo).
- A explicação do modo Clássico/Tático virou um botão "?" ao lado da escolha.

---

## [0.52.0] — 2026-10-06 · Deque de comando novo

App 0.21.0 (versionCode 51).

### Alterado
- **Tela inicial reorganizada pelo que mais engaja.** "Jogar online" virou o botão
  principal (antes era o 4º cartão de um carrossel), com vs. IA, 2 jogadores e Rede local
  lado a lado logo abaixo; o carrossel saiu.
- **Barra de progresso até a próxima patente** no cabeçalho, com quanto XP falta.
- **Cartão do dia** junta temporada (posição no placar) e Diário de bordo (check-in,
  desafio com progresso ou "tudo feito") — antes eram duas faixas iguais.
- **Atalhos com ícone** para Amigos (com selo de pedidos recebidos), Placar, Loja e Perfil —
  Amigos e Placar antes só se alcançavam pela tela Online.
- A frota balança de leve e abre o Estaleiro ao toque; o título "Deque de comando" e os
  botões Estaleiro e Loja saíram para dar espaço.
- Milhas ficam vermelhas com 2 ou menos; dica única explica milhas e dobrões.

---

## [0.51.1] — 2026-10-05 · Limpeza da prévia

App 0.20.1 (versionCode 50).

### Corrigido
- Remove um mapa de avatares de exemplo (da prévia local) que entrou por engano na 0.20.0 —
  sem efeito visível (ids falsos, substituídos na primeira carga da lista de amigos).

---

## [0.51.0] — 2026-10-05 · Avatar de cada jogador na lista de amigos

App 0.20.0 (versionCode 49). **Exige rodar `supabase/online.sql` de novo** (`search_commander`
e `friend_profile` passam a devolver o avatar; nova `friend_avatars`).

### Alterado
- **Lista de amigos mostra o avatar que cada comandante escolheu no perfil** (vindo do
  servidor), dentro do anel com a cor dele — nos amigos, nos pedidos recebidos e enviados,
  nos resultados da busca e na folha de serviço (com a insígnia da patente ao lado do XP).
  Sem avatar carregado, fica a inicial do nome.

---

## [0.50.0] — 2026-10-05 · Tela de amigos nova

App 0.19.0 (versionCode 48).

### Alterado
- **Tela de Amigos redesenhada.** Cada pessoa é um cartão com monograma colorido, nome em
  cima e legenda embaixo, e uma ação principal só (Jogar / Aceitar e Recusar / Cancelar) —
  antes as quatro ações dividiam a linha com o nome, quebravam no meio da palavra
  ("REMOVE/R") e o Remover sumia da tela em nomes longos. Nome longo agora corta com "…".
- Seções separadas e com contagem: **Pedidos recebidos** (em destaque, no topo), **Seus
  amigos** (em ordem alfabética) e **Pedidos enviados** (com Cancelar) — o pedido enviado
  não aparece mais misturado com os amigos.
- **Busca enquanto digita** (a partir de 2 letras), com lupa e botão de limpar; resultado
  já marca "Pedido enviado" na hora.
- **Folha de serviço** abre ao tocar no cartão: insígnia, XP, pontos, partidas, vitórias,
  % de vitórias e melhor sequência, com Convidar para jogar e Remover (pede confirmação).

---

## [0.49.0] — 2026-10-05 · Janela de versão nova com novidades

App 0.18.0 (versionCode 47). **Exige rodar `supabase/releases.sql`** (novo) e registrar
cada versão nova em `app_releases` (passo 4b do skill de release).

### Adicionado
- **Janela "Versão X disponível" com as novidades** de cada versão publicada depois da
  instalada, vindas do servidor (`app_releases`, em PT/EN/ES). Android: aparece quando a
  Play confirma a atualização para o aparelho e leva à Play Store. **iPhone passa a ser
  avisado** (antes nunca era): leva à parte do iPhone na página do jogo (`#ios`) com a
  dica de instalar o .ipa por cima. A faixa "Nova versão" do menu reabre a janela.

---

## [0.48.0] — 2026-10-05 · Diário de bordo

App 0.17.0 (versionCode 46). **Exige rodar `supabase/daily.sql`** (novo).

### Adicionado
- **Diário de bordo:** balão que aparece a cada entrada no app enquanto houver prêmio
  esperando (e pelo chip do menu). Check-in diário +25 dobrões numa trilha de 7 dias
  seguidos — o 7º dia paga +300 de bônus da semana; pular um dia volta ao dia 1. Desafio
  do dia +50 dobrões: missão em rodízio igual para todos (jogue 1 partida, vença 1,
  afunde 5 navios, use 2 habilidades, termine com 60% de acerto), contada contra a IA e
  online e resgatada depois do check-in. Servidor trava cada prêmio uma vez por dia
  (`daily_status`, `daily_checkin`, `claim_daily_challenge`; valores em `app_config`).
- **Lembrete diário às 19h** (notificação local, sem push): pede permissão no primeiro
  check-in, pula o dia com o check-in feito, desliga em Ajustes → Lembrete diário.

### Alterado
- A checagem de versão nova roda também ao voltar do segundo plano, não só na abertura
  (item do backlog).

---

## [0.47.0] — 2026-10-04 · Habilidades em rede e partida online estável

App 0.16.0 (versionCode 45). **Exige rodar `supabase/online.sql` de novo** (presença e
numeração das jogadas — compatível com apps antigos).

### Corrigido
- **Habilidade em partida entre dois aparelhos travava o jogo** (LAN e online). O aparelho
  de quem recebia a habilidade recusava aplicá-la (a checagem "só na sua vez" valia também
  para a jogada que chegava pela rede). Com a Barragem dupla, um lado achava que ainda tinha
  o segundo tiro e o outro já achava que era a vez dele — ninguém conseguia jogar. Afetava
  também sonar, reconhecimento e fumaça. `Match.selectAbility(fromRemote = true)`.
- **Partida online congelava sem aviso.** A sala guardava o token do início e nunca renovava:
  vencido o token (1h), todo envio e consulta falhavam calados. Agora renova sozinho.
- **Jogada perdida com a internet oscilando.** O envio era único e sem confirmação; agora vai
  para uma fila reenviada até o servidor confirmar, na ordem, sem duplicar (`client_seq`).

### Adicionado
- **Avisos de conexão na batalha online:** "Sem conexão — reconectando…" (o relógio do turno
  para e as jogadas ficam guardadas) e "Adversário sem conexão" com 60s de contagem depois de
  10s sem sinal dele; no fim do prazo, vitória por abandono. Quem caiu e volta depois vê
  "Conexão perdida" e a partida fecha (`Protocol.DROP`). Presença via `online_heartbeat`.

---

## [0.46.2] — 2026-10-04 · "Quero testar" dentro do quadro do Android

App 0.15.2 (versionCode 44), sem mudança no jogo.

### Alterado
- O cadastro na lista de testadores saiu da seção própria e virou o **passo 1 do quadro do
  Android**, antes do botão da Play Store (passo 2) — o link do teste fechado só funciona
  para quem já está na lista. Só e-mail (a escolha Android/iPhone saiu; o iPhone segue pelo .ipa).

---

## [0.46.1] — 2026-10-04 · Fila de testadores de volta no site

App 0.15.1 (versionCode 43), sem mudança no jogo. **Exige rodar `supabase/beta_waitlist.sql`** (novo).

### Adicionado
- **"Quero testar" volta ao site**: e-mail + celular (Android ou iPhone) entram na fila de
  testadores, pela função `join_beta_waitlist` (valida o e-mail, não duplica, tabela sem
  leitura pública). O aviso da Play Store aponta para o formulário em vez de pedir contato
  direto. Atendimento da fila em [docs/BUILD.md](docs/BUILD.md#feedback-badges-e-beta-testers).

---

## [0.46.0] — 2026-10-04 · Passe de temporada

App 0.15.0 (versionCode 42). **Exige rodar `supabase/season.sql`** (novo) e `supabase/online.sql`
de novo (a ranqueada passa a exigir adesão à temporada).

### Adicionado
- **Passe de temporada.** Quatro temporadas por ano, uma por estação. Para jogar ranqueada é
  preciso aderir à temporada:
  - **Passe Gratuito** — libera a ranqueada e o placar, sem recompensas;
  - **Passe de Temporada** (1.200 dobrões na adesão) — camuflagem exclusiva da estação
    (Ipê de Primavera, Maré Tropical, Folha de Outono, Banquisa), +500 dobrões e +20 milhas.
  Quem entrou de graça pode fazer **upgrade** depois por 1.600 dobrões.
- **Banner ilustrado por estação** (marinheiros no convés com roupa da estação), desenhado
  em código (`design/SeasonArt.kt`), no convite da temporada, no passe e no fim de temporada.
- **"Temporada de Primavera" no topo do menu**, com o passe do comandante; tocar abre o banner
  com o passe, o upgrade ou a adesão. O placar também mostra "Temporada de …".
- **Ranqueada sem adesão avisa** e oferece o passe, em vez de ficar apagada.
- **Fim de temporada:** popup com posição, pontos e prêmio. Pódio com prêmio especial —
  1º 3.000 dobrões + 30 milhas, 2º 2.000 + 20, 3º 1.000 + 10 — e 150 dobrões + 5 milhas
  para quem jogou. **Temporada nova** abre o convite com o banner da estação.
- Valores de passe e prêmios em `app_config`, ajustáveis sem versão nova. Quem já tinha
  jogado ranqueada nesta temporada entrou automaticamente no Passe Gratuito.

---

## [0.45.0] — 2026-10-04 · Interruptor de efeitos sonoros

App 0.14.1 (versionCode 41).

### Corrigido
- **O interruptor "Efeitos sonoros" dos Ajustes não mudava ao tocar** — só aparecia
  trocado depois de sair e voltar à tela (a preferência era gravada, mas `Profile.sfxOn`
  não era estado observável). Relatado pelo feedback do app.

---

## [0.44.0] — 2026-10-04 · Dobrões, milhas náuticas, online completo e ranking justo

App 0.14.0 (versionCode 40). **Exige rodar `supabase/online.sql` de novo e
`supabase/economy.sql`** no SQL Editor (os dois idempotentes; já aplicados em 04/10):
troca o retorno de `record_ranked_result`, cria `find_quick_offer`, as colunas
`winner_id`/`result_conflict` em `online_matches`, a loja simulada e as milhas.

### Adicionado — economia
- **Moeda Dobrões** (Doubloons / Doblones) no lugar de "créditos" em todo o app, com ícone
  desenhado de moeda de ouro com âncora no lugar do ◆ (`design/DoubloonArt.kt`).
- **Aba Dobrões na Loja — compra simulada para beta testers**: pacotes Bolsa (R$ 4,90 · 500),
  Baú (R$ 9,90 · 1.100, +10%), Cofre (R$ 24,90 · 3.000, +20%) e Tesouro do Almirante
  (R$ 49,90 · 6.500, +30%), cada um com arte própria. Limite de R$ 50 por dia controlado no
  servidor (`buy_beta_pack`, vira à meia-noite de Brasília), aviso fixo de que nenhum
  cartão real é usado, cartão de confirmação com o saldo depois. Funciona no iPhone. A
  Google Play Billing entra depois, reaproveitando o mesmo histórico (`beta_purchases`).
- **Milhas náuticas**: 10 por dia grátis; cada partida online (casual ou ranqueada) custa 1;
  vitória ranqueada rende +5 (só se o servidor registrou a vitória) e casual +1. A recarga
  diária completa até 10; ganhas e compradas acumulam até 50. Compra de 5 milhas por 100
  dobrões. Selo de milhas no topo do menu, popup com regras e contador até a recarga, e o
  resultado online mostra o custo ou o ganho. Contra a IA, local e rede local seguem
  grátis. Números ajustáveis em `app_config` sem versão nova.

### Alterado
- **Estaleiro mostra só o que o comandante já tem** (linhas de casco e pinturas), com um
  cartão no fim de cada fileira que leva direto à aba certa da loja.
- **Novos critérios da ranqueada** (`record_ranked_result`):
  1. O **servidor decide o vencedor**: o primeiro relato da sala fixa `winner_id`; relato
     posterior que discorde não muda nada — esse lado é pontuado pelo resultado gravado
     e a sala fica marcada em `result_conflict`.
  2. **Pontos estilo Elo** pela força do adversário (esperado = 1/(1+10^((adv−eu)/400)),
     base = round(32 × (resultado − esperado))), com os pontos de temporada dos dois no
     placar da temporada e o `ranked_rating` no geral.
  3. **Bônus de desempenho só para o vencedor**, com teto de 30% do ganho
     (precisão × 0,08 + navios restantes); vitória vale no mínimo +5. Derrota só tem um
     alívio de até 3 pontos pela precisão, sem nunca virar ganho.
  4. **Abandono é derrota cheia**: sair no meio de uma ranqueada ou estourar os 60s em
     segundo plano agora relata derrota com acerto 0 (antes não relatava nada).
  5. **Desempate** em `leaderboard_season`, `leaderboard_overall` e `my_rank`: pontos,
     vitórias, aproveitamento, antiguidade.
  A função agora devolve pontos da partida (base + bônus/alívio), pontos e posição na
  temporada, partidas e vitórias — Android e iOS leem a linha nova. Reparo manual da
  partida conhecida com resultado errado ("porteiro do john") deixado comentado no SQL.

### Adicionado
- **Convites dizem quem chama e o que é**: convite de amigo, balão de partida rápida e
  "adversário encontrado" mostram o nome, um selo **Ranqueada** (âmbar) ou **Casual** e o
  modo (Clássico/Tático). Quem entra numa sala joga no modo de quem a abriu.
- **Relatório de combate completo também online** (casual e ranqueada): vitória/derrota do
  ponto de vista de quem está no aparelho, carta com as duas frotas, comparativo lado a lado
  (tiros, acertos, precisão, navios restantes e afundados, turnos), apuração do XP,
  condecorações, carreira e a própria frota. **Online passa a render XP, medalhas e
  créditos** como contra a IA, com anti-farm de 3 partidas recompensadas por dia contra o
  mesmo adversário. Ranqueada ganha o bloco de ranking (pontos e composição, pontos e
  posição na temporada antes → depois, retrospecto, "Ver ranking"); casual avisa que não
  conta para o ranking.
- **Aceitar partida rápida de qualquer tela**: em Ajustes → Online, "Disponível para
  partida rápida" (desligado por padrão) com Casual / Ranqueada / Ambas. Um balão aparece
  quando alguém abre sala esperando adversário, de qualquer modo, com Aceitar / Agora não.
  Nunca aparece durante partida, com outro popup ou enquanto o próprio comandante procura.

### Corrigido
- Placar da partida ranqueada em que o convidado tinha recebido a vitória do anfitrião
  corrigido no banco ("porteiro do john": 1050 → 985 pontos, 0 vitórias).
- Quem vencia porque o adversário saiu da sala não relatava a vitória ranqueada: o link
  fechava antes da tela de resultado e levava junto o id da sala. Agora a sala é
  fotografada ao conectar.

---

## [0.43.0] — 2026-10-04 · Ranqueada: convidado reportava o resultado do anfitrião

### Corrigido
- **Na partida ranqueada, o convidado mandava ao servidor a vitória, o acerto e a frota
  do anfitrião.** O convidado joga do lado ENEMY do modelo da partida, mas a tela de
  resultado lia sempre o lado PLAYER — então quem perdia também "vencia" com os números
  do vencedor, e os dois apareciam empatados no ranking. Agora vitória, acerto e navios
  restantes vêm do lado deste aparelho (`mySide`).

---

## [0.42.0] — 2026-10-02 · Melhorias de CX, fase 3: trilha de combate nova

### Alterado
- **Trilha de combate nova**, de tensão naval (ré menor, 72 bpm), no lugar de "Secret
  Agent Rock" — sintetizada por `tools/audio/synth-battle.js`, sem samples de terceiros.
- **Variante intensa** quando qualquer lado fica com um navio só; troca no mesmo ponto do
  compasso, sem voltar ao começo.

### Adicionado
- **Camada do mar** por baixo da música no combate: ondas, casco rangendo e ping de sonar
  ocasional, em volume baixo. Desligar a trilha nos Ajustes silencia as duas camadas.

---

## [0.41.0] — 2026-10-02 · Melhorias de CX, fase 2: pinturas distintas

### Alterado
- **Frotas nacionais levam a bandeira pintada na popa** (Brasil, Japão, EUA, Reino Unido,
  Portugal) — em célula pequena vira um ponto de cor que já separa uma da outra.
- **Cores de casco mais afastadas** entre as pinturas lisas: Padrão com convés cáqui,
  Brasil verde vivo, Japão cinza claro, EUA cinza-azulado, Reino Unido azul-marinho,
  Portugal casco verde com convés vermelho. Pinturas com padrão (Dazzle, Estilhaço,
  Listras, Digital) não mudam.
- A bandeira fica por cima do convés e por baixo das torres, sem cobrir os canos da torre
  de ré.

---

## [0.40.0] — 2026-10-02 · Melhorias de CX, fase 1 (avaliação heurística)

### Alterado
- **"Frota a postos" fica na tela até o primeiro toque** (tiro ou habilidade). Avisos
  informativos duram 1,9 s + 50 ms por caractere da legenda (até 5 s); tocar no aviso
  o dispensa.
- **Compra só com confirmação:** cartão com item, preço, saldo e saldo depois, botões
  Comprar/Cancelar; tocar fora cancela. "Usar" segue sem confirmação.
- **Item sem saldo evidente:** meia opacidade, cadeado e "faltam ◆ X"; tocar explica como
  ganhar créditos.
- **Cartão Online sempre ativo:** sem conta, leva ao login do Perfil e volta ao deque
  depois de entrar.
- Texto das habilidades na loja diz o modo e que o cartucho é gasto ao usar; estoque
  aparece sempre ("Você tem 0").
- Abas da loja viram sublinhado (não se confundem mais com a borda de "Em uso"); subtítulo
  da seção em corpo de texto, acima das descrições.
- Cada pintura lisa ganha descrição própria no lugar de "Pintura lisa".
- Texto secundário (`muted`) clareado para #939F88 — passa o contraste WCAG AA em todos os
  fundos.

### Adicionado
- Prévia da loja em carrossel com as cinco classes de navio (abre no encouraçado).

---

## [0.39.0] — 2026-10-01 · Feedback e badges conforme a SPEC; beta tester só pelo Play Console

### Alterado
- **Recompensa só depois de reivindicar no servidor.** Antes o app somava a recompensa e
  só depois avisava o servidor — se travasse no meio, dava para ganhar duas vezes. Agora
  `claim_feedback` responde uma única vez por feedback e só o que volta dele é aplicado.
- **Vários feedbacks avaliados aparecem em sequência**, um popup depois do outro (antes só
  o primeiro), checados na abertura e ao voltar do segundo plano.
- **Tabela fixa de recompensas**, aplicada pela função `review_feedback`: bug 150 / 300 /
  600 créditos (menor / médio / grave); melhoria 1 ou 3 cargas de habilidade. Recusa
  mostra a nota do revisor.
- **Envio com regras:** 20 a 800 caracteres, no máximo 5 pendentes por conta, e versão do
  app, plataforma e idioma gravados junto para reproduzir o bug.
- **Badge Beta Tester** passa a ir para toda conta criada durante o teste fechado (o Google
  não expõe a lista de testadores, então o critério deixou de ser o e-mail). Quem já tinha
  conta recebeu na hora.

### Adicionado
- Ícones vetoriais para os badges (radar para Beta Tester, balão para Colaborador) e um
  cartão com descrição e data ao tocar neles.
- Atalho "Achou um bug? Ganhe créditos" no Perfil.

### Removido
- Formulário "Quero testar" do site e a fila `beta_testers`: testadores Android entram só
  pelo link oficial do Play Console.

---

## [0.38.0] — 2026-09-22 · Feedback recompensado, badges e fila de beta testers

### Adicionado
- **Enviar feedback** (Ajustes → "Enviar feedback"): bug ou melhoria, direto pro
  servidor. Avaliação é manual — bug confirmado credita na loja, melhoria aceita
  presenteia uma carga de habilidade. O comandante fica sabendo pelo mesmo tipo
  de popup automático da temporada nova (sem push de verdade, só checa na
  abertura do app).
- **Badges** (condecorações permanentes, diferente das medalhas de fim de
  partida que não ficam salvas): primeiro badge é "Beta Tester", concedido
  sozinho quando a conta nasce com um e-mail que já se cadastrou como
  testador; feedback aprovado rende o badge "Colaborador". Aparecem na tela
  de Perfil.
- **Fila de beta testers** no site (seção "Quero testar"): cadastro por e-mail,
  grava na nuvem. Sem API oficial do Google pra automatizar a inclusão na
  lista de testadores do Play Console (não existe, mesmo com Google Grupo —
  isso só funciona com Workspace), o processo de convidar continua manual por
  enquanto — ver docs/BUILD.md.

---

## [0.37.0] — 2026-09-20 · Nome de guerra em destaque, não a patente

### Alterado
- **Nome de guerra em primeiro lugar, patente em segundo** no Perfil e na tela
  inicial (deque). Antes a patente ("CABO", "SARGENTO"...) aparecia maior e
  acima do nome escolhido pelo comandante — invertido: o nome que ele escolheu
  é a identidade principal, a patente (automática, por XP) é só um detalhe
  abaixo.

### Adicionado
- **"Convidado"** aparece agora como nome de quem ainda não tem conta nem
  definiu um nome — antes usava "Comandante" tanto para convidado sem nome
  quanto para conta conectada sem nome, sem diferenciar os dois casos.
- **Login preenche o nome com o alias do e-mail** (a parte antes do "@") quando
  não há nome nenhum ainda — nem local, nem vindo do servidor — em vez de cair
  direto no genérico "Comandante" na primeira sessão.

---

## [0.36.0] — 2026-09-20 · Placar da ranqueada, teclado preso no iOS e som de água errado

### Corrigido
- **Placar da ranqueada não subia (nem descia) em Android e iOS.** `reportRankedResult`
  chamava a nuvem direto com o token da sessão, sem passar pelo helper `authed{}` que
  o resto do app usa — o mesmo que detecta token vencido, renova com o refresh token
  guardado e tenta de novo. Uma partida ranqueada, turno a turno, facilmente passa da
  1h de vida do token do Supabase; quando isso acontecia, o envio do resultado falhava
  calado (a flag que evita reenvio já tinha sido marcada) e nada era gravado — nem no
  perfil, nem na tabela de temporada. Confirmado direto no banco: a tabela de
  estatísticas da temporada estava zerada apesar de partidas ranqueadas já jogadas.
- **Teclado preso na tela no iOS.** Sem o botão de "voltar" do Android pra recolher o
  teclado, ele ficava aberto pra sempre depois de tocar em qualquer campo de texto —
  escondendo até o botão de fechar da tela por baixo dele, exigindo fechar o app
  inteiro. Agora tocar em qualquer lugar fora de um campo de texto fecha o teclado,
  em qualquer tela do jogo (um único `pointerInput` na raiz do app).
- **Som de água (tiro na água) errado no iOS.** O Android já tinha três gravações
  diferentes sorteadas a cada tiro (`sfx_miss1/2/3.wav`), trocadas há um tempo por
  um som mais realista — o iOS nunca foi atualizado e continuava carregando o
  arquivo antigo (`sfx_miss.wav`), o que soava perceptivelmente diferente do Android.

---

## [0.35.0] — 2026-09-19 · Corrige Login com Google no iOS: Google recusava o fluxo implícito

### Corrigido
- **Login com Google no iOS travava com "Erro 400: unsupported_response_type".**
  Testado num iPhone de verdade, o Google recusou o fluxo "implícito"
  (`response_type=id_token`) tentado antes — esse modo só é aceito para Client
  ID tipo "Web application", não para o tipo "iOS" (sem Client Secret) que o
  app usa. Trocado para o fluxo padrão de apps nativos, **Authorization Code +
  PKCE**: o navegador devolve um `code` de curta duração (não mais o token
  direto no fragmento da URL), que o app troca por um `id_token` de verdade via
  POST em `oauth2.googleapis.com/token`, provando a troca com um
  `code_verifier` gerado na hora (nunca exposto no navegador) — sem isso
  qualquer app poderia interceptar o `code` e trocá-lo sozinho. O SHA-256 do
  PKCE foi implementado em Kotlin puro (sem cinterop com CommonCrypto) para
  manter a mesma filosofia de baixo risco já usada no resto do código iOS.

Ver [docs/BUILD.md](docs/BUILD.md) para os detalhes técnicos.

---

## [0.34.0] — 2026-09-19 · Login com Google e Rede Local chegam no iOS

### Adicionado
- **Login com Google no iOS.** Como o iOS não tem Credential Manager (exclusivo
  Android), o login passou a usar `ASWebAuthenticationSession` fazendo o próprio
  fluxo OAuth "implícito" contra `accounts.google.com`, com o token voltando pela
  URL de retorno. Exigiu um Client ID **tipo "iOS"** novo no Google Cloud Console
  (separado do "Web application" que o Android usa) e cadastrá-lo também na lista
  de provedores Google do Supabase, senão a troca de token falhava por audiência
  não reconhecida.
- **Rede Local (Wi-Fi) no iOS.** Anunciar/descobrir partidas via Bonjour
  (`NSNetService`/`NSNetServiceBrowser`, o mesmo mDNS que o Android já usa por
  baixo do NSD) e a conversa da partida em si por sockets POSIX puros, no mesmo
  protocolo de texto linha a linha do Android. Precisa de permissão de rede local
  do iOS 14+ (`NSLocalNetworkUsageDescription`/`NSBonjourServices`), agora
  presentes no `Info.plist`.

Ver [docs/BUILD.md](docs/BUILD.md) para os detalhes técnicos de cada implementação.
Ambos foram escritos e compilados sem acesso a um Mac — testados de verdade só num
iPhone físico depois da publicação.

---

## [0.33.0] — 2026-09-19 · Causa real do crash de abertura no iOS: PlistSanityCheck

### Corrigido
- **App abria o splash e fechava sozinho no iPhone — causa real encontrada**
  via log de crash de verdade (`Ajustes → Privacidade e Segurança → Análise
  e Aperfeiçoamentos → Dados de Análise` no próprio aparelho, sem precisar
  de Mac). O backtrace mostrava a exceção sendo lançada dentro de
  `androidx.compose.ui.uikit.PlistSanityCheck.performIfNeeded` — uma
  verificação do PRÓPRIO Compose Multiplatform que audita o `Info.plist` e
  derruba o app de propósito se achar algo fora do esperado. Não tinha
  nada a ver com a tentativa anterior (blindagem do carregamento de áudio,
  0.6.4) — aquele código nunca chegou a rodar. `MainViewController.kt`
  agora passa `configure = { enforceStrictPlistSanityCheck = false }` pro
  `ComposeUIViewController`, a flag oficial pra desativar essa checagem —
  usada por vários projetos Compose Multiplatform reais no mesmo cenário
  (projeto Xcode montado à mão, sem o assistente do Xcode, nunca bate 100%
  com o que a checagem espera).

---

## [0.32.0] — 2026-09-19 · Corrige nome e ícone do app no iOS

### Corrigido
- **App aparecia como "iosApp" e com ícone vazio (grade genérica) no iPhone**
  (`iosApp/iosApp/Info.plist`, `Assets.xcassets/AppIcon.appiconset/`):
  faltava `CFBundleDisplayName` (sem ele, o nome exibido cai pro
  `PRODUCT_NAME` do Xcode, que é o nome do target — "iosApp" — não o nome
  do jogo), e o `AppIcon.appiconset/Contents.json` declarava um slot de
  1024×1024 sem nenhum arquivo de imagem de verdade associado. Adicionado
  `CFBundleDisplayName = "Naval Battle"` (mesmo nome do Android,
  `app_name` em `strings.xml`) e um ícone de verdade — o mesmo desenho do
  ícone adaptável do Android (`ic_launcher_foreground.xml`: radar, casco de
  navio, torre e núcleo âmbar), reconstruído em PNG 1024×1024 ponto a ponto
  a partir do mesmo `pathData` vetorial, pra manter a marca consistente
  entre as duas plataformas. Achado ao investigar o app
  fechando sozinho no iPhone — não explica o crash em si (ícone/nome
  ausentes não derrubam o app), mas confirma que esse projeto Xcode nunca
  tinha sido testado num aparelho real antes de agora, então vale
  desconfiar de mais lacunas de configuração além do código.

---

## [0.31.0] — 2026-09-19 · Blinda o carregamento de áudio no iOS contra crash na abertura

### Corrigido
- **App fechava sozinho logo após o splash no iOS** (`MusicPlayer.ios.kt`,
  `SoundPlayer.ios.kt`): o carregamento dos arquivos de música/efeito roda
  numa corrotina sem nenhum tratamento de erro — no Kotlin/Native, uma
  exceção não tratada numa corrotina derruba o processo inteiro (diferente
  da JVM). Se o pacote do app não tiver algum desses arquivos embutido
  certinho (o projeto Xcode deste repo foi montado à mão, sem Mac pra
  validar antes do primeiro teste real num iPhone), o app abria o splash e
  fechava sozinho no primeiro `Res.readBytes(...)` que falhasse. Agora cada
  arquivo carrega dentro de um `try/catch` isolado: se um faltar ou vier
  corrompido, o app segue sem aquele som/faixa em vez de travar — os
  demais continuam carregando normalmente.
- Não é garantido que essa fosse a única causa (não há como confirmar sem
  o log de crash de um Mac/iPhone de verdade), mas é a única exceção não
  tratada plausível no caminho de abertura, e o app agora sobrevive a ela
  de qualquer jeito.

---

## [0.30.0] — 2026-09-19 · Setas do carrossel do mesmo tamanho do cartão

### Alterado
- **Setas do carrossel do menu** (`ui/MenuScreen.kt`, `MatchCarousel`): agora
  esticam pra mesma altura do cartão grande central (`Row` com
  `height(IntrinsicSize.Min)` + `fillMaxHeight()` nas setas), em vez de ficar
  um quadrado pequeno de 44dp desalinhado — e o glifo `‹`/`›` ficou maior
  (`NavalType.display`), ocupando melhor o botão.

---

## [0.29.0] — 2026-09-19 · Remove a Imersão do Submarino

### Removido
- **Habilidade passiva "Imersão" do Submarino** (`Board.kt`): absorvia o
  primeiro acerto contra o submarino sem afundar, marcando a célula como
  `Mark.MISS` — visualmente idêntica a uma água qualquer, sem nenhuma
  diferença na carta. Isso fazia um acerto de verdade num navio vizinho
  parecer flutuar sozinho, sem nenhum casco por perto (a célula "vazia" ao
  lado era, na real, o casco blindado disfarçado de água) — lido como bug
  mesmo depois de eu ter corrigido só o aviso de texto numa versão anterior.
  Pedido explícito do usuário: nunca foi uma feature encomendada. O
  Submarino agora recebe tiro normalmente, como qualquer outro navio —
  `Board.fireAt` perdeu o parâmetro `abilitiesEnabled` (não sobrou nenhum
  uso pra ele) e `Ship.isSunk` voltou a olhar só pra `hits`, sem o conjunto
  paralelo de células absorvidas.

---

## [0.28.0] — 2026-09-19 · Ícones vetoriais e efeitos visuais nas habilidades táticas

### Adicionado
- **Ícones vetoriais para as 5 habilidades** (`design/AbilityArt.kt`,
  `drawAbilityIcon`): substituem os emojis do sistema (📡💥📶🫧💨), que mudavam
  de aparelho pra aparelho — mesma linguagem de traço que os navios e
  insígnias do jogo já usam, sem imagem no APK. Usados no botão de
  habilidade da batalha (`ui/Components.kt`) e na loja (`ui/StoreScreen.kt`).
- **Sobrevoo animado do reconhecimento aéreo** (`ui/BoardView.kt`,
  `ScanEvent`/`ScanKind` em `game/Match.kt`): um avião cruza a linha alvo da
  esquerda pra direita (~1s) e cada célula só acende depois que ele passa
  por cima — antes a linha inteira aparecia revelada de uma vez, sem efeito
  nenhum. O callout agora informa quantas embarcações foram identificadas
  ("2 embarcações identificadas" / "Nenhum contato na linha") em vez de só
  dizer qual linha foi revelada.
- **Anel de sonar** no ping direcional: expande a partir do ponto varrido e
  esmaece, com a mesma melhoria de callout com contagem de contatos.
- **Cortina de fumaça visível**: nuvem cobrindo a própria frota enquanto a
  passiva está ativa (`Board.smokeActive`), não só o texto que já existia.
- **Imersão furtiva deixou de ser silenciosa**: quando o casco de um
  submarino absorve o primeiro impacto, a partida avisa ("Imersão de
  emergência — o casco de Submarino absorveu o impacto") em vez de anunciar
  como uma água qualquer — hoje não havia nenhuma pista de que a passiva
  tinha entrado em ação.

### Escopo desta rodada
- Efeitos sonoros novos (motor de avião, ping de sonar, bolhas) ficaram de
  fora: exigem arquivos de áudio reais, que não existem no projeto — nenhum
  asset foi inventado. Falas gravadas ("2 embarcações identificadas" com voz
  de verdade) exigiriam elenco/estúdio; o padrão adotado por ora é banner de
  texto, sem voz sintetizada.
- Barragem dupla e ativação da fumaça continuam com o feedback existente
  (flash de impacto e tremor de tela já genéricos a qualquer acerto); não
  ganharam efeito próprio nesta rodada.

---

## [0.27.0] — 2026-09-19 · Corrige título/legenda espremidos em todo botão do jogo

### Corrigido
- **Título e legenda espremidos nos botões com subtítulo** (`ui/Components.kt`,
  `PrimaryButton`/`SecondaryButton`): título e legenda viviam lado a lado na
  mesma linha (`Row` com `SpaceBetween`) — em botões estreitos (como o cartão
  do carrossel do menu, com as setas tomando espaço dos lados) a legenda
  quebrava em duas linhas e ficava colada no título. Os dois agora empilham:
  título alinhado à esquerda numa linha, legenda alinhada à direita na linha
  de baixo, com espaço entre elas — corrige em toda tela que usa esses
  componentes (Rede Local, Online, Perfil, Estaleiro etc.), não só no menu.
- **Cartão do carrossel do menu**: agora usa `big = true` (novo parâmetro em
  `PrimaryButton`), com mais respiro vertical — o botão grande e único que o
  redesenho pedia, em vez do tamanho compacto herdado dos outros botões.
- **Estaleiro/Loja do arsenal voltam a ser botões empilhados** de largura
  cheia (`ui/MenuScreen.kt`), como eram antes do redesenho — a versão em
  duas colunas lado a lado ficou apertada demais.

---

## [0.26.0] — 2026-09-19 · Sobre, novidades da versão e compartilhar o jogo

### Adicionado
- **Seção "Sobre" em Configurações** (`ui/SettingsScreen.kt`): mostra a versão
  instalada (`appVersionLabel`), um botão "Compartilhar o jogo" que abre o
  seletor nativo do aparelho com o link da loja pronto (`shareStoreListing`,
  nova função expect/actual em `data/UpdateChecker.kt` — no Android via
  `Intent.ACTION_SEND`; no iOS ainda sem loja publicada, fica vazia) e um
  botão "Novidades da versão".
- **Tela de Novidades** (`ui/ReleaseNotesScreen.kt`, `Screen.RELEASE_NOTES`):
  resumo de uma linha por versão publicada, da mais recente para trás — não
  é o changelog técnico inteiro (esse continua só em `CHANGELOG.md`), é o
  resumo que interessa a quem joga. Resolve a
  [issue #1](https://github.com/johncoelho/naval-battle/issues/1).

---

## [0.25.0] — 2026-09-19 · Menu inicial redesenhado, tela de Configurações nova

### Alterado
- **Menu inicial mais curto** (`ui/MenuScreen.kt`): a lista vertical de botões
  (Partida rápida, Local, Rede, Online) virou um carrossel horizontal — um
  cartão por vez, setas nas laterais e pontos indicando a posição — com
  Estaleiro e Loja logo abaixo. A barra de rodapé com quatro abas saiu; sobrou
  só o número da versão, centralizado. O topo ganhou um ícone de engrenagem
  que leva à nova tela de Configurações; o toggle de trilha sonora saiu do
  cabeçalho do menu porque agora vive lá. A prévia da frota (`FleetPreview`)
  continua a mesma visão de cima de sempre.
- **Idioma saiu do Perfil** (`ui/ProfileScreen.kt`): vivia duplicado — agora só
  existe em Configurações, para não ter a mesma opção em dois lugares.

### Adicionado
- **Tela de Configurações** (`ui/SettingsScreen.kt`, `Screen.SETTINGS`):
  trilha sonora e efeitos sonoros com toggles separados (`Profile.sfxOn`,
  nova preferência local — os efeitos de tiro/acerto/alarme em
  `BattleScreen.kt` agora checam essa flag antes de tocar) e seletor de
  idioma. Cor do oceano, espessura da grade, cor do alvo e notificações push
  ficaram de fora desta rodada — pedem preferências novas correndo até o
  desenho do tabuleiro (`BoardView.kt`) e, no caso do push, uma infraestrutura
  de envio que ainda não existe.

---

## [0.24.0] — 2026-09-19 · Placar Geral corrigido e pausa por ausência na partida online

### Corrigido
- **Placar Geral mostrava pontuação fixa** (`leaderboard_overall` e `my_rank`
  em `supabase/online.sql`): a query cruzava `profiles.matches`/`wins`, que
  somam QUALQUER partida (IA, local, LAN) — por isso quem nunca jogou
  ranqueada aparecia no ranking geral parado em 1000 pontos. Novas colunas
  `profiles.ranked_matches`/`ranked_wins`, atualizadas só por
  `record_ranked_result`, agora filtram e ordenam o placar geral e a posição
  do próprio comandante. `profiles.matches`/`wins` continuam somando toda
  partida (é o que alimenta XP e patente na Carreira) — só o ranking passou a
  olhar exclusivamente para jogos ranqueados de verdade.

### Adicionado
- **Pausa automática ao ir para segundo plano numa partida online**
  (`AppState.onForegroundChanged`, `Match.forfeitByTimeout`, protocolo
  `PAUSE`/`RESUME` em `LanLink.kt`): cada lado mede os 60s pelo próprio
  relógio (`data/Clock.kt`, sem precisar sincronizar nada com o outro
  aparelho) — o adversário só recebe um aviso de interface com contagem
  regressiva. Se o app não voltar ao primeiro plano dentro do prazo, o lado
  ausente perde por desistência e não soma nem desconta pontos ranqueados
  (`Match.forfeitedBySelf`, checado em `ResultScreen.kt`); nas demais
  variantes de partida (IA, local, LAN) o app já suspende os turnos sozinho
  em segundo plano, então não precisou de nada disso.

---

## [0.23.0] — 2026-09-19 · Pontuação justa na ranqueada, placar em faixas e troféus de temporada

### Alterado
- **Pontuação ranqueada pesa desempenho** (`record_ranked_result` em
  `supabase/online.sql`): antes era um placar fixo (vitória +25, derrota -15).
  Agora vitória soma de 20 a 50 pontos (base 20 + até 15 por precisão + até 15
  pela própria frota que sobrou de pé) e derrota sempre desconta de 5 a 15 (só
  precisão pesa, já que quem perde teve a frota inteira afundada) — o ganho da
  vitória nunca é menor que o desconto da derrota, garantido pela própria
  fórmula (positivo vs. negativo), não só na média.
- **Placar em faixas** (`ui/LeaderboardScreen.kt`): o top 10% vira "Senhor do
  Mar" (ouro), os próximos 20% "Veterano de Guerra" (prata), os próximos 30%
  "Guarda Costeira" (bronze) — cada faixa com cabeçalho colorido e ícone de
  taça nos três primeiros, além do retrato de cada comandante nas linhas.
- **Botão "Ranqueada" removido do menu** (`ui/MenuScreen.kt`): era um botão
  desativado ("em breve") desde antes da ranqueada existir de verdade — ela já
  vive dentro do Online.

### Adicionado
- **Ranking de troféus de fim de temporada** (`season_trophies` em
  `supabase/online.sql`, nova aba na tela de Placar): calculado sob demanda a
  partir do placar já congelado da última temporada fechada — como nenhum
  resultado novo grava numa temporada que não seja a corrente, os dados de uma
  temporada passada nunca mais mudam, então o cálculo na hora da consulta já é
  o resultado final. Dispensa cron ou tabela extra.
- **Adversário encontrado, com retrato e patente** (`ui/OpponentFoundPopup.kt`,
  `opponent_profile` em `supabase/online.sql`): ao conectar numa sala online, um
  popup mostra quem foi encontrado antes do posicionamento começar. `OnlineLink`
  passou a rastrear o id e o nome de quem está do outro lado da sala.
- **Nome do adversário durante o combate** (`ui/BattleScreen.kt`): partidas em
  rede (LAN ou online) mostravam sempre "Alvo inimigo" fixo; agora mostram
  "Vs. Fulano" — o nome já chegava pelo protocolo, só não era exibido.
- **Trilha pausa em segundo plano** (`audio/AppForeground.kt`,
  `MainActivity.onPause`/`onResume`): a música tocava por cima de qualquer app
  que o comandante abrisse depois; agora para ao minimizar e retoma ao voltar.

### Nota de projeto
iOS segue em paridade estrutural (as três funções novas do `CloudApi` têm
`actual` no `Cloud.ios.kt`), sem validar — foco continua Android.

---

## [0.22.0] — 2026-09-19 · Frota e retratos redesenhados, sincronização automática

### Alterado
- **Frota inteira redesenhada** (`design/ShipArt.kt`): o casco passou de "gordo"
  (boca perto de 1/4 do comprimento) para a proporção de um navio de verdade,
  perto de **1/10**, com proa afilada em curva e popa arredondada em vez de
  hexágono chanfrado. Cada classe ganhou miudeza de convés — torres com barbeta
  redonda e canos deitados no eixo, reparos antiaéreos nas galerias, escaleres,
  chaminé com boca escura, radar e vergas de mastro.
- **Nada mais sai da célula**: mastro e radar viraram *footprint* (é vista de
  cima, o pau some na vertical) em vez de haste desenhada para fora do casco, e
  os canos das torres de ré apontam para a popa. Como o casco fino ocupa só a
  faixa central da célula, sobra folga lateral para as vergas — dois navios
  encostados não se sobrepõem mais ao posicionar a frota.
- **Retratos novos** (`design/AvatarArt.kt`): traço de cartaz de recrutamento —
  duas tintas sobre fundo escuro, sombra chapada de um lado e meio-tom em
  pontos. Rosto alongado, maxilar marcado, olho amendoado com pálpebra pesada e
  marca de tempo, no lugar do flat design de olho grande que destoava do resto
  do jogo.
- **Patente do retrato virou unissex** (`game/Profile.kt`): o par de retratos de
  cada papel divide o mesmo nome (Comandante, Oficial, Contramestre, Aviador) —
  escolher entre eles é escolher o rosto, não o posto. Os identificadores
  gravados continuam os mesmos, então ninguém perde a escolha já feita.
- **Naufrágio acompanha o casco fino** (`ui/BoardView.kt`): o navio passa a
  emborcar enquanto afunda (a boca some ao longo da animação), que é o que vende
  o naufrágio num casco estreito — a inclinação sozinha quase não aparecia.

### Adicionado
- **Sincronização automática da carreira** (`App.kt`): um observador da carreira
  inteira grava na nuvem ~1,5 s depois de cada mudança, juntando rajadas numa
  gravação só. Substituiu as chamadas espalhadas por tela e fechou as brechas
  que existiam — retrato e reset de carreira nunca subiam.
- **Retrato e idioma passam a viajar na nuvem** (`supabase/schema.sql`: colunas
  `avatar` e `lang_code`), para a conta voltar igual em qualquer aparelho.

### Removido
- **Botão "Sincronizar agora"** e as chamadas manuais de sincronização em Perfil,
  Loja e tela de resultado: com a gravação automática não sobrou o que ele
  fizesse. No lugar ficou só a linha "Tudo salvo na nuvem automaticamente".

### Corrigido
- **Convite direto de amigo mostrava código de sala** (`ui/OnlineWaitingDialog.kt`):
  o código existe, mas é controle interno — quem foi convidado recebe o popup de
  aceitar sem digitar nada. Agora ele só aparece na sala aberta por código.

---

## [0.21.0] — 2026-09-19 · Ranqueada, temporadas, placar e tela de Amigos nova

### Adicionado
- **Popups de convite e espera** (`ui/InviteBanner.kt`, `ui/OnlineWaitingDialog.kt`
  novo): convidar um amigo ou procurar partida rápida agora mostra um popup de
  tela cheia com radar animado e botão de cancelar, em vez de só um estado na
  tela Online; quem é convidado também vê um popup de aceitar/recusar.
- **Tela de Amigos nova** (`ui/FriendsScreen.kt`): busca com botão de verdade
  (antes buscava a cada tecla, sem botão nem resultado visível), pedidos
  pendentes, lista de amigos com convidar/remover, e um perfil do amigo
  (patente, XP, pontuação ranqueada, vitórias/derrotas/sequência).
- **Modo Ranqueada online** (`supabase/online.sql`: `ranked`, `ranked_rating`,
  `ranked_season_stats`, `record_ranked_result`, `my_rank`,
  `leaderboard_overall`/`leaderboard_season`, `current_season()`): partida
  rápida ganha alternância Casual/Ranqueada — convite de amigo continua sempre
  casual, de propósito, igual à separação ladder/amistoso de outros jogos do
  gênero. Vitória soma 25 pontos, derrota tira 15 (nunca abaixo de zero).
- **Temporadas por estação do ano** (calculadas no servidor a partir de
  `now()`, sem tabela nem cron): a cada temporada nova, `ui/SeasonPopup.kt`
  mostra um aviso com ícone e cor só daquela estação (sol de verão, folha de
  outono, floco de inverno, broto de primavera) e trava a ranqueada até o
  comandante aceitar.
- **Tela de Placar** (`ui/LeaderboardScreen.kt`): ranking geral e por
  temporada, sempre mostrando a posição do próprio comandante mesmo fora do
  topo.
- **Aviso de atualização mais direto** (`ui/UpdatePopup.kt`): além do banner
  discreto do menu, agora aparece um popup de tela cheia assim que há uma
  versão nova disponível.
- **Lembrete de avaliação na loja** (`ui/FeedbackPopup.kt`): a cada N partidas
  (com recuo progressivo se o comandante adiar, e opção de nunca mais
  perguntar), um popup convida a avaliar o jogo na Play Store.

### Corrigido
- **Partida rápida e convite direto de amigo** ainda falhavam em cenários de
  corrida (popups de espera/aceite acima resolvem a experiência; o
  emparelhamento em si já tinha sido corrigido na versão anterior).

### Nota de projeto
iOS foi mantido em paridade estrutural (`Cloud.ios.kt` espelha os métodos
novos), mas não foi compilado nem validado nesta versão — foco é Android por
enquanto. A migração SQL foi aplicada direto no banco de produção pelo SQL
Editor do Supabase, com autorização explícita do usuário; todas as instruções
são aditivas e idempotentes (`if not exists`, `create or replace`).

---

## [0.20.0] — 2026-09-18 · Modo online: convite de amigo com banner, revanche e partida rápida corrigidos

### Adicionado
- **Convite de amigo mirado** (`invited_id` em `online_matches`, migração aplicada
  em produção): convidar um amigo agora cria uma sala travada só pra conta dele
  (`join_online_match` recusa qualquer outro comandante) em vez de uma sala
  aberta qualquer.
- **Banner de convite fora da tela Online** (`ui/InviteBanner.kt`): com o app
  aberto e sem partida em andamento, `AppState.pollPendingInvite()` checa a
  cada 4s se algum amigo convidou e mostra "fulano te convidou" com
  aceitar/recusar por cima de qualquer tela — antes, convidar um amigo não
  avisava ele de jeito nenhum, só abria uma sala igual à de partida rápida.
- Recusar chama a nova função `decline_online_invite` (RPC), pra o anfitrião
  parar de esperar em vez de ficar preso numa sala que ninguém mais aceita.

### Corrigido
- **Revanche não aparecia em partidas online** (`ui/ResultScreen.kt`): a tela
  checava `state.linkState` (o estado da rede local) em vez de
  `state.onlineLinkState`, então toda partida online caía sempre no aviso "a
  ligação caiu" mesmo conectada — o botão nunca tinha chance de aparecer.
- **Partida rápida às vezes não emparelhava dois jogadores que clicaram quase
  juntos** (`data/OnlineLink.kt`): a busca por uma sala aberta tentava uma vez
  só antes de desistir e virar anfitrião; se os dois cliques caíssem nesse
  instante, nenhum via a sala do outro e os dois ficavam esperando pra sempre,
  cada um na própria sala. Agora tenta até 5 vezes ao longo de 2s antes de
  desistir.

### Nota de projeto
A migração SQL (`supabase/online.sql`) foi aplicada direto no banco de
produção pelo SQL Editor do Supabase, com autorização explícita do usuário —
é aditiva (coluna nova, políticas substituídas, funções novas), não apaga
nada das tabelas existentes.

---

## [0.19.0] — 2026-09-17 · Corrige as músicas novas mudas no Android

### Corrigido
- **`music_theme_2.ogg` e `music_theme_3.ogg` não tocavam no Android** (`res/raw/`):
  a primeira conversão do MP3 original (Suno) manteve uma faixa de vídeo `theora`
  embutida (a capa/thumbnail) junto do áudio `vorbis`. O `MediaPlayer.create()`
  do Android falha em silêncio ao preparar um arquivo com um codec de vídeo que
  ele não sabe decodificar, então a faixa nova nunca tocava — mas como o rodízio
  (`Profile.rollThemeTrack`) continuava avançando o cursor normalmente, dava a
  impressão de que a lógica de playlist não funcionava, quando na verdade só as
  duas faixas novas estavam quebradas (a original, sem vídeo embutido, sempre
  tocou certo). Reextraídas com `ffmpeg -map 0:a -c:a copy`, mantendo o áudio
  intacto sem recodificar. Os `.m4a` do iOS já estavam corretos — só o `.ogg`
  do Android tinha essa faixa sobrando.

### Nota de projeto
Vale desconfiar do mesmo problema em qualquer áudio futuro gerado por IA que
venha com capa embutida (Suno, Udio etc.) — sempre conferir com
`ffprobe -show_entries stream=codec_name` antes de adicionar ao projeto.

---

## [0.18.0] — 2026-09-17 · Movimento no Perfil e perfil oficial da AI Games Factory

### Adicionado
- **Animações no Perfil** (`ui/ProfileScreen.kt`): o retrato entra com uma quicada
  (`Animatable` + `EaseOutBack`) e ganhou um anel de marcações girando devagar por
  trás (`rememberInfiniteTransition`), a barra de patente anima até o valor novo
  em vez de saltar (`animateFloatAsState`), e os seletores de retrato/insígnia
  transicionam cor de borda e escala ao trocar de opção — a tela não tinha
  nenhum movimento antes disso.
- **Site oficial da AI Games Factory** (`site/studio/index.html`, publicado em
  `johncoelho.github.io/naval-battle/studio/` pelo mesmo workflow de Pages do
  site do jogo): identidade do estúdio como fábrica de jogos em geral — não é
  sobre o Naval Battle especificamente, é sobre o processo (jogos guiados por
  IA, sem equipe fixa) — com o Naval Battle listado como o primeiro título.
- **Perfil de desenvolvedor da Play Console finalizado**: ícone novo (engrenagem
  + play, tema neutro de "fábrica de jogos" em vez do anchor naval do primeiro
  rascunho), site oficial cadastrado, idioma padrão trocado para português com
  traduções em inglês e espanhol do texto promocional.

### Nota de projeto
O ícone de desenvolvedor passou por duas versões: a primeira usava uma âncora
(reaproveitando o tema do jogo), corrigida a pedido do usuário porque a AI
Games Factory é uma fábrica de jogos em geral, não uma marca ligada ao Naval
Battle — o ícone final e o site novo não têm nenhuma referência naval.

---

## [0.17.0] — 2026-09-17 · Boas-vindas, avatar, Perfil+Conta e aviso de update

### Adicionado
- **Tela de boas-vindas** (`Screen.WELCOME`): na primeira abertura sem conta, pergunta
  se o comandante quer entrar/criar conta ou jogar como convidado (sem nuvem, sem
  amigos, sem online). `Profile.welcomeDone` evita que ela volte a aparecer depois
  dessa escolha. Sem conta, o modo Online fica desativado no menu.
- **Avatar** (`game/Profile.kt`, `design/AvatarArt.kt`): seis retratos vetoriais
  temáticos de marinha (oficial, imediato e capitão, homem e mulher), no mesmo
  estilo a traço da insígnia — nenhuma imagem no APK. Escolhido no Perfil, aparece
  no canto superior do menu no lugar do texto de patente sozinho; tocar nele abre
  a tela. Fica só neste aparelho, não sobe para a nuvem.
- **Perfil e Conta viram uma tela só**: o conteúdo da antiga `AuthScreen` (entrar,
  criar conta, Google, trocar senha, sincronizar) entra dentro de `ProfileScreen`
  como `AccountSection` — só uma parada para tudo, sem tela separada.
- **Versão do build no rodapé do menu**, além da tela de Perfil — mais um lugar pra
  confirmar rápido se uma atualização publicada já chegou no aparelho.
- **Aviso de atualização disponível** (`data/UpdateChecker.kt`, `expect`/`actual`):
  usa a Play Core In-App Update API para saber se já existe uma versão mais nova na
  faixa do comandante, sem precisar de servidor de push. Aparece como faixa no topo
  do menu; tocar abre a ficha do jogo na loja. No-op no iOS por enquanto.
- **Duas músicas novas geradas com IA** entram na playlist do deque de comando
  (`Music.THEME_2`, `THEME_3`), ao lado da faixa original. Cada abertura do app toca
  a próxima da lista, em rodízio (`Profile.rollThemeTrack`) — mais faixas vão
  entrando aos poucos.

### Nota de projeto
As duas músicas novas são faixas completas (~3m30), não laços curtos como a
original — aumentam bastante o tamanho do app. Se a playlist continuar crescendo
com faixas desse tamanho, vale considerar cortar loops mais curtos ou baixar o
bitrate nas próximas.

---

## [0.16.1] — 2026-09-17 · Teste de ponta a ponta do publish automático

### Verificado
- Service account `play-publisher-ci` criada no Google Cloud, convidada em
  **Users and permissions** da Play Console (a página antiga "Setup → API access" saiu do
  ar — o convite agora é feito ali, como um usuário comum, com permissão de release nas
  faixas de teste) e o secret `PLAY_SERVICE_ACCOUNT_JSON` cadastrado no GitHub. Esta versão
  é o primeiro release-bound commit depois da configuração completa, para confirmar que o
  CI builda **e publica sozinho** na Play Console de ponta a ponta.

### Corrigido
- `gradle/libs.versions.toml`: versão do plugin Gradle Play Publisher corrigida duas vezes
  em sequência — `3.11.1` não existe no Gradle Plugin Portal (`UnknownPluginException`);
  `4.1.1` existe mas exige Gradle 9.1+ (o projeto está em 8.11.1). `3.13.0` (última da
  série 3.x) é a compatível.

---

## [0.16.0] — 2026-09-16 · Login com Google de volta na loja + publicação automática

### Corrigido
- **Login com Google não funcionava no app publicado** (escolher a conta não fazia nada,
  sem mensagem de erro). Causa raiz: o Play Console usa Play App Signing e a chave de
  assinatura tinha sido atualizada — o APK entregue aos aparelhos estava assinado com a
  **chave anterior**, cujo SHA-1 não estava registrado como client OAuth Android. O Google
  respondia `UNREGISTERED_ON_API_CONSOLE`, o Credential Manager traduzia isso para
  `[16] Account reauth failed`, que chega no Kotlin como
  `GetCredentialCancellationException` — e a tela tratava como "o comandante desistiu",
  escondendo o erro. Resolvido registrando um client OAuth Android para **cada** chave de
  assinatura (atual e anterior), sem precisar de build novo.
- `GoogleAuth.android.kt`: `GetCredentialException.message` pode vir `""` (vazio, não nulo);
  o `?:` não pegava esse caso e a tela silenciava o erro. Agora usa `takeIf { isNotBlank() }`
  e cai no nome da exceção quando não há mensagem.

### Adicionado
- Versão do build visível na tela de conta (`v0.1.2 (4)`), lida do empacotamento nativo via
  `appVersionLabel` (`expect`/`actual`): `BuildConfig` no Android, `NSBundle` no iOS. Serve
  para confirmar em segundos se uma atualização publicada já chegou no aparelho.
- `.github/workflows/android.yml` + plugin Gradle Play Publisher: o CI publica o `.aab`
  assinado direto na faixa de testes fechados via Play Developer API (secret
  `PLAY_SERVICE_ACCOUNT_JSON`), eliminando o download/upload manual a cada release.
- `.claude/skills/play-store-release/SKILL.md`: checklist do pipeline Android → Play Console
  com as armadilhas já encontradas (versionCode, PKCS12, chaves de assinatura, OAuth, logcat).

---

## [0.15.0] — 2026-09-15 · Assinatura de release + assets da Play Store

### Adicionado
- `assets/store/`: ícone (512×512), gráfico de destaque (1024×500) e capturas de tela
  reais (com dados de conta redigidos) para a ficha do Naval Battle Classic na Play
  Console.
- `composeApp/build.gradle.kts`: `signingConfigs` de release lendo `ANDROID_KEYSTORE_PATH`
  e credenciais de variáveis de ambiente — sem elas o build de release segue sem
  assinatura, nada quebra localmente.
- `.github/workflows/android.yml`: decodifica a keystore de release de um secret e gera
  `:composeApp:bundleRelease` (`.aab` assinado) como artefato do run, separado da release
  pública "latest" usada para instalação direta.
- `docs/BUILD.md`: seção "Chave de release" com a lista de secrets esperados e o que fazer
  se a keystore for perdida.

### Configurado (fora do repositório)
- Play Console: ficha da loja (nome, descrições, ícone, gráfico de destaque, screenshots),
  categoria "Board", classificação indicativa (questionário IARC), público-alvo (13+),
  e a declaração de segurança de dados (Data safety — coleta de e-mail e ID de usuário via
  login opcional, sem compartilhamento com terceiros).

## [0.14.1] — 2026-09-14 · Landing page: botão de download para iOS

### Adicionado
- `site/index.html`: seção **Baixar** agora tem dois cartões lado a lado — Android
  (como já era) e iPhone (novo), cada um com botão próprio e passo a passo de
  instalação. O do iPhone documenta o caminho sem conta paga: Sideloadly + Apple ID
  grátis, recertificando a cada 7 dias.
- `.github/workflows/ios.yml` passa a publicar o `.ipa` na mesma release rolante
  `latest` que o `android.yml` já usa para o APK — link fixo
  (`releases/download/latest/NavalBattle.ipa`) que a cada build vira o mais recente.

### Corrigido
- Os dois workflows de build agora só **criam** a release `latest` se ela não existir
  e sempre fazem `gh release upload --clobber` no próprio arquivo, em vez de apagar e
  recriar a release inteira — `android.yml` fazia isso, e rodando em paralelo com o
  `ios.yml` (mesmo push) um apagaria o asset do outro por engano.

## [0.14.0] — 2026-09-14 · Projeto Xcode e .ipa instalável (sem assinatura)

### Adicionado
- `iosApp/iosApp.xcodeproj` — projeto Xcode escrito à mão (sem Mac disponível para o
  assistente gerar), seguindo o padrão do template do Kotlin Multiplatform: uma fase
  de script compila e embute o framework Kotlin (`embedAndSignAppleFrameworkForXcode`)
  antes de compilar `iOSApp.swift`, que abre a `UIViewController` do Compose
  (`MainViewControllerKt.MainViewController()`).
- `.github/workflows/ios.yml` agora compila com `xcodebuild -sdk iphoneos` (em vez de
  só `linkDebugFramework...`) e empacota `Payload/iosApp.app` num `.ipa` **sem
  assinatura**, subido como artefato do run (`NavalBattle-ipa-sem-assinatura`).
- Documentado em [docs/BUILD.md](docs/BUILD.md#o-projeto-xcode-e-o-ipa-sem-assinatura)
  o passo a passo para instalar esse `.ipa` num iPhone sem pagar Apple Developer
  Program: Sideloadly (Windows) + Apple ID grátis, recertificando a cada 7 dias.

### Nota de projeto
Sem conta paga, não dá para assinar no CI — por isso o `.ipa` sai sem assinatura de
propósito, e quem assina é o Sideloadly na hora de instalar. Login com Google e rede
local no iOS continuam pendentes; agora que o `Info.plist` existe, o login com Google
via `ASWebAuthenticationSession` deixou de estar bloqueado por essa dependência.

## [0.13.1] — 2026-09-14 · iOS: áudio de verdade

### Adicionado
- `SoundPlayer.ios.kt` e `MusicPlayer.ios.kt` deixam de ser mudos: tocam via
  `AVAudioPlayer`, um tocador por efeito/faixa carregado em segundo plano.
- Biblioteca `compose.components.resources` adicionada ao `commonMain`; os áudios
  (efeitos `.wav`, trilha convertida de `.ogg` para `.m4a` via ffmpeg) vivem em
  `commonMain/composeResources/files` e são lidos via `Res.readBytes(...)` — os dois
  lados (Android e iOS) passam a usar a mesma fonte de arquivo.
- `packageOfResClass` fixado em `br.com.navalbattle.generated.resources`: o projeto
  não define `group` nenhum, e o padrão `{group}.{module}.generated.resources` viraria
  um pacote começando com ponto.

### Nota de projeto
`SoundPlayer.android.kt`/`MusicPlayer.android.kt` continuam como estavam (SoundPool/
MediaPlayer + `R.raw`) — não foram tocados, para não arriscar uma regressão em algo
que já funciona; os `.wav`/`.ogg` originais continuam em `androidMain/res/raw`
paralelamente aos arquivos novos em `composeResources`.

## [0.13.0] — 2026-09-14 · Modo Online (sala de amigo, partida rápida, amigos)

### Adicionado
- **Modo Online**, novo botão no menu: sala de amigo (código curto de 5 caracteres
  pra compartilhar por fora do jogo) e partida rápida (o jogo emparelha com quem
  também estiver procurando). Exige conta conectada.
- Reaproveita o protocolo de texto do modo rede local (`HELLO|`, `FLEET|`, `ACT|x|y`,
  `ABIL|code|charge`) sobre um transporte novo: `data/OnlineLink.kt`, puro
  `commonMain`, publica/consulta jogadas via REST do Supabase em vez de socket —
  não precisou de nenhum código específico de plataforma.
- **Amigos**: busca de comandante por nome, pedido de amizade, aceitar/recusar,
  lista salva na conta; convidar um amigo da lista abre uma sala.
- `supabase/online.sql`: tabelas `online_matches`, `online_messages`, `friendships`,
  função `search_commander` (busca seguindo RLS) e três funções RPC
  (`join_online_match`, `close_online_match`, `respond_friend_request`) — usadas
  no lugar de PATCH porque `HttpURLConnection` (cliente Android) não manda esse
  método.
- 13 métodos novos em `CloudApi` (contrato + Android + iOS), cobrindo salas,
  jogadas e amigos.
- `Opponent.ONLINE` e a extensão `isNetwork()` (`LAN` ou `ONLINE`), que passam a
  reger os fluxos de posicionamento, revanche e abandono de partida em rede —
  antes só cobriam LAN.

### Nota de projeto
Convite de amigo direto (notificação de "fulano te chamou pra jogar") ainda não
existe — o convite de dentro da lista de amigos hoje abre uma sala normal, e quem
convida ainda precisa mandar o código por fora do jogo. Ficou como próximo passo.

## [0.12.1] — 2026-09-14 · iOS: build verde de verdade

### Corrigido
- `Cloud.ios.kt` não compilava: o build anterior (0.12.0) foi enviado sem confirmação
  de CI. Corrigidos, um a um, guiados só pelo erro do compilador (sem toolchain local):
  import wildcard de `platform.Foundation` (membros de categoria Objective-C como
  `HTTPMethod`/`HTTPBody`/`allHTTPHeaderFields` precisam da extensão importada, não só
  da classe), `setHTTPMethod`/`setHTTPBody`/`setAllHTTPHeaderFields` chamados como
  função (não como propriedade), `dataTaskWithRequest` com lambda posicional (o
  completion handler não aceita nome de parâmetro nesse binding), cast de
  `Map<String, String>` para `Map<Any?, *>` em `setAllHTTPHeaderFields`, unwrap do
  `NSURL(string:)` (inicializador que pode falhar) e conversão de texto para `NSData`
  via bytes UTF-8 pinados em vez de `NSString.dataUsingEncoding`.
- `.github/workflows/ios.yml` execução #10: **primeiro build verde**, compilando os
  dois alvos (`iosSimulatorArm64` e `iosArm64`) sem erro. Detalhes de cada pegadinha
  em [docs/BUILD.md](docs/BUILD.md#ios--em-andamento).

## [0.12.0] — 2026-09-13 · Primeiro compile para iOS

### Adicionado
- Alvos `iosX64`, `iosArm64` e `iosSimulatorArm64` em `composeApp/build.gradle.kts`,
  com o framework nomeado `ComposeApp` (o que um projeto Xcode importaria).
- `.github/workflows/ios.yml`: compila o framework Kotlin/Native num runner
  `macos-latest` a cada push — sem Mac à mão, é a única forma de saber se o
  multiplataforma continua compilando para iOS.
- `composeApp/src/iosMain`: `MainViewController.kt` (ponto de entrada via
  `ComposeUIViewController`), `Prefs.ios.kt` (via `NSUserDefaults`) e `Cloud.ios.kt`
  (via `NSURLSession`, mesma lógica do cliente Android) — os dois primeiros `actual`
  de verdade do alvo iOS.
- `SoundPlayer.ios.kt`, `MusicPlayer.ios.kt`, `GoogleAuth.ios.kt`, `LanLink.ios.kt`:
  compilam, mas ficam mudos/desativados de propósito por enquanto — áudio, rede local
  e login com Google no iOS ficam para uma etapa seguinte. Detalhes do que falta em
  cada um em [docs/BUILD.md](docs/BUILD.md#ios--em-andamento).

### Nota de projeto
Ainda não existe projeto Xcode no repositório — este build prova que o código Kotlin
compila para iOS, não que o jogo já roda num simulador ou iPhone. Isso e a assinatura
para dispositivo físico (precisa de conta Apple Developer) são os próximos passos.

## [0.11.2] — 2026-09-13 · Login com Google liberado para todo mundo

### Adicionado
- **Página de privacidade** ([site/privacy.html](site/privacy.html), publicada em
  `johncoelho.github.io/naval-battle/privacy.html`): o que o jogo guarda com e sem
  conta, o que o login do Google devolve, e como pedir a exclusão dos dados.

### Configurado
- App "Naval Battle" **publicado em produção** no Google Auth Platform (saiu do modo
  de teste) — a página de privacidade era o único requisito que faltava. Qualquer conta
  Google agora consegue entrar, não só os e-mails cadastrados como testador.

## [0.11.1] — 2026-09-13 · Google configurado de ponta a ponta

### Configurado
- Projeto **AIGAMESFACTORY** no Google Cloud: tela de consentimento OAuth (app
  "Naval Battle", externa, em teste), cliente **Web** (redirect para o Supabase) e
  cliente **Android** (pacote `br.com.navalbattle` + SHA-1 da chave de depuração).
  Provedor Google ativado no Supabase com os dois Client IDs e o Client Secret do
  cliente Web. `GoogleAuthConfig.WEB_CLIENT_ID` preenchido — o botão "Entrar com o
  Google" já aparece e funciona. Passo a passo e estado atual em
  [docs/BUILD.md](docs/BUILD.md#login-com-google--configuração-do-lado-de-fora-do-código).

## [0.11.0] — 2026-09-13 · Login com Google

### Adicionado
- **"Entrar com o Google"** na tela de Conta, ao lado do cadastro por e-mail: pede a
  credencial pelo Credential Manager do Android e troca o token de identidade por uma
  sessão no Supabase (`CloudApi.signInWithGoogle`, `grant_type=id_token`). Cai na
  mesma carreira de uma conta por e-mail com o mesmo endereço — o gatilho
  `on_auth_user_created` já tratava login social desde o início.
- Botão só aparece com `GoogleAuthConfig.WEB_CLIENT_ID` preenchido — depende de
  configuração externa (Google Cloud Console + provedor Google no Supabase) que só
  o dono da conta consegue fazer. Passo a passo completo, com os links exatos, em
  [docs/BUILD.md](docs/BUILD.md#login-com-google--configuração-do-lado-de-fora-do-código).
- Novas dependências Android: `androidx.credentials` e
  `com.google.android.libraries.identity.googleid`, só para esse fluxo.

### Notas
- "Convidar um amigo para jogar online" (fora da rede local) ainda não está nesta
  versão — depende de um canal de verdade pela internet (a ideia é usar o Supabase
  Realtime, reaproveitando o mesmo protocolo que já roda na rede local), que é o
  próximo passo depois do login funcionar de ponta a ponta.

## [0.10.1] — 2026-09-13 · Corrige travamento do tático em rede

### Corrigido
- **Rede local perdia o dono da vez ao usar habilidades** (relatado sobretudo no
  tático): `LanLink.android.kt` abria uma thread nova a cada `send()`, sem nenhuma
  garantia de ordem entre chamadas. Usar reconhecimento aéreo ou sonar manda duas
  linhas em sequência — `ABIL` armando a habilidade, depois `ACT` com a coordenada —
  e se a segunda chegasse antes da primeira no outro aparelho, ele aplicava um tiro
  comum em vez do efeito da habilidade. Dali em diante os dois lados discordavam
  sobre de quem era a vez, e a partida travava para os dois.
- A mesma corrida também podia embaralhar uma sequência de **tiros consecutivos**
  (a regra "acertou, joga de novo" da v0.9.1 tornou isso bem mais comum, já que
  agora um jogador dispara várias vezes seguidas sem passar a vez).
- Correção: uma única thread escritora, nascida junto com a conexão, drena uma fila
  (`LinkedBlockingQueue`) em ordem estrita — `send()` só enfileira. Mesmo tiro ou
  habilidade disparados em sequência rápida agora chegam na ordem certa.

## [0.10.0] — 2026-09-13 · Revanche, provocações e tático repaginado

### Adicionado
- **Revanche em rede** — `Protocol.REMATCH`: cada lado pede pelo botão na tela de
  resultado; quando os dois pedem, a mesma ligação TCP recomeça a partida do zero
  (nova frota, nova posição) sem passar de novo por hospedar/procurar. Se a ligação
  cair enquanto se espera o outro lado, a tela avisa em vez de deixar o botão vivo.
- **Provocações em rede** — `Protocol.TAUNT`: ícone de rádio na barra da batalha abre
  um mural com seis emojis e seis gritos de guerra pré-definidos (traduzidos nos três
  idiomas); a escolha aparece como uma bolha por cima da tela de quem recebe, e some
  sozinha. Decoração pura — não participa da lógica da partida.
- **Ícone + descrição em cada habilidade tática** (`Ability.icon`/`.description`):
  em vez do código de duas ou três letras, cada botão mostra um glifo e o efeito por
  extenso ao lado, nos três idiomas.
- **Cartucho avulso de habilidade na Loja do Arsenal**: cada habilidade ativa tem um
  preço em créditos; comprar guarda um cartucho no estoque do aparelho (não viaja
  para a nuvem, como a trilha e o idioma). Na próxima partida tática, o cartucho
  libera o botão mesmo com a habilidade em recarga — some ao ser usado, o cooldown
  normal continua contando à parte. `Ability.abilityAvailable`/`selectAbility` ganham
  o parâmetro `ignoreCooldown`, e `Protocol.ability` passa a levar essa informação
  para o outro aparelho em rede, senão os dois lados divergiam sobre se o efeito
  realmente aconteceu.

### Alterado
- **Modo padrão volta a ser Clássico** — o Tático continua disponível, só deixou de
  vir pré-selecionado.
- **Layout do tático contra a IA e em rede**: o mapa da própria frota fica à esquerda
  e a coluna de habilidades à direita, lado a lado, em vez de empilhados — a barra de
  habilidades ganhou rolagem própria para não cortar a última linha em telas baixas
  (dobrável aberto na horizontal, tablet em paisagem).
- **Cor do segundo comandante** no modo local trocou de rosa para verde
  (`commanderTwo` `#F06AC2` → `#3ED598`), para não repetir o rosa em nenhum lugar da
  interface.
- `OwnFleetPanel` deixou de depender de receiver `ColumnScope`: agora recebe o
  `Modifier` pronto do chamador, o que permitiu dividir espaço com a coluna de
  habilidades dentro de uma `Row`.

## [0.9.1] — 2026-09-13 · Acertou, joga de novo

Regra clássica da batalha naval que faltava: quem acerta continua atirando, em vez de
passar a vez a cada tiro. Vale para os dois modos e todas as formas de jogar — IA, mesmo
aparelho e rede local, já que a resolução do tiro é idêntica nos três.

### Alterado
- `Match.act()` só passa o turno quando o tiro erra; acerto ou afundamento mantêm o
  mesmo atacante na jogada seguinte. A barragem dupla do Encouraçado continua garantindo
  o segundo tiro mesmo se o primeiro errar — ela soma à regra, não a substitui.
- Turno automático da IA (`BattleScreen`) passou a repetir o disparo enquanto for
  acertando, no mesmo ritmo de antes, em vez de atirar só uma vez por vez de posse da vez.
- O cronômetro de turno do jogador reinicia a cada tiro (não só quando a vez muda de
  dono), senão o disparo automático por tempo esgotado dispararia cedo demais numa
  sequência de acertos.
- Textos do modo Clássico, no jogo e na landing page, trocam "um tiro por turno" pela
  regra nova.

## [0.9.0] — 2026-09-13 · Rede local com a cara do single player

Depois do primeiro teste real em dois aparelhos: a experiência da rede local vira
idêntica à de jogar contra a IA, e ganha nome próprio.

### Adicionado
- **Nome da partida** ao criar um jogo em rede: o campo aparece antes do botão
  "Criar partida" e é isso que aparece na busca do outro aparelho — não mais o nome
  do comandante. Em branco, cai num nome padrão ("Partida de <comandante>").
- **Aviso de saída em rede**: ao encerrar a partida, o aparelho manda `QUIT` para o
  outro antes de fechar a ligação, e quem ficou leva a vitória na hora, sem esperar
  a vez de alguém que já saiu.

### Corrigido
- **A tela de batalha em rede tratava os dois jogadores como se estivessem no mesmo
  aparelho** — frota escondida, revezamento de visão, placar dos dois lados na mesma
  tela. Como cada um está no seu próprio celular, sem ver a tela do outro, isso só
  atrapalhava. Agora a rede usa exatamente a interface do modo solo: tabuleiro alvo
  grande, frota própria sempre visível ocupando a metade de baixo, alarme de bordo
  quando é atingido. O modo "mesmo aparelho" (hot-seat) continua com sua interface
  própria, que existe justamente para esconder a frota de quem está do lado.
- **O alarme de bordo soava para o lado errado** para quem entra numa partida em
  rede (não hospeda): o som de "minha frota foi atingida" e o de "eu acertei o tiro"
  estavam trocados nesse caso, porque o gatilho comparava o lado absoluto do tiro
  (`PLAYER`/`ENEMY`) em vez de compará-lo com o lado que aquele aparelho realmente
  comanda. Corrigido para comparar contra `match.mySide`.
- Corrigida uma corrida entre mandar o `QUIT` e fechar o socket: o envio acontece
  numa linha à parte, e fechar a ligação imediatamente podia derrubar a conexão
  antes do aviso sair. Agora há um respiro curto entre as duas coisas.

---

## [0.8.2] — 2026-09-13 · Trocar e recuperar senha

### Adicionado
- **Trocar senha**, dentro da tela de Conta, para quem já está logado: pede a senha
  atual, a nova e a confirmação. A senha atual é usada para reautenticar no Supabase
  Auth antes de aceitar a troca — ninguém troca a senha de uma sessão esquecida aberta
  no aparelho sem saber a senha de verdade.
- **Esqueci minha senha**, na tela de login: manda o e-mail de recuperação padrão do
  Supabase Auth (`/auth/v1/recover`) para o endereço digitado.
- `CloudApi.updatePassword` (PUT `/auth/v1/user`) e `CloudApi.sendPasswordReset`
  (POST `/auth/v1/recover`), com as mesmas mensagens de erro legíveis do resto do
  cliente — senha curta, senha igual à atual, limite de tentativas.

### Nota de projeto
Não existe forma de recuperar ou visualizar uma senha existente — nem o app, nem o
painel do Supabase leem a senha original, só o hash dela. Trocar e recuperar são os
dois únicos caminhos, e é exatamente o que esta versão entrega.

---

## [0.8.1] — 2026-09-13 · Landing page e carta maior

### Adicionado
- **Landing page** em [johncoelho.github.io/naval-battle](https://johncoelho.github.io/naval-battle/),
  publicada pelo GitHub Pages a cada mudança em `site/`. O botão de download aponta para a
  release rolante `latest`, então o mesmo link serve sempre a compilação mais nova; a página
  ainda consulta a API do GitHub para mostrar data e tamanho do APK atual.

### Alterado
- **A carta da própria frota, na batalha contra a IA, deixou de ter tamanho fixo** e passou
  a ocupar toda a faixa livre da metade de baixo, sempre quadrada. Os números foram para uma
  linha única acima dela. No modo clássico o ganho é maior, já que não há barra de
  habilidades disputando o espaço.

---

## [0.8.0] — 2026-09-13 · Três idiomas e vocabulário mais claro

### Adicionado
- **Português do Brasil, inglês e espanhol.** Um dicionário único (`i18n/Strings.kt`) guarda
  as três versões de cada frase lado a lado — juntas de propósito, porque é o que impede
  uma tradução de ficar para trás quando o texto muda. São 250 chaves cobrindo telas,
  avisos de combate, patentes, insígnias, classes de navio, pinturas e cascos.
- **Seletor de idioma no Perfil.** A troca vale na hora, sem reiniciar, e fica gravada
  no aparelho.

### Alterado
- **"Libré" virou "pintura".** O termo técnico do esquema de pintura de uma frota não
  dizia nada para quem joga. Na tela o jogo já falava *camuflagem*; agora o código
  acompanha: a classe `Livery` passou a se chamar `Paint`, e a documentação idem.
- Nome do comandante em branco agora exibe o título traduzido em vez do texto fixo
  "Comandante", o que também corrige o nome anunciado na rede local.

---

## [0.7.0] — 2026-09-13 · Rede local e embarcações com volume

Dois celulares no mesmo Wi-Fi passam a jogar um contra o outro, sem servidor.

### Adicionado
- **Modo rede local**: um aparelho anuncia a partida, o outro encontra e entra. A
  descoberta usa NSD (o mesmo mDNS do Bonjour, o que abre caminho para o iOS) e a
  conversa corre num socket TCP direto. Sem servidor, sem internet, sem dependência nova.
- **Protocolo de linha** (`HELLO`, `FLEET`, `ACT`, `ABIL`, `QUIT`): as frotas são
  trocadas no início e depois só as jogadas viajam. Os dois aparelhos rodam a mesma
  partida e resolvem cada tiro igual — inclusive as habilidades táticas.
- `Match` ganhou `mySide`: em rede, quem hospeda comanda o lado PLAYER e abre o fogo;
  quem entra comanda o ENEMY. O motor já era simétrico desde o modo local.
- Tela **Rede local** com criar, procurar, lista de partidas encontradas, estado da
  ligação e as três instruções de uso.

### Alterado
- **Arte das embarcações agora tem volume.** Luz fixa vindo de cima à esquerda: sombra
  projetada na água, gradiente de bordo a bordo no casco, fio de luz na amurada
  iluminada, superestruturas com face superior extrudada e torres com cúpula sombreada.
  A vista de topo continua chapada, mas lê como maquete.
- Partidas em rede não contam carreira, pela mesma razão do modo local: o placar de
  progresso é do aparelho, não da mesa.
- O relatório final mostra os dois comandantes por nome também em rede.

### Nota de projeto
A frota inteira é enviada ao adversário no início da partida, e cada aparelho resolve os
tiros localmente. É o desenho mais simples e o que mantém os dois lados sincronizados sem
mensagem de confirmação. Em compensação, um cliente adulterado poderia ler a frota
adversária — aceitável para jogo entre amigos na mesma rede, e a trocar por resolução no
lado do dono quando existir ranqueada valendo pontuação.

---

## [0.6.0] — 2026-09-13 · Conta na nuvem

A carreira deixa de morrer no aparelho: passa a ter conta, e a conta vive no Supabase.

### Adicionado
- **Cadastro e login** com e-mail, senha e nome de usuário, em tela própria (`AuthScreen`),
  acessível pelo menu e pelo cartão de conta dentro do Perfil. `6cf938e`, `47422de`
- **Cliente Supabase** escrito à mão sobre `HttpURLConnection` e `org.json`, sem somar
  biblioteca de rede ao APK: cadastro, login, renovação, leitura e gravação da carreira.
  `10f4b71`, `2186c00`
- **Sincronização automática** ao entrar, na abertura do app, ao fim de cada partida
  contra a IA, em cada compra e ao mudar nome ou insígnia. `6cf938e`, `3d5180a`
- **Regra de fusão** ao entrar: se a nuvem tiver mais XP ela desce; senão o aparelho sobe.
  O maior progresso nunca se perde. `47422de`
- **Renovação silenciosa da sessão**: o token do Supabase vive uma hora; agora um 401
  dispara o refresh e repete a chamada, e a abertura do app já revalida a sessão.
  `007a9c5`, `e46c44f`, `011ac72`
- **Esquema da base** em `supabase/schema.sql`: tabela `profiles` presa ao Auth, RLS por
  dono, gatilho que cria a carreira junto com a conta — inclusive em login social, para o
  Google cair na mesma carreira do e-mail — e view `leaderboard`. `acc115a`, `c940322`
- Preferência de trilha passa a ser gravada entre sessões. `d03a76c`

### Corrigido
- **Progresso zerava a cada APK novo.** A causa não era o app: o CI assinava cada build com
  uma chave de depuração nova, o Android recusava instalar por cima e a desinstalação
  apagava os dados. Passou a existir uma chave fixa versionada. `11f755d`, `fc4138b`
- Nome de usuário repetido derrubava o cadastro; agora ganha sufixo. `c940322`

### Alterado
- Títulos das telas viraram "Perfil" e "Conta" — a patente já aparece no conteúdo. `1c7b587`
- Permissão de internet no manifesto. `19d2b7c`

### Verificado
- Cadastro, login, gravação e isolamento testados por chamada real à API: com a chave
  anônima sozinha, sem sessão, a tabela devolve vazio. O RLS está segurando.

---

## [0.5.0] — 2026-09-13 · Loja, cascos e camuflagens

Personalização deixa de ser só troca de cor e vira item de verdade.

### Adicionado
- **Linhas de casco** (`FleetLine`), que mudam a silhueta das cinco embarcações por
  parâmetros de boca, proa, superestrutura e chaminés: Padrão, Imperial, Atlântica e
  Fantasma. `a836a8f`
- **Padrões de camuflagem** (`Camo`) recortados no contorno do casco: dazzle, estilhaço,
  faixas de linha d'água e retículo digital; três pinturas novas. `a836a8f`
- **Loja do Arsenal** com dois corredores, pré-visualização de cada item aplicado à frota,
  compra com créditos e aviso de quanto falta. `d871063`, `4471208`
- **Estaleiro** vira bancada de montagem: combina casco e camuflagem já conquistados.
  `d871063`

### Alterado
- O visual da frota passou a ser o tipo `Skin` (casco + camuflagem), trocando o antigo
  parâmetro `livery` em todas as telas. `6d62516`
- O perfil guarda os dois conjuntos de itens conquistados. `5fd251c`

---

## [0.4.0] — 2026-09-13 · Carreira, perfil e estaleiro

### Adicionado
- **Persistência local** (`Prefs` sobre `SharedPreferences`) — a base de tudo que vem
  depois. `71b6103`, `3307573`
- **Carreira**: XP, patentes de Recruta a Almirante, créditos ganhos por partida e folha
  de serviço completa. `bb4674b`
- **Perfil** com nome de guerra, seis insígnias vetoriais, barra de patente, estatísticas
  e "zerar carreira". `e646896`, `c7ca133`
- **Economia**: partidas contra a IA rendem XP e créditos, com bônus por precisão, navios
  afundados e vitória rápida; o relatório mostra o ganho e a promoção. `bb4674b`
- Librés passam a ter preço em créditos; entram Portugal e Dazzle 1918. `f963126`

---

## [0.3.0] — 2026-09-13 · Abertura, trilha e modo local maduro

### Adicionado
- **Tela de abertura "Varredura"**: grade acendendo, duas voltas de radar, contatos,
  clarão e carimbo da marca, com barra de carregamento e jargão naval. `aba4535`, `21b8a8b`
- **Trilha sonora**: laços de um minuto cortados em número inteiro de compassos, com rock
  naval de domínio público no menu e faixa CC0 mais contida no combate; botão de liga e
  desliga. `f9e75b8`, `aac0d86`, `73ef93e`, `f3c6d41`, `3fe6a40`, `e4cb16e`
- **Memória de tiro por comandante** no modo local: cada um vê só os próprios disparos, e
  a carta se revela inteira no fim da partida. `aba4535`
- Cores de identificação dos dois comandantes. `23143e5`

### Alterado
- O modo local passou por três formatos até achar o certo: troca de tela com aviso de
  passagem (`11f4d7f`), dois mapas lado a lado (`2f24572`) e, por fim, **uma carta só**
  com memória individual (`397c22e`, `aba4535`).
- Botão de encerrar partida com confirmação, e botões de voltar em todos os fluxos.
  `11f4d7f`, `bab627d`, `2f24572`

### Corrigido
- Ao virar o tabuleiro, a animação do disparo anterior tocava de novo e redesenhava o
  impacto sobre as marcas. Passou a animar só o disparo mais recente. `2e49601`
- O cronômetro não reiniciava depois da troca de vez. `2e49601`

---

## [0.2.0] — 2026-09-12 · Ação, som e sensação

### Adicionado
- Míssil que cruza a tela até o alvo, explosão, tremor do tabuleiro e sequência de
  naufrágio com fogo, fumaça, destroços e tripulação saltando ao mar.
- Efeitos sonoros reais, montados a partir de gravações de domínio público e CC0: água,
  explosão, naufrágio e assobio do projétil.
- Alarme de bordo que soa **só** quando a sua frota é atingida.
- Posicionamento por manipulação direta: toque no navio gira, arrasto reposiciona.

### Corrigido
- **Partidas que nunca terminavam**: a imersão do submarino marcava a célula como água,
  e células marcadas não aceitavam novo tiro — o navio ficava imortal e a vitória nunca
  chegava. A célula absorvida passou a contar para o afundamento. `6a9eb2d`, `f25e4a5`
- Tiro na água soava repetitivo e artificial: virou três gravações sorteadas com afinação
  variável.

---

## [0.1.0] — 2026-09-12 · MVP jogável

### Adicionado
- Motor de jogo completo: posicionamento, turnos, resolução de tiro e vitória. `14a86d3`
- IA de caça com padrão de paridade e perseguição de contatos.
- Modos Clássico e Tático, com as cinco habilidades por classe de navio.
- Tabuleiro de radar em Canvas e as cinco embarcações em vetor, repintáveis por libré.
- Identidade visual Command HUD (verde naval, âmbar de ação, tipografia de painel).

### Infraestrutura
- Build por GitHub Actions publicando o APK na release rolante `latest`. `ced8d40`, `db0b83c`
- Versões alinhadas em AGP 8.7.3 / Gradle 8.11.1 / SDK 35, depois de descobrir que o AGP 9
  não é compatível com o plugin multiplataforma do Kotlin. `a7e5a82`, `18d8fcd`, `4477997`, `7c237dc`

---

## Notas sobre o histórico

Os commits entre `6869cb2` e `b6bc64a` aparecem como "Add files via upload" porque o envio
foi feito pela interface web do GitHub — o `git push` local está quebrado nesta máquina
(o gerenciador de credenciais trava). O conteúdo de cada um está descrito nas entradas
acima, agrupado por tema.
