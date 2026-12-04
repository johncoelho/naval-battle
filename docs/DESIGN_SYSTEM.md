# Design system — Command HUD

A identidade do Naval Battle é um **centro de comando naval noturno**: carta de radar
esverdeada no escuro, âmbar reservado para ação, tipografia condensada em caixa alta.
Este documento é a referência para manter isso consistente em qualquer tela nova.

Código-fonte da verdade: `design/Theme.kt`, `design/Paint.kt`, `design/FleetLine.kt`,
`design/ShipArt.kt`, `design/InsigniaArt.kt` e `ui/Components.kt`.

**Design system no Claude Design:** [Naval Battle Command HUD](https://claude.ai/artifact/LCZELzjB8RFDv2pdGo7HNg)
— tokens, regras de uso, prévia de cada componente compartilhado e capturas reais. É a referência
visual para qualquer tela nova (skill `design-system`). Código, este arquivo e o artefato mudam
**juntos**: token ou componente novo entra nos três no mesmo ciclo.

## Princípios

1. **Noturno sempre.** O jogo não segue o tema do sistema. Um único mundo visual, escuro,
   em qualquer aparelho.
2. **Nada de bitmap.** Toda arte é vetorial, desenhada em Canvas. O APK não carrega imagem,
   e o mesmo desenho serve de 16 dp a tela cheia.
3. **Verde é o mar, âmbar é a ação.** Verde estrutura (radar, grade, contatos); âmbar marca
   o que se pode fazer agora; vermelho é dano e perigo. Cor não decora, informa.
4. **Texto é instrumento.** Rótulos em caixa alta com espaçamento largo, em fonte
   monoespaçada, imitam painel de instrumentos. Frase longa não é do jogo.
5. **Toda informação tem posição fixa.** O HUD não pula: espaços reservados mantêm altura
   mesmo vazios (o banner de mensagem abaixo do tabuleiro é o caso exemplar).

## Cores (`Naval`)

| Token | Hex | Uso |
|---|---|---|
| `bg` | `#080B07` | fundo geral |
| `surface` / `surface2` / `surface3` | `#101509` / `#161C10` / `#1F2717` | cartões, campos, estado selecionado |
| `line` / `lineSoft` | `#2B3520` / `#1B2214` | bordas e divisórias |
| `abyss` / `abyss2` | `#08120E` / `#0C1A14` | água do tabuleiro (gradiente radial) |
| `gridLine` | `#298ED17A` | malha da carta |
| `ink` / `inkSoft` / `muted` | `#EFF2E4` / `#B4C0A4` / `#939F88` | texto principal, secundário, rótulo |
| `green` / `greenBright` | `#5F8F4A` / `#8ED17A` | radar, sonar, confirmação |
| `amber` / `amberStrong` / `amberInk` | `#E6AC3F` / `#FFC95C` / `#1E1402` | ação, destaque, texto sobre âmbar |
| `danger` | `#E05A35` | dano, perda, encerrar |
| `commanderOne` / `commanderTwo` | `#48C9F0` / `#3ED598` | identidade dos dois comandantes no modo local |

**Regra das cores de comandante:** ciano e magenta existem para distinguir pessoas, não
estados. Nunca use uma delas para "sucesso" ou "erro", e nunca use verde/âmbar/vermelho
para identificar um jogador.

## Tipografia (`NavalType`)

| Estilo | Família | Peso / tamanho | Uso |
|---|---|---|---|
| `display` | sans | Black 30 | títulos de tela |
| `title` | sans | ExtraBold 20 | números grandes, nomes |
| `button` | sans | Bold 15 · +1.2 sp | botões e campos |
| `body` | sans | Normal 14 | texto corrido (raro) |
| `mono` | mono | Medium 12 · +0.8 sp | valores e dados |
| `monoSmall` | mono | Normal 10 · +1 sp | rótulos de HUD |
| `timer` | mono | Bold 26 · +2 sp | cronômetro de turno |

Fontes **embarcadas** (`design/Fonts.kt`, `LocalNavalFonts` fornecido pelo `NavalTheme`): sans = Roboto 400/700/800/900, mono = Roboto Mono 400/500/700, as mesmas do `bundle.css` do design system, iguais no Android e no iPhone, por um caminho de código só no `commonMain`. Motivo (#80, 07/11): `SansSerif`/`Monospace` do sistema resolvem para fontes de métricas diferentes em cada plataforma (San Francisco e um mono largo no iPhone) e o HUD saía "achatado". Peso ~0,38 MB (teto de 1 MB, subset Latin), licença OFL 1.1 em `composeResources/files/licenses/`; nada depende de rede. Setas (→, ⇄) não existem em Roboto nem em Roboto Mono: esse glifo cai na fonte do sistema (o Compose faz a troca só para ele), assim como os emojis. Fonte nova: só OFL ou Apache, TTF estático.

**Bandeira de país (#124):** emoji do sistema (dois indicadores regionais, `Countries.flagOf`), nunca imagem; vai no estilo do texto ao lado (`NavalType.title` no confronto "🇧🇷 x 🇦🇷" do "Adversário encontrado", `NavalType.mono` no placar, `NavalType.button` no Perfil). Sem bandeira, a linha some inteira (sem espaço vazio). Lista de escolha: `CountryPickerPopup` (véu com `consumeVeilTouch`, busca, "Prefiro não mostrar" primeiro).

Rótulos passam por `HudLabel`, que aplica caixa alta — não escreva `.uppercase()` à mão.

## Componentes (`ui/Components.kt`)

| Componente | Quando usar |
|---|---|
| `PrimaryButton` | a ação principal da tela; fundo âmbar, no máximo um por tela; título em cima à esquerda, legenda embaixo à direita (nunca lado a lado) |
| `SecondaryButton` | alternativas e navegação; contorno, fundo de superfície |
| `AdButton` | anúncio premiado opcional (#29): o `SecondaryButton` abaixo da ação principal; título (ex.: "DOBRAR DOBRÕES") em cima à esquerda, legenda "Assistir anúncio · +n" embaixo à direita, que vira "Carregando anúncio…" / "Confirmando o prêmio…" com o botão travado. Sem token novo |
| `ModeChip` | escolha entre poucas opções lado a lado |
| `UnderlineTab` | abas de navegação (Loja, Placar): texto + sublinhado âmbar de 2 dp |
| `Shortcut` (deque) | atalho com ícone de traço, selo numérico `danger` circular e etiqueta âmbar |
| `AbilityButton` | habilidade tática, com código, nome e recarga |
| `CalloutBanner` | mensagem de combate, sempre **abaixo** do tabuleiro |
| `HudLabel` | qualquer rótulo curto de painel |
| `ScreenTopBar` | cabeçalho: contexto à esquerda, estado à direita |
| `Gap` / `GapW` | espaçamento vertical e horizontal |

Ações destrutivas (encerrar partida, zerar carreira) usam `danger` e **pedem confirmação**
numa sobreposição que cobre a tela.

**Popups e confirmações** seguem um padrão só (convite, adversário encontrado, diário,
encerrar, excluir conta, aviso de lançamento): sobreposição escura, cartão `surface2` com borda âmbar, rótulo
`HudLabel` de contexto, título `title` centralizado, ações em linha com a saída segura à
esquerda. A próxima variação nova vira componente compartilhado em `ui/Components.kt`.

**Aviso de lançamento (#36)** é o popup padrão acima, sem componente novo: `LaunchNoticePopup` usa
sobreposição `Naval.bg` a 0,86, cartão `surface2`, borda âmbar, `HudLabel` de contexto, título
`NavalType.title` centralizado, texto em `NavalType.body` e um `PrimaryButton` "Entendi" (ação única; o
voltar do sistema faz o mesmo). Sem arte. Só Android. Entra por cima do `SeasonPopup`.

**Cantos retos em tudo.** Círculo só em selo numérico, avatar e indicador de status. Sem
sombra: profundidade vem de superfície mais clara + borda.

### Selo "Adversário virtual" e replay da mira (#139)

Sem token nem componente novo. **Selo** (`BotBadge`, só no resultado e no placar local da partida; nunca no popup
"Adversário encontrado"): `NavalType.monoSmall`, cor `Naval.muted`, borda 1dp `Naval.line`, cantos retos. **Replay**
(`BotReplayPanel`, seção `REPLAY` logo abaixo da carta da batalha): `SectionHead` + `BoardView` estático (`showShips`,
`sweep = false`, `markTint` do inimigo) + `SecondaryButton` para ver/sair; um tiro a cada 450 ms por um único
`LaunchedEffect`, sem animação por célula, partícula nem som. Texto sem absolutos sobre o que a IA "vê".

### Carta da batalha: um tabuleiro por frota (#188)

Sem token nem componente novo. Seção `CHART` do resultado (`BattleChart` em `ui/ResultScreen.kt`): `HudLabel` "Carta da
batalha" e um `BoardView` estático por frota (`showShips`, `sweep = false`, `markTint` do dono), a de quem está no
aparelho primeiro. Em cima de cada um, "Frota de <apelido>" em `NavalType.monoSmall` na cor do comandante
(`commanderColor`), até 2 linhas e sem reticências; a legenda de quadradinhos saiu. Lado a lado (vão de 12 dp) quando a
célula fica com 16 dp ou mais (`chartSideBySide` em `ui/ResultLayout.kt`, pela largura da seção); senão, empilhados com
`Gap(14)` entre eles. Nunca rolagem lateral. O `BoardView` não desenha mais duas frotas na mesma carta (`overlay` removido).

### Cartão de pacote da loja (Dobrões, #15)

- **Vitrine paga**: cartão com arte grande sobre brilho dourado (`Brush.radialGradient` de âmbar a
  abismo), nome do pacote em caixa-alta, dobrões em `CoinLabel` e o preço da Play num faixa âmbar
  embaixo. Sem o produto carregado, o cartão fica apagado (alpha 0,45), não clicável, com a legenda
  "Limite de hoje atingido" trocada por "Indisponível agora".
- **Prêmio Beta**: cartão de largura total com borda âmbar forte (2 dp), arte de 120 dp e o botão
  "Pegar o Prêmio" (`PrimaryButton`). Quem já pegou vê o aviso com o contador até a meia-noite de
  Brasília, em `InfoCard`.
- **Aba fechada**: `InfoCard` com o texto "A compra de dobrões chega em breve." Nada de faixa de
  "compra de teste" nem de limite diário.
- Padrão novo, por isso entra aqui. O artefato do Claude Design ainda precisa receber este cartão
  (pendente, ver HISTORY 17/10).

### Faixa do posicionamento online (#85)

`ui/WalkoverBanner.kt`, mesmo padrão da faixa de conexão da batalha: `Row` com `Naval.surface2`, borda
`Naval.amber` de 1 dp, título em `HudLabel` `amberStrong` e subtítulo `muted` empilhados à esquerda
(título em cima, legenda embaixo) e a contagem em `NavalType.title` `amberStrong` à direita, com dois
dígitos. Fica abaixo do `PracticeBanner`, só no posicionamento online e só a partir de 15 s sem sinal do
adversário. Textos `K.WO_WAITING` / `K.WO_WAITING_SUB` (pt/en/es), sem "KO".

### Dica da partida guiada (#43)

- `GuidedTip` (`ui/GuidedOverlay.kt`): painel `surface2` com borda `amber` de 1 dp, "Passo N de 4" em `HudLabel`, título
  em `title`/`amberStrong`, instrução em `body`/`inkSoft`, **Pular** em `danger` sempre visível (último passo:
  **Concluir**). No posicionamento fica no fluxo da coluna; na batalha, fixa embaixo com `navalSafeArea()` e
  `navalPanelWidth()`, sobre a frota própria e nunca sobre o alvo. Não realça casa nenhuma nem mexe em célula.
- Popups "Primeira missão" e "Presente de boas-vindas" (`ui/WelcomeGiftPopup.kt`): véu `bg` a 86%, painel `surface2` com
  borda `amber`, `navalSafeArea()` e `navalPanelWidth()`, botão primário e secundário de sempre.
- Componente em `docs/design-system/project/components/GuidedTip/`; o artefato Claude Design ainda precisa ser
  republicado (ver `docs/design-system/PENDENCIAS.md`).

### Cartão Convidar amigo e popups do convite (#44)

- `ReferralCard` (`ui/ReferralCard.kt`): painel `surface2` com borda `line`, título em `HudLabel`/`amberStrong`, código em
  `title`, **Compartilhar** primário e **Tenho um código de convite** secundário; o campo reaproveita o padrão da busca
  (`surface`, borda `line`/`amber`, `mono`) com erro em `HudLabel`/`danger`. Popups (`ui/ReferralPopup.kt`) no mesmo molde
  do presente de boas-vindas (véu `bg` a 86%, `navalSafeArea()`, `navalPanelWidth()`).
- O artefato Claude Design ainda precisa receber o cartão (ver `docs/design-system/PENDENCIAS.md`).

### Popup de Denunciar e Bloquear (#58)

- `ui/PlayerSafetyPopup.kt`, compartilhado e montado uma vez na raiz do app (`PlayerSafetyHost`), aberto por `AppState.openPlayerActions(...)` no ranking, na
  busca, nos amigos, em "adversário encontrado" e no resultado da partida online. Molde padrão: véu `bg` a 86%, painel `surface2` com borda `amber`,
  `HudLabel` de contexto, título `title` centralizado. Passos: `PlayerActionsPopup` (nome em `amberStrong`, Denunciar, Bloquear/Desbloquear, Fechar, todos
  `SecondaryButton`), `ReportReasonPopup` (4 motivos em `SecondaryButton` com título em cima à esquerda e legenda embaixo à direita) e `BlockConfirmPopup`
  (`danger` no Bloquear, saída segura "Voltar" à esquerda). `NameResetPopup`: aviso de nome trocado, uma ação (`PrimaryButton`).
- Ajustes: seção "Segurança e regras" com a lista de bloqueados (linha `surface2`/`lineSoft`, "Desbloquear" em `HudLabel`/`amberStrong` com contorno) e três
  `SecondaryButton`. Sem token novo. O artefato Claude Design ainda precisa receber o popup (ver `docs/design-system/PENDENCIAS.md`).

### Bloco Desafio da semana (#47)

- No `DailyPopup`, abaixo do desafio do dia, o mesmo molde do cartão do desafio: painel `surface` com borda `lineSoft` (`amber` com
  a meta batida), `HudLabel` do título, prêmio fixo em `CoinLabel` + milhas em `mono`/`amberStrong`, barra de 8dp
  (`amber`, `greenBright` completa), `PrimaryButton` Resgatar e `HudLabel` com o tempo até a segunda. No cartão do menu, com o
  diário do dia todo feito, o semanal ocupa o lugar de "Tudo feito hoje" (missão curta, barra de 4dp, progresso ou Resgatar).
- Sem componente novo; o artefato Claude Design não muda.

### Partida por turnos com amigo (#140)

Sem token nem componente novo: as telas de `ui/AsyncScreens.kt` usam `ScreenTopBar`, `PrimaryButton`/`SecondaryButton`,
`HudLabel`, `BoardView` e o painel `surface2` com borda de 1 dp (o mesmo do Online). Um âmbar sólido por tela ("Novo
desafio por link", "Compartilhar link", "Aceitar"); linha da lista e painel de status com borda `amber` só quando a vez é
sua, `line` no resto. O código do desafio vai em `NavalType.display` `amberStrong`, como o código da sala. O popup do
desafio e a confirmação de Desistir seguem o padrão de popup (véu `bg` 86%, `consumeVeilTouch`, painel `navalPanelWidth`,
borda `amber`), com a saída segura ("Continuar a partida") como ação principal. Fim da partida: vitória em `greenBright`,
o resto em `inkSoft` (sem `danger`: é casual). A página `site/j/` repete as cores e o botão do `baixar.html`.

### Botão Entrar com a Apple (#13) — exceções aos princípios 2 e 3

- Botão **oficial** `ASAuthorizationAppleIDButton` (HIG), tipo Sign in, estilo **White** (fundo noturno), 48 dp, largura
  cheia e cantos retos como o `SecondaryButton`; entra pelo `AppleSignInButton` (`UIKitView`, só no iPhone). Fica **acima**
  do botão do Google, do mesmo tamanho (a HIG pede destaque igual ou maior), com a dica `AUTH_APPLE_HINT` em `HudLabel`/`muted`.
- **Exceção ao princípio 2 (nada de bitmap):** o logotipo da Apple é desenhado pelo sistema, não em Canvas.
- **Exceção ao princípio 3 (cor informa):** o fundo branco do botão está fora da paleta `Naval`. Os dois casos são marca
  de terceiro exigida pela revisão da App Store; a regra não vale para mais nenhum componente.
- O texto do botão é localizado pelo sistema, no idioma do aparelho (a HIG não deixa trocar), por isso `K.AUTH_APPLE` não existe.
- E-mail de relay na Conta: `HudLabel`/`muted` com "E-MAIL OCULTO PELA APPLE" no lugar do endereço.
- O artefato Claude Design ainda precisa registrar as duas exceções (ver `docs/design-system/PENDENCIAS.md`).

## Largura máxima e área segura (#37)

- **`Naval.contentMaxWidth` = 600 dp**: em tela grande (tablet, dobrável, Chromebook) o conteúdo das telas
  e os popups ficam centralizados nessa largura, com o fundo `Naval.bg` até a borda. Abaixo de 600 dp (celular)
  nada muda. Roteador: `ScreenFrame`; popups: `Modifier.navalPanelWidth()`.
- **Batalha em paisagem larga** (janela ≥ 840 dp e 1,2× mais larga que alta, `boardLayout` em
  `ui/BoardLayout.kt`): alvo, frota própria e (tático) habilidades lado a lado, até 1100 dp. O modo local
  (mesmo aparelho) ocupa a tela toda e não gira se já estiver na horizontal.
- **Batalha empilhada** (celular, tablet em retrato, dobrável aberto): o alvo tem `boardLayout(...).boardSideDp`,
  que reserva 56 dp do anúncio e 200 dp mínimos para a frota própria. O posicionamento usa
  `placementBoardSideDp` (o Confirmar nunca sai da tela). Painéis de popup e de confirmação (sair, falas)
  usam `navalPanelWidth()`.
- **Dica das habilidades** (batalha Tática, #195): legenda de ação nunca é item de lista que rola. No empilhado vai
  abaixo da faixa de frota e habilidades, na largura toda (`HudLabel`, `muted`; `amberStrong` com a mira armada); no
  lado a lado fica presa abaixo da lista. Reserva da faixa: 360 dp no celular (dica em até 2 linhas), 340 dp nos demais.
  **Exceção:** no empilhado, se a faixa menos 32 dp × escala da fonte não deixa 70 dp (um botão de habilidade
  inteiro), a dica volta a ser o último item da lista que rola (`abilityHintFixed`); fixa, ela zeraria a faixa.
- **Área segura**: `Modifier.navalSafeArea()` em todo contêiner de tela ou de véu de popup (barras do
  sistema + recorte da câmera, **sem o teclado**: o Android e o iOS já sobem a tela). O véu e o fundo vão até
  a borda; só o conteúdo recua.

## Arte das embarcações

Cada classe é desenhada num viewBox de `(tamanho × 50) × 50`, vista de topo, **proa à
direita**. `drawShip(type, center, lengthPx, thicknessPx, vertical, skin, alpha)` posiciona
e escala; o desenho nunca conhece pixels de tela.

O visual é a combinação de dois eixos independentes, no tipo `Skin`:

- **`Paint`** (camuflagem) — quatro tokens de cor (`hull`, `deck`, `trim`, `dark`) mais um
  padrão `Camo` recortado no contorno do casco. O termo *libré* saiu do projeto: para quem
  joga é **pintura**, e o código acompanha.
- **`FleetLine`** (linha de casco) — parâmetros de silhueta: `beam` (multiplicador de
  largura), `prow` (padrão, clipper, bulbosa, facetada), `tower` e `funnels`.

**Superestrutura (#21):** `tower` e `funnels` da linha **substituem** a ilha e as chaminés da
classe, nunca empilham por cima. A torre fica centrada na ilha da classe e cabe na pegada dela
(bloco externo da ponte), para não encostar em torre de canhão, reparo antiaéreo ou tubo de
torpedo; linha com `funnels = 0` fica com as chaminés da classe. Porta-aviões (ilha a boreste) e
submarino (vela) não recebem torre nem chaminé da linha. A decisão mora em
`superstructurePlan(type, line)` (testada em `commonTest/design/ShipLayoutTest.kt`); o desenho só
a segue.

**Mastro:** no máximo um por navio, visto de cima como pé do mastro com sombra e **uma** verga
curta e encorpada (traço 1,2 com fio de luz), sempre **dentro do contorno do casco** (≤ 0,62 da
meia-boca). Nada fino solto sobre a água: em célula pequena e sobre camuflagem isso lê como falha.
Torre facetada (furtiva) não tem mastro.

**Ao criar item novo:** camuflagem nova é uma entrada em `Paint.all`; casco novo é uma
entrada em `FleetLine.all`. Nenhum desenho precisa ser refeito — essa é a razão de os dois
eixos serem paramétricos, e é o que torna barato produzir item de loja.

## Marcas no tabuleiro

| Marca | Desenho |
|---|---|
| Água | anel fino |
| Acerto | célula preenchida, borda e ponto central |
| Afundado | célula preenchida com X por cima |
| Sonar quente / frio | célula esverdeada / escurecida |

No modo local, a cor da marca é a do **dono da frota atingida** — é o que permite ler a
carta final sem legenda. Contra a IA, a marca usa a paleta padrão (vermelho para dano).

## Texto e idiomas

Nenhuma frase nasce dentro de uma tela. Todo texto entra como chave em `i18n/Strings.kt`,
com português, inglês e espanhol na mesma linha — se a frase muda, as três mudam juntas.
Na tela se usa `t(K.CHAVE)`, e `t(K.CHAVE, valor)` quando há um número ou nome no meio.

Dois textos nas pontas da mesma linha nunca vão numa `Row` com `SpaceBetween` sem peso nem vão: em
tela estreita, fonte ampliada ou língua mais longa eles se encostam. Use `FlowRow` com vão mínimo de
12 dp, para o segundo descer inteiro quando não couber (`CareerLine` no relatório, #191).

Traduzir é parte de criar a tela, não uma etapa posterior: tela nova sem as três versões
é tela pela metade.

## Movimento

- **Abertura** (3,6 s): grade acende, radar dá duas voltas, contatos acendem, clarão e
  carimbo da marca. Toque pula.
- **Disparo**: míssil viaja 420 ms, impacto explode, tabuleiro treme conforme o resultado.
- **Naufrágio** (2,6 s): o navio inclina, pega fogo, submerge; tripulação salta; destroços.
- **Radar**: varredura contínua de 5 s no tabuleiro em foco; parada nos mapas inativos.

Animação sempre serve à leitura do jogo: mostra o que aconteceu, onde, e de quem foi.
Movimento sem informação não entra.

## Som

Efeitos com três variantes sorteadas e afinação aleatória no tiro na água (é o som mais
frequente, e repetição cansa). Alarme de bordo só quando a **sua** frota é atingida — é a
diferença que informa quem levou o tiro. Trilha em laço, mais baixa no combate.

**Música na batalha** (Ajustes, abaixo de "Trilha sonora", #170): par de `ModeChip` Combate
(padrão, trilha própria da partida com a variante intensa no último navio) e Tema do menu (a faixa
do deque continua sem recomeçar, sem variante intensa, no mesmo volume contido do combate para os
tiros ficarem à frente). Com a trilha desligada, rótulo e chips ficam esmaecidos e inativos.

Detalhes de licença e produção no [README](../README.md#créditos-de-áudio).
