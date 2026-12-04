# Naval Battle

Batalha naval tática para Android — com iOS no horizonte — vestida como um centro de
comando naval noturno. Todo o jogo é desenhado em Canvas: não há uma única imagem no APK.

| | |
|---|---|
| **Plataforma** | Android 8.0+ (minSdk 26), portável para iOS |
| **Stack** | Kotlin Multiplatform · Compose Multiplatform |
| **Base** | Supabase (Auth + Postgres com RLS) |
| **Idiomas** | Português (BR), inglês, espanhol |
| **Pacote** | `br.com.navalbattle` |
| **Site** | [johncoelho.github.io/naval-battle](https://johncoelho.github.io/naval-battle/) |
| **Instalar** | Android só pela Play Store (teste fechado, [página de beta tester](https://johncoelho.github.io/naval-battle/beta.html)) · iPhone pela [App Store](https://apps.apple.com/br/app/naval-battle-classic/id6827258132) (TestFlight só para beta testers, [link público](https://testflight.apple.com/join/PvGjjszH)) |

Documentação complementar: [especificação técnica](#especificação-técnica) · [processo de build](docs/BUILD.md) ·
[design system](docs/DESIGN_SYSTEM.md) · [roteiro de testes](docs/QA_TEST_PLAN.md) · [histórico e decisões](HISTORY.md) ·
[memória do projeto](MEMORY.md) · [changelog](CHANGELOG.md) · [guia para IA](CLAUDE.md)

---

## O jogo

### Modos de combate

Regra de turno igual nos dois modos, a clássica da batalha naval: **acertou, atira de novo**;
só passa a vez para o adversário no primeiro erro.

- **Clássico** (padrão) — sem habilidades. A batalha naval de sempre.
- **Tático** — cada classe de navio concede uma habilidade, com recarga própria. Na
  batalha o ícone de cada uma vem com a descrição do efeito ao lado, para não depender
  de decorar sigla — e a barra fica ao lado do mapa da própria frota, não empilhada
  em cima dele:

| Classe | Tamanho | Habilidade | Efeito |
|---|---|---|---|
| Porta-aviões | 5 | Reconhecimento aéreo | Revela uma linha inteira |
| Encouraçado | 4 | Barragem dupla | Dois disparos no mesmo turno |
| Cruzador | 3 | Ping de sonar | Varre um setor 3×3 |
| Submarino | 3 | — | Sem habilidade própria — leva tiro como qualquer navio |
| Destróier | 2 | Cortina de fumaça | Bloqueia a próxima varredura inimiga |

Cada habilidade também tem um **cartucho avulso** na Loja do Arsenal: comprado com
dobrões, fica guardado no aparelho e libera um uso mesmo com a habilidade em recarga
na próxima partida tática — some ao ser usado, a recarga normal segue igual.

Os ícones de cada habilidade são vetores desenhados a traço (`design/AbilityArt.kt`,
`drawAbilityIcon`), na mesma linguagem visual dos navios e insígnias — nenhum emoji
do sistema, para não mudar de aparência entre aparelhos. O reconhecimento aéreo tem
um avião animado sobrevoando a linha alvo (a célula só acende depois que ele passa
por cima) e o sonar um anel se expandindo a partir do ponto varrido; os dois callouts
agora dizem quantas embarcações foram identificadas. A cortina de fumaça fica visível
como uma nuvem sobre a própria frota enquanto ativa.

O Submarino teve a Imersão (absorvia o primeiro acerto escondendo o casco como se
fosse água) removida por completo: a célula "blindada" ficava visualmente idêntica
a uma água qualquer, então o próximo acerto de verdade num navio vizinho parecia
flutuar sozinho, sem nenhum casco por perto — lido como bug mesmo depois de avisado
por callout. Hoje o Submarino recebe tiro normalmente, como qualquer outro navio.

### Primeira partida guiada e presente de boas-vindas

- Quem nunca jogou (0 partidas e sem a marca local `guided_done`) vê, ao chegar ao menu, o popup **Primeira missão**:
  **Começar** ou **Pular**. A guiada é uma partida Clássica contra a IA no nível mais fácil (tiro em casa aleatória,
  sem perseguir acerto nem sonar), com dicas em 4 passos: posicionar, tocar numa casa do alvo, "quem acerta atira de
  novo" e navio afundado. **Pular** fica visível em todo passo. A dica nunca realça casa do alvo.
- **Presente de boas-vindas:** ◆150 dobrões + 5 milhas (até o teto de 50), uma vez por conta, ao terminar **ou pular**
  (o servidor não vê a partida contra a IA, então não exige vitória). Só conta criada depois da migração
  (`welcome_gift_since`); conta de teste (`is_test`) não recebe; a partida em si continua dando zero dobrões contra a
  IA. Convidado faz a guiada e o app guarda o pedido (`welcome_pending`) para o primeiro login. Ajustes → **Rever
  partida guiada** não paga de novo. Servidor: `supabase/welcome.sql`, `claim_welcome_gift()` (não conta no teto de
  500/dia online).

### Gancho do fim da primeira partida (#135, 0.48.0)

- Ao terminar a **1ª partida contra o adversário virtual** (carreira com 0 partidas concluídas e nenhuma exibição anterior
  neste aparelho; abandono, partida contra humano e aparelho de teste não mostram), a tela de resultado ganha um cartão
  com três ações: **Desafio de amanhã** (liga o lembrete diário que já existe e pede a permissão de notificação nessa hora,
  só no Android, só com conta), **Revanche agora** (o mesmo caminho da revanche, sem tela extra) e **Chamar um amigo** (texto
  e código de convite de sempre; sem conta, o link da loja). Vitória: Desafio, Revanche, Chamar amigo; derrota: Revanche,
  Desafio, Chamar amigo. **Sem recompensa nova.** No iPhone só Revanche e, com conta, Chamar amigo (sem pedido novo de
  permissão). Regras puras em `game/FirstMatchHook.kt`; marca `hook_first_bot_seen` no aparelho, gravada ao exibir.
- **Pedido de avaliação** (#45, #136): só após vitória, nunca na 1ª partida (precisa de 2 partidas concluídas), a 1ª vez
  com 2 vitórias seguidas ou 3 na carreira (ou ao subir de patente), depois só ao subir de patente; no máximo 1 a cada 30
  dias e 3 por instalação; derrota zera a sequência. No iPhone vale a partir da App Store (`SKStoreReviewController`;
  dormente no TestFlight).

### Convide um amigo

- Amigos → **Convidar amigo** mostra o código da conta (6 caracteres, sem 0/O/1/I) e **Compartilhar**, que abre o seletor
  do aparelho com texto, link da Play e código. Quem tem conta de até 7 dias digita o código em **Tenho um código de
  convite** (e a amizade nasce aceita na hora).
- Quando o convidado termina a **1ª partida online com combate dos dois lados**, cada um ganha ◆100, uma vez. Quem convida
  recebe no máximo 1 prêmio por dia e 10 no total (passou disso, a amizade fica e só o convidado recebe). O valor é fixo e
  aparece antes do resgate; contra a IA continua sem dobrões. Conta `is_test` e conta QA não contam.

### Desafio da semana

- No Diário de bordo, abaixo do desafio do dia: uma missão por semana (segunda 00h a domingo 23h59, Brasília), igual para
  todos e em rodízio fixo: **5 partidas online com combate**, **check-in em 5 dias** ou **3 ranqueadas vencidas com combate dos dois lados e sem conflito de resultado**. O
  servidor conta o progresso; o aparelho só mostra a barra.
- Ao completar, **Resgatar** paga ◆250 + 5 milhas (até o teto de milhas), uma vez por semana. O prêmio é fixo e aparece
  antes do resgate; não entra no teto de dobrões das partidas online. Conta `is_test` não recebe.

### Batalha do Dia (#138, 0.48.1)

- Botão **Batalha do Dia #N** no menu, abaixo das formas de jogar: o **mesmo mar para todo mundo** no mesmo dia, contra a
  IA, no Clássico. Vence quem afunda a frota com **menos tiros**. O número do dia começa em 1 (23/11/2026).
- O dia vira à **meia-noite de Brasília (UTC-3 fixo)**, pelo relógio do aparelho e nunca pelo fuso dele: viajante joga o
  mesmo mar de quem está no Brasil. Funciona offline e sem conta. Sem servidor e **sem recompensa nenhuma** (#169, 0.48.4):
  a partida não entra na carreira (XP, patente, estatísticas), nem nas conquistas, nem no desafio do dia
  (`DailyBattle.countsForCareer`, consultada na tela de resultado). Partidas jogadas até a 0.48.3 continuam contadas.
- **Uma tentativa por dia**, gravada só no aparelho (`day_battle`, fica ao sair da conta): entrar na batalha gasta a vez
  (abandonar ou fechar o app no meio não dá outra). Depois de terminar, o botão mostra o placar e compartilha.
- **Compartilhar** abre a folha do sistema com o placar: número do dia, resultado, tiros e, desde a 0.48.4 (#169), **um
  emoji por tiro na ordem jogada** (🌊 erro, 🔥 acerto, 💥 afundado), 10 por linha só para ler melhor. Sem coordenada,
  grade posicional nem navio não atingido (o mar é o mesmo para todos e a posição entregaria os navios), sem link, sem
  apelido, e-mail ou id. A ordem vem de `Match.playerShotLog` e fica no registro como `dia:1:tiros:SEQ` (`M`, `H`, `S`
  por tiro); o registro antigo, de 3 partes, continua valendo e compartilha sem a linha de emoji. Desde a 0.48.6 (#138)
  a tela de resultado mostra a mesma sequência em emoji acima do botão de compartilhar (`DailyBattle.emojiLines`, usada
  também no texto compartilhado).
- Regras puras em `game/DailyBattle.kt` (dia, semente, sorteio SplitMix64 próprio para o mar não depender do `Random` da
  biblioteca, registro e texto) com `DailyBattleTest`, que trava os primeiros números do sorteio de um dia.

### Formas de jogar

- **Partida rápida** — contra a IA, que caça em padrão de paridade e persegue contatos.
  É a única modalidade que conta para a carreira.
- **Dois jogadores no mesmo aparelho** — cada comandante põe o nome e posiciona a frota
  em sigilo (em pé, com tela de passagem entre os dois). A batalha é **na horizontal**
  (`ui/LocalBattle.kt`; o conteúdo gira, a orientação do sistema não muda): um quadro
  para cada um, com o nome no topo, mostrando o mar inimigo que ele ataca. Só o quadro da
  vez fica aceso e tocável; a vez troca em tudo junto quando a animação do tiro termina,
  e a coluna do meio mostra de quem é a vez (seta e nome na cor dele), o turno, **⇄
  Inverter** (troca os quadros de lado) e Sair. No Tático, cada quadro tem as próprias
  habilidades. No fim, "Vitória de Fulano" no centro antes do relatório.
- **Rede local** — dois celulares no mesmo Wi-Fi. Um dá um nome à partida e a cria, o
  outro encontra esse nome na busca e entra; cada um posiciona a própria frota no seu
  aparelho. A partir daí a tela é igual à do modo solo: tabuleiro alvo, frota própria
  sempre visível, alarme quando é atingido — cada aparelho é o único que vê a própria
  tela. Não passa por servidor: funciona sem internet.
  - **Revanche** — ao fim da partida, cada lado toca em "Revanche"; quando os dois
    tocam, a batalha recomeça na mesma ligação, sem precisar criar ou procurar de novo.
    No **online** a revanche vai para uma sala nova (quem abriu a antiga cria a nova e
    manda o id por `ROOM|id`): custa 1 milha como qualquer partida e, na ranqueada,
    vale pontos de novo (0.30.0).
  - **Provocações** — um ícone de rádio na barra superior abre um mural de emojis e
    gritos de guerra prontos ("Fogo total!", "Belo tiro!", ...) para mandar ao outro
    aparelho durante a partida; aparecem como uma bolha na tela de quem recebe.
- **Online (internet)** — sala de amigo (código curto pra compartilhar por fora do
  jogo) ou partida rápida (o jogo emparelha com quem estiver procurando também). Exige
  conta conectada. Mesmo protocolo de jogadas do modo rede local, só que trafegando
  pela REST do Supabase em vez de socket — cada lado grava a própria jogada e consulta
  por novidades a cada 1-2 segundos, sem precisar dos dois na mesma rede.
  - Convidar um amigo ou procurar partida rápida abre um popup com radar de espera
    e botão de cancelar; quem é convidado vê um popup de aceitar/recusar.
  - **Treino contra a IA enquanto procura** (partida rápida, após 20 s): a sala segue aberta e a IA é
    sempre identificada por uma faixa fixa; quando alguém entra, aviso de 3 s e troca para a online (o
    treino é descartado). Zero dobrões contra a IA. Regras em `game/QuickPractice.kt`.
  - **Aviso de atualização**: "Depois" vale até sair versão maior; consulta ao voltar ao app no
    máximo a cada 5 min (`game/UpdatePrompt.kt`).
  - Todo balão de partida (convite de amigo, partida rápida, adversário encontrado)
    mostra quem chama, um selo **Ranqueada** (âmbar) ou **Casual** e o modo
    (Clássico/Tático) — "Bina te convidou · Casual · Tático". Quem entra numa sala
    joga no modo de quem a abriu (`OnlineLink.roomMode`).
  - **Aceitar partida rápida de qualquer tela** — em Ajustes → Online, "Disponível
    para partida rápida" (desligado por padrão, só com conta) e a escolha Casual /
    Ranqueada / Ambas (ranqueada só depois de aceitar a temporada). Ligado, o mesmo
    polling de 4s do convite procura salas de partida rápida esperando adversário, de
    qualquer modo (`find_quick_offer` no banco, que ignora sala parada há mais de 10
    minutos), e mostra um balão (`ui/QuickOfferBanner.kt`) com Aceitar / Agora não. A sala
    vai para um disponível por vez (`supabase/quick_offer.sql`): reservada por 60s, recusada ou
    sem resposta em 50s passa para o próximo, e nunca volta para quem recusou.
    Nunca aparece durante partida, enquanto o próprio comandante procura/hospeda, com
    outro popup na tela ou com o app em segundo plano. Aceitar entra pelo mesmo
    caminho do convidado da partida rápida (`OnlineLink.joinQuickOffer`); se alguém
    entrou antes, aparece "Essa partida já começou". "Agora não" esconde aquela sala
    até fechar o app.
  - **Relatório completo também online** — vitória/derrota do ponto de vista de quem
    está no aparelho, a carta com cada frota
    revelada no próprio tabuleiro (lado a lado ou empilhadas), comparativo lado a lado
    (tiros, acertos, precisão, navios restantes e afundados, turnos), apuração do XP,
    condecorações, carreira e a própria frota. Partida online (casual ou ranqueada)
    rende XP, medalhas e dobrões como contra a IA, com limite anti-farm: no máximo
    3 partidas recompensadas por dia contra o mesmo adversário (contagem local em
    `Profile.claimOnlineReward`). **Vitória sem combate** (o adversário saiu antes de
    quem ficou dar um tiro ou usar uma habilidade) conta no histórico, mas não rende XP,
    dobrões, milha nem desafio do dia (`Match.wonWithoutCombat`; a milha também é barrada
    no servidor, em `award_win_miles`); os pontos da ranqueada seguem a regra de abandono. **Vitória por ausência (WO)** quando o adversário aceita a sala e não entra: 60 s sem sinal recente (últimos 30 s) desde a entrada, regra do servidor (`resolve_walkover`, `supabase/walkover.sql`; `game/WalkoverRules.kt` só conta para a faixa); na ranqueada quem ficou ganha o Elo normal e o ausente leva derrota cheia (no máximo 1 WO pontuado por par por dia), sem XP, dobrões, milha de vitória nem desafio; a milha gasta volta a quem ficou.
    Casual mostra "não conta para o ranking"; ranqueada
    ganha um bloco de ranking (pontos da partida e como foram compostos, pontos e
    posição na temporada antes → depois, partidas e vitórias, botão "Ver ranking").
  - **Amigos online** — presença por minuto (`supabase/presence.sql`): bolinha verde e
    a patente embaixo do nome e o status só à direita (Jogar para quem está com o jogo aberto,
    "Em partida", "há 3 h" para quem saiu), online no topo; a busca tem botão Buscar e diz
    quantos comandantes achou; só dá para convidar quem está online,
    fora de partida e com **Receber convites de amigos** ligado nos Ajustes (padrão ligado). **Push "amigo online"** (0.31.0): quando um amigo
    abre o jogo depois de estar fora, quem está com o jogo fechado recebe "<nome> está
    online · Chame para uma batalha." e o toque abre a tela de Amigos. Opção **Avisar quando
    um amigo ficar online** nos Ajustes (padrão ligado; inativa com os convites desligados).
    Anti-spam no servidor (`touch_presence`): 1 aviso por amigo a cada 3 h e até 5 por dia
    (`friend_online_pair_hours` e `friend_online_daily_cap` em `app_config`); nada para
    quem está com o jogo aberto ou em partida. No iPhone chega pelo APNs (0.43.0, #14). No teste fechado o convite pode ser **Casual ou
    Ranqueada** (chave `friend_ranked_enabled` em `app_config`; desligar no lançamento).
  - **Amigos** — tela própria (`ui/FriendsScreen.kt`): cartões com o avatar que cada
    comandante escolheu no perfil (`friend_avatars`; inicial do nome como reserva), nome e
    uma ação principal; busca enquanto digita (quem já me mandou pedido aparece com
    **Aceitar** direto no resultado); seções Pedidos recebidos (em destaque),
    Seus amigos (com **Jogar** direto) e Pedidos enviados (com Cancelar). Tocar no
    cartão abre a folha de serviço (insígnia, XP, pontos, partidas, vitórias, % e
    sequência) com Convidar e Remover (com confirmação); convidar abre uma sala do
    mesmo jeito que criar uma manualmente.
- **Ranqueada** — alternância Casual/Ranqueada na partida rápida (convite de amigo
  continua sempre casual, de propósito). Critérios desde a 0.14.0
  (`record_ranked_result` em `supabase/online.sql`):
  1. **O servidor decide o vencedor** — o primeiro relato da sala fixa `winner_id`;
     relato posterior que discorde não muda nada (esse lado é pontuado pelo resultado
     gravado) e a sala fica marcada em `result_conflict`.
  2. **Pontos estilo Elo** pela força do adversário: esperado = 1/(1+10^((adv−eu)/400)),
     base = round(32 × (resultado − esperado)) — com os pontos de temporada dos dois
     no placar da temporada e com o `ranked_rating` no geral. A força do adversário é
     sempre a de antes da partida, não importa quem relata primeiro (0.30.0).
  3. **Soma zero** (0.30.0): o vencedor ganha exatamente o que o perdedor perde. O antigo
     bônus de desempenho, o piso de +5 e o alívio da derrota saíram — inflavam o placar
     (~+6 por partida) e o bônus batia no teto em qualquer vitória.
  4. **Limite por adversário** (0.30.0): só as 3 primeiras ranqueadas do dia (Brasília)
     contra o mesmo adversário valem pontos (`ranked_daily_pair_limit` em `app_config`);
     da 4ª em diante a partida não conta no placar e o relatório avisa.
  5. **Abandono é derrota cheia** — sair no meio ou estourar os 60s em segundo plano
     relata derrota com acerto 0.
  6. **Desempate** no placar e na posição própria: pontos, vitórias, aproveitamento,
     antiguidade.

  Temporadas por estação
  do ano, calculadas no servidor sem tabela nem cron (`current_season()`); a cada
  temporada nova, um popup com ícone e cor da estação pede aceite antes de liberar a
  ranqueada. Tela de **Placar** (`ui/LeaderboardScreen.kt`) mostra ranking geral e
  por temporada em faixas (ouro/prata/bronze, com retrato de cada comandante),
  sempre com a posição do próprio comandante mesmo fora do topo, mais uma aba de
  **Troféus** com o pódio final da última temporada encerrada. O placar geral e a
  posição própria só contam `ranked_matches`/`ranked_wins` (colunas dedicadas,
  atualizadas só por `record_ranked_result`) — partida contra IA ou online casual
  vale XP e patente na Carreira, mas não entra no ranking.
- **Pausa por ausência (Online)** — se o app for para segundo plano numa partida
  online, ela pausa e o adversário vê um aviso com contagem regressiva de 60s
  (`Protocol.PAUSE`/`RESUME` em `data/LanLink.kt`, cada lado mede o prazo pelo
  próprio relógio via `data/Clock.kt`, sem sincronizar nada entre os aparelhos).
  Se não voltar a tempo, o outro lado vence por desistência; na ranqueada, quem
  ficou ausente leva derrota cheia, e não ganha XP nem dobrões (`Match.forfeitByTimeout`). Nas demais
  variantes de partida o próprio sistema já suspende os turnos em segundo plano,
  então não precisa de aviso nenhum.
- **Janela de versão nova** — a cada abertura e volta do segundo plano o app compara a
  versão instalada com a tabela `app_releases` do servidor (`supabase/releases.sql`) e
  mostra "Versão X disponível" com as novidades de cada versão publicada depois dela.
  Android: só avisa quando a Play confirma a atualização para o aparelho (In-App Update
  API) e o botão abre a Play Store; iPhone: o botão abre a parte do iPhone na página do
  jogo na App Store (`StoreLinks.kt`: `itms-apps://`, com o endereço web de reserva), e a dica diz
  "Atualize pela App Store.". A faixa do menu reabre a janela.
- **Diário de bordo** (com conta) — balão que abre sozinho a cada entrada no app com
  prêmio esperando, e pelo chip do menu. **Check-in diário** +25 dobrões numa trilha de
  7 dias seguidos (pulou um dia, volta ao 1; o 7º dia paga +300 de bônus da semana) e
  **desafio do dia** +50, uma missão em rodízio igual para todos (jogar, vencer, afundar
  5 navios, usar 2 habilidades, 60% de acerto), contado nas partidas contra a IA e online
  e resgatado depois do check-in. O servidor trava cada prêmio uma vez por dia
  (`supabase/daily.sql`, valores em `app_config`). **Lembrete diário** às 19h por
  notificação local (sem push; desliga nos Ajustes): o app calcula o plano dos próximos 7 dias
  (`game/ReturnReminder.kt`) e o entrega a `data/DailyReminder.kt`; Android guarda o plano, agenda
  o próximo pelo AlarmManager, reagenda ao disparar e refaz depois de reiniciar o aparelho ou
  atualizar o app, iPhone deixa o plano agendado. **Aviso de retorno:** com 2 dias sem abrir o
  lembrete das 19h troca o texto; com 5 dias sai um aviso às 12h (e o das 19h do dia não sai), no
  máximo 1 a cada 7 dias, nada depois até abrir o app. **Prêmio de retorno:** o check-in depois de
  5 dias ou mais paga ◆100 + 3 milhas (carência de 30 dias, fora do teto online, `is_test` não recebe). Ajustes → **Testar notificação**
  dispara uma em 5 segundos e um aviso aparece quando o aparelho bloqueia as notificações do
  jogo, com atalho para os ajustes do sistema.
- **Vitória por ausência no posicionamento (Online, #85)** — a sala guarda `joined_at`; sem
  sinal do adversário por 60 s, quem ficou vence. Sinal = presença ou mensagem dele **recente**
  (últimos `walkover_fresh_seconds` = 30 s) e posterior à entrada; o HELLO e a batida do join
  envelhecem, então quem entra e some deixa de dar sinal. O
  servidor grava `QUIT|WO`/`DROP|WO` na sala (o app antigo lê só o tipo e já fecha a partida) e o
  `online_heartbeat` de quem ficou dispara a resolução, sem cron. O app novo mostra a faixa
  "Adversário não entrou" a partir de 15 s (`ui/WalkoverBanner.kt`) e pede a vitória ao zerar
  (`AppState.claimWalkover`). O anfitrião bate presença já em espera e `find_quick_offer` esconde a
  sala cujo anfitrião sumiu há mais de 20 s.
- **Conexão instável (Online)** — cada jogada entra numa fila e é reenviada até o
  servidor confirmar, numerada para não duplicar (`client_seq`); a sessão se renova
  sozinha se o token vencer no meio da partida; e os dois lados batem o ponto de
  presença a cada 3s (`online_heartbeat`). Sem servidor, a tela mostra **"Sem conexão —
  reconectando"** e o relógio do turno para; ao voltar, as jogadas guardadas vão e as do
  adversário chegam. Se o **adversário** some por mais de 10s, aparece **"Adversário sem
  conexão"** com 60s de contagem; no fim, vitória por abandono, e a linha `DROP` fica na
  sala para o outro lado fechar a partida quando reconectar (`Match.lostByDisconnect`).
  **Ressincronização pelo log (0.43.2, #67):** só sai pela rede a jogada válida na vez
  (`Match.canAct`) e `Match.act(coord, by)` ignora a de quem não tem a vez. Se uma jogada
  chega fora da vez, ou se os dois ficam sem a vez e sem notícia um do outro por 30 s (vigia
  `shouldResync`, no máximo a cada 15 s, nunca em queda, pausa ou contagem de queda), o
  `OnlineLink` baixa o log inteiro da sala e `replayNetworkMatch` reconstrói a partida em ordem
  de `id`: os dois aparelhos chegam ao mesmo estado. A consulta usa piso duas consultas atrás
  e `PollCursor` descarta os `id` já vistos.

- **Push (Android e iPhone)** — a permissão é pedida ao chegar no menu e todo aparelho recebe os
  avisos gerais (versão nova, novidades), com ou sem conta; com conta, também convite de
  amigo para partida, pedido de amizade, pedido aceito e adversário encontrado na partida
  rápida — tudo como notificação mesmo com o jogo fechado
  (Firebase Cloud Messaging; envio pelo Supabase em `supabase/push.sql` e na Edge Function
  `push`). Com o jogo aberto os balões do próprio jogo avisam. **iPhone (0.43.0, #14):** o app
  registra o token do APNs (`UIApplicationDelegateAdaptor` + `PushBridge`, sem SDK) e a Edge `push` envia direto
  ao APNs (HTTP/2, JWT ES256 com `APPLE_TEAM_ID`, `APNS_KEY_ID` e `APNS_KEY_P8`; reserva `APPLE_SIWA_*` só se a chave tiver APNs ligado); mesmos tipos, textos
  e anti-spam do Android, menos "versão nova" (a versão da Play não é a da App Store). Só produção: vale no
  TestFlight e na App Store, não em build local do Xcode. Configuração em [docs/BUILD.md](docs/BUILD.md#push-firebase).

### Carreira

Partidas contra a IA e online rendem **XP** e **dobrões**: base por jogar, dobro por
vencer, mais bônus por precisão, por navio afundado e por fechar em até 40 turnos. Online
vale até 3 partidas recompensadas por dia contra o mesmo adversário.

- **Patentes**, de Recruta a Almirante, em dez degraus de XP.
- **Perfil** com nome de guerra, insígnia (seis brasões vetoriais) e folha de serviço
  completa: partidas, vitórias, aproveitamento, precisão, navios afundados e sequências.
  **Excluir conta** fica no próprio Perfil, com confirmação: apaga tudo no servidor
  (`supabase/account.sql`) e a carreira do aparelho volta ao começo.
- **Nacionalidade** (#124, 0.48.6), opcional: a bandeira de um país de uma lista fechada (`game/Countries.kt`, 77 países,
  só membros da ONU e os observadores Palestina e Santa Sé; nomes neutros, sem território disputado). O padrão é sem
  bandeira; o Perfil sugere o país pela região do idioma do aparelho (`pt-BR` → Brasil) e só grava quando o jogador
  confirma, e "Prefiro não mostrar" não volta a sugerir. Bandeira em **emoji do sistema** (sem imagem nem fonte nova).
  Aparece no "Adversário encontrado" (o confronto "🇧🇷 x 🇦🇷", jogador deste aparelho primeiro, e o país do adversário),
  no placar ao lado do nome e no adversário virtual (cada persona tem a bandeira coerente com o nome, cerca de um quarto
  sem bandeira, `BotPersonas.countryOf`). Sem bandeira, a tela fica igual à de antes.
- **Dobrões** (a moeda do jogo) compram na loja, pela Google Play (aba Dobrões). O **Prêmio Beta**
  (6.500 dobrões uma vez por dia, pegos direto no servidor, `claim_premio_beta`, sem a Play e sem
  cobrança) e os brindes valem só para as contas QA e a do John desde 0.34.5 (#35); quem testou o
  beta fica com o que já ganhou e paga como todo mundo. Essas contas também veem os
  **pacotes pagos** quando a vitrine beta estiver ligada (`beta_store_enabled`, desligada por padrão
  até o secret e os 4 produtos estarem prontos; #28). A venda para jogador comum fica fechada até o
  servidor ser a única fonte do saldo e o app estar em produção na Play (interruptor
  `real_billing_enabled`, padrão
  desligado). A loja simulada saiu. No iPhone a aba Dobrões **não existe** (0.45.2, #118: a Apple
  recusou texto de beta e "compra em breve" sem IAP). Com a parte StoreKit (#65, 0.46.0) ela volta no iPhone **só** com `real_billing_ios_enabled` ligada no servidor e a ponte StoreKit presente; desligada, o iPhone segue sem aba nem botão de compra.
- **Passe de temporada**: para jogar ranqueada é preciso aderir à temporada da estação —
  Passe Gratuito (só participa) ou Passe de Temporada (dobrões: camuflagem exclusiva da
  estação, dobrões e milhas bônus; upgrade depois sai mais caro). Fim de temporada premia
  o pódio. Regras em `supabase/season.sql`.
- **Milhas náuticas**: 10 por dia; cada partida online custa 1, vitória ranqueada rende +5 e
  casual +1 (regras em `supabase/economy.sql`, ajustáveis em `app_config`).

### Feedback e badges

Em Ajustes → "Enviar feedback" (ou no atalho do Perfil), o comandante manda um bug ou uma
sugestão direto pro servidor. A avaliação é manual — bug confirmado rende 150 a 600
dobrões, melhoria aceita rende 1 ou 3 cargas de habilidade — mas o aviso é automático: o
app checa na abertura e mostra um popup quando algo foi avaliado. **Badges** são
condecorações permanentes no Perfil — "Beta Tester" para quem criou conta durante o teste
fechado, e "Colaborador" para quem já teve um feedback aprovado.

Quem quer entrar no teste fechado segue a [página de beta tester](https://johncoelho.github.io/naval-battle/beta.html)
(`site/beta.html`): cadastra o e-mail da Google Conta, acompanha a situação ("Na fila" /
"Liberado") e instala pela Play Store quando liberado. A fila fica no Supabase
(`supabase/beta_waitlist.sql`) e os e-mails são levados à mão para a lista do teste fechado
no Play Console — depois marcados como `invited`, o que acende o botão de instalar na página.

### Personalização

Dois eixos independentes, ambos comprados com dobrões:

- **Linha de casco** — muda a silhueta das cinco embarcações (boca, proa, superestrutura,
  chaminés): Padrão (inclusa), Imperial, Atlântica e Fantasma.
- **Camuflagem** — muda a pintura e o padrão recortado no casco: lisa, dazzle, estilhaço,
  faixas de linha d'água e retículo digital. Onze pinturas, duas inclusas.

### Ícone, abertura e materiais da loja

Ícone "Acerto no casco" (cruzador e destróier do jogo em perspectiva 3D sobre a carta de tiro).
Android: ícone adaptativo com a arte em `drawable-xxxhdpi/ic_launcher_art.png`; iPhone:
`AppIcon-1024.png`; ficha da Play: `assets/store/icon-512.png`. As alternativas de ícone, banner
da loja e tela de abertura ficam no quadro do Claude Design do projeto. Banner da Play:
`assets/store/feature-graphic-1024x500.png`. Abertura (`ui/SplashScreen.kt`): frota do jogo em
perspectiva sobre a carta, radar, tiros na água e um acerto em chamas, com a barra e as frases
de convés.

Tudo o que vai para a ficha da Play fica em `assets/store/`: textos (`listing-pt-BR.txt`), as
7 capturas com legenda (1080×1920; a de 2 jogadores é 1920×1080) e o trailer de 1 minuto
(`promo-video-1080p.mp4`, cenas gravadas no emulador com a trilha "Naval Battle" e os efeitos do
jogo). O site usa as mesmas telas, sem moldura, em `site/media/tela-*.webp`.

### Navegação

O botão/gesto "voltar" do Android volta para a tela anterior (`ui/SystemBack.kt`); dentro da
partida ele é ignorado, para não derrubar a batalha, e no menu fecha o app.

### Menu inicial

O deque de comando (`ui/MenuScreen.kt`), de cima para baixo:
- **Comandante** — avatar, nome, patente e a **barra até a próxima patente** ("Marinheiro
  em 300 XP"); milhas (em vermelho com 2 ou menos), dobrões e ajustes. Uma dica única
  explica milhas e dobrões na primeira vez.
- **Cartão do dia** — temporada (posição no placar ou o convite para aderir) e Diário de
  bordo (check-in pendente, desafio em andamento com barra, ou "tudo feito").
- **Frota** — em tela alta, a frota inteira em formação (os 5 navios da linha e
  camuflagem equipadas) sobre a carta náutica, com ondas descendo devagar de cima
  para baixo (espuma em degradê na crista, borrifo ao bater no casco, navio subindo quando
  ela passa — `SeaFormation`), torres girando, caças decolando e pousando no porta-aviões,
  esteira de bolhas e onda de proa (`drawShip(animSeconds = …)`, só no deque), ocupando o
  espaço livre; em tela baixa, só o
  porta-aviões. Tocar (ou "Estaleiro ›") abre o Estaleiro.
- **Jogar online** como ação principal e, abaixo, vs. IA, 2 jogadores e Rede local lado a
  lado — jogar e atalhos ficam juntos no pé da tela (zona do polegar).
- **Clássico/Tático é uma etapa do fluxo, não um seletor no deque**: tocar em vs. IA, 2
  jogadores, Rede local ou em Jogar (amigo) abre "Escolha o modo" (`ui/ModePicker.kt`),
  com o último modo usado marcado; no Online o modo fica na própria tela, junto de
  Casual/Ranqueada (pareia só com o mesmo modo). Quem entra por convite ou código joga no
  modo da sala — na rede local também (o convidado adota o modo do HELLO de quem abriu).
- **Atalhos** Amigos (com selo de pedidos recebidos), Placar, Loja (selo "-30%" com a
  oferta do dia, abre direto nas camuflagens) e Feedback (bug ou ideia, rende dobrões) —
  o Perfil abre pelo avatar do topo.
- Sem vãos entre os blocos: a sobra da tela vai para a frota, não para espaços vazios.

**Oferta do dia** (`Paint.dailyOffer`): uma camuflagem por dia, igual para todos, em
rodízio pela data de Brasília, com 30% de desconto — no topo do corredor de camuflagens;
pula as já compradas, as inclusas e as exclusivas do passe.

### Configurações

Tela própria (`ui/SettingsScreen.kt`, ícone de engrenagem no menu): trilha sonora e
efeitos sonoros com toggles separados, a escolha **Música na batalha** (Combate, padrão, ou Tema do
menu, que mantém a faixa do deque na partida em volume de combate; #170), a seção **Online** ("Disponível para partida
rápida", o tipo aceito: Casual, Ranqueada ou Ambas, "Receber convites de amigos" e
"Avisar quando um amigo ficar online") e o seletor de idioma — que saiu do
Perfil para não ficar duplicado. Cor do oceano, espessura da grade, cor do alvo e notificações push
ainda não têm preferência própria (ficam no backlog).

Uma seção **Sobre** mostra a versão instalada, um botão para compartilhar o link da
loja (`data/UpdateChecker.kt#shareStoreListing`) e leva à tela de **Novidades**
(`ui/ReleaseNotesScreen.kt`) — resumo de uma linha por versão publicada, para quem
joga; o changelog técnico completo continua só em `CHANGELOG.md`.

### Idiomas

Português do Brasil, inglês e espanhol, trocáveis em Configurações e aplicados na hora.
Todo o texto vive em `i18n/Strings.kt`, com as três versões de cada frase na mesma linha.

**Primeira abertura (#131):** sem idioma gravado, o app usa o do aparelho (`expect fun deviceLanguage()`:
`Locale` no Android, `NSLocale.preferredLanguages` no iPhone; escolha em `Lang.fromDevice`). `pt`, `en` e `es`
entram direto, com qualquer região (es-MX, es-419 e es-ES viram espanhol); qualquer outro idioma cai em
**inglês**. Quem já escolheu (Ajustes ou `lang_code` da nuvem) mantém a escolha; o valor detectado é gravado
na hora. O `Info.plist` declara `CFBundleLocalizations` (pt, en, es) para declarar os idiomas do jogo à Apple (o código lê o primeiro idioma da lista do usuário, sem filtro). Quem nunca trocou o idioma passa a ver o do aparelho; conta antiga na nuvem com `lang_code = "pt"` segue em português, porque a nuvem manda.

A **Loja do Arsenal** vende; o **Estaleiro** combina o que já foi conquistado — mostra só
as linhas de casco e as pinturas que o comandante já tem, com um cartão que leva direto à
aba certa da loja para conseguir mais. Toda compra
passa por um cartão de confirmação (preço, saldo e saldo depois); item sem saldo aparece
apagado, com cadeado e "faltam ◆ X". A prévia de cada casco/pintura desliza pelas cinco
classes de navio.

### Como a rede local funciona

As frotas são trocadas no começo da partida e, dali em diante, só as jogadas viajam
(`ACT|x|y`). Os dois aparelhos rodam a mesma partida e resolvem cada tiro de forma
idêntica — nada precisa ser confirmado de volta. A descoberta usa NSD/mDNS, o mesmo
mecanismo do Bonjour, o que deixa o caminho pronto para o iOS.

Como cada aparelho conhece a frota do outro para resolver os tiros, um cliente adulterado
poderia espiar. É aceitável entre amigos na mesma rede; quando houver ranqueada valendo
pontuação, a resolução passa para o lado do dono da frota.

### Como o modo Online funciona

Mesmo protocolo de texto do modo rede local (`data/Protocol.kt`), o transporte é que muda:
em vez de socket TCP, cada jogada vira uma linha na tabela `online_messages` do Supabase, e
cada lado consulta por linhas novas a cada 1-2 segundos (`data/OnlineLink.kt`, puro
`commonMain` — não precisa de código por plataforma, porque só reaproveita o `CloudApi` que
já fala com o Supabase, pela interface `OnlineRoomApi` que permite um Cloud falso nos testes).
Sessão que não renova (refresh recusado) vira `LinkState.AUTH_EXPIRED` e o `onSessionExpired()` do
`App` abre o Perfil com `K.AUTH_EXPIRED`, uma vez por refresh token (`SessionExpiryGate`). Sala de amigo e partida rápida vivem em `online_matches`; quem
cria sempre joga primeiro. Amizades (`friendships`) e a busca de comandante por nome
(`search_commander`) são independentes da sala — servem para montar a lista e convidar
depois. Detalhe do schema em [supabase/online.sql](supabase/online.sql).

#### Adversário virtual na partida rápida (#105, desligado por padrão)

Quando `app_config.bots_enabled` liga para a conta (`'test'` = só QA, `'true'` = todos dentro de `bot_percent`) e a busca
da partida rápida passa de uma espera sorteada de 3 a 6 s (`BotRules.waitMillis`; `bot_wait_seconds` e `bot_wait_seconds_ranked` do servidor são só o teto, #112) sem ninguém entrar, passa pela tela "Adversário encontrado" (ficha de `BotPersonas.look`, sem rótulo) e pela mesma jornada de uma partida online (emotes, ações de segurança locais, revanche) e tem ajuste suave de dificuldade a favor do jogador (`BotRules.catchUpError`, ~60% de vitória dele), paga dobrões e milha com prova no servidor (`award_match_any`, tetos de 500/dia com o online e 250/dia do bot, chave `bot_rewards_enabled`; ranqueada a 50% do Elo; só app 0.45.0 em diante), o app joga contra um bot: a
IA de `game/Ai.kt` no aparelho, com persona fictícia (`game/BotPersonas.kt`), ritmo humano (mínimo 1,2 s por jogada) e provocações
só da lista fechada. Sem aviso em tela. O bot não tem conta e nunca aparece em ranking, busca ou amizade. Sala de amigo, código e
convite nunca viram bot. Servidor (`supabase/bots.sql`): `bot_wait_info` (esperas e cotas), `cancel_quick_room` (fecha a sala sem
corrida com quem entra; `joined` = partida humana), `bot_match_start` (emite a partida, sorteia o rating e calcula o nível pelo
histórico), `record_ranked_bot_result` (Elo só do jogador: metade do normal, teto 16, vitória só depois de 75 s, 3 por dia e 10 na
vida) e `bot_match_report` (casual). Resultado: hoje só XP; desenho aprovado em 15/11 (app 0.45.0, ainda não implementado): a partida passa a
render dobrões, milhas, desafios, conquistas e estatísticas como a online humana, com tetos por conta e por dia, e **não** conta para o convite de
amigo. Medição e prova: `bot_matches` (colunas novas `shots`, `hits`, `sunk`, `turns`, `paid_dobroes`, `paid_miles`; 90 dias) e a view `behavior_dias_so_bot`. Desligado ou servidor antigo, o treino contra a IA (#41) segue como era.

### Conta e sincronização

A carreira é gravada **no aparelho** e, havendo conta, espelhada no Supabase.

- **Sair da conta** (#64): `AppState.signOut(force)` sobe a carreira e a fila de prêmios; sem conseguir, o Perfil avisa (Tentar de novo / Sair mesmo assim / Cancelar). Ao sair, o aparelho volta a convidado
  (`Profile.resetToGuest`): fica só o que é do aparelho (`ProfileKeys.KEEP_ON_SIGN_OUT`: idioma, som, avisos já vistos, compras entregues); nome, avatar, XP, itens, cartuchos, missões e dobrões vão a zero.
  Chave nova de carreira nasce apagada ao sair; só a de aparelho entra na lista. "Excluir conta" usa a mesma limpeza do estado da conta (`clearAccountState`).
- **Campo do nome** (#61): `followSaved` (`ui/NameDraft.kt`) faz o campo acompanhar o nome salvo enquanto o jogador não o editou.
- **Nome repetido na sincronização** (#59): `profiles.username` é único; se o upsert da carreira (merge do login ou sync automático) for recusado por
  `duplicate key ... username`, o app tenta `nome-xxxx` e por fim o nome da nuvem (`data/NameSync.kt`), grava o aceito no perfil local e só então mostra
  "carreira enviada". Falha de rede não renomeia nem marca como enviada.

- Cadastro com e-mail, senha e nome de usuário; login abre sessão guardada localmente.
- **Entrar com o Google**, sem senha nenhuma — cai na mesma carreira se o e-mail
  já tiver conta. O botão só aparece depois da configuração externa (ver
  [docs/BUILD.md](docs/BUILD.md#login-com-google--configuração-do-lado-de-fora-do-código)).
- **Vincular Apple ID e Google** (iPhone, 0.43.0, #63): o Perfil mostra "Logins da conta" e, no iPhone, os botões
  "Vincular Apple ID" / "Vincular Google" para o que falta. O vínculo é **manual** (`Cloud.linkIdentity`, `id_token` +
  sessão da conta, duas provas; exige "Allow manual linking" no Auth) e nunca junta duas contas com histórico. Na
  1ª autorização da Apple sem conta aberta, o popup "Já joga Naval Battle com Google?" evita criar conta vazia.
  Apple ID já em outra conta mostra a orientação (excluir a conta vazia e vincular). O Android só mostra a linha.
- **Entrar com a Apple** (só no iPhone, App Store 4.8; #13): botão oficial da Apple acima do Google, com a dica
  "Já tem carreira? Escolha COMPARTILHAR MEU E-MAIL". E-mail verificado igual ao de uma conta existente
  **vincula** na mesma carreira (o Supabase liga as identidades sozinho). "Ocultar meu e-mail" (relay
  `@privaterelay.appleid.com`) cria **conta nova e separada**; na Conta aparece "E-mail oculto pela Apple" no lugar do
  endereço. O nome da Apple (`givenName`, só na 1ª autorização) vira o nome só se o **convidado do aparelho não tinha
  nome** e a carreira da nuvem é nova (`appleInitialName`), aplicado depois da fusão; nome repetido ganha o sufixo
  `nome-xxxx` e, se o servidor ainda recusar, a conta fica com o nome que já tinha na nuvem (`profiles.username` é único). Não aparece no Android (`AppleAuth.supported = false`): quem criou conta pela Apple usa
  **Criar senha** no iPhone e entra por e-mail e senha. **Excluir conta** com identidade Apple pede a autenticação da
  Apple de novo (cancelar cancela a exclusão), e a Edge `apple-revoke` revoga o token. **Sem os secrets da Edge
  (`APPLE_TEAM_ID`, `APPLE_SIWA_KEY_ID`, `APPLE_SIWA_KEY_P8`), a exclusão de conta Apple não revoga o token na Apple**:
  a Edge responde `{revoked:false, reason:"not_configured"}`, registra no log e a conta é apagada do mesmo jeito. A
  exclusão feita no Android também não revoga (o jogador remove em Ajustes do iPhone > ID Apple).
- Sincroniza ao entrar, na abertura do app, ao fim de cada partida, em cada compra e
  ao mudar nome ou insígnia.
- **Regra de fusão:** ao entrar, se a nuvem tiver mais XP ela desce; senão, o aparelho sobe.
  Nunca se perde o maior progresso.
- A sessão se renova sozinha quando o token vence (401 → refresh → repete a chamada).
- **Trocar senha** (logado, pede a senha atual) e **esqueci minha senha** (manda link
  por e-mail) na tela de Conta. Conta que entrou **só com o Google** não tem senha: no lugar de
  "Trocar senha" aparece **Criar senha** (só a nova senha e a confirmação, mínimo 6), e depois
  ela entra também por e-mail e senha. Quem decide é o servidor (`account_has_password()`); sem
  resposta, vale "Trocar senha".
- Sem rede ou sem conta, o jogo roda inteiro offline.

Fica **só no aparelho**: tokens de sessão, preferência de trilha e o andamento da partida.
Fica **só no servidor**: a senha, no Auth do Supabase — o app nunca a guarda.

---

## Especificação técnica

Esta seção é o **padrão do projeto**. Todo código novo segue o que está aqui; toda melhoria que
mude algo daqui atualiza esta seção no mesmo commit. Detalhes de build e assinatura em
[docs/BUILD.md](docs/BUILD.md); identidade visual em [docs/DESIGN_SYSTEM.md](docs/DESIGN_SYSTEM.md)
e no design system do Claude Design ([Naval Battle Command HUD](https://claude.ai/artifact/LCZELzjB8RFDv2pdGo7HNg)).

### Governança da stack

- **Camada nova na stack só entra com aprovação do John.** Biblioteca, serviço externo, plugin de
  build, linguagem, banco, provedor (push, analytics, pagamento…) ou mudança de versão maior: propor
  com motivo, custo (APK, acoplamento, conta paga) e alternativa sem a dependência. Aprovado, entra
  na tabela abaixo e no [HISTORY.md](HISTORY.md) com a data e o porquê. Sem aprovação, não entra.
- Atualização de versão menor/patch de algo que já está na stack não precisa de aprovação, mas passa
  pelo catálogo `gradle/libs.versions.toml` e pelo CHANGELOG.
- **Não suba o AGP para 9.x**: o plugin `com.android.application` deixa de ser compatível com
  `org.jetbrains.kotlin.multiplatform` (já quebrou o projeto uma vez).

### Stack

| Camada | Escolha | Versão / onde |
|---|---|---|
| Linguagem | Kotlin Multiplatform | 2.3.21 (`gradle/libs.versions.toml`); `-Xexpect-actual-classes` ligado (expect/actual de classe segue Beta) |
| UI | Compose Multiplatform (runtime, foundation, material3, resources) | 1.10.3 (material3 1.9.0); coordenadas explícitas no catálogo, sem os atalhos `compose.*` obsoletos. 1.10.3 é o último que ainda publica `iosX64`; do 1.11 em diante some o simulador Intel |
| Build | Gradle + Android Gradle Plugin | 8.14.3 / AGP 8.13.2 (nada de AGP 9.x: quebra o plugin KMP) |
| Android | compileSdk / targetSdk 36, minSdk 26, JVM target 17, activity-compose 1.10.1 | catálogo + `composeApp/build.gradle.kts` |
| iOS | framework KMP + projeto Xcode (`iosApp/`), testes e compilação sem assinatura no CI (`ios.yml`, não publica nada) e envio ao TestFlight / App Store Connect por `xcodebuild` com assinatura em nuvem (`ios-release.yml`, sem fastlane) | Xcode do runner `macos` (SDK do iOS 26+ para o envio) |
| Login Google (Android) | Credential Manager (`androidx.credentials` 1.3.0 + `googleid` 1.1.1) | aprovado em 0.11 |
| Atualização (Android) | Play In-App Update (`app-update-ktx` 2.1.0) | aprovado em 0.49 |
| Push (Android) | Firebase Cloud Messaging (`firebase-bom` 33.7.0, plugin `google-services` 4.4.2 só se houver `google-services.json`) | aprovado em 0.60 |
| Anúncio premiado (Android) | Google Mobile Ads (`play-services-ads` 25.5.0, traz a dependência transitiva `com.google.android.play:hsdp` 2.0.1) e consentimento UMP (`user-messaging-platform` 4.0.0), só anúncio premiado opcional; SDK e UMP só depois do primeiro toque; `AD_ID` declarada no manifesto (#40). A 25.5.0 tira a API obsoleta de edge-to-edge (`LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`) que a Play apontava na 25.2.0 | aprovado pelo John em 18/10 (#29) |
| Faixa etária (Android) | Play Age Signals API (`com.google.android.play:age-signals` 0.0.4, beta; `requestAgeSignalsAccess` + `checkAgeSignals`), só para escolher o tipo de anúncio; a idade não sai do aparelho | aprovado pelo John em 25/10 (#49) |
| Conquistas e placar (Android) | Play Games Services v2 (`com.google.android.gms:play-services-games-v2` 21.0.0): conquistas e placar da ranqueada, espelho do Supabase; só `androidMain`, inerte sem `pgsAppId` e `games-ids.xml` (docs/BUILD.md) | aprovado pelo John em 25/10 (#48) |
| Avaliação (Android) | Play In-App Review (`com.google.android.play:review-ktx` 2.0.2): pede a nota da Play dentro do jogo; só `androidMain`, usa o mesmo `core-common` do App Update | aprovado pelo John em 25/10 (#45) |
| Compras (Android) | Google Play Billing (`com.android.billingclient:billing` 9.1.0): lista produtos, abre a folha de compra e lê o que já foi comprado. O crédito é decidido no servidor | aprovado pelo John em 17/10 (#15) |
| Publicação | Gradle Play Publisher 3.13.0 (faixa Alpha do teste fechado) | aprovado em 0.16 |
| Back-end | Supabase: Auth, Postgres com RLS, RPCs `security definer`, `pg_net`, Edge Functions `push`, `push-check`, `dobroes-verify`, `dobroes-verify-ios`, `apple-iap-notifications`, `ads-reward` e `apple-revoke` (Deno) | `supabase/` |
| Site | HTML estático no GitHub Pages | `site/`, `pages.yml` |
| Testes | `kotlin.test` em `composeApp/src/commonTest` (JVM e simulador iOS) | aprovado em 10/10/2026 |
| QA iOS (CI) | Maestro 1.41.0 (CLI, só no job `ios-qa.yml`; não entra no app nem no build da loja) roda `tools/ios-qa/` no simulador do runner `macos-15`; aprovado pelo John em 18/11 (#116) | dependência só de CI, sem segredo |
| QA iOS: ensaio de revisão (#118) | `ios-qa.yml -f modo=ensaio-revisao`: simulador de iPad, teste de UI `iosApp/iosAppShots/ReviewRehearsalUITests.swift` (mesmo alvo `iosAppShots`, XCUITest já existente), toca os botões de compra e varre o texto das telas; `tools/ios-binary-scan.py` (`strings` do macOS) varre o binário em `ios.yml` e `ios-release.yml`; portão `IOS_REVIEW_GATE` no `ios-release.yml`; ver skill `apple-review` | sem dependência nova |
| CI | GitHub Actions: `android.yml` (trava de release + testes + APK + `.aab` + Play), `ios.yml` (testes no simulador + compilação do framework e do app, sem publicar), `ios-qa.yml` (manual: roteiro de toques no simulador, #116), `pages.yml` | JDK 21 Temurin |

**A regra das dependências é não ter.** Fora o que está na tabela, nada: sem biblioteca de imagem,
de fonte, de rede, de serialização ou de injeção. Rede é `HttpURLConnection` + `org.json`
(Android) e `NSURLSession` (iOS); arte é Canvas; fonte é do sistema; persistência é
`SharedPreferences`/`NSUserDefaults` atrás de `Prefs`.

### Estrutura

```
composeApp/src/
  commonMain/kotlin/br/com/navalbattle/
    App.kt          AppState: estado global, roteador de telas, conta, online, presença, push
    game/           motor: Board, Match, AI, Profile/carreira, habilidades, modos; NameFilter e PlayerSafety (#58)
    design/         Theme.kt (tokens Naval/NavalType), Fonts.kt (Roboto e Roboto Mono embarcadas), Paint, FleetLine, *Art.kt (arte vetorial)
    i18n/           Strings.kt: cada chave com pt-BR, en e es na mesma linha
    ui/             telas (*Screen.kt), popups e Components.kt (componentes compartilhados)
    data/           Cloud.kt (contrato), OnlineLink, LanLink, Prefs, push, lembrete, versões
    composeResources/files/   áudio lido pelos dois lados via Res.readBytes; files/licenses/ = licenças das fontes
    composeResources/font/    Roboto 400/700/800/900 e Roboto Mono 400/500/700 (TTF estáticos, `Res.font.*`, lidas em
                              design/Fonts.kt, mesmas nas duas plataformas). Fonte nova: só OFL ou Apache, TTF estático,
                              e conta no teto de 1 MB somando todas (hoje ~0,38 MB: só Latin, sem emoji nem CJK)
  androidMain/      MainActivity, manifesto, res/raw, e os actual Android
  iosMain/          os actual iOS
iosApp/             projeto Xcode (Info.plist com a versão)
supabase/*.sql      fonte da verdade do banco, um arquivo por domínio
supabase/functions/push/   Edge Function que envia FCM
supabase/functions/push-check/     Edge Function: conferência de instalação (validate_only, sem entrega)
supabase/functions/dobroes-verify/ Edge Function: confere a compra na Play e manda o crédito ao banco
supabase/functions/ads-reward/     Edge Function: callback SSV do AdMob (assinatura do Google, sem JWT)
supabase/functions/dobroes-verify-ios/      Edge Function: confere a compra do iPhone na App Store Server API e credita (#65)
supabase/functions/apple-iap-notifications/ Edge Function: reembolso/revogação do iPhone (notificações V2, sem JWT, #65)
supabase/functions/_shared/                 lógica pura das duas Edges do iPhone (appstore.ts, coberta por `deno test`)
supabase/functions/apple-revoke/   Edge Function: revoga o token do Entrar com a Apple na exclusão de conta (#13, ES256 por WebCrypto)
site/               landing page, página de beta tester e redirecionador de download (baixar.html)
docs/               BUILD, DESIGN_SYSTEM, QA_TEST_PLAN
.claude/skills/     processos repetíveis (ciclo de desenvolvimento, release, QA, …)
```

### Contratos de plataforma (`expect/actual`)

| Contrato | Para quê | Android | iOS |
|---|---|---|---|
| `SoundPlayer`, `MusicPlayer` | efeitos e trilha | `SoundPool`, `MediaPlayer` | `AVAudioPlayer` |
| `Prefs` | chave-valor local | `SharedPreferences` | `NSUserDefaults` |
| `CloudApi` | REST do Supabase | `HttpURLConnection` + `org.json` | `NSURLSession` |
| `GoogleAuth` | login com Google | Credential Manager | fluxo OAuth com PKCE |
| `AppleAuth` + `AppleSignInButton` | Entrar com a Apple (#13): `signIn()` devolve `AppleAuthResult` (token, nonce cru, código, nome); nunca lança | `supported = false`, botão vazio | `AuthenticationServices` (`ASAuthorizationController`), nonce sha256 hex; botão `ASAuthorizationAppleIDButton` via `UIKitView`; entitlement `iosApp.entitlements` |
| `LanLink` | rede local | `NsdManager` + sockets | `NetService` |
| `PushMessaging` | token de push | Firebase Messaging | token do APNs: o Kotlin pede o registro e o `AppDelegate` devolve o token via `PushBridge` (#14) |
| `platformGatedText(PlatformGatedKey)` | texto que cita Google Play, beta ou teste fechado (#118): a Apple lê o binário inteiro (2.3.10), então nenhuma string do `commonMain` pode ter esses termos (`BinaryTextTest` lê `tools/ios-forbidden-terms.txt`) | os textos nos três idiomas (`androidMain`) | vazio; quem usa só mostra o texto se ele existe (medalha de testador some) |
| `StoreBilling` | compra de dobrões pela Play | Google Play Billing (`available = true`) | `available = false`: sem pacotes; no iPhone a aba Dobrões fica oculta (#118) |
| `RewardedAds` | anúncio premiado opcional (#29) | AdMob + UMP, só depois do toque; recebe o `AdAudience` da faixa (`setAgeRestrictedTreatment` UNSPECIFIED/CHILD/TEEN, `npa`, classificação máxima; as marcas TFUA/TFCD são obsoletas e não se usam; a do UMP deriva do tratamento) (`supported = true`) | vazio (`supported = false`) |
| `AgeSignals` | faixa etária da loja (#49): `read()` devolve `AgeBand`, nunca lança | Play Age Signals; `-PageFake` troca pelo `FakeAgeSignalsManager` no debug | sem leitura (`supported = false`, `UNKNOWN`) |
| `GameServices` | conquistas e placar do Play Games (#48): `start`, `unlock`, `increment`, `setSteps`, `submitRanked`, `showAchievements`; nunca lança; a regra de quando desbloquear é `game/Achievements` | Play Games Services v2; só liga com `supported` (app_id e IDs preenchidos) | `supported = false`, sem chamada |
| `StoreReview` | pedido de avaliação da loja (#45, #136): `request(onDone)` nunca lança; a regra de quando pedir é `game/ReviewPrompt` | Play In-App Review; `-PreviewFake=true` troca pelo `FakeReviewManager` no debug | `SKStoreReviewController.requestReviewInScene`; `supported` só com o recibo de produção (`receipt`), dormente no TestFlight e no simulador |
| `isTestLabDevice` | aparelho dos testes automáticos do Google | `Settings.System` `firebase.test.lab` | sempre falso |
| `DailyReminder` | lembrete diário local | `AlarmManager` | `UNUserNotificationCenter` |
| `openStoreListing`, `shareStoreListing` | loja e compartilhar | Play Store | página `#ios` do site |
| `shareText` | seletor de compartilhamento com texto (convite, #44) | `ACTION_SEND` | `UIActivityViewController` |
| `SystemBackHandler` | voltar do sistema | `BackHandler` | nada |
| `nowMillis` | relógio | `System.currentTimeMillis` | `NSDate` |

Lógica e interface vivem **só** em `commonMain`. Código de plataforma que vaza para lá é dívida
imediata. Booleanos vindos do servidor no iOS são lidos com `(x as? Boolean) ?: padrão`.

### Estado e efeitos

- `AppState` (em `App.kt`) é o roteador e guarda tela, partida, conta e o estado online.
- `Profile` grava a cada mudança; `Match` vive e morre com a partida.
- Estado observável com `mutableStateOf` dentro das classes de domínio; sem ViewModel, sem
  camada de eventos.
- Efeitos (som, rede, temporizadores, polling) em `LaunchedEffect` com chaves que dizem quando
  rodar de novo; nunca dentro da composição. Voltar do segundo plano é `AppForeground.active`.

### Padrões de código

- Código e identificadores em inglês; **comentários e textos de tela em português**.
- Comentário explica o **porquê**, nunca repete o código.
- Nenhum texto de tela no código: chave em `i18n/Strings.kt` com as três línguas, usada com `t(K.X)`.
- Nenhuma cor, tamanho ou fonte solta numa tela: tokens `Naval`/`NavalType` e componentes de
  `ui/Components.kt` (ver o design system). Componente novo nasce compartilhado.
- Desenho é `private fun DrawScope.drawAlgo(...)` em coordenadas do próprio viewBox.
- **Desenho animado não aloca por quadro**: `Brush`/shader, `Random` e listas fixas nunca são criados
  dentro do desenho que roda a cada quadro — degradê vai para `drawWithCache` (por tamanho) e é
  transladado, alfa variável vai no `alpha` da pintura. A parte estática fica numa camada separada
  da animada (`drawWithCache` ou `graphicsLayer()` próprio); rotação/translação contínua é
  propriedade do `graphicsLayer`, não redesenho (ex.: `BoardView`, `SeaFormation` do menu).
- Nada de `TODO` órfão: vira item do Roadmap ou vira código.

### Back-end (Supabase)

- Cada domínio tem seu arquivo em `supabase/` (`schema`, `online`, `presence`, `push`, `economy`,
  `season`, `daily`, `feedback`, `releases`, `account`…). **O arquivo do repositório é a fonte da
  verdade**: mudança no banco é feita no arquivo e aplicada como migração com o mesmo conteúdo.
- Regras de jogo que valem ponto, moeda ou milha rodam no servidor, em RPC `security definer`
  com `set search_path = public`; o app só pede. RLS ligado em toda tabela.
- Mudança de regra sensível é testada no próprio banco antes de anunciar: um bloco `do $$ … $$`
  que monta o cenário, chama a RPC como cada usuário (`request.jwt.claims`) e termina com
  `raise exception` para desfazer tudo.
- Função só para quem está logado: `revoke all on function ... from public, anon;` + `grant execute ... to
  authenticated`. O `from public` sozinho não tira o `anon` (privilégio padrão do Supabase no schema
  `public`); revoke vem logo após cada `create`, pois `drop` + `create` devolve o grant (#52).
- Números ajustáveis ficam em `app_config` e são lidos com `config_int(chave, padrão)`.
- Contas `is_test` (testes automáticos da revisão do Google, `supabase/test_accounts.sql`) ficam fora
  de ranking, recompensa de temporada e partida rápida com jogador real; a marca só vem do servidor
  (`report_device_check`), e o cliente não consegue mudá-la (gatilho em `profiles`). Com
  `app_config.allowlist_enforced = 'true'` (produção desde 0.34.5, #35), `is_test` = conta com e-mail
  de robô da Google (`nome.00000@gmail.com`, `is_robot_account`) ou com `firebase.test.lab`; conta QA
  (`allowed_players.source = 'qa'`) fica fora da rotina. A lista de testadores (`allowed_players`
  play/manual) não decide `is_test` nem dá brinde: `beta_eligible()` (Prêmio Beta, vitrine beta,
  Prêmio legado) = conta `'qa'` ou e-mail de `app_config.beta_gift_emails` (só no banco). A lista é carregada direto no banco, fora do repositório (skill
  `beta-testers`).
- Contas internas (`supabase/internal_accounts.sql`, #96): `profiles.is_internal` e o predicado único
  `is_internal_account(id)` = `is_internal` OU conta QA (`allowed_players` 'qa') servem **só para medição e
  relatório**. **Nenhuma regra de jogo, RLS, brinde, ranking ou preço lê `is_internal` ou
  `is_internal_account`**: para tirar alguém do jogo real, o caminho continua sendo `is_test`. A marca vem
  da chave `app_config.internal_accounts` (user_id ou e-mail de login, vazia no repositório, preenchida só no
  banco), só soma (`refresh_internal` no gatilho de perfil novo, `refresh_all_internal(false|true)` na
  passada) e o cliente não consegue mudá-la (gatilho `profiles_guard_is_internal`). As medições
  (`docs/medicao-semanal.sql`) excluem `is_test OR is_internal_account(id)`. A view privada
  `dobroes_purchases_com_origem` (só `service_role`, sem e-mail, token nem `order_id`) mostra cada compra com
  `interna`/`teste` e `valor_brl` de `dobroes_products.price_cents`, a fonte única do preço de tabela.
  Ensaio: `supabase/tests/internal_accounts_ensaio.sql`.
- Aviso de lançamento (`supabase/launch_notice.sql`, #36): interruptor `app_config.launch_notice_enabled`
  (nasce `'false'`), tabela `launch_notice_seen` (RLS sem política), `launch_was_beta_tester(uuid)`
  (privada; não usa `beta_eligible()`), RPCs `launch_notice_status(p_platform)` (anon e authenticated;
  `enabled = false` para `ios`) e `launch_notice_ack()` (authenticated). Só Android: o app no iOS nem
  consulta. Lógica pura em `game/LaunchNotice.kt`, marca local em `Prefs` (`launch_notice_seen_<id>` ou
  `_guest`), popup em `ui/LaunchNoticePopup.kt`. Ensaio: `supabase/tests/launch_notice_ensaio.sql`.
- Partida por turnos com amigo via link (`supabase/async.sql`, #140; entrega 1 na 0.48.9, desligada): tabelas próprias
  `async_matches`, `async_fleets`, `async_shots` e `async_tries`, separadas de `online_matches` (o app antigo lê essa
  tabela direto). Tudo por RPC (`async_create`, `async_preview`, `async_join`, `async_fire`, `async_state`, `async_list`,
  `async_resign`, `async_cancel`, `async_reveal`); o cliente só lê as próprias partidas e tiros, e **`async_fleets` não
  tem política nem grant**: a frota do adversário só desce em `async_reveal`, depois do fim. O servidor valida a frota
  (mesma regra do `Board.canPlace`) e resolve o tiro com a regra do `Match.act` (acertou joga de novo, errou passa a vez;
  quem entra atira primeiro; 72 h por jogada). Interruptor `app_config.async_enabled` (`'false'` | `'test'` só QA |
  `'true'`) barra criar, ver e entrar; partida em andamento termina. Abaixo de `async_min_version` a RPC devolve
  `update_required`. Casual: nenhuma função chama `dobroes_apply`, Elo, diário ou semanal. Expiração sem pg_cron: as RPCs
  vencem o prazo ao abrir (`async_expire_row`); `async_expire_due()` e `purge_async()` (30 dias) são da rodada diária.
  Regras puras em `game/AsyncRules.kt` (`AsyncLink` só aceita `https://johncoelho.github.io/naval-battle/j/?c=` e
  `navalbattle://j?c=`); paridade com o `Match` em `AsyncRulesTest` e com o SQL em `AsyncParityTest` (JVM). Ensaio:
  `supabase/tests/async_ensaio.sql`.
  **Entrega 2 (0.49.0): links e telas.** O app pergunta a liberação em `async_status(p_app_version)` (não grava nada;
  ensaio `async_status_ensaio.sql`) e, sem ela, esconde botão, lista e selo. Cliente: `AsyncPlay` (estado e RPCs, na
  raiz do pacote) + `AsyncCodec` (`data/AsyncApi.kt`, leitura das linhas e da data do Postgres) sobre
  `CloudApi.rpcRows` (chamada genérica de RPC que devolve linhas; o mesmo código lê nos dois aparelhos) e telas em
  `ui/AsyncScreens.kt` (o posicionamento é o `PlacementScreen` com `AsyncPlacementHooks`; a batalha usa dois `Board`
  montados por `async_state`, sem tocar no `Match`). **Links:** `https://johncoelho.github.io/naval-battle/j/?c=CODIGO8`
  (App Link `autoVerify` no Android; no iPhone o Universal Link `applinks:johncoelho.github.io`, desde a 0.49.3) e a reserva
  `navalbattle://j?c=`; os dois caem em `DeepLinkInbox` (`MainActivity` e `iOSApp.swift`). A página `site/j/` é a
  reserva (intent:// no Android, "Abrir no app" no iPhone, lojas). **Os arquivos de verificação moram no repo de
  usuário `johncoelho/johncoelho.github.io`** (`.nojekyll`, `.well-known/assetlinks.json` com a chave de assinatura do
  app da Play e a de depuração do `-PqaSign`, `.well-known/apple-app-site-association` com
  `G25AHMZJ7Y.br.com.navalbattle` e `/naval-battle/j/*`), não há cópia aqui. **Cuidados fixos:** nunca pôr domínio
  próprio (CNAME) em nenhum dos dois repos sem migrar os links (o 301 quebra a verificação); nenhum redirecionamento em
  `/.well-known/` nem em `/naval-battle/j/`; a entitlement de Associated Domains (no
  `iosApp.entitlements` e no `REQUIRED_ENTITLEMENTS` do `ios-release`, desde a 0.49.3) depende da capacidade ligada no
  App ID `br.com.navalbattle`; sem ela o export assinado falha.
  **Entrega 3 (0.49.1): avisos e rodada diária.** As RPCs avisam pela fila de sempre (`async_notify` →
  `async_queue_push` → `push_outbox` + Edge `push`), em português: `async_joined` (quem criou: o amigo aceitou),
  `async_turn` (a vez passou; teto de 1 a cada `async_push_gap_minutes` = 30 por partida e destinatário, em
  `host_push_at`/`guest_push_at`), `async_finished` (quem perdeu a frota ou venceu por desistência), `async_expired`
  (quem esperava, ou quem criou o convite) e `async_reminder` (quem tem a vez, faltando menos de `async_remind_hours` =
  24; só pela rodada diária, uma vez por prazo). A linha leva `user_id` **e** `min_version` = `async_min_version`
  (0.49.1): a Edge lê os aparelhos da conta em `push_user_tokens` (mesma regra de versão do segmentado), então um
  aparelho antigo da mesma conta não recebe aviso que não sabe abrir. No app, `screenForPushKind` leva os cinco
  (`asyncPushKinds`) à lista, menos no meio do posicionamento ou da batalha por turnos (`asyncPushOpensList`); com o
  app aberto o aviso relê a lista e a batalha. A rodada diária da esteira (passo 0) roda `async_expire_due()` (vence,
  avisa e manda o lembrete) e `purge_async()`. Ensaio: `supabase/tests/async_push_ensaio.sql`.
- Push: gatilhos gravam em `push_outbox` (apagada aos 30 dias, enviada ou não, por `purge_push_outbox()` na rodada diária, #185), `pg_net` chama a Edge Function `push`, que envia via
  FCM v1 (segredo `FCM_SERVICE_ACCOUNT` só nos secrets do Supabase) para Android e direto ao APNs
  (`api.push.apple.com`, JWT ES256 com os segredos Apple) para iPhone; 410 e `BadDeviceToken` marcam o token.
  Aviso segmentado (#117, `supabase/push_segment.sql`): `push_outbox.min_version`, `max_version_excl` e `platform`
  (nulos = todos); a Edge lê os tokens de `push_segment_tokens`, que usa a maior versão da conta em `device_checks`
  na plataforma do token (`app_version_at_least`). Versão desconhecida fica fora de `min_version` e entra em
  `max_version_excl`; contas robô/Test Lab nunca recebem. Aviso de uma conta com versão mínima (#140, `user_id` e
  `min_version` preenchidos): a Edge lê `push_user_tokens(conta, min)` (`supabase/async.sql`). Envio manual: `push_broadcast(título, texto, kind, min, max_excl, plataforma)`.
- Conferência de instalação (`supabase/push_check.sql`, #26): `push_check_run()` chama a Edge
  `push-check`, que pede ao FCM uma validação sem entrega (`validate_only`) para cada aparelho e grava
  `check_status`; pula os já `unregistered` e confere em lotes de 10. Relatório só da lista da Play:
  `testers_install_report()`.
- Conferência diária (`supabase/push_check_daily.sql`, 0.33.2): `push_check_daily()` foi criada, mas
  **ainda não roda sozinha**: falta o John incluir o passo 0 (`select public.push_check_daily();`) na
  skill `esteira` (a edição foi negada; ver HISTORY). Quando entrar, é uma conferência por dia, sem
  pg_cron, em duas fases (a rodada do dia dispara; a seguinte devolve o resumo, sem e-mail). A Edge
  `push` marca `unregistered` em vez de apagar (404/UNREGISTERED) e pula esses tokens;
  `register_push_token` zera a marca quando o aparelho volta.
- Compras de dobrões (`supabase/dobroes.sql`, #15): o aparelho compra na Play; a Edge
  `dobroes-verify` confere o token na API da Play com a conta de serviço do secret
  `PLAY_BILLING_SERVICE_ACCOUNT`. Estado real: o John concedeu ao `play-publisher-ci`
  (17/10 17:57) as permissões financeiras; trocar por conta de serviço própria só para billing
  é o recomendado e aguarda decisão do John. O secret
  `PLAY_BILLING_SERVICE_ACCOUNT` ainda não foi cadastrado (nenhum segredo no repositório).
  Padrão de log das Edges de compra (#27): falha vira uma linha JSON `console.error` com evento e
  etapa, sem segredo, token, corpo de resposta nem `err.message`; o motivo é fixo ou o status HTTP.
  A Edge chama `apply_dobroes_purchase` (só `service_role`), que credita uma vez por token e
  consome a compra quando deve. Conta com carteira (#34): o servidor já creditou, e o aparelho só
  avisa "+N" pelo que `dobroes_pending()` devolve e confirma com `dobroes_ack` (`game/PendingCredits`
  evita aviso repetido). Conta sem carteira (apps até 0.34.8): o aparelho soma, como antes.
  Desde 0.33.3 (#28): o Prêmio Beta é a RPC `claim_premio_beta()` (token `premio:<uid>:<dia>`,
  unique por conta e dia); a compra da vitrine manda `origem = "vitrine"` à Edge; sem origem é o
  caminho legado do Prêmio pela Play (apps 0.33.0 a 0.33.2). `dobroes_gate_licenca()` lista os
  testadores sem o 0.33.3, antes de tirar alguém da lista de teste de licença.
- Saldo de dobrões (`supabase/dobroes_saldo.sql`, #34): a **carteira abre por conta** (`dobroes_open`,
  uma vez; `dobroes_open_all()` só administrador, antes da venda aberta). Conta sem carteira = legado,
  igual ao app antigo. Com carteira, `profiles.credits` só muda por RPC `security definer` via
  `dobroes_apply` (sob o advisory lock `dobroes:<uid>`, razão `dobroes_ledger` com
  `unique (user_id, reason, ref)`, saldo negativo desfaz tudo com `dobroes_insufficient`), e o gatilho
  `profiles_guard_credits` **ignora** (não falha) `credits`, `owned` e `fleets` gravados pelo cliente. Entradas
  usam `dobroes_credit_if_wallet` (check-in, desafio, fim de temporada, feedback, passe) ou o gatilho de
  `dobroes_purchases` (compra, Prêmio, anúncio); `award_online_match` paga partida online (a IA paga 0; teto diário `dobroes_online_daily_cap` = 500, decisão do John).
  Saídas: `join_season`, `buy_miles`, `dobroes_buy` (preços em `store_items`; o cartucho leva `p_request`, id de idempotência do aparelho). Tabelas novas só com `grant select`. Ordem de locks:
  `season_pass:`/`daily:` antes de `dobroes:`. App: o saldo só muda por `Profile.setServerBalance`
  (valor devolvido pelo servidor); compra pede rede, sem débito otimista; convidado mantém carteira local
  só para cosméticos. Ensaio: `supabase/tests/dobroes_saldo_ensaio.sql`.
- Anúncio premiado (`supabase/ads.sql`, #29): `ads_status`, `ad_reward_start` (vale de 15 min com o
  valor decidido no servidor), `ad_reward_status` e `apply_ad_reward` (só `service_role`, chamada pela
  Edge `ads-reward`). A Edge tem `verify_jwt` desligado de propósito: quem chama é o Google, e a
  segurança é a assinatura ECDSA sobre a query crua. Dobrões pelo mesmo `dobroes_pending`
  (`kind = 'ad'`); milha direto no perfil, até `miles_cap`. Interruptor `ads_enabled` (nasce
  `'false'`; `'true'` liga para todos com o gate `ads_min_app_version`, e conta `is_test` fora do QA, os robôs da Play, fica sem anúncio, #40); números em `app_config` (`ads_*`); `ads_test_emails` só no banco e **vazia por padrão** (04/11): a conta de teste vem de `profiles.is_test`, não de e-mail.
- Compra de dobrões no iPhone, app (#65, fatia 2, 0.46.0): ponte Swift `iosApp/iosApp/StoreKitBridge.swift` (`StoreKitDriver`, StoreKit 2: produtos, `purchase` com `appAccountToken` = id da conta, `Transaction.updates`/`unfinished`, `finish`) no padrão do `PushBridge`: o Kotlin declara `StoreKitNative` em `iosMain`, o `AppDelegate` registra `StoreKitBridge.shared.native` e o Swift responde por `onItem`/`onDone` (método, não lambda). O fluxo é do `commonMain` (`StoreKitFlow`, `verifyThenSettle`): o servidor (`dobroes-verify-ios`) credita e só com `finish = true` o app chama `transaction.finish()`. A aba e a vitrine do iPhone só aparecem com `dobroes_store_status().real_ios_enabled` (`supabase/dobroes_ios_status.sql`) E a ponte registrada; vitrine beta e aviso de cobrança da Play são só do Android. Arquivo Swift novo exige entrada manual no `project.pbxproj`.
- Revisão da Apple, em definitivo (#118, 0.47.1): (1) o Passe de Temporada é "Entrar com N dobrões" e todo toque termina em `SeasonResult` (`game/SeasonJoin.kt`: `NoFunds`, `Offline`, `Failed`, `Joined`) mostrado por `SeasonResultPopup`, fora da coluna rolável; regra para todo CTA de compra: termina em folha da loja, popup ou mensagem fixa visível, nunca retorno mudo. (2) Textos que citam Google Play, Android, beta ou teste fechado ficam em `platformGatedText` (`androidMain`; vazio no `iosMain`) e `BinaryTextTest` (JVM) exige que nenhuma chave `K`, em nenhum idioma e sem exceção, case `tools/ios-forbidden-terms.txt`; texto livre do servidor (medalha, prêmio) é filtrado no cliente por plataforma. (3) Varredura do binário e ensaio de revisão no iPad antes de todo envio (`apple-review`): ensaio vermelho = não enviar.
- Compra de dobrões no iPhone, ajustes (#122, 0.47.0): sem catálogo nem preço de reserva (o preço é sempre `Product.displayPrice`); `testTag("pack_<id>")` nos cartões; lista StoreKit vazia mostra "indisponível" e "Tentar de novo" (`tentarDeNovoLista`, só iPhone); sem "Restaurar compras" (consumível). QA iOS das capturas: alvo de UI `iosAppShots` em `iosApp.xcodeproj` (esquema `iosApp-Shots`, plano `iosApp-Shots.xctestplan` com `tools/ios-qa/NavalIAP.storekit`), `XCUIApplication()` sem bundle id e portão de preço da Apple: 4 pacotes com preço do StoreKit (o `.storekit` do plano não é aplicado pelo `xcodebuild`, ensaio 11); fora do esquema `iosApp` e do archive.
- Revisão da Apple (#65, Plano B, `supabase/dobroes_ios_review.sql`): `dobroes_store_status().real_ios_enabled` = flag `real_billing_ios_enabled` OU (`beta_eligible` E `beta_store_on()`). A conta de demonstração da revisão precisa ser `beta_eligible` (`allowed_players.source = 'qa'` ou e-mail em `beta_gift_emails`); o servidor só credita Sandbox para ela. O público só vê a aba com a flag global, que segue desligada até o OK do John.
- Compra de dobrões no iPhone (`supabase/dobroes_ios.sql`, #65, fatia 1: servidor; tudo **desligado**): Edge
  `dobroes-verify-ios` (`verify_jwt` ligado; entrada `{ product_id, signed_transaction }`) lê só o `transactionId` do JWS,
  reconsulta a App Store Server API (Get Transaction Info, JWT ES256 por WebCrypto, Production e, no 404, Sandbox) e confere
  bundle `br.com.navalbattle`, produto, consumível, sem `revocationDate` e `appAccountToken` = usuário. A cadeia x5c do JWS
  **não** é validada (a verdade é a chamada autenticada; HISTORY). Chama `apply_dobroes_purchase_ios` (só `service_role`;
  PK `ios:<transactionId>`, mesmo gatilho do razão do Android) e devolve `{ status, doubloons, finish }`: o app só chama
  `transaction.finish()` com `finish = true` (`credited`, `already`, `sandbox_refused`, `not_purchased`). Production credita
  com `real_billing_ios_enabled = 'true'` (ou testador com `beta_store_enabled`); Sandbox **nunca** credita conta real
  (só `beta_eligible` + vitrine beta, `kind = 'test'`). Edge `apple-iap-notifications` (`verify_jwt` desligado, como a
  `ads-reward`): `REFUND`/`REVOKE` reconsultam a API e só agem com `revocationDate`; `apply_dobroes_refund_ios` debita até
  zerar o saldo (nunca negativo) e guarda a diferença em `dobroes_refund_shortfall`. Colunas novas em `dobroes_purchases`:
  `store`, `environment`, `refunded_at`. Secrets (só nomes): `APPLE_IAP_KEY_ID`, `APPLE_IAP_ISSUER_ID`, `APPLE_IAP_KEY_P8`;
  faltando, 503 sem gravar. Lógica pura em `supabase/functions/_shared/appstore.ts` (`deno test
  supabase/functions/_shared/appstore_test.ts`). Ensaio: `supabase/tests/dobroes_ios_ensaio.sql`. Revisão da Apple (2.1):
  a conta de demonstração precisa ser `beta_eligible`.
- Presente de boas-vindas (`supabase/welcome.sql`, #43): `claim_welcome_gift()` devolve `ok | already |
  not_eligible | no_wallet`; paga por `dobroes_apply(uid, valor, 'welcome', 'welcome')` (o razão é a trava de uma vez só,
  fora do teto `dobroes_online_daily_cap`), soma milhas até `miles_cap`, grava `welcome_gifts` (RLS, só leitura da própria
  linha). Números em `app_config` (`welcome_gift_*`, `welcome_gift_since` = data da migração); `welcome_gift_reset(uuid)`
  só administrador e só conta QA. Ordem de locks: `welcome:<uid>`, `dobroes:<uid>`, linha do perfil. Ensaio:
  `supabase/tests/welcome_ensaio.sql`. App: `game/GuidedMatch.kt` (passos puros), `AppState.claimWelcomeGift` via
  `runWelcomeClaim` (o aparelho nunca credita), `Cloud.claimWelcomeGift`.
- Convite de amigo (`supabase/referral.sql`, #44): `referral_my_code()`, `referral_redeem(code)`, `referral_settle(match)`,
  `referral_status()` e `referral_ack()`; paga por `dobroes_apply(uid, valor, 'referral', ref)` (`ref` = `'invitee'` para o
  convidado e o id do convidado para quem convidou), fora do teto `dobroes_online_daily_cap`. Locks: `referral:<uid>` (dois
  uuids em ordem crescente) antes de `dobroes:<uid>`. Tabelas `referral_codes`, `referrals`, `referral_tries` (RLS, só
  leitura do que é seu). Números em `app_config` (`referral_*`). Ensaio: `supabase/tests/referral_ensaio.sql`. App:
  `game/Referral.kt`, `AppState.redeemReferral/loadReferralStatus` e o `referral_settle` em `flushOnlineAwards`.
- Registro diário de atividade (`supabase/behavior.sql`, #97): `activity_days(user_id, day)`, uma linha por conta por dia, gravada pela `touch_presence` na primeira batida do dia (Brasília) por `log_activity_day`, em melhor esforço. **Tem `user_id`**: RLS sem política, `revoke all` de anon e authenticated, só service_role lê; retenção de 90 dias por `purge_activity()` na rodada diária; cascata em `auth.users`. Grava todas as contas; as views privadas `behavior_ativos_diarios`, `behavior_ativos_semanais` e `behavior_retorno_semanal` (D1/D7/D30 por coorte) excluem `is_test` e contas internas na leitura e anulam célula com menos de 5 contas (`activity_min_cell`). Início da série em `app_config.activity_series_start`. Mede "abriu o app com conta e com rede" (IA conta; convidado não). Partidas contra bot (#105): `bot_matches` (`supabase/bots.sql`) também **tem `user_id`**: RLS sem política, só RPC (definer) e service_role, retenção de 90 dias por `purge_bots()` na rodada diária, cascata em `auth.users`; grava as contas elegíveis (conta de teste não joga contra bot) e a leitura exclui teste e internas; persona só para medição (padrão `[[:alnum:]_ .-]`, até 40). Inventário em `site/privacy.html` (linha própria nas 3 línguas desde 15/11, com nome fictício da persona, força sorteada e, com o 0.45.0, tiros, acertos, afundados, turnos e o que foi pago; termos em `site/terms.html`, seção "Adversário virtual e pontos"). Consulta: `docs/medicao-retorno.sql`. Ensaio: `supabase/tests/behavior_ensaio.sql`.
- Bandeira de nacionalidade (`supabase/country.sql`, #124, 0.48.6): `profiles.country_code` (nulo = sem bandeira, check de
  duas letras), lista fechada em `public.country_codes()` igual a `Countries.all` (o `CountryParityTest` confere), gatilho
  `profiles_country_filter` que **ignora sem erro** código fora da lista (mantém o anterior; no insert, o que a conta já tem,
  por causa do upsert com ON CONFLICT) e grava texto vazio como nulo ("Prefiro não mostrar"; o iPhone não manda nulo no
  JSON). Quem grava é só o dono (RLS de `profiles`). O app só manda o campo quando o jogador escolheu (`CountryChoice`), então
  o app antigo e o aparelho que nunca escolheu não apagam a bandeira da nuvem. `opponent_profile`, `leaderboard_overall` e
  `leaderboard_season` devolvem `country_code` no fim (drop + create; o app antigo lê por nome). Ensaio:
  `supabase/tests/country_ensaio.sql`.
- Funil de uso (`supabase/funnel.sql`, #137, 0.48.0): **contadores diários sem identificador de pessoa**. `funnel_counters(day, event,
  origin, platform, interno, n)` (sem `user_id`, hora, aparelho nem texto), vocabulário fechado em `funnel_catalog` (evento ou origem
  fora da lista é descartado em silêncio; **evento novo = migração do catálogo + entrada em `data/Funnel.kt` + linha no `FunnelTest`**).
  RPC `log_funnel_event(p_event, p_origin, p_platform)`, `security definer`, só `authenticated`; o servidor vê `auth.uid()` só no instante
  da chamada (para marcar `interno` quando a conta é `is_test` ou interna) e **não o guarda**; erro engolido, instrumentação nunca derruba
  o jogo. RLS sem política; só `service_role` lê e apaga; `purge_funnel()` (365 dias) na rodada diária. Views só `service_role`
  (`security_invoker`, semana de Brasília, `interno = false`, célula menor que `activity_min_cell` (5) anulada, sem linha de total):
  `funnel_eventos_semanais`, `funnel_convites_semanais` (lê `referrals`) e `funnel_salas_fim_semanais` (lê `online_matches`; retroativas, valem
  para todas as versões). Convidado e aparelho offline: o app não chama. App: `data/Funnel.kt` (`FunnelAction`, `Funnel.log`), `CloudApi.logFunnelEvent`
  e `AppState.logFunnel`. Ensaio: `supabase/tests/funnel_ensaio.sql`. Inventário na linha "Contadores de uso" de `site/privacy.html`. Limites conhecidos: a origem `hook` de `store_viewed` está **reservada** (sem emissor); `push_opened` só existe no Android; `first_match_end` conta também o abandono na fase de posicionamento e gasta a marca do aparelho; convidado (sem sessão) é descartado (evento perdido). No iPhone o botão "Compartilhar o jogo" dos Ajustes fica escondido enquanto não há link da loja (`StoreLink.available`, #166), então `invite_shared/settings_store` só vem do Android.
- Contadores anônimos da abertura (`supabase/funnel_open.sql`, #186, 0.49.5): **funcionam sem login**, na mesma `funnel_counters` e nas
  mesmas views. Eventos `first_open/app`, `welcome_guest` e `welcome_login` (origem `welcome`), `login_ok/{welcome,guest}` e
  `guest_first_match_done/{ai,local,lan}`, cada um **1 vez por instalação** (regra pura `OpenFunnel` em `data/Funnel.kt`; estado em
  `ProfileKeys.KEEP_INTS`; sem rede fica pendente e sai na próxima abertura ou fim de partida, contando no dia em que chega).
  RPC `log_funnel_open(p_event, p_origin, p_platform, p_interno, p_backlog)` para anon e authenticated, só esses pares, teto diário em
  `app_config.funnel_open_daily_cap` (500). Conta de teste não infla: aparelho do Test Lab não envia; `interno` = `p_interno` ou conta
  da sessão de teste/interna; no `login_ok` com conta de teste/interna o servidor move o que a instalação já contou (backlog
  `evento/origem@dia`, até 5, 30 dias) para interno, e o app grava `funnel_device_internal` para os envios seguintes saírem internos.
  Instalação de antes da 0.49.5 não envia nada. Leitura semanal em `funnel_eventos_semanais`:
  `first_open ≈ welcome_guest + welcome_login + saídas`. Ensaio: `supabase/tests/funnel_open_ensaio.sql`.
- Segurança entre jogadores (`supabase/safety.sql`, #58): `player_blocks`, `player_reports`, `name_terms`/`name_allow`, `name_resets`, `moderation_push_log` e
  `profiles.suspended_until`. Filtro de nome no servidor (`name_is_offensive`, que nunca dá erro: mantém o nome anterior, para o app antigo não perder a carreira);
  bloqueio nos dois sentidos dentro da política de leitura das salas, de `join_online_match`, `find_quick_offer`, `search_commander` e das políticas de convite e
  amizade; ranking só tira o suspenso. RPCs `set_username`, `block_player`, `unblock_player`, `my_blocks`, `report_player` (`ok|already|limit|self|invalid`),
  `my_name_reset`, `name_reset_ack`; moderação pelo SQL: `reports_pending()`, `review_report()` e `purge_moderation()` (12 meses, rodada diária). Troca automática do
  nome com 3 denunciantes distintos em 7 dias. A lista de termos existe em dois lugares de propósito (`safety.sql` e `game/NameFilter.kt`);
  `NameTermsParityTest` compara. Ensaio: `supabase/tests/safety_ensaio.sql`. App: `ui/PlayerSafetyPopup.kt`, `AppState.openPlayerActions/renameAccount`.
- Desafio da semana (`supabase/weekly.sql`, #47): `weekly_status()` e `claim_weekly()` (`ok | already | not_done | no_wallet |
  not_eligible`); a missão é `weekly_mission(segunda)` (rodízio fixo `ONLINE_PLAY_5`, `CHECKIN_5`, `RANKED_WIN_3`) e o progresso é
  contado só no servidor (`weekly_progress_of`, interna). Paga por `dobroes_apply(uid, valor, 'weekly', <segunda>)`, fora do teto
  `dobroes_online_daily_cap`. Locks `weekly:<uid>` antes de `dobroes:<uid>` antes do perfil. Tabela `weekly_claims` (RLS, só leitura
  do que é seu). Números em `app_config` (`weekly_*`). Ensaio: `supabase/tests/weekly_ensaio.sql`. App: `game/WeeklyChallenge.kt`,
  `AppState.weekly/loadWeekly/claimWeekly` (lido junto com o diário).
- Chave anônima é pública (protegida por RLS); `service_role` nunca entra no repositório.

### Versão, release e entrega

- Todo commit enviado à `main` publica: o CI gera APK, `.aab` (faixa Alpha da Play), framework
  (o iPhone vai pelo TestFlight, `ios-release.yml`). Por isso **todo push sobe `versionCode`/`versionName`** e o
  `CFBundleShortVersionString` do iOS, e atualiza as notas da Play
  (`composeApp/src/main/play/release-notes/pt-BR/default.txt`, ≤ 500 caracteres, sem acento).
- Cada versão ganha uma linha em `app_releases` (notas em pt/en/es) para a janela "Versão nova";
  `ios_live` só quando a App Store já oferece a versão (conferido pelo `lookup` do iTunes), não pelo TestFlight.
  `android_prod` (#178) fica `true` só quando a versão chega a 100% na produção da Play (o Release marca depois do `advance` 100%, só aquela versão); `android_live` = publicada na Alpha + aviso. Nenhum cliente lê a coluna.
- **Produção:** o CI não promove. Depois do QA, o Release dispara o workflow manual `promote-production.yml`
  (`tools/play-rollout.sh`: openssl, curl e jq sobre a Play Developer API v3) com o versionCode explícito:
  20% → 50% → 100%, `halt`/`resume`, `vitals` (só leitura: falha e ANR percebidos por versionCode na Reporting API, veredito `ALARME`/`OK`/`POUCOS_USUARIOS`/`SEM_DADOS`; só `ALARME` pausa), travas e gatilhos em `docs/ESTEIRA.md`. Variável de repositório
  `PLAY_PRODUCTION_LIVE` (`false` até a produção 91 ser publicada); mesmo secret `PLAY_SERVICE_ACCOUNT_JSON`.
  Commit que só mexe em `.github/`, `tools/` e docs usa `[skip ci]` e não sobe versão.
- **iPhone na App Store (#56):** `ios-release.yml` (manual, ou depois do `ios.yml` verde com a variável `IOS_APPSTORE_LIVE=true`):
  `xcodebuild archive` Release com assinatura ad hoc local e `-exportArchive` assinado em nuvem com a chave da API do App Store Connect
  (secrets `ASC_KEY_ID`, `ASC_ISSUER_ID`, `ASC_KEY_P8`; variável `APPLE_TEAM_ID`); `destination = upload` envia ao TestFlight. `CFBundleVersion`
  = número do run. Sem os secrets o job só faz o archive e fica verde. Ver docs/BUILD.md.
- O passo a passo é a skill `dev-cycle` (pedido → publicação) e, para o Android, `play-store-release`.

### Android: R8, área segura e telas grandes

- **R8 ligado no release** (`isMinifyEnabled` + `isShrinkResources`, regras em `composeApp/proguard-rules.pro`).
  Não usamos Supabase-kt, Ktor nem kotlinx.serialization e não temos reflexão, então as regras são poucas
  (Age Signals, Credential Manager e o atributo de pilha). Biblioteca nova que use reflexão ganha regra de
  keep no mesmo commit. R8 quebra só no release: testar o APK minificado (`-PqaSign`, docs/BUILD.md) e, antes
  da produção, a bateria no app da Play. O `mapping.txt` vai dentro do `.aab`.
- **Área segura:** toda tela e popup usa `Modifier.navalSafeArea()` (`ui/Components.kt`,
  barras do sistema + recorte da câmera, sem o teclado, que o Android e o iOS já tratam). Nunca `WindowInsets.systemBars` sozinho (sem o recorte) nem `safeDrawing` (soma o teclado e sobe a tela duas vezes).
- **Telas grandes:** sem `screenOrientation` no manifesto (o Android 16 ignora a trava a partir de 600 dp);
  a `MainActivity` trava retrato só abaixo de 600 dp. `ScreenFrame` (roteador) limita o conteúdo a
  `Naval.contentMaxWidth` (600 dp) e popups usam `navalPanelWidth()`; a batalha escolhe o arranjo dos
  tabuleiros por `boardLayout(larguraDp, alturaDp)` e o do posicionamento por `placementBoardSideDp` (funções puras, `BoardLayoutTest`); empilhado, o alvo usa a altura **medida** da área abaixo do topo (`stackedTargetSideDp`, #66) e deixa à faixa de frota 200 dp de tabuleiro (e as habilidades inteiras no Tático). Layout novo calcula
  pelo tamanho da janela (`BoxWithConstraints`), nunca pelo modelo do aparelho. iPhone fica só em retrato.

### Qualidade

- **Testes de unidade** em `composeApp/src/commonTest` (tabuleiro, regras de turno, habilidades,
  codec da frota, lado do adversário em rede): `./gradlew :composeApp:testDebugUnitTest`. Regra de
  jogo nova ganha teste; bug de lógica corrigido ganha teste de regressão.
- Antes de todo push: testes + compilar Android e iOS (`:composeApp:assembleDebug` +
  `:composeApp:compileKotlinIosSimulatorArm64`; contorno do Windows em docs/BUILD.md).
- **Trava de release no CI** (`tools/release-check.sh`): push que mexe no app precisa de `versionCode`
  maior, iOS alinhado ao `versionName`, notas da Play novas (≤ 500, sem acento) e CHANGELOG com
  `App <versão>`; senão o build falha antes de compilar. Conferir antes: `bash tools/release-check.sh origin/main`.
- Bateria completa de ponta a ponta: [docs/QA_TEST_PLAN.md](docs/QA_TEST_PLAN.md) (skill
  `qa-full-test`), com o app instalado pela Play nos emuladores QA01/QA02.

### Segurança

- Senha só no Auth do Supabase; o app nunca a guarda.
- Segredos (keystore de release, conta de serviço da Play, FCM) só em secrets do GitHub/Supabase.
- Tokens de sessão em `SharedPreferences` comum: endurecer com `EncryptedSharedPreferences` é
  pendência conhecida.

---

## Créditos de áudio

Efeitos em `composeApp/src/androidMain/res/raw/`, montados a partir de gravações de
**domínio público** ou **CC0** do Wikimedia Commons, cortadas, filtradas e mixadas com ffmpeg:

- `sfx_hit.wav` — [Explosion-LS100155.ogg](https://commons.wikimedia.org/wiki/File:Explosion-LS100155.ogg) (Fg2, domínio público)
- `sfx_sunk.wav` — [Explosion 10.ogg](https://commons.wikimedia.org/wiki/File:Explosion_10.ogg) (tcpp, domínio público) em camadas com o anterior e com a água
- `sfx_miss1/2/3.wav` — três quebras de onda de [Ocean Waves on a Tropical Beach.ogg](https://commons.wikimedia.org/wiki/File:Ocean_Waves_on_a_Tropical_Beach.ogg) (CC0), sorteadas em jogo para o tiro na água não enjoar
- `sfx_launch.wav` — cauda de "Explosion 10.ogg" invertida, virando o assobio do projétil
- `sfx_alarm.wav` / `sfx_alarm_critical.wav` — alarme de bordo, que soa só quando **a sua** frota é atingida

### Trilha

Laços de um minuto cortados em número inteiro de compassos (andamento e tempo forte
detectados por análise de envelope), fusão cruzada de 1 s na emenda e volume normalizado:

- `music_theme.ogg` — "Systems Go", do conjunto de rock da [United States Air Force Band of Flight](https://commons.wikimedia.org/wiki/File:4th_Street_Exit_-_Systems_Go_-_United_States_Air_Force_Band_of_Flight.mp3) (composição de Steve Ward). Obra do governo dos EUA, **domínio público**. Abertura e menu.
- `music_battle.ogg` / `music_battle_intense.ogg` — tensão naval em ré menor a 72 bpm
  (zumbido grave, pad Dm–Bb–Gm–A, ostinato de cordas graves e tambores esparsos),
  **sintetizada do zero** por [tools/audio/synth-battle.js](tools/audio/synth-battle.js) —
  sem samples, sem licença de terceiros. A intensa (semicolcheias, caixa, trêmulo agudo)
  entra quando algum lado fica com um navio só e continua do mesmo ponto do compasso.
  Com "Música na batalha" = Tema do menu, a faixa do deque segue na partida, no volume do
  combate e sem a variante intensa (escolha da faixa em `musicFor`, `audio/MusicPlayer.kt`).
- `ambient_sea.ogg` — camada do mar por baixo da música no combate (ondas, casco rangendo,
  um ping de sonar por volta dos 22 s), sintetizada pelo mesmo script. A opção de trilha
  nos Ajustes desliga as duas camadas; os efeitos de tiro seguem.

Para trocar por uma faixa feita com IA ou de banco livre, basta substituir os arquivos
com os mesmos nomes (`.ogg` em `androidMain/res/raw`, `.m4a` em `composeResources/files`);
as duas faixas de combate precisam ter o mesmo andamento e duração para a troca casar.

---

## Roadmap

- [x] Login com Google — configurado de ponta a ponta (Google Cloud + Supabase),
      ver [docs/BUILD.md](docs/BUILD.md#login-com-google--configuração-do-lado-de-fora-do-código)
- [x] Convite de amigo e partida rápida pela internet — modo Online via REST do
      Supabase (sala de amigo com código, partida rápida, lista de amigos), com
      popup de espera/aceite dos dois lados e tela de Amigos dedicada
- [x] Ranqueada com temporadas por estação do ano e tela de Placar (geral e por
      temporada)
- [ ] Partida local por Nearby Connections (Bluetooth / Wi-Fi Direct)
- [~] Compras com pagamento real (Google Play Billing) vendendo dobrões: compra, conferência no
      servidor, Prêmio Beta por RPC e vitrine beta prontos (0.33.0 e 0.33.3, #15 e #28). Falta: saldo autoritativo no servidor (#15 e),
      venda ligada para jogador comum (f), reembolso automático (g) e StoreKit no iPhone (h)
- [~] Alvo iOS: preferências, nuvem, modo Online e áudio já têm `actual` de verdade;
      rede local e login com Google ainda são pendências (mudos/desativados por
      enquanto, para o resto do jogo compilar) — ver [docs/BUILD.md](docs/BUILD.md#ios--em-andamento).
      Projeto Xcode criado — o `ios.yml` testa e compila sem assinatura em todo build
      (ver [docs/BUILD.md](docs/BUILD.md#o-projeto-xcode-no-ci-iosyml)); o iPhone é
      instalado só pelo TestFlight (`ios-release.yml`)
- [~] Publicação na Play Store: ficha da loja, classificação indicativa, público-alvo e
      segurança de dados já preenchidos na Play Console; `.aab` de release assinado sai
      do CI quando os secrets de keystore estão configurados (ver
      [docs/BUILD.md](docs/BUILD.md#chave-de-release-upload-key-da-play-store)) — falta
      rodar o teste fechado obrigatório (12+ testers por 14 dias) antes de pedir acesso
      à produção
