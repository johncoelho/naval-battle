# Processo de build e entrega

Como uma versão nova do Naval Battle sai daqui e chega ao celular.

## O caminho curto

1. Alterar o código.
2. **Atualizar a documentação** (ver [regra dos artefatos](#regra-dos-artefatos) — não é opcional).
3. Commitar na `main`.
4. O GitHub Actions compila e publica sozinho.
5. Baixar o APK e testar no aparelho.
6. **Conferir a [landing page](https://johncoelho.github.io/naval-battle/)** — abrir e checar
   que a data/tamanho da última compilação bateram com o build que acabou de sair (ver
   [Landing page](#landing-page)). É uma checagem real, não uma suposição de que "deve
   estar automático".

## Compilação local

```bash
./gradlew :composeApp:assembleDebug
```

O APK sai em `composeApp/build/outputs/apk/debug/`.

> **Nota de ambiente:** se o Gradle falhar com *"Unable to establish loopback
> connection"*, é o Java sem conseguir criar pipes no diretório temporário. Apontar o
> temporário para uma pasta comum resolve:
>
> ```bash
> export TMP='D:\tmp' TEMP='D:\tmp' JAVA_TOOL_OPTIONS='-Djdk.net.unixdomain.tmpdir=D:\tmp -Djava.io.tmpdir=D:\tmp'
> ```
>
> O CI continua sendo a fonte de verdade do APK entregue.

## Release minificado (R8) no emulador

O R8 está ligado no release e quebra só lá (#37). Para conferir antes de publicar, com `TMP=D:\tmp`:

```bash
# troca temporária do applicationId para .preview, como no APK de prévia (nunca git checkout --)
sed -i 's/applicationId = "aigamesfactory.navalbattleclassic"/applicationId = "aigamesfactory.navalbattleclassic.preview"/' composeApp/build.gradle.kts
./gradlew :composeApp:assembleRelease -PqaSign
# desfaz a troca e instala o APK:
sed -i 's/applicationId = "aigamesfactory.navalbattleclassic.preview"/applicationId = "aigamesfactory.navalbattleclassic"/' composeApp/build.gradle.kts
adb install -r composeApp/build/outputs/apk/release/composeApp-release.apk
```

`-PqaSign` assina com a chave de depuração só quando não há keystore de release (o CI tem e ignora a
opção). O app `.preview` não faz login com Google; esse passo fica para a bateria no app da Play. O
`composeApp/build/outputs/mapping/release/mapping.txt` mostra o que o R8 renomeou. Tela grande no emulador:
AVD Pixel Tablet ou Pixel 9 Pro Fold (API 36), ou no Pixel_6 `adb shell wm size 1600x2560` +
`wm density 320` (800x1280 dp, a densidade real de um tablet: com 240 a altura sobra e esconde problema) +
`settings put system user_rotation 1` para paisagem, reiniciando o app (`wm size reset` e `wm density reset` ao fim).

### Avaliação falsa na Play (#45)

`./gradlew :composeApp:assembleDebug -PreviewFake=true` troca o `ReviewManager` real pelo `FakeReviewManager`:
o fluxo abre sem a Play e sem depender da cota da Google. Só no debug e no `.preview` (`BuildConfig.REVIEW_FAKE`);
o release fixa `false`. Para repetir o pedido no mesmo aparelho, limpe os dados do app (as marcas `review_last_ask`
e `review_ask_count` ficam no `SharedPreferences`). No app da Play o pedido só aparece se a cota da Google deixar.

## Conquistas e placar do Google Play Games (#48)

O código já está no app, **desligado**. Para ligar: o John faz o Play Console (abaixo) e cola o XML na issue #48; a esteira
então faz a versão de ativação, que só preenche os dois lugares abaixo.

**O que colar onde**
- `gradle.properties`: `pgsAppId=<app_id>` (o `app_id` do XML de "Obter recursos"). Vira a `meta-data
  com.google.android.gms.games.APP_ID`. Não é segredo.
- `composeApp/src/androidMain/res/values/games-ids.xml`: os 7 `achievement_*` e o `leaderboard_ranqueada` com os IDs do XML.
  Os nomes dos recursos já estão no arquivo; o XML exportado traz os mesmos.
- O app só liga quando o `app_id` e o ID de `achievement_primeira_vitoria` estão preenchidos (`GameServices.supported`).

**Passo a passo do John no Play Console (uma vez)**
1. Play Console → Naval Battle → **Expandir** (Grow users) → **Play Games Services** → Configuração e gerenciamento → **Configuração**. Responder "Não, meu jogo ainda não usa APIs do Google" **ou**, melhor, escolher o **projeto do Google Cloud que já tem o login do Google** do jogo. Criar.
2. **Propriedades:** nome "Naval Battle", categoria Estratégia/Tabuleiro, ícone `assets/store/icon-512.png`.
3. **Credenciais → Adicionar credencial → Android:** pacote `aigamesfactory.navalbattleclassic`, cliente OAuth Android com o **SHA-1 da chave de assinatura de apps** (Play Console → Testar e lançar → Configuração → Integridade do app → Assinatura de apps). Uma segunda credencial com o SHA-1 da chave de upload, para o APK de QA.
4. **Conquistas:** criar as 7 abaixo (nome, descrição, pontos, tipo, ícone de `assets/store/pgs/`; todas visíveis).
5. **Placares:** criar "Ranqueada: melhor pontuação" (maior é melhor, inteiro, 0 a 100 000).
6. **Testadores:** incluir QA01, QA02 e a conta dele.
7. Conquistas → **Obter recursos** → copiar o XML (Android) e colar como comentário na issue #48.
8. Depois do QA da ativação: **Revisar e publicar** a configuração do Play Games.
9. **Conteúdo do app → Segurança dos dados:** conferir se o formulário pede mudança por causa do Play Games (ID do jogador do Google) e ajustar se pedir.

| Recurso | Nome (pt-BR) | Descrição | Tipo | Pontos |
|---|---|---|---|---|
| `achievement_primeira_vitoria` | Primeira vitória | Vença uma partida em qualquer modo | normal | 10 |
| `achievement_primeira_online` | Batismo de fogo | Vença uma partida online | normal | 15 |
| `achievement_frota_intacta` | Frota intacta | Vença sem perder nenhum navio | normal | 25 |
| `achievement_diario_7` | Semana no convés | Faça 7 check-ins seguidos no diário | normal | 25 |
| `achievement_cacador_100` | Caçador de cascos | Afunde 100 navios | incremental, 100 passos | 30 |
| `achievement_ranqueada_10` | Veterano da ranqueada | Vença 10 partidas ranqueadas | incremental, 10 passos | 30 |
| `achievement_capitao_corveta` | Capitão de Corveta | Chegue à patente Capitão de Corveta | normal | 40 |

Os ícones 512 × 512 PNG saem de `design/MedalArt.kt` para `assets/store/pgs/` (nome novo a cada troca) e os textos em
inglês e espanhol entram na issue de ativação. O login do Play Games é automático; se o jogador recusar, nada aparece.

## Integração contínua

`.github/workflows/android.yml`, disparado a cada push na `main`:

| Passo | O que faz |
|---|---|
| `setup-java` | JDK 21 (Temurin) |
| `setup-android` | SDK do Android |
| `assembleDebug` | compila o APK |
| `upload-artifact` | guarda o APK como artefato da execução |
| `gh release create latest` | recria a release rolante `latest` com o APK |

Link fixo do APK, sempre apontando para a última versão (uso interno; o site não oferece mais
o APK — Android só pela Play Store):

```
https://github.com/johncoelho/naval-battle/releases/download/latest/naval-battle-debug.apk
```

## Assinatura — por que existe uma chave no repositório

`keystore/naval-debug.keystore` é uma **chave de depuração fixa**, versionada de propósito,
e `composeApp/build.gradle.kts` a usa no `buildType` debug.

O motivo é concreto: sem ela, cada execução do CI gera uma chave de depuração nova, o
Android recusa instalar o APK por cima do anterior (assinaturas diferentes), o comandante
desinstala para atualizar — e **perde todo o progresso gravado no aparelho**. Foi
exatamente o que aconteceu antes da correção.

Com a chave fixa, cada APK novo instala por cima como atualização e os dados permanecem.

> Esta chave é **só de depuração**. A chave de publicação (upload key da Play Store)
> nunca entra no repositório: ela vai para os *secrets* do GitHub quando chegarmos lá.

Se um dia a chave precisar ser trocada, todo mundo que tem o jogo instalado terá que
desinstalar uma vez. Trocar sem necessidade é quebrar a base instalada.

### Chave de release (upload key da Play Store)

Ao contrário da chave de depuração, a **chave de release não é versionada** — ela vive só
como *secrets* do repositório no GitHub (`Settings → Secrets and variables → Actions`):

| Secret | Conteúdo |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | o arquivo `.keystore` inteiro, codificado em base64 |
| `ANDROID_KEYSTORE_PASSWORD` | senha do keystore |
| `ANDROID_KEY_ALIAS` | apelido da chave dentro do keystore |
| `ANDROID_KEY_PASSWORD` | senha da chave |

`android.yml` decodifica o secret num arquivo temporário do runner e exporta as quatro
variáveis de ambiente que `composeApp/build.gradle.kts` lê (`ANDROID_KEYSTORE_PATH` e as
três acima) antes de rodar `:composeApp:bundleRelease`. Sem esses secrets configurados, o
passo é pulado — o CI segue gerando só o APK de depuração normalmente.

O `.aab` assinado sai como artefato do run (`naval-battle-release-aab`), não na release
pública "latest": ele é o pacote que sobe manualmente na Play Console, não algo para
instalação direta.

**Se a keystore de release for perdida**, não tem como recriar a mesma chave — mas com o
app já matriculado no *Play App Signing*, dá para pedir ao suporte do Google Play para
resetar a chave de upload (prova de propriedade da conta). Perder a chave *antes* de
matricular no Play App Signing é mais grave: guarde o arquivo `.keystore` e as senhas em
um cofre de senhas, nunca só no disco de uma máquina.

## Entrega ao testador

O APK é enviado diretamente ao celular como arquivo. O link bruto do GitHub deu problema
de download em rede móvel, então o arquivo vai anexado.

Na instalação: permitir "fontes desconhecidas" para o app que estiver abrindo o arquivo.

## Configuração do servidor

A URL e a chave anônima do Supabase ficam em
`composeApp/src/commonMain/kotlin/br/com/navalbattle/data/Cloud.kt`. Com os campos em
branco, o jogo compila e roda normalmente — só local, sem conta. A chave anônima é pública
por natureza (é o que protege o RLS, não o segredo da chave). A **`service_role` nunca**
entra no repositório, no app ou em conversa.

Para recriar a base do zero em outro projeto: rodar [`supabase/schema.sql`](../supabase/schema.sql)
no SQL Editor e desligar *Confirm email* em Authentication → Sign In / Providers enquanto
estiver em teste. O modo online (salas, amigos, ranqueada) vem de
[`supabase/online.sql`](../supabase/online.sql), rodado depois. O Diário de bordo ([`supabase/daily.sql`](../supabase/daily.sql)) roda depois de `economy.sql`. As novidades da janela de versão nova ficam em [`supabase/releases.sql`](../supabase/releases.sql) (`app_releases`, uma linha por versão — ver o passo 4b do skill `play-store-release`). A economia (loja de dobrões simulada e milhas
náuticas) vem de [`supabase/economy.sql`](../supabase/economy.sql), rodado depois do feedback, e o passe
de temporada e os prêmios de fim de temporada de [`supabase/season.sql`](../supabase/season.sql), rodado por último; os números
(limite diário da loja, milhas por dia, teto, prêmio por vitória, pacote) ficam em `app_config` e mudam
sem versão nova. Feedback e badges vêm de [`supabase/feedback.sql`](../supabase/feedback.sql), rodado por
último — nenhum desses três scripts roda sozinho em CI, é sempre manual no SQL Editor.

**Projeto pausado.** No plano gratuito, o Supabase pausa o projeto depois de ~7 dias sem
requisições — login, nuvem, ranqueada, Online e feedback param até alguém clicar em
*Resume project* no painel (os dados ficam guardados). Para evitar, o Agendador de Tarefas do
Windows roda a tarefa **"NavalBattle Supabase keepalive"** todo dia às 12:00 (se o PC estava
desligado, roda ao ligar): um `curl` com a chave anônima pública lê `app_config` na API e
anota data e código HTTP em `tools/keepalive.log` (fora do git, via `.git/info/exclude`).

A ação da tarefa é o próprio comando, em `cmd.exe /c "..."` — um `.cmd` ou `.ps1` chamado pelo
agendador nesta máquina roda e sai sem fazer nada, e gravar em `%LOCALAPPDATA%` também falha
nesse contexto. Para checar: abrir o Agendador de Tarefas ou rodar
`Get-ScheduledTaskInfo -TaskName "NavalBattle Supabase keepalive"` e ver `tools/keepalive.log`.
Para um teste manual, [`tools/supabase-keepalive.ps1`](../tools/supabase-keepalive.ps1) faz a
mesma leitura e anota em `%LOCALAPPDATA%\naval-battle-keepalive.log`.

## Feedback, badges e beta testers

- **Feedback** (bug ou melhoria — Ajustes → "Enviar feedback", ou o atalho no Perfil) entra
  só pela função `submit_feedback`, que exige 20 a 800 caracteres e no máximo 5 pendentes
  por conta, e grava versão do app, plataforma e idioma junto. **A avaliação é manual**,
  pela função `review_feedback` no SQL Editor (sem grant para o app), que aplica a tabela
  de recompensas sozinha:
  ```sql
  -- bug: 'minor' 150 · 'medium' 300 · 'major' 600 créditos
  select review_feedback('<id>', true, 'medium', null, null);
  -- melhoria: 'small' 1 · 'large' 3 cargas; habilidade = REC, 2X, SNR ou FUM
  select review_feedback('<id>', true, 'small', 'SNR', 'Boa ideia!');
  -- recusa, com nota que aparece no popup
  select review_feedback('<id>', false, null, null, 'Duplicado — já estava na lista');
  ```
  Pendentes: `select id, kind, message, platform, app_version from feedback where status = 'pending';`
  O app confere na abertura e ao voltar do segundo plano (`AppState.checkFeedbackRewards`,
  polling, sem push), **reivindica no servidor antes** (`claim_feedback`, que só responde
  uma vez por feedback) e só então aplica a recompensa e mostra o popup — um por vez.
- **Badges** (`public.user_badges`) são só do servidor — o app nunca escreve ali. Feedback
  aprovado concede `feedback_contributor` (gatilho `feedback_grant_badge`). `beta_tester`
  vai para toda conta criada enquanto `app_config.beta_ends_at` estiver vazio ou no futuro
  (gatilho `profiles_grant_beta_badge`); no dia da publicação em produção:
  `update app_config set value = now()::text where key = 'beta_ends_at';`.
  Catálogo (nome, descrição, ícone) em `game/Badge.kt` e `ui/ProfileScreen.kt` — nunca
  renomear um `code` já concedido.
- **Beta testers Android** entram só pelo link oficial do Play Console,
  `play.google.com/apps/testing/aigamesfactory.navalbattleclassic`. O teste é **fechado**:
  o link só funciona para e-mails já na lista "Testadores fechados" (Play Console →
  Test and release → Closed testing → Alpha → Testers). Não existe API do Google para
  editar essa lista, então quem pede para testar é adicionado à mão ali.
- **Fila "Quero testar" do site** (passo 1 do quadro do Android, antes do link da Play Store) ([`supabase/beta_waitlist.sql`](../supabase/beta_waitlist.sql)):
  o formulário chama `join_beta_waitlist(p_email, p_platform)` com a chave anônima, que
  valida o e-mail e não duplica (devolve `ok`, `exists` ou `invalid`). A tabela
  `beta_testers` não tem policy — ninguém lê pela API. Para atender a fila:
  `select email, platform, created_at from beta_testers where status = 'pending' order by created_at;`
  → colar os e-mails Android na lista de testadores do Play Console →
  `update beta_testers set status = 'invited', invited_at = now() where email in (...);`.

## Login com Google — configuração do lado de fora do código

> **Já configurado e publicado** (2026-09-13): projeto **AIGAMESFACTORY** no Google
> Cloud, app "Naval Battle" com tela de consentimento externa **em produção**
> (`Publishing status: In production` — não fica mais restrito a testadores). Página de
> privacidade em [site/privacy.html](../site/privacy.html), publicada em
> `johncoelho.github.io/naval-battle/privacy.html` (reescrita na #57; regras da comunidade em `site/terms.html`; mudança só em `site/` vai com `[skip ci]` e `gh workflow run pages.yml --ref main`), foi o que faltava para liberar o
> "Publish app". Dois clientes OAuth criados — **Naval Battle - Web (Supabase)** e
> **Naval Battle - Android** (pacote `br.com.navalbattle`, SHA-1 da chave de depuração
> do repositório). O provedor Google está **ativado** no Supabase com os dois Client IDs
> (separados por vírgula) e o Client Secret do cliente Web, e
> `GoogleAuthConfig.WEB_CLIENT_ID` já tem o valor certo. O passo a passo abaixo fica
> registrado para o dia em que for preciso trocar de projeto ou girar a chave de
> depuração (novo SHA-1, exige um novo cliente Android).

O botão "Entrar com o Google" só aparece quando `GoogleAuthConfig.WEB_CLIENT_ID`
(em `composeApp/src/commonMain/kotlin/br/com/navalbattle/data/GoogleAuth.kt`) não está
em branco.

### 1. Google Cloud Console

1. Abrir **[console.cloud.google.com](https://console.cloud.google.com/)** e escolher ou
   criar um projeto (pode ser o mesmo já usado para outra coisa, ou um novo chamado
   "Naval Battle").
2. **Tela de consentimento OAuth** —
   **[console.cloud.google.com/apis/credentials/consent](https://console.cloud.google.com/apis/credentials/consent)**:
   tipo de usuário "Externo", nome do app, e-mail de suporte. Pode ficar em modo de teste
   (adicionando o próprio e-mail como testador) enquanto o jogo não sai da fase de teste.
3. **Criar credenciais** —
   **[console.cloud.google.com/apis/credentials](https://console.cloud.google.com/apis/credentials)**
   → "Create Credentials" → "OAuth client ID". Precisa de **dois** clientes:
   - **Web application** — nome livre (ex.: "Naval Battle · Supabase"). Em
     *Authorized redirect URIs* adicionar exatamente:
     `https://cwtslesnthbenxswdcbv.supabase.co/auth/v1/callback`.
     Depois de criar, copiar o **Client ID** e o **Client Secret** — os dois vão para o
     Supabase no passo seguinte. **O Client ID desse cliente Web é o valor que também
     entra em `GoogleAuthConfig.WEB_CLIENT_ID`** (o app pede a credencial ao Google
     citando esse ID, para o token de identidade sair com a audiência que o Supabase
     espera).
   - **Android** — *Package name*: `br.com.navalbattle`. *SHA-1 certificate fingerprint*:
     o da chave de depuração fixa do repositório. Para obter, rodar (com o JDK instalado,
     não precisa do Gradle funcionando):
     ```bash
     keytool -list -v -keystore keystore/naval-debug.keystore -alias navalbattle -storepass navalbattle -keypass navalbattle
     ```
     e copiar a linha `SHA1:`. Esse cliente não tem Client Secret — só destrava a caixa
     de seleção de conta para quem instalar o APK assinado com essa chave.

### 2. Painel do Supabase

Em **[supabase.com/dashboard/project/cwtslesnthbenxswdcbv/auth/providers](https://supabase.com/dashboard/project/cwtslesnthbenxswdcbv/auth/providers)**,
achar **Google** na lista de provedores, ativar, e colar ali o **Client ID** e o
**Client Secret** do cliente **Web** criado no passo anterior. Salvar.

### 3. De volta ao código

Só falta uma linha: mandar o **Client ID do cliente Web** (não o Android) para entrar em
`GoogleAuthConfig.WEB_CLIENT_ID`. O trigger `on_auth_user_created` do
[`supabase/schema.sql`](../supabase/schema.sql) já cria a carreira automaticamente também
para quem entra pelo Google — é o mesmo mecanismo que já funciona para o cadastro por
e-mail, sem mudança nenhuma na base.

## Ensaio de revisão da Apple e varredura do binário (#118)

A Apple lê o **binário** (2.3.10) e roda os botões no iPad (2.1(b)). Por isso, antes de todo envio: (1) `ios.yml` e `ios-release.yml` rodam `tools/ios-binary-scan.py` (`strings -a` no executável e no `Info.plist`) contra `tools/ios-forbidden-terms.txt`, com `tools/ios-binary-allowlist.txt` para o ruído do runtime Kotlin aprovado pelo Tech Lead; começou só em relatório; **desde 22/11 a variável de repositório `IOS_SCAN_ENFORCE=true` está ligada** (OK do John no chat) e achado fora da allowlist reprova o build; (2) `gh workflow run ios-qa.yml --ref main -f modo=ensaio-revisao -f estado=sem-saldo` e `-f estado=com-saldo` (demo preparada por `tools/ios-qa/demo-estado.sql`) rodam o `ReviewRehearsalUITests` no simulador de iPad (iPad Air 11" M3, ou o iPad mais próximo da imagem do runner) e sobe PNGs e `ensaio-revisao.md`; (3) o `ios-release.yml` confere se há os dois ensaios verdes no mesmo SHA (`IOS_REVIEW_GATE`: `off`, `warn` padrão, `on`; precisa de `actions: read`). Ligar `IOS_REVIEW_GATE=on` muda o fluxo de publicação e depende do OK do John depois do primeiro ensaio verde (`IOS_SCAN_ENFORCE` já está ligada). Checklist completo: skill `apple-review`. A lista de termos é uma só (`tools/ios-forbidden-terms.txt`), usada pelo `BinaryTextTest`, pela varredura e pelo ensaio.

## QA iOS no simulador (`ios-qa.yml`, #116)

Workflow manual (`gh workflow run ios-qa.yml --ref main`), `macos-15`, sem segredo e sem publicar: compila o app com `-sdk iphonesimulator -arch arm64`, cria o simulador (`SIM_DEVICE`, runtime iOS mais novo da imagem, en-US), instala `br.com.navalbattle` e roda o Maestro (`MAESTRO_VERSION`, baixado do release oficial) com `tools/ios-qa/vs-ia.yaml` e `local-controle.yaml`, gravando vídeo. O artefato `ios-qa-<run>` (7 dias) traz prints, `qa.mp4` e junit. Repositório público: minutos de macOS gratuitos. Não substitui o aparelho: Entrar com a Apple, push e compra seguem em [QA_IPHONE.md](QA_IPHONE.md).

### Capturas de revisão da compra (`modo = capturas-iap`, #65)

`gh workflow run ios-qa.yml --ref main -f modo=capturas-iap`. Pré-requisito: os secrets `IOS_REVIEW_EMAIL` e `IOS_REVIEW_PASSWORD` (conta de demonstração com e-mail e senha; o John grava com `gh secret set`, nunca no repositório) e a vitrine do iPhone aberta para essa conta no servidor. Desde a 0.47.0 (#122) as capturas saem de um **alvo de UI `iosAppShots` dentro de `iosApp.xcodeproj`** (esquema `iosApp-Shots`, plano `iosApp/iosApp-Shots.xctestplan`: pt-BR, região BR e `tools/ios-qa/NavalIAP.storekit` como StoreKit Configuration). O workflow compila o app, instala no iPhone 16 Plus (1290x2796, pt-BR), semeia a sessão da conta de revisão (`tools/ios-qa/semear-sessao.py`, login pela API) e roda `xcodebuild test -scheme iosApp-Shots`; o teste lança o app com `XCUIApplication()` (sem bundle id, para o Xcode injetar a configuração), fecha os avisos, abre Loja > Dobrões e só captura depois do **portão**: a vitrine tem de mostrar os 4 pacotes cada um com o **preço da Apple** (StoreKit real: "$0.99" a "$7.99" da loja dos EUA do simulador, ou "R$"); lista vazia, pacote sem preço ou "Tentar de novo" falham com a árvore, sem captura. O `.storekit` do plano não é aplicado pelo `xcodebuild` (ensaio 11); o preço real da Apple é o que a revisão precisa ver. Uma captura por produto com a folha de compra aberta (cancela, não compra). O esquema `iosApp` e o archive do `ios-release.yml` não mudam (conferir com `enviar=false`). Plano B, se a configuração não entrar no processo do app: `QAStoreKit` do `iOSApp.swift` (`SKTestSession` em processo). Artefato `ios-qa-<run>`: só PNGs (`iap-*.png`) e uma tela de diagnóstico; sem vídeo nem junit porque guardariam a senha. O preço da vitrine vem do StoreKit (`Product.displayPrice`), não do servidor.

### Capturas da App Store (`modo = capturas-loja`, #192)

`gh workflow run ios-qa.yml --ref main -f modo=capturas-loja`. **Sem secret, sem conta e sem escrita no banco**: o app roda como convidado. São 8 PNGs para a página da App Store, 4 em `en-US` e 4 em `es-MX`, no iPhone 16 Plus (1290x2796, sem canal alfa): `1-sonar`, `2-tiro-duplo`, `3-navio-afundado` (partida contra a IA no modo Tático) e `4-relatorio` (relatório de batalha de uma partida de 2 jogadores no mesmo aparelho, Clássico). O workflow compila o esquema `iosApp-Shots` com o plano `iosApp/iosApp-Capturas.xctestplan` (`build-for-testing`, uma configuração por idioma) e, para cada idioma, reinstala o app, troca o idioma do simulador, semeia o plist do app com `tools/ios-qa/semear-capturas-loja.py` (idioma, boas-vindas e partida guiada vistas, funil #186 marcado como enviado, aparelho interno) e roda `test-without-building` só com `AppStoreShotsUITests` (o teste pula sem `CAPTURAS_LOJA=1`, então os outros modos não o executam). Depois do boot e antes de abrir o app, o workflow confere que o plist semeado está no contêiner atual (senão semeia de novo ou para); depois de cada idioma, o `plutil` prova, no contêiner atual (a reinstalação feita pelo `xcodebuild` troca o UUID do contêiner e leva os dados junto), que o plist segue com `lang`, `welcome_done` e o funil marcados e sem chave de conta. Os PNGs são regravados pelo ImageIO a partir de um bitmap RGB sem alfa. O teste calibra a posição das células do tabuleiro (Canvas) pelas coordenadas anunciadas pelo jogo e varre o texto de cada captura. Portão: 4 PNGs distintos por idioma, tamanho e alfa conferidos com `sips`, varredura OK; `capturas-loja.md` diz `RESULTADO: VERDE|VERMELHO`. Grupo de concorrência próprio (`ios-qa-capturas-loja`) e tempo limite de 90 min; o portão do `ios-release.yml` só aceita como ensaio o modo `ensaio-revisao`. Artefatos: `ios-capturas-loja-<run>` (PNGs e relatório, 30 dias) e `ios-capturas-loja-diag-<run>` (diagnóstico, 7 dias). Nada vai à Apple: anexar as capturas na App Store Connect é passo à parte, com o OK do John.

## iOS — em andamento

O alvo iOS foi adicionado ao `composeApp/build.gradle.kts` (`iosX64`, `iosArm64`,
`iosSimulatorArm64`) e o `.github/workflows/ios.yml` compila o framework Kotlin/Native
a cada push, num runner `macos-latest` — é a única forma de validar isso sem um Mac à
mão, então esse workflow verde é a fonte de verdade de que o multiplataforma ainda
compila para iOS.

> **Primeiro build verde em 2026-09-14** (execução #10 do `ios.yml`), depois de várias
> rodadas de correção guiadas só pelo erro do compilador na CI (sem toolchain local para
> testar). As lições ficam registradas aqui porque a próxima pessoa mexendo em
> `Cloud.ios.kt`, ou em qualquer chamada nova a `NSURLSession`/`NSMutableURLRequest`, vai
> tropeçar nas mesmas pegadinhas do binding Objective-C do Kotlin/Native:
> - **Import específico não basta** — vários membros de `NSMutableURLRequest`
>   (`HTTPMethod`, `HTTPBody`, `allHTTPHeaderFields`) e do `NSError` (`localizedDescription`)
>   vêm de categorias Objective-C, e o Kotlin/Native os expõe como extensão de nível de
>   pacote. Importar só a classe (`import platform.Foundation.NSMutableURLRequest`) não
>   traz essas extensões — dava "Unresolved reference" mesmo com o nome certo. A saída foi
>   trocar a lista de imports específicos por `import platform.Foundation.*`.
> - **HTTPMethod/HTTPBody são funções, não propriedades** — `setHTTPMethod(_:)` etc.
>   viram `req.setHTTPMethod(valor)`, não `req.HTTPMethod = valor` (o getter mora na classe
>   base `NSURLRequest`, o "setter" é um método de categoria separado no
>   `NSMutableURLRequest`, e o Kotlin não funde os dois numa `var`).
> - **`dataTaskWithRequest` não aceita nomear o parâmetro do completion handler** — usar
>   lambda posicional (`dataTaskWithRequest(req) { data, response, error -> ... }`), não
>   `dataTaskWithRequest(request = req, completionHandler = { ... })`.
> - **`NSDictionary` não é tipado** — `setAllHTTPHeaderFields` pede `Map<Any?, *>`, então
>   um `Map<String, String>` precisa de cast (`as Map<Any?, *>`) na chamada.
> - **`NSURL(string = ...)` pode falhar** — é um inicializador que pode devolver nulo
>   (URL malformada); sem `!!` (ou tratamento), o restante do código que depende dessa
>   URL fica frágil.
> - **Texto para `NSData` sem depender de `NSString`** — converter `String` para `NSData`
>   via `encodeToByteArray()` + `usePinned { NSData.create(bytes = ..., length = ...) }`
>   evita todo o vaivém incerto de `NSString.dataUsingEncoding`.

**O que já tem `actual` de verdade para iOS** (`composeApp/src/iosMain`):
- `Prefs` — via `NSUserDefaults`.
- `CloudApi` — via `NSURLSession`, mesma lógica do cliente Android (`Cloud.android.kt`),
  só a chamada HTTP muda.
- `SoundPlayer` / `MusicPlayer` — via `AVAudioPlayer`, um tocador por efeito/faixa,
  carregado em segundo plano e reaproveitado a cada `play()`. Os `.wav` dos efeitos são
  os mesmos do Android; as faixas de música foram convertidas de `.ogg` para
  `.m4a` (`ffmpeg -i x.ogg -c:a aac -b:a 160k x.m4a`) porque o `AVAudioPlayer` não lê
  Ogg Vorbis. As de combate e o mar saem de `node tools/audio/synth-battle.js <pasta>`
  (WAV), codificados com `ffmpeg -i x.wav -c:a libvorbis -q:a 4 x.ogg` e
  `ffmpeg -i x.wav -c:a aac -b:a 112k x.m4a`; o mar toca num segundo tocador
  (`MusicPlayer.ambient`). Todos os arquivos vivem em `commonMain/composeResources/files` e são lidos
  via `Res.readBytes(...)` (biblioteca `compose.components.resources`,
  `packageOfResClass` fixado em `br.com.navalbattle.generated.resources` porque o
  projeto não define `group` nenhum, e o padrão `{group}.{module}...` viraria um pacote
  começando com ponto). `AVAudioPlayer(data = ..., error = null)` é um inicializador que
  pode devolver nulo — a chamada é tratada com `?.let { ... }`, mesmo cuidado do
  `NSURL(string = ...)` acima.

> **Primeiro teste real num iPhone (2026-09-19): app abria o splash e fechava sozinho.**
> Nunca tinha sido testado em aparelho de verdade antes disso — o `ios.yml` só garante
> que compila, não que roda. Primeira tentativa (blindar `Res.readBytes(...)` de
> `SoundPlayer`/`MusicPlayer` com `try/catch`, por suspeita de exceção não tratada
> numa corrotina) **não era a causa** — só ficou confirmado depois de pegar o log de
> crash de verdade direto do aparelho (sem precisar de Mac: **Ajustes → Privacidade e
> Segurança → Análise e Aperfeiçoamentos → Dados de Análise**, procurar um arquivo
> `iosApp`/`NavalBattle` recente). O backtrace apontava a exceção sendo lançada dentro
> de `androidx.compose.ui.uikit.PlistSanityCheck.performIfNeeded` — uma checagem do
> PRÓPRIO Compose Multiplatform que audita o `Info.plist` na inicialização e derruba o
> app de propósito se achar algo fora do que espera. Um projeto Xcode montado à mão,
> sem o assistente do Xcode, dificilmente bate 100% com essa expectativa. Corrigido em
> `MainViewController.kt` com `ComposeUIViewController(configure = {
> enforceStrictPlistSanityCheck = false })` — a flag oficial pra desativar essa
> checagem, usada por vários projetos Compose Multiplatform reais no mesmo cenário.
> **Lição:** sem log de crash real, a causa mais "plausível" pelo código pode estar
> simplesmente errada — vale pegar o log antes de blindar código por suspeita.

**Login com Google e Rede Local no iOS**:
- `GoogleAuth.ios.kt` — sem Credential Manager (exclusivo Android) nem SDK
  GoogleSignIn-iOS (evita depender de Swift Package Manager), faz o próprio fluxo OAuth
  via `ASWebAuthenticationSession`, nativo do iOS desde a versão 12. Precisa de um Client
  ID **tipo "iOS"** à parte no Google Cloud Console (Bundle ID `br.com.navalbattle`,
  diferente do "Web application" que o Android usa) — cadastrado em
  `GoogleAuthConfig.IOS_CLIENT_ID` e também na lista de "Client IDs" do provedor Google
  no Supabase (Authentication → Providers), junto com o Web e o Android, senão o
  Supabase rejeita o token por audiência desconhecida.
  > **Correção confirmada num iPhone real:** a primeira versão tentava o fluxo
  > "implícito" (`response_type=id_token`, token de volta no fragmento da URL) — o
  > Google recusou com `Erro 400: unsupported_response_type`, porque esse modo só é
  > aceito para Client ID tipo "Web application", não "iOS" (sem Client Secret). A
  > correção foi trocar para **Authorization Code + PKCE**, o fluxo padrão do Google
  > para apps nativos: o navegador devolve um `code` de curta duração pela QUERY da
  > URL de retorno (não mais o token no fragmento), e o app troca esse `code` por um
  > `id_token` de verdade via POST em `oauth2.googleapis.com/token`, provando a troca
  > com um `code_verifier` aleatório gerado na hora (nunca exposto no navegador — só
  > o hash SHA-256 dele, o `code_challenge`, vai na URL). O SHA-256 foi implementado
  > em Kotlin puro (sem cinterop com CommonCrypto) para não precisar mexer no
  > cinterop do projeto por causa disso.
- `LanLink.ios.kt` — `NSNetService`/`NSNetServiceBrowser` (Bonjour, o Foundation por
  trás do mesmo mDNS que o `NsdManager` do Android já usa) para anunciar/descobrir a
  partida, e sockets POSIX puros (`platform.posix.*`) para a conversa TCP linha a linha
  — mesmo protocolo de texto do `LanLink.android.kt`, só a camada de transporte muda.
  Porta fixa (`53421`) em vez de descobrir a porta que o SO escolheu, pra evitar a
  introspecção de `sockaddr_in` que isso exigiria. Exige `NSLocalNetworkUsageDescription`
  e `NSBonjourServices` no `Info.plist` (iOS 14+ exige os dois, senão a descoberta falha
  calada).

> **Nota:** boa parte desse código (delegates `NSNetServiceBrowserDelegateProtocol`/
> `NSNetServiceDelegateProtocol`, structs `sockaddr_in`/`addrinfo`, o parâmetro `uRL` do
> `ASWebAuthenticationSession`) foi escrita sem um Mac pra compilar localmente — como já
> aconteceu antes com `Cloud.ios.kt`, é esperado precisar de algumas rodadas guiadas só
> pelo erro do compilador no CI antes de fechar.

### O projeto Xcode no CI (`ios.yml`)

`iosApp/iosApp.xcodeproj` existe e é escrito à mão — sem Mac para gerar pelo assistente
do Xcode, o `project.pbxproj` foi montado seguindo o padrão do template oficial do
Kotlin Multiplatform (mesmos nomes de configuração, mesma fase de script que roda
`./gradlew :composeApp:embedAndSignAppleFrameworkForXcode` para compilar e embutir o
framework Kotlin antes de compilar o Swift).

`.github/workflows/ios.yml` roda os testes de unidade no simulador e compila com
`xcodebuild -sdk iphoneos ... CODE_SIGNING_ALLOWED=NO`. Ele **não gera nem publica nenhum
arquivo**: só prova que o app iOS compila e passa nos testes (o verde dele **não** libera
`ios_live` em `app_releases`: isso só quando a App Store já oferece aquela versão, conferido pelo `lookup` do iTunes). O iPhone se baixa e se atualiza **pela App Store**; o TestFlight é só para beta testers
(decisão de 04/11/2026; o `.ipa` sem assinatura saiu do pipeline). O envio
à App Store Connect é o workflow à parte `ios-release.yml` (seção "iPhone na App Store",
logo abaixo).

## iPhone na App Store (`ios-release.yml`, #56)

Workflow separado do `ios.yml` (que só testa e compila, sem publicar nada). Só `xcodebuild`, sem fastlane:

1. `xcodebuild archive` (scheme compartilhado `iosApp`, Release, `CURRENT_PROJECT_VERSION` = número do run), **plano B** (o plano A, assinatura ad hoc
   `CODE_SIGN_IDENTITY=-` pelo Xcode, a Apple recusou com o SDK do iOS 26.5: `Ad Hoc code signing is not allowed with SDK 'iOS 26.5'`, run 40451463779).
   Sem sobrescrever `CODE_SIGN_ENTITLEMENTS` (as entitlements da #13 vêm do projeto). Entrada `assinatura` do workflow (padrão `automatica`):
   - **`automatica`**: `CODE_SIGN_STYLE=Automatic`, `DEVELOPMENT_TEAM=$APPLE_TEAM_ID` e `-allowProvisioningUpdates` com a chave da API. O Xcode
     cria o perfil de desenvolvimento do archive, e **isso exige pelo menos 1 aparelho iOS registrado no time**. Sem aparelho o archive falha
     ("no devices"), o passo avisa e cai sozinho para a opção seguinte, **só se o log mostrar erro de assinatura ou de perfil**; qualquer outro erro
     (código, script do framework) falha na hora, sem um segundo archive (o job tem `timeout-minutes: 90`).
     **Risco conhecido:** no runner efêmero a chave privada do certificado Apple Development não fica no keychain, então cada run com `-allowProvisioningUpdates`
     pode criar um certificado "Created via API" novo, e eles se acumulam até o limite do time. O John revisa em developer.apple.com > Certificates de tempos em
     tempos (e revoga os "Created via API" velhos).
   - **`sem-assinatura`** (e também o nível sem secrets): archive com `CODE_SIGNING_ALLOWED=NO`, e o **`codesign` da linha de comando** (o SDK 26 só recusa
     "Ad Hoc" no build do Xcode, não na ferramenta) assina o `.app` do archive com `iosApp/iosApp/iosApp.entitlements`; o export re-assina tudo com o certificado de
     distribuição gerenciado. Não exige aparelho. Risco: o export precisa aceitar a assinatura ad hoc do archive (a prova é o run `enviar=false`).
   Outras saídas pesquisadas e por que não foram o padrão: archive `automatic` com `CODE_SIGN_IDENTITY="Apple Distribution"` (o Xcode recusa: assinatura
   automática com identidade de distribuição manual é "conflicting provisioning settings"); archive `Manual` com Apple Distribution (exige o `.p12` e o perfil App Store
   num secret, que a assinatura em nuvem não entrega); archive sem assinatura e **sem** o `codesign` (o export tem de inventar as entitlements e pode perder
   `com.apple.developer.applesignin`; a conferência do `.ipa` barraria). Se só a opção com assinatura automática funcionar, falta o John registrar 1 aparelho
   (nome, plataforma iOS e UDID do iPhone em developer.apple.com > Devices).
2. `xcodebuild -exportArchive -allowProvisioningUpdates -authenticationKeyPath/ID/IssuerID` com `iosApp/ExportOptions.plist`: a Apple assina
   com o certificado de distribuição gerenciado (assinatura em nuvem) e cria o perfil App Store sozinha. Não há `.p12` nem perfil em secret.
3. O export sempre sai com `destination = export`; o workflow confere o `.ipa` (TeamIdentifier = `APPLE_TEAM_ID`, `get-task-allow` diferente de `true` e as entitlements obrigatórias: `com.apple.developer.applesignin`, da #13) e só então, com `enviar=true`, exporta de novo com `destination = upload` (por `PlistBuddy`, numa cópia temporária) e a build sobe para o TestFlight. `enviar=true` só vale na `main`; o disparo automático só aceita run de push na `main` do próprio repositório.
   Se o upload pelo export falhar: `xcrun altool --upload-app -t ios --apiKey --apiIssuer`.

**O que o John cadastra** (Git Bash, um comando por vez; os dois primeiros pedem o valor na hora):

| Onde | Nome | Valor |
|---|---|---|
| secret | `ASC_KEY_ID` | ID da chave (10 caracteres) |
| secret | `ASC_ISSUER_ID` | Issuer ID (UUID, no alto da página de chaves) |
| secret | `ASC_KEY_P8` | conteúdo inteiro do `AuthKey_<ID>.p8` (`gh secret set ASC_KEY_P8 --repo johncoelho/naval-battle < caminho.p8`) |
| variável | `APPLE_TEAM_ID` | `G25AHMZJ7Y` (não é segredo; já cadastrada) |
| variável | `IOS_APPSTORE_LIVE` | `true` só depois do primeiro `enviar=true` que der certo (liga o envio automático depois do `ios.yml` verde) |

A chave é da equipe, papel **Admin** (App Manager não consegue criar o certificado de distribuição gerenciado). O `.p8` só baixa uma vez.

**Ensaio** (o workflow só roda depois de estar na `main`; Actions > *iPhone na App Store* > Run workflow):

| Situação | O que roda | Prova |
|---|---|---|
| Sem secrets | archive Release sem assinatura | framework Kotlin em Release, scheme, plist, ícone e Xcode; job **verde**; o resumo lista o que falta |
| Com secrets, `enviar=false` | archive (assinatura automática ou sem assinatura + `codesign`) + export assinado | assinatura em nuvem funciona; `.ipa` assinado como artefato por 7 dias |
| Com secrets, `enviar=true` | archive + export + upload | a build aparece na aba TestFlight |

**Atenção ao reenviar:** se o envio falhar depois do upload, rode um run **novo**, não "Re-run": o re-run repete o mesmo `run_number`, e a Apple recusa número de build repetido na mesma versão. A Apple também recusa subir a mesma versão (`CFBundleShortVersionString`) depois de uma aprovada: a versão seguinte precisa de número maior.

**Segurança:** o `.p8` é gravado em `$RUNNER_TEMP` com modo 600 e apagado num passo `if: always()`; nada de `set -x`, `echo` ou `cat` da
chave. O número de build é o `run_number`: nunca renomear o workflow sem somar um deslocamento (a Apple recusa número repetido na mesma
versão). O passo "Confere o Xcode" falha com mensagem clara se o SDK do iOS for menor que 26; o passo do ícone falha se o
`AppIcon-1024.png` tiver canal alfa. O Release/QA só entram no processo (docs/ESTEIRA.md) depois do primeiro envio que der certo.

## Landing page

`site/index.html` é publicada pelo GitHub Pages através do workflow `.github/workflows/pages.yml`,
que roda a cada mudança em `site/` (e sob demanda). A origem do Pages está configurada como
**GitHub Actions** nas configurações do repositório.

Endereço: **https://johncoelho.github.io/naval-battle/**

O Android no site leva só à Play Store (página de beta tester, `site/beta.html`); o APK da
release não tem mais link na página (#25, 13/10). A seção do iPhone (botão "Abrir no TestFlight") leva ao
link público do TestFlight, https://testflight.apple.com/join/PvGjjszH (grupo externo "iPhone", sem cadastro nem convite por e-mail); não há download de arquivo.

**A cada versão nova o site é aberto e conferido de verdade** (passo 6 do
[caminho curto](#o-caminho-curto)) quando a mudança mexe nele.

## Regra dos artefatos

**Toda versão compilada atualiza a documentação no mesmo ciclo, antes da entrega do APK:**

| Arquivo | Quando atualizar |
|---|---|
| `CHANGELOG.md` | **sempre** — uma entrada por versão, com o que mudou e por quê (o CI confere: `tools/release-check.sh`) |
| `README.md` | quando mudar comportamento do jogo, telas, economia ou arquitetura |
| `docs/BUILD.md` | quando mudar build, assinatura, CI ou entrega |
| `README.md` → Especificação técnica | quando mudar versão de ferramenta, dependência ou convenção (camada nova só com aprovação) |
| `HISTORY.md` | toda decisão de produto, técnica ou de processo, com o porquê |
| `docs/DESIGN_SYSTEM.md` + design system no Claude Design | quando mudar token, tipografia, arte, componente ou padrão de interface (skill `design-system`) |
| `MEMORY.md` | quando surgir regra, preferência ou fato do projeto que valha lembrar em toda sessão |
| `site/index.html` | quando entrar recurso que valha aparecer na apresentação do jogo |

O commit de documentação anda junto com o de código — não depois, não "quando der".
O objetivo é que o histórico do versionamento sirva para resgatar o que foi decidido,
sem depender da memória de ninguém.

## Push (Firebase)

- Projeto Firebase **Naval Battle** (`naval-battle-c6d36`), sem Analytics. Apps Android
  registrados: `aigamesfactory.navalbattleclassic` (loja) e `.preview` (emulador).
- `composeApp/google-services.json` é a configuração pública dos dois apps (vai dentro do
  APK). O plugin `com.google.gms.google-services` só é aplicado quando o arquivo existe.
- Envio: `supabase/push.sql` (tabelas, RPCs e gatilhos) + Edge Function `push`
  (`supabase/functions/push`, sem JWT). O segredo **`FCM_SERVICE_ACCOUNT`** (JSON da conta de
  serviço do Firebase) fica só em Supabase → Edge Functions → Secrets — nunca no repositório.
- Para testar sem conta no emulador: o build de depuração registra o token no logcat
  (`adb logcat -s NavalPush`); insira-o em `push_tokens` para uma conta de teste e chame
  `select public.queue_push(<uuid>, 'test', 'Título', 'Texto')`. O resultado do envio fica
  em `push_outbox.result` (200 = entregue ao Firebase). Apague o token de teste depois.
- Avisos gerais: `select public.push_broadcast('Título', 'Texto');` vai para todos os aparelhos
  (com e sem conta). Versão nova: `update public.app_releases set notify = true where
  version_name = 'X';` depois de publicada no Android (ver `supabase/push_broadcast.sql`).

## Compras de dobrões (Google Play Billing, #15)

- Biblioteca oficial `com.android.billingclient:billing` (9.1.0, aprovada pelo John em 17/10). Nenhum
  SDK de terceiro. Permissão `BILLING` entra sozinha pelo manifesto da biblioteca.
- Conferência no servidor: Edge Function `dobroes-verify` (`supabase/functions/dobroes-verify`), com
  `verify_jwt` ligado. Chama a API Android Publisher com a conta de serviço do secret abaixo.
- Segredo **`PLAY_BILLING_SERVICE_ACCOUNT`** (JSON da conta de serviço usada na Edge) fica só em
  Supabase → Edge Functions → Secrets. Nunca no repositório, nunca no CI, nunca em log. Sem ele a
  Edge responde 503 e nada é gravado (a compra fica na Play e volta no próximo início do app).
- Log de falha (#27): cada falha vira uma linha JSON `dobroes_verify_falha` com a etapa
  (`secret_ausente`, `secret_invalido`, `chave_privada`, `oauth`, `rede`, `compra_api`) e um motivo fixo
  ou o status HTTP; aparece em Supabase → Logs → Edge Functions. Nunca entram segredo, chave, token de
  acesso, token da compra, corpo de resposta da Google nem `err.message`.
- Permissões financeiras: o John concedeu ao `play-publisher-ci` (a conta de **publicação**, cuja chave
  já está no CI) em 17/10 às 17:57. Recomendado trocar por conta de serviço própria só para billing,
  com só "Ver informações financeiras" e "Gerenciar pedidos e assinaturas" (Play Console, Usuários e
  permissões): aguarda decisão do John. O secret `PLAY_BILLING_SERVICE_ACCOUNT` ainda não foi cadastrado.
- Produtos no Play Console (consumíveis, ativos): `dobroes_bolsa`, `dobroes_bau`, `dobroes_cofre`,
  `dobroes_tesouro`. Os IDs têm que ser exatamente esses (são os de `dobroes_products` no banco).

## Compras de dobrões no iPhone (StoreKit 2, #65)

- Fatia 1 (servidor, tudo desligado): Edges `dobroes-verify-ios` (`verify_jwt` **ligado**) e `apple-iap-notifications`
  (`verify_jwt` **desligado**, quem chama é a Apple; deploy com `--no-verify-jwt`), mais `supabase/functions/_shared/`
  (importado pelas duas). Banco: `supabase/dobroes_ios.sql` (migração com o mesmo conteúdo; o repositório não tem
  `supabase/migrations`, a migração vai por `apply_migration`).
- Secrets (só nomes, valores só em Supabase → Edge Functions → Secrets): `APPLE_IAP_KEY_ID`, `APPLE_IAP_ISSUER_ID`,
  `APPLE_IAP_KEY_P8` (chave In-App Purchase do App Store Connect: Users and Access > Integrations). Não colidem com os
  do `apple-revoke`. Sem eles a Edge responde 503 e não grava nada.
- Log de falha: `dobroes_verify_ios_falha` e `apple_iap_notificacao_falha`, com etapa (`secret_ausente`, `chave_privada`,
  `rede`, `apple_api`, `resposta`, `ambiente_divergente`) e só o status HTTP; nunca segredo, JWS, token nem corpo da Apple.
- Teste da lógica pura: `deno test supabase/functions/_shared/appstore_test.ts` (sem rede, sem segredo real).
- Cadastrar no App Store Connect as URLs de notificação (Production e Sandbox) apontando para `apple-iap-notifications`.
- Ligar a venda só com `real_billing_ios_enabled = 'true'`, depois da #93, dos produtos aprovados e do OK do John.
  Corte imediato: voltar a `'false'`.
