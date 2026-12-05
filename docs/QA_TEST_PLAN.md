# Roteiro de testes completo (SPEC de QA)

Bateria de testes de ponta a ponta do Naval Battle no Android, com o app **instalado pela
Play Store** e duas contas Google reais de teste. É o roteiro usado sempre que for pedida
"uma bateria de testes completa" — rodar inteiro, na ordem, e entregar o relatório no
formato do fim deste documento.

**iPhone (TestFlight):** os casos que só o aparelho real permite ficam em [QA_IPHONE.md](QA_IPHONE.md), plano para o John executar e devolver preenchido.

Não substitui teste de unidade: aqui o alvo é o fluxo real que o jogador vê (loja, login,
servidor, push, partida online entre dois aparelhos).

---

## 1. Ambiente

| Item | Valor |
|---|---|
| Aparelho A | emulador **QA01** — conta `aigamesfactory.qa01@gmail.com` |
| Aparelho B | emulador **QA02** — conta `aigamesfactory.qa02@gmail.com` |
| Imagem | Android 36 **Google Play** (`google_apis_playstore`, x86_64) |
| App | `aigamesfactory.navalbattleclassic`, versão da faixa Alpha (teste fechado) |
| Servidor | Supabase de produção (mesmo dos jogadores) |

Regras do ambiente:
- **Contas QA ativas só durante o teste** (decisão do John, 13/10). Fora dos testes elas ficam
  `is_test = true` (fora do ranking, da partida rápida e das recompensas). **Primeiro passo de todo
  teste** (bateria ou issue da esteira):
  `update public.profiles set is_test = false where id in (select id from auth.users where email in ('aigamesfactory.qa01@gmail.com','aigamesfactory.qa02@gmail.com'));`
  **Último passo, sempre** (passou, falhou ou o teste parou no meio):
  `update public.profiles set is_test = true where id in (select id from auth.users where email in ('aigamesfactory.qa01@gmail.com','aigamesfactory.qa02@gmail.com'));`
  Os pontos ganhos no teste ficam no banco, invisíveis enquanto `is_test = true`; não é preciso
  zerar nada. As contas QA nunca são removidas.
- Os dois emuladores ligados juntos: `emulator -avd QA01 -feature -Vulkan` e o mesmo para
  QA02 (Vulkan derruba o emulador). Seriais por ordem de boot — conferir com
  `adb -s <serial> emu avd name`.
- Desligar com `adb emu kill` (salva o estado; matar o processo pode perder o login).
- **Senha nunca é digitada por quem roda o teste.** Login Google do aparelho é feito pelo
  dono das contas; dentro do jogo o login Google só escolhe a conta já presente.
- As contas QA são de teste: não contam como testadores reais da Play e não devem ser
  usadas para inflar ranking — partidas ranqueadas entre QA01 × QA02 só nos casos marcados.
- Tudo que o teste criar no servidor (amizade, salas, feedback) é desfeito na seção 14.
- **Partida rápida pode parear com jogador real** procurando ao mesmo tempo. Para as
  partidas A × B prefira convite de amigo ou sala por código; quando o caso exigir
  partida rápida (ON-01, QO-*), use o modo **Tático** e, se cair com alguém real,
  encerre ainda no posicionamento.
- O turno tem **20s de relógio** (também contra a IA): estourou, o jogo atira sozinho.
  Encadeie habilidade + alvo num comando só e tire o print depois, em vez de analisar
  print entre um toque e outro.
- Sempre print antes de tocar: o menu muda de altura com promoção de patente, dicas e
  faixas, e toque às cegas cai em outra tela.

## 2. Como registrar

Cada caso tem um ID (`AUTH-03`). Para cada um anotar **OK**, **FALHA** (com print e passo
exato) ou **N/A** (com motivo). Print salvo em `scratchpad/qa-<ID>-<A|B>.png`. Falha vira
item no relatório; bug confirmado vira correção pelo fluxo normal de release.

Prioridade: **P0** bloqueia release · **P1** funcionalidade quebrada · **P2** visual/texto.

### Ordem de execução

1. **Primeiro tudo que precisa de dois aparelhos**, com QA01 e QA02 ligados: seções 3–4
   nos dois (instalar e entrar), depois 10 (amigos), 8 (partida rápida), 9 (sala por código),
   11 (partida rápida de qualquer tela), 8b (rede local) e PUSH-01.
2. **Depois desligar o QA02** (`adb -s <serial> emu kill`) e rodar o resto só no QA01:
   5, 6, 7, 12 e 13.
3. Limpeza (14) e relatório (15).

---

## 3. Instalação e primeira abertura (A e B)

| ID | P | Passos | Esperado |
|---|---|---|---|
| INST-01 | P0 | Play Store → página do jogo | Aparece "Naval Battle Classic", ícone e banner atuais, "Você é testador" |
| INST-02 | P0 | Instalar / Atualizar | Instala sem erro; versão igual à última publicada (`dumpsys package … versionName`) |
| INST-03 | P0 | Abrir pela primeira vez | Abertura animada (Splash) e depois boas-vindas, sem travar nem fechar |
| INST-04 | P1 | Permissão de notificação | Pedida ao chegar no menu (Android 13+), uma vez só |
| INST-05 | P1 | Janela de versão nova | Não aparece com a versão mais recente instalada |
| INST-06 | P2 | Girar/voltar no meio da abertura | Nada quebra; voltar no menu fecha o app |
| INST-07 | P1 | Site (`johncoelho.github.io/naval-battle`), seção Baixar e botão do topo | Nenhum link ou instrução de APK; todo caminho de Android leva à página de beta tester / Play Store; seção do iPhone (`#ios`) tem o botão "Baixar na App Store" (https://apps.apple.com/br/app/naval-battle-classic/id6827258132) e botão "Baixar na App Store" no topo; o TestFlight aparece só numa linha discreta para beta testers; sem link de `.ipa`, Sideloadly nem passo a passo de TestFlight para o público |

## 4. Conta e login (A e B)

| ID | P | Passos | Esperado |
|---|---|---|---|
| AUTH-01 | P0 | Perfil → Entrar com Google | Lista a conta do aparelho; escolher entra sem pedir senha |
| AUTH-02 | P0 | Depois do login | Nome, avatar e patente no topo do menu; badge "Beta Tester" no Perfil |
| AUTH-03 | P1 | Fechar e reabrir o app | Continua logado (sessão renovada sozinha) |
| AUTH-04 | P1 | Trocar nome de guerra e insígnia no Perfil | Salva, aparece no menu e para o outro aparelho (busca de amigos) |
| AUTH-05 | P1 | Sair da conta e entrar de novo | Volta como convidado ao sair (carreira apagada do aparelho, ver SGN-01 a SGN-04); ao entrar recupera a carreira do servidor |
| AUTH-07 | P1 | Conta só Google (sem senha) → Perfil → Criar senha; nova senha 6+ e confirmação → Salvar | Botão mostra "Criar senha" (não "Trocar senha") e o cartão não pede senha atual; confirma "Senha criada"; o botão vira "Trocar senha"; sair e entrar por e-mail + essa senha cai na mesma carreira (senha digitada só pelo John) |
| AUTH-08 | P1 | Conta criada por e-mail e senha → Perfil | Mostra "Trocar senha" pedindo a senha atual, como antes |

### 4b. Entrar com a Apple (iPhone, #13)

Só no iPhone, pelo **TestFlight** (build assinado com a entitlement; build sem assinatura dá `AUTH_APPLE_UNAVAILABLE`). O iPhone
não bloqueia o release Android. No Android: botão da Apple ausente, login Google e e-mail iguais, Excluir conta sem reautenticação.

| ID | P | Passos | Esperado |
|---|---|---|---|
| APL-01 | P0 | Sem sessão → Perfil → Entrar com a Apple → COMPARTILHAR MEU E-MAIL | Entra, sem erro 1000; conta nova com o nome da Apple; botão acima do Google e dica abaixo |
| APL-02 | P0 | Tocar no botão e cancelar a janela da Apple | Volta para a tela de entrar, sem erro e sem sessão |
| APL-03 | P1 | Conta criada pela Apple → Perfil | Aparece "Criar senha", não "Trocar senha" |
| APL-04 | P1 | Entrar com a Apple em OCULTAR MEU E-MAIL | Entra em conta nova; na Conta aparece "E-mail oculto pela Apple", e o card de Criar senha mostra o endereço de relay |
| APL-05 | P0 | Conta Google/e-mail com carreira e dobrões → sair → Apple compartilhando o mesmo e-mail | Mesma carreira e dobrões; no banco o `user_id` é o mesmo, com identidade `apple` a mais |
| APL-06 | P1 | Fechar e reabrir o app com a sessão da Apple | Entra direto |
| APL-07 | P0 | Conta Apple → Excluir conta → confirmar → janela da Apple → confirmar | Conta apagada; com os secrets da Edge, `apple-revoke` devolve `revoked:true` e o app some de Ajustes do iPhone > ID Apple > Iniciar sessão com a Apple. Sem os secrets: `reason:"not_configured"` no log e a conta apaga do mesmo jeito |
| APL-08 | P1 | Conta e-mail/senha **não confirmada** com o mesmo e-mail → Apple compartilhando o e-mail | Documentar o resultado (o GoTrue não vincula identidade não verificada); nenhuma conta existente é alterada |
| APL-09 | P0 | Conta Apple → Excluir conta → confirmar → cancelar a janela da Apple | Nada é apagado; aparece `AUTH_DELETE_APPLE_CONFIRM` |
| APL-10 | P1 | Conta Apple de relay que já tem nome → sair e entrar de novo com a Apple | Entra e **não** é renomeada (o nome só vale em carreira nova) |
| APL-11 | P0 | Segunda conta Apple (relay) sem `givenName`, ou com nome igual ao de outra conta → jogar uma partida | A carreira sincroniza: no banco `profiles.username` é único e `xp` subiu; nenhum "Comandante" repetido; convidado que já tinha nome o mantém |
| APL-12 | P0 | iPhone, conta Google com carreira → Perfil (Logins da conta: Google) → Vincular Apple ID → confirmar na Apple | Mensagem de vínculo feito; a linha passa a "Google · Apple"; no banco o mesmo `user_id` ganha identidade `apple`; o botão some |
| APL-13 | P0 | iPhone, conta aberta pela Apple → Vincular Google | Linha "Apple · Google"; sair e entrar pelo Google abre a mesma carreira (e no Android também) |
| APL-14 | P0 | iPhone sem conta, Apple ID que nunca autorizou o app (relay) → Entrar com a Apple | Antes de entrar aparece "Já joga Naval Battle com Google?"; **Sim** entra com o Google e vincula a Apple (mesma carreira); nenhuma conta nova vazia no banco |
| APL-15 | P1 | Mesmo ponto do APL-14 → **Não, criar conta nova** (e, em outra tentativa, Cancelar) | Não: segue o login da Apple de sempre; Cancelar: nada acontece e nenhuma conta é criada |
| APL-16 | P0 | Apple ID que já tem conta no jogo → em outra conta, Vincular Apple ID | Aparece a orientação de Apple ID já em outra conta; nada é alterado nas duas contas |
| APL-17 | P1 | Auth com "Allow manual linking" desligado → Vincular | Mensagem "Vincular logins não está disponível agora"; nenhum dado muda. Conta com Apple vinculada → Excluir conta revoga na Apple |
| NOM-01 | P1 | Conta A com o nome "X". Em outro aparelho, convidado escolhe "X" e joga partidas → entrar com Google/e-mail novo (carreira virgem) | Mostra "carreira enviada"; no banco a conta nova tem `username` `X-xxxx` (ou o nome da nuvem), `xp` e `matches` subiram; o aparelho passa a mostrar esse nome; a sincronização seguinte (nova partida) segue gravando |
| NOM-02 | P1 | Convidado **sem nome** abre o Perfil e entra com Google (repetir com e-mail) sem sair da tela; depois digitar "Capita" no campo antes de uma nova sincronização (#61). No iPhone, quando houver build (não bloqueia) | O campo do nome de guerra mostra o nome da conta assim que o login termina, sem reabrir a tela; um nome já editado pelo jogador **não** é trocado sozinho |
| SGN-01 | P0 | QA01 com carreira (nome, XP, frota e pintura comprada, dobrões) → Perfil → Sair da conta (#64) | A linha de privacidade aparece acima do botão. Depois de sair, o menu e o Perfil mostram "Convidado", avatar e insígnia padrão, 0 XP, frota padrão e **0 dobrões**; o campo do nome fica vazio sozinho. Idioma, som e música **não** mudam |
| SGN-02 | P0 | Em modo avião (ou com a rede cortada), jogar uma partida contra a IA para mudar a carreira → Sair da conta | Aparece "Progresso não sincronizado" com Tentar de novo, Sair mesmo assim e Cancelar; nada foi apagado. "Tentar de novo" continua falhando sem rede; "Cancelar" volta ao Perfil ainda logado; "Sair mesmo assim" limpa como no SGN-01. Depois de "Sair mesmo assim" (e de "Tentar de novo" com sucesso) a mensagem de sessão encerrada aparece no cartão da conta |
| SGN-02b | P0 | Com rede ok, sair da conta logo depois de abrir o menu, sem nada novo para subir (#73); depois repetir com uma partida online que ficou sem vencedor há mais de 10 min | Sai na primeira tentativa, sem aviso. Se o aviso aparecer, copiar a linha `NB-SIGNOUT` do logcat (`adb logcat -s System.out`) na issue #73. Com falha de servidor (não de rede) o texto é "Não foi possível salvar o progresso agora…", e com rede cortada continua "Sem conexão…" |
| SGN-03 | P0 | Depois do SGN-01, entrar de novo na QA01 | Volta a carreira inteira da nuvem (nome, XP, frota, pinturas, dobrões do servidor); nada de 500 dobrões extras |
| SGN-04 | P0 | Sair da QA01 e entrar na QA02 (repetir com Google e com e-mail) | Só aparece a carreira da QA02; nada da QA01 (nome, amigos, passe, milhas, diário) sobra; a QA01 no banco não foi alterada pela saída |

## 5. Menu e navegação

| ID | P | Passos | Esperado |
|---|---|---|---|
| NAV-01 | P1 | Olhar o menu inteiro | Comandante, cartão do dia, frota animada, Jogar online, vs IA / 2 jogadores / Rede local, atalhos Amigos/Placar/Loja/Feedback — nada sobreposto ou cortado |
| NAV-02 | P1 | Botão voltar em cada tela (Perfil, Ajustes, Loja, Estaleiro, Amigos, Placar, Feedback, Novidades) | Volta para a tela anterior; no menu fecha o app |
| NAV-03 | P1 | Voltar no meio de uma partida | Ignorado (não derruba a batalha) |
| NAV-04 | P2 | Dica de milhas/dobrões | Aparece só na primeira vez |

## 5b. Release minificado (R8) e telas grandes (#37)

R8 só quebra no release: rodar no app da Play (já minificado) nos QA01/QA02, antes de promover para a produção.
Telas grandes: AVD Pixel Tablet e Pixel 9 Pro Fold (API 36), mais o QA01 em retrato; no emulador de celular,
`wm size` (ver docs/BUILD.md).

| ID | P | Passos | Esperado |
|---|---|---|---|
| R8-01 | P0 | App da Play (alpha com R8): abrir, entrar com Google, jogar contra a IA, abrir Loja e Ajustes | Sem crash; logcat sem `FATAL EXCEPTION`, `ClassNotFoundException` nem `NoSuchMethodError` |
| R8-02 | P0 | Loja → Dobrões: lista de pacotes e uma compra de teste (DOB-07) | Produtos carregam e a compra credita (Billing sobrevive ao R8) |
| R8-03 | P1 | Anúncio premiado de teste e consentimento (ADS-01) | Anúncio abre e credita; UMP aparece quando aplicável |
| R8-04 | P1 | Primeiro toque em botão de anúncio no app da Play | A leitura da faixa etária (Age Signals) não derruba o app; o anúncio abre |
| R8-05 | P1 | Push de convite com o app fechado e lembrete diário | Notificação chega e abre a tela certa |
| R8-06 | P2 | Play Console → App bundle explorer → versão → Downloads | Arquivo de desofuscação (mapping) presente |
| BIG-01 | P0 | Pixel Tablet em paisagem: percorrer Menu, Loja, Perfil, Ajustes, Estaleiro, Amigos, Placar, Feedback | Conteúdo centralizado em até 600 dp, fundo até a borda, rolagem onde faltar altura, nada cortado |
| BIG-10 | P0 | Pixel Tablet em paisagem (1280x800 dp): Posicionamento | Tabuleiro menor que a largura, legenda, Aleatório/Voltar e **Confirmar visíveis sem rolar**; dá para confirmar e começar |
| BIG-12 | P1 | Celular comum em retrato (1080x2400, ~411x914 dp), iPhone grande (1290x2796, 430x932 pt), estreito (360x640 dp) e baixo (320x568 dp: `wm size 960x1704` + `wm density 480`): batalha **Tática** contra a IA em PT, EN e ES (#159, #195). Em cada um, tocar em Sonar e em Radar. Repetir em 360x640 e 320x568 com fonte do sistema 1,3x e 2x (`settings put system font_scale`; trocar a fonte reabre o app, e em 2x o Confirmar do posicionamento pede uma tela mais alta até confirmar). No fim: `wm size reset`, `wm density reset`, fonte 1.0 | Em 1080x2400 e 1290x2796: as 4 habilidades inteiras, com nome, sem rolar, e a dica abaixo delas completa; a instrução de mira ("…: toque no alvo") também inteira. Em 360x640 com fonte 1x a lista de habilidades pode rolar, mas a dica fica fixa, inteira e visível. Em 320x568 e com fonte grande em tela baixa a dica pode passar para o fim da lista e rolar junto; há ao menos um botão de habilidade inteiro e tocável quando a faixa abaixo do alvo permitir (em 360x640 com fonte 2x o topo da batalha e o alvo tomam a tela e a faixa não aparece: registrar, sem reprovar a #195). O tabuleiro alvo cede altura, mas nunca fica menor que ~250 dp. Regressão: BIG-02 e BIG-11 |
| BIG-13 | P2 | Fim de partida online com a Carta da batalha (#188): QA01 em `wm size 1080x1920` + `wm density 480` (360 dp de largura), QA01 em retrato normal (~411 dp) e Pixel Tablet. No fim: `wm size reset` e `wm density reset` | **360 dp:** os dois tabuleiros empilhados (o seu em cima), sem rolagem lateral e com as células legíveis. **411 dp e tablet:** lado a lado, cada um com o rótulo "Frota de <apelido>" em cima. Print de cada largura |
| BIG-14 | P2 | Celular estreito e baixo (360x640 dp e 320x640 dp: `wm size` + `wm density 480`) em espanhol, fonte do sistema 2x (`settings put system font_scale 2`) e, para o aviso, 1x (#198). (a) Batalha Tática contra a IA; (b) posicionamento; (c) primeiro aviso "Flota en posición". No fim: `wm size reset`, `wm density reset`, fonte 1.0 | (a) "TURNO 01" em uma linha, no canto direito; o nome à esquerda pode terminar em reticências; ao menos um botão de habilidade inteiro e tocável. (b) Botão Confirmar visível sem rolar a tela inteira (o conteúdo acima pode rolar); com folga (1080x2400) a legenda da frota ocupa o espaço de antes. (c) título e legenda inteiros (legenda até 2 linhas). Regressão: BIG-02, BIG-11, BIG-12 e posicionamento em 1080x2400. Print de evidência |
| BIG-11 | P1 | QA01 com `wm size 1640x1400` + `wm density 320` (820x700 dp) e com `wm size 1640x1800` (820x900 dp); batalha contra a IA no Clássico e no Tático. No fim: `wm size reset` e `wm density reset` (#66) | **820x900:** tabuleiro da frota com **200 dp ou mais** de lado (print + régua: 400 px a 320 dpi) e, no Tático, as 4 habilidades e a dica inteiras **sem rolar**. **820x700:** tabuleiro da frota com ~200 dp (**195 dp ou mais**); o alvo pode ficar no piso de 160 dp e as habilidades do Tático podem rolar. Se em 820x700 o alvo ficar menor que a frota, registrar no relatório para o Game Designer, **sem reprovar**. Regressão: BIG-02 (1280x800 lado a lado), celular comum (alvo igual à largura), guiada (`GuidedTip` embaixo, sem cobrir o alvo). Print de evidência |
| BIG-02 | P0 | Pixel Tablet em paisagem: partida contra a IA (clássico e tático) | Alvo e frota própria lado a lado (no tático, habilidades à direita); tiro, vez da IA e fim de partida normais |
| BIG-03 | P0 | Dobrável: desdobrar e dobrar no meio de uma partida | A Activity não recria; turno, tiros e relógio continuam; o layout troca entre lado a lado e coluna |
| BIG-04 | P1 | Tablet em retrato e janela dividida | Uma coluna centralizada, sem tabuleiro maior que a tela |
| BIG-05 | P1 | Popups (diário, loja, convite, atualização) em tablet | Painel de até 600 dp centralizado, véu cobrindo a tela inteira |
| BIG-06 | P1 | 2 jogadores no mesmo aparelho em tablet horizontal e em retrato | Horizontal: usa a tela sem girar; retrato: gira como no celular; os dois quadros tocáveis |
| BIG-07 | P1 | Teclado em Nomes e Feedback, no celular (QA01) e no tablet | Igual a antes: o campo fica visível acima do teclado, subindo uma vez só (sem deslocamento dobrado) |
| BIG-08 | P0 | QA01 (celular) em retrato: todas as telas | Igual a antes: conteúdo fora da barra de status, do recorte e dos gestos |
| BIG-09 | P1 | Celular com girar automático ligado | Fica em retrato |
| EDGE-01 | P1 | Android 15+ com barra de gestos e com 3 botões, retrato e paisagem (tablet) | Nenhuma tela com conteúdo sob as barras do sistema ou o recorte |

## 6. Partida contra a IA

| ID | P | Passos | Esperado |
|---|---|---|---|
| IA-01 | P0 | vs IA → Escolha o modo → Clássico | Abre posicionamento; último modo vem marcado da próxima vez |
| IA-02 | P0 | Posicionar (aleatório e manual, girar navio) | Navios não se sobrepõem nem saem da grade; Confirmar libera a batalha |
| IA-03 | P0 | Jogar até o fim | Acertou atira de novo; erro passa a vez; IA persegue contato; fim mostra relatório |
| IA-04 | P1 | Relatório | Vitória/derrota, comparativo, XP, dobrões, condecorações; XP e dobrões somam no menu |
| IA-05 | P1 | vs IA → Tático | Barra de habilidades ao lado da frota com descrição; reconhecimento (avião), barragem dupla, sonar 3×3 (callout com contagem), fumaça (nuvem visível) funcionam e entram em recarga |
| IA-06 | P1 | Cartucho avulso comprado (ver LOJA-03) | Libera um uso mesmo em recarga e some depois |
| IA-07 | P2 | Sons e trilha | Tocam; respeitam os toggles de Ajustes |
| IA-08 | P1 | Fim de partida contra a IA, vitória e derrota (#188) | Sem Carta da batalha, igual a antes: manchete, estatísticas da partida e carreira |
| IA-09 | P2 | Relatório (treino contra a IA e online/adversário virtual) → cartão Carreira, em PT, EN e ES; repetir em 320 e 360 dp de largura e com fonte do sistema 1,3x, de preferência em patente de nome longo (Capitão de Mar e Guerra, Lieutenant Commander, Capitán de Corbeta) e na patente máxima (#191) | "+N nesta partida" e "Faltam N XP para …" (ou "Carreira completa") nunca se tocam: lado a lado com vão ou um embaixo do outro, inteiros, sem corte nem reticências. Patente e total de XP na linha de cima também; barra e linha de promoção como antes |
| IA-10 | P2 | vs IA → Tático em PT, EN e ES: usar sonar e reconhecimento aéreo até achar exatamente 1 contato e, em outra jogada, 2 ou mais (#196) | Com 1: "1 embarcação no setor" / "1 vessel in the sector" / "1 embarcación en el sector" e "1 embarcação identificada" / "1 vessel identified" / "1 embarcación identificada". Com 2 ou mais, plural; sem contato, o texto de sempre |

### 6x. iPhone no simulador do CI (`ios-qa.yml`, #116)

| ID | P | Passos | Esperado |
|---|---|---|---|
| IOS-SIM-01 | P1 | `gh workflow run ios-qa.yml --ref main`; roteiro `tools/ios-qa/vs-ia.yaml`: convidado, vs. IA, Clássico, posicionar, Confirmar, 1 tiro, esperar a IA | Job verde; prints 01 a 06 no artefato; batalha visível e "Passe o aparelho / Pass the device / Pasa el aparato" ausente depois de Confirmar, do 1º tiro e da resposta da IA |
| IOS-SIM-02 | P1 | `tools/ios-qa/local-controle.yaml`: 2 jogadores, posicionar, Confirmar | "Pass the device" aparece (controle positivo: o Maestro enxerga essa tela, então o IOS-SIM-01 vale) |
| IOS-SIM-03 | P2 | Conferir o artefato `ios-qa-<run>` | Tem `qa.mp4`, prints e junit, mesmo com o job vermelho |
| IOS-SIM-04 | P1 | `gh workflow run ios-qa.yml --ref main -f modo=capturas-iap` (secrets `IOS_REVIEW_*`) | Esquema `iosApp-Shots` (`xcodebuild test`): **portão** na vitrine: o teste só captura com os 4 pacotes (Bolsa, Baú, Cofre, Tesouro do Almirante) cada um com **preço da Apple** formatado como moeda (StoreKit real: "$0.99" a "$7.99" ou "R$"); lista vazia, pacote sem preço ou "Tentar de novo" falham e despejam a árvore, sem captura. Verde: artefato com `iap-00-vitrine.png` e uma captura por produto, 1290x2796, pt-BR, sem "beta", Android, Google Play nem "Restaurar"; senha ausente de log e artefato (#122) |
| IOS-SIM-05 | P0 | `gh workflow run ios-qa.yml --ref main -f modo=ensaio-revisao -f estado=sem-saldo` e de novo com `-f estado=com-saldo`, no mesmo SHA, cada um depois de preparar a demo com `tools/ios-qa/demo-estado.sql` (secrets `IOS_REVIEW_*`, usados só para semear a sessão); simulador de iPad (Air 11" M3 ou o mais próximo, o nome vai no log) | `ensaio-revisao.md` com `RESULTADO: VERDE`: cada um dos 4 pacotes, o Passe (`sem-saldo`: "Dobrões insuficientes" e "Abrir a loja de Dobrões" levando à aba Dobrões; `com-saldo`: popup "Tudo certo"), as milhas (só no `sem-saldo`) e o botão de preço da Loja respondem em até 10 s; varredura de texto de menu, Loja e abas, Passe, Milhas, Perfil, Configurações, Amigos, Placar, Estaleiro e Novidades sem termo de `tools/ios-forbidden-terms.txt`; nenhuma senha digitada, nenhum PNG da folha de login do Apple ID. O Passe nunca é "não exercitado": CTA ausente ou resultado diferente do estado pedido é falha. Tela varrida com poucos rótulos (árvore vazia) também é falha (#118) |
| IOS-SIM-06 | P1 | `gh workflow run ios-qa.yml --ref main -f modo=capturas-loja` (sem secret) | `capturas-loja.md` com `RESULTADO: VERDE`; artefato `ios-capturas-loja-<run>` com `en-US/` e `es-MX/`, cada um com `1-sonar.png`, `2-tiro-duplo.png`, `3-navio-afundado.png` e `4-relatorio.png`, todos 1290x2796, sem alfa e distintos. Olhando as imagens: texto do app no idioma da pasta, nada em português, nenhum e-mail, nome real ou conta de teste, nenhum preço, loja ou compra, nada de "Android", "Google" ou "Play"; sonar, tiro duplo e navio afundado visíveis; relatório de 2 jogadores com o gráfico. Plist provado sem conta e com o funil marcado (nenhum contador enviado). Os modos `qa`, `capturas-iap` e `ensaio-revisao` seguem iguais (#192) |


### 6a. Aviso de retorno e prêmio de retorno (#42)

Conta QA01 com "Lembrete diário" ligado e notificações permitidas. Ensaio do banco: `supabase/tests/daily_return_ensaio.sql`.

| ID | P | Passos | Esperado |
|---|---|---|---|
| RET-01 | P0 | Ensaio `daily_return_ensaio.sql` | Resultado igual ao esperado no cabeçalho do arquivo (retorno 100 + 3, carência de 30 dias) |
| RET-02 | P0 | QA01: recuar `daily_progress.last_checkin` 5 dias por SQL, abrir o Diário de bordo | Linha "Prêmio de retorno ◆100 + 3 milhas" antes do check-in; após o check-in o saldo e as milhas do servidor sobem |
| RET-03 | P0 | Repetir logo depois (recuar de novo, mesma conta) | Sem prêmio (carência) |
| RET-04 | P1 | Emulador com o relógio adiantado 2 dias sem abrir o app | Às 19h sai o lembrete com o texto "esperando" |
| RET-05 | P1 | Adiantado 5 dias sem abrir; depois mais 2 dias | Um aviso às 12h e nenhum às 19h daquele dia; nenhum aviso de retorno depois |
| RET-06 | P1 | Ajustes → "Lembrete diário" desligado e relógio adiantado | Nenhum aviso |

### 6b. Primeira partida guiada e presente (#43)

Antes de cada rodada, `welcome_gift_reset` da conta QA (administrador) e carreira local zerada.

| ID | P | Passos | Esperado |
|---|---|---|---|
| WEL-01 | P0 | QA01 com reset e 0 partidas locais, abrir o app e chegar ao menu | Aparece "Primeira missão" com Começar e Pular; o texto mostra "◆150 dobrões + 5 milhas", sem "%s" (#43, 0.43.3) |
| WEL-02 | P0 | Começar e jogar a guiada até o fim | Dicas na ordem: posicionar, tocar numa casa, "Acertou! Quem acerta atira de novo", "Navio afundado"; popup "◆150 dobrões + 5 milhas"; saldo do servidor +150 |
| WEL-03 | P1 | Ajustes → Rever partida guiada, jogar | Dicas aparecem; ao terminar ou pular, nenhum presente |
| WEL-04 | P0 | Reset de novo, Pular no passo 1 | Presente igual ao do WEL-02, com os números (nunca "%s") |
| WEL-05 | P1 | Dados limpos, convidado faz (ou pula) a guiada e depois entra na conta (Google, e-mail, Apple no iPhone) | Popup pede para entrar, com "◆150 + 5 milhas" sem "%s"; **no login** (sem reabrir o app; se o primeiro pedido falhar, em até ~45 s com o app aberto, #72) chega o presente, o saldo sobe +150, as milhas +5 e o popup mostra os valores; entrar de novo não credita outra vez (`already`). Atenção: `guidedDone` sobrevive ao Sair da conta, então o convidado só vê o popup de oferta de novo depois de limpar os dados do app |
| WEL-06 | P0 | Conta antiga que não é QA (ensaio `welcome_ensaio.sql`) | `not_eligible`; nada creditado |

### 6c. Convide um amigo (#44)

Ligar `referral_allow_qa = 'true'` só durante o teste e desligar no fim (REF-07). QA02 precisa de conta sem resgate prévio.

| ID | P | Passos | Esperado |
|---|---|---|---|
| REF-01 | P0 | QA01: Amigos → Convidar amigo → Compartilhar | Código de 6 caracteres; o seletor abre com texto, link da Play e código |
| REF-02 | P0 | QA02: Tenho um código de convite → digitar o código do QA01 | Popup "Convite aceito"; os dois aparecem como amigos na hora |
| REF-03 | P0 | QA02 tenta de novo; QA01 digita o próprio código | "Você já usou um código" e "Este é o seu próprio código" |
| REF-04 | P0 | Partida online QA01 x QA02 sem tiro, abandonada | Ninguém recebe |
| REF-05 | P0 | Precondição: rodar **antes** de gastar as 3 partidas premiadas do par no dia (`dobroes_online_per_opponent`; depois vem `limit` e ninguém recebe). Partida online com combate dos dois lados | QA02 recebe ◆100 no fim; QA01 recebe push "Seu convite rendeu" e o popup ao abrir o menu; saldos do servidor batem |
| REF-06 | P1 | Ensaio `referral_ensaio.sql` | Limites diário (1) e total (10), conta antiga, `is_test`, QA, sem carteira e teto online conferem |
| REF-07 | P0 | Fim do teste | `referral_allow_qa = 'false'` |
| REF-08 | P1 | QA01: Amigos → Convidar amigo → Compartilhar (app 0.44.2) | O texto leva o link da Play com `&referrer=utm_source%3Dconvite%26utm_medium%3Dorganic` e o código só no texto, nunca no link. Origem "convite" aparece no Play Console (leitura com cerca de 1 dia de atraso; clique de teste em aparelho sem o app, #88) |

### 6d. Desafio da semana (#47)

Em contas de QA o prêmio paga (conta real, não `is_test`). O ensaio WEK-01 vem antes da migração.

| ID | P | Passos | Esperado |
|---|---|---|---|
| WEK-01 | P0 | Ensaio `weekly_ensaio.sql` no SQL Editor | Resultado igual ao cabeçalho do arquivo e nada gravado depois |
| WEK-02 | P0 | Abrir o Diário de bordo (QA01); a missão semanal gira em 3 semanas (`ONLINE_PLAY_5`, `CHECKIN_5`, `RANKED_WIN_3`), então a missão e a meta (5, 5 ou 3) dependem da semana | Bloco "Desafio da semana" com a missão da semana, barra, prêmio "◆250 + 5 milhas", Resgatar desligado e "Renova na segunda-feira, em ..." |
| WEK-03 | P0 | Missão `ONLINE_PLAY_5`: 5 partidas online QA01 x QA02 com tiros dos dois lados | Barra sobe a cada partida até 5/5; Resgatar liga; ao resgatar, saldo do servidor +250 e +5 milhas |
| WEK-04 | P0 | Tocar em Resgatar de novo (ou abrir o diário em outro aparelho) | Mostra "Prêmio da semana resgatado", nada novo creditado |
| WEK-05 | P1 | Partida abandonada sem tiro | A barra não se move |
| WEK-07 | P1 | Missão `RANKED_WIN_3`: ranqueada vencida sem tiros, e outra com resultado em conflito | Nenhuma move a barra; só ranqueada vencida com combate dos dois lados e sem conflito conta |
| WEK-06 | P1 | Resgatar com 500 dobrões já pagos hoje por partidas online | Paga os ◆250 do mesmo jeito (não entra no teto) |

## 7. Dois jogadores no mesmo aparelho (só A)

| ID | P | Passos | Esperado |
|---|---|---|---|
| LOC-01 | P1 | Nomes → posicionar cada um com tela de passagem | Frota de um não aparece para o outro |
| LOC-02 | P1 | Batalha na horizontal | Só o quadro da vez acende; Inverter troca os lados; fim mostra "Vitória de Fulano" |
| LOC-03 | P1 | Fim de partida local entre dois jogadores no mesmo aparelho (#188) | Carta da batalha com dois tabuleiros, Jogador 1 primeiro: cada um com "Frota de <apelido>" na cor do comandante, os navios dele e os tiros que o outro deu; estatísticas locais (tiros/acertos, navios restantes, turnos) iguais a antes |

## 8. Online — partida rápida (A × B)

| ID | P | Passos | Esperado |
|---|---|---|---|
| ON-01 | P0 | A e B: Jogar online → Partida rápida, Casual, mesmo modo | Radar de espera com Cancelar; os dois se encontram em até ~10s; popup "Adversário encontrado" com selo Casual e modo |
| ON-02 | P0 | Posicionar e jogar a partida inteira | Jogadas chegam no outro aparelho em 1–2s; vez troca certo; alarme ao ser atingido |
| ON-03 | P0 | Fim da partida | Relatório dos dois lados coerente (vencedor de um = derrota do outro), "não conta para o ranking", milha descontada |
| ON-04 | P1 | Modos diferentes (A Clássico, B Tático) | Não pareiam entre si |
| ON-05 | P1 | Cancelar na espera | Sala some; o outro não é pareado com ela |
| ON-06 | P1 | Durante a partida, A vai para segundo plano (Home) | B vê pausa com contagem de 60s; A volta antes → partida segue |
| ON-07 | P1 | A fica fora mais de 60s | B vence por desistência; A vê derrota ao voltar |
| ON-08 | P1 | Cortar rede de A (`adb emu network speed`/modo avião) por 15s, no meio do turno de A | A: "Sem conexão — reconectando" e o relógio do turno para em até ~6s (a jogada não sai sozinha); B: "Adversário sem conexão" com contagem; ao voltar, jogadas guardadas chegam e o relógio retoma (#8) |
| ON-09 | P1 | Provocações (ícone de rádio) | Bolha aparece no outro aparelho |
| ON-10 | P1 | Ranqueada QA01 × QA02 (uma vez por bateria, com as contas ativas) | Exige passe da temporada; a partida conta normalmente: os pontos mudam (soma zero entre as duas) e as duas aparecem no Placar durante o teste |
| ON-11 | P2 | Fórmula do Elo de `record_ranked_result` | Coberta pelo bloco que desfaz no banco (dois usuários fictícios fora de teste), não pelos emuladores: com QA como conta de teste a ranqueada deles não grava pontos (#23) |
| ON-12 | P2 | Cabeçalho da batalha nos dois aparelhos | Cada um vê "VS. <nome do outro>" — inclusive quem entrou na sala |
| ON-13 | P1 | Revanche online | Recomeça; milha e pontos (na ranqueada) contam de novo |
| ON-14 | P1 | B encerra a partida ainda no posicionamento | A vai para o relatório ("O adversário desistiu"), não fica preso no posicionamento |
| ON-15 | P1 | Casual e ranqueada: B sai no posicionamento (ou antes do primeiro tiro de A) | A vê "Vitória sem combate"; XP, dobrões e milhas de A não mudam; desafio do dia não avança; na ranqueada os pontos seguem a regra de abandono; nada muda para B (#6). B sair é diferente de B nunca entrar: este segundo caso é a vitória por ausência (ON-23 a ON-29, #85) |
| ON-16 | P1 | A dá pelo menos 1 tiro (ou usa 1 habilidade) e B desiste depois | XP, dobrões, milha e desafio do dia pagos como antes (#6) |
| ON-17 | P1 | Depois de abrir o app logado na versão nova, conferir no banco `device_checks` de A e B (e `profiles.is_test`) | Uma linha por conta e versão; com `allowlist_enforced = 'true'`, QA01/QA02 têm `is_test = true` (conta de teste, `source = 'qa'`), ficam fora do Placar e continuam se encontrando na partida rápida (teste com teste) (#23) |
| ON-18 | P2 | Depois da revisão do Google de cada versão, conferir (só leitura) as contas criadas na janela do upload | Robôs (e-mail `nome.00000@gmail.com` ou `firebase.test.lab`) com `is_test = true`, fora do Placar. Contas comuns, testadores da lista e contas de iPhone com `is_test = false` (0.34.5, #35: quem não é robô vale). Conta comum marcada como teste por engano: conferir o e-mail de login em `auth.users` e a regra `is_robot_account` (#35) |
| ON-19 | P1 | Com `allowlist_enforced = 'true'`, conta nova da loja (e-mail comum, sem robô) | Nasce com `is_test = false`, aparece no Placar e na partida rápida, e ganha pontos normalmente (#35) |
| ON-20 | P0 | QA01 × QA02, Clássico e Tático, script de toques **simultâneos** nos dois a cada ~0,6 s, 3 partidas até o fim (#67) | Nenhum travamento; se os dois ficarem em AGUARDE, destrava sozinho em até ~35 s; o relatório dos dois lados bate (tiros e acertos) |
| ON-21 | P1 | Depois do ON-20, conferir na sala (só leitura, `online_messages` em ordem de `id`) | Nenhum `ACT` gravado fora da vez e nenhum tiro repetido em casa já atirada (#67) |
| ON-22 | P1 | Versões misturadas (0.43.2 × 0.43.1/0.42.2), partida inteira com toques alternados | Joga normal, sem travar. Limitação conhecida: se só o app antigo dessincronizar, a saída é "Encerrar" (#67) |
| ON-23 | P0 | Casual: A hospeda partida rápida, B aceita o balão e **fecha o app logo depois do aceite** (#85) | A vê a faixa "Adversário não entrou" a partir de ~15 s e vence por ausência em ~60 s ("Vitória por ausência"); a milha gasta volta; XP, dobrões e desafio do dia não mudam; no banco: sala `abandoned`, `walkover = true`, `winner_id` de A, linhas `QUIT\|WO` (sender B) e `DROP\|WO` (sender A) |
| ON-23b | P0 | Igual ao ON-23, mas o convidado **entra de verdade (o app manda HELLO e a primeira batida) e some depois**: `am force-stop` 1,5 s depois do join (regressão da 0.44.1, #85) | Passados ~60 s da entrada a sala vira `abandoned`, `walkover = true`, `winner_id` de A, linhas `QUIT\|WO` e `DROP\|WO`, mesmo com `HELLO` e `guest_seen_at` logo após o `joined_at`; a faixa do app 0.44.x pode não aparecer (follow-up de cliente), A vence pelo `online_heartbeat`. Se B continuar batendo (app aberto), sem WO. Ensaio do banco: `walkover_ensaio.sql` (on23b, on23c) |
| ON-24 | P0 | Igual ao ON-23, ranqueada (contas que pontuam: ensaio do banco ou contas fora de teste; com QA como conta de teste não há pontos, #23) | A ganha o Elo normal e B perde o mesmo valor (soma zero, pela força de antes); `host/guest_delta_s` e `winner_id` conferem no banco; sem XP, dobrões, milha de vitória nem desafio |
| ON-25 | P1 | B abre o app e volta aos ~40 s (antes dos 60 s) | Sem WO: a contagem some assim que B aparece e a partida segue normal |
| ON-26 | P1 | B volta depois do WO | B vê "Você não entrou a tempo" (derrota por ausência), sem XP; na ranqueada o relato dele devolve a perda já gravada (`accepted = false`, pontos do banco), sem perder duas vezes |
| ON-27 | P1 | Segundo WO ranqueado do mesmo par no mesmo dia | Vitória sem pontos para os dois ("no máximo uma por dia contra o mesmo adversário"); `ranked_wo_daily_pair_limit = 1` |
| ON-28 | P1 | A hospeda partida rápida e fecha o app; C procura partida em até 10 min | A sala fantasma some da oferta em ~20 s (`host_seen_at`); C não recebe o balão. Anfitrião de app antigo (sem presença em espera) segue visível pela regra de 10 minutos |
| ON-28b | P1 | A (app novo) hospeda partida rápida e vai para segundo plano; B procura (#85) | Medir se a sala continua visível para B e por quanto tempo (esperado: some em ~20 s sem presença, `quick_host_fresh_seconds`); se B entrar antes, medir quanto A tem para voltar (60 s do WO; na ranqueada perder é derrota cheia). Se incomodar, plano B: subir `quick_host_fresh_seconds` em `app_config`, sem deploy |
| ON-29 | P1 | App antigo (0.43.x) como quem ficou, B (versão nova ou antiga) aceita e não entra | O servidor resolve o WO pelo heartbeat do app antigo (~60 s): ele recebe o `QUIT` e vai ao relatório sem atualizar; só a faixa e o texto "Vitória por ausência" exigem a versão nova. Servidor primeiro, depois o app |
| ON-30 | P2 | Ensaio do banco: `supabase/tests/walkover_ensaio.sql` (e `ranked_elo_ensaio.sql` antes e depois, ON-11) | Resultado esperado descrito no cabeçalho de cada arquivo; tudo desfeito no fim |
| ON-31 | P1 | Partida rápida casual no Clássico, QA01 × QA02, com pelo menos um navio de cada frota na mesma coordenada; QA01 vence; os dois rolam até a Carta da batalha (#188) | Dois tabuleiros, a própria frota primeiro (em cima ou à esquerda), cada um com "Frota de <apelido>" na cor do dono; nenhum navio de uma frota sobre marca ou navio da outra. No da própria frota, os tiros recebidos; no do adversário, os tiros dados. Acertos (HIT/afundado) e água de cada tabuleiro batem com tiros/acertos do Comparativo (marcas de radar/sonar não contam). QA02 (derrota) vê o mesmo do ponto de vista dele |
| ON-32 | P1 | Mesma partida, com navios afundados nas duas frotas (#188) | O navio afundado aparece esmaecido só no tabuleiro do dono |
| ON-33 | P2 | Carta da batalha em PT, EN e ES, com apelido de 16 caracteres (#188) | Rótulo traduzido ("Frota de", "...fleet", "Flota de") e apelido inteiro, sem corte; lado a lado, os dois tabuleiros continuam alinhados |
| ON-34 | P2 | Vitória online no QA01 (~411 dp): rolar até a carta ficar logo acima do rodapé com Revanche (#188) | Numa só tela: a carta (pelo menos um tabuleiro inteiro com rótulo) e o botão Revanche. Print; se não couber, registrar o melhor enquadramento para o PO |
| ON-06/ON-08 | P1 | **Refazer na 0.43.2** (pausa e queda de rede no meio do turno) | O vigia não dispara durante pausa nem queda, e a partida retoma como antes (#67) |

### 8a. Treino contra a IA enquanto procura (#41)

| ID | P | Passos | Esperado |
|---|---|---|---|
| PRT-01 | P1 | QA01 sozinho na partida rápida | O botão "Treinar contra a IA enquanto procuramos" aparece aos ~20 s, não antes; sala de amigo não mostra |
| PRT-02 | P1 | Treinar | Faixa "Treino contra a IA · procurando adversário" fixa em posicionamento, batalha e resultado; sem nome nem avatar de jogador |
| PRT-03 | P1 | QA02 entra na rápida durante o treino | QA01 vê "Adversário encontrado" e cai no posicionamento online em ~3 s; 1 milha gasta só aí; partida online normal; treino sem XP nem estatística |
| PRT-04 | P1 | "Parar de procurar" | QA02 não acha mais a sala; o treino termina com XP e zero dobrões |
| PRT-05 | P2 | Terminar o treino antes de alguém entrar | Resultado contra a IA (XP, desafio do dia, zero dobrões); a busca segue |
| PRT-06 | P2 | Ranqueada: mesmo fluxo | Resultado ranqueado só da online; sair do treino para o menu fecha a sala |

### 8c. Aviso de atualização (#46)

| ID | P | Passos | Esperado |
|---|---|---|---|
| UPD-10 | P1 | App aberto em segundo plano; sai versão nova (`app_releases` e Play); voltar | Popup aparece sem reabrir o app (consulta no máximo a cada 5 min) |
| UPD-11 | P1 | "Depois", sair e voltar | Não reaparece para a mesma versão; com outra versão maior reaparece |
| UPD-12 | P2 | Voltar durante uma partida | Só aparece ao voltar ao menu |
| UPD-13 | P1 | Jogo em **EN** e em **ES** com versão publicada mais nova; abrir a faixa do menu e o popup (#163) | Faixa, título, botões e novidades no idioma do jogo; sem tradução da nota, o popup mostra só a versão (nunca texto em português) |
| UPD-14 | P1 | Popups com véu (aviso de lançamento, atualização, boas-vindas, feedback, convite aceito, procurando adversário): tocar fora do painel (#164) | Nada acontece por baixo; "Entendi"/botões e o voltar do sistema continuam fechando |
| UPD-15 | P1 | Tocar fora do painel em: sair da partida (confirmação), convite recebido, oferta de partida rápida, as três confirmações do Perfil (apagar carreira, sair sem salvar, "Já joga com Google?"), painel do grito de guerra (rede local) e cartão "Vitória de…" da rede local (#165) | Nada acontece por baixo (nenhum tiro, botão ou aba de trás); no grito de guerra, tocar no painel não fecha (só fora dele); na rede local o relatório e "Jogar de novo" seguem respondendo |
Nota do QA (04/11): no Android o aviso só aparece se a **Play** confirmar versão mais nova (`checkUpdateAvailable`); linha falsa em `app_releases` não basta. Os emuladores precisam estar numa versão **anterior** à última publicada: com a 0.43.4 (117) na Play, QA01 e QA02 em 0.43.3 (116) servem. No iPhone o aviso vem só de `app_releases` com `ios_live`; `ios_live` só é marcado quando a App Store já oferece a versão, e o botão leva à página do jogo na App Store ("Atualizar na loja", dica "Atualize pela App Store."); ver [QA_IPHONE.md](QA_IPHONE.md), grupo H.

## 8b. Rede local (A × B)

Dois emuladores ficam cada um atrás do próprio NAT (10.0.2.x) e não se enxergam por
mDNS. Rodar estes casos em dois aparelhos reais no mesmo Wi-Fi; nos emuladores, marcar
**N/A (limitação do emulador)** e testar só LAN-01 (a tela abre e procura sem travar).

| ID | P | Passos | Esperado |
|---|---|---|---|
| LAN-01 | P1 | A: Rede local → criar partida com nome → Cancelar → criar de novo com outro nome | Fica anunciando com botão Cancelar; Cancelar volta ao início (campo e Criar partida liberados); o outro aparelho deixa de ver o anúncio antigo (#10) |
| LAN-02 | P1 | B: Rede local → busca acha o nome de A → entrar | Cada um posiciona no seu aparelho; partida no modo de A |
| LAN-03 | P1 | Fim → os dois tocam Revanche | Recomeça na mesma ligação |

## 9. Online — sala de amigo por código (A × B)

| ID | P | Passos | Esperado |
|---|---|---|---|
| ROOM-01 | P1 | A cria sala → código | Código curto visível e compartilhável |
| ROOM-02 | P1 | B entra com o código | Entra no modo da sala de A; partida começa |
| ROOM-03 | P1 | Conta logada com a sessão vencida (refresh revogado, ex.: sair em outro aparelho): Criar sala de amigo, Partida rápida e Entrar com código | Os três mostram "Sua sessão expirou. Entre de novo" e abrem o Perfil, nunca "Sem ligação"; o Placar também leva ao aviso (#160) |

## 10. Amigos, presença e convites (A × B)

| ID | P | Passos | Esperado |
|---|---|---|---|
| FR-01 | P0 | A: Amigos → buscar nome de B → Buscar | Mostra quantos achou; B aparece com patente |
| FR-02 | P0 | A envia pedido | B recebe push (app fechado) e selo em Amigos (app aberto); A vê em Pedidos enviados com Cancelar |
| FR-02b | P1 | B com o jogo aberto (ou minimizado) quando o pedido chega | Selo de Amigos no deque acende sem reabrir o app |
| FR-03 | P0 | B aceita | Os dois aparecem em Seus amigos; A recebe push "pedido aceito" |
| FR-03b | P1 | A com a tela de Amigos aberta enquanto B aceita | Em até ~20s o "Pedido enviado" vira amigo, sem sair da tela |
| FR-03c | P1 | Depois do aceite (ou com B já amigo), A busca B de novo ou fica com a busca aberta | Resultado mostra "Amigo" em verde, nunca "Pedido enviado"; se B pediu para A, o resultado mostra Pedido recebido; depois de recusar, nada de botão Aceitar |
| FR-03d | P1 | B pede amizade a A; A busca B | O resultado mostra **Aceitar**; um toque vira "Amigo" (duplo toque não manda dois aceites); recusado ou já aceito não mostra Aceitar (#20) |
| FR-04 | P1 | Presença | Com os dois com jogo aberto: bolinha verde e "Jogar"; B em partida: "Em partida"; B fechado há mais de 2 min: "há X min" |
| FR-04b | P2 | Conta (não convidado) com o jogo aberto e rede, no primeiro ponto do dia; depois jogar contra a IA (#97) | Só leitura pelo SQL (service_role, nunca postar linha por conta): uma linha em `activity_days` para o dia de hoje (Brasília), sem duplicar nos pontos seguintes; convidado não grava; o app não muda em nada |
| FR-05 | P0 | A → Jogar em B → Casual | B vê popup "A te convidou · Casual · <modo>" (push se app fechado); aceitar inicia a partida |
| FR-06 | P1 | Convite recusado | A vê a recusa; nada fica preso na tela |
| FR-07 | P1 | B desliga "Receber convites de amigos" em Ajustes | A não consegue convidar B (sem Jogar); religar volta ao normal |
| FR-08 | P1 | Convite Ranqueada (beta, `friend_ranked_enabled`) | Chip Ranqueada disponível; sem passe pede adesão |
| FR-09 | P2 | Tocar no cartão do amigo | Folha de serviço com Convidar e Remover (com confirmação) |
| FR-10 | P1 | A e B amigos, B com o jogo fechado e a opção "Avisar quando um amigo ficar online" ligada; A abre o jogo logado | B recebe "A está online · Chame para uma batalha." em até 1 min (#19) |
| FR-11 | P1 | B toca no aviso da FR-10 | O jogo abre na tela de Amigos com A online e o Jogar disponível (#19) |
| FR-12 | P1 | A fecha e reabre o jogo três vezes em 1 h | B recebe só 1 aviso (anti-spam de 3 h por amigo) (#19) |
| FR-13 | P1 | B desliga a opção (ou "Receber convites"), ou está no meio de uma partida; A fica online | B não recebe nada (#19) |

## 10b. Segurança entre jogadores: denunciar, bloquear e nome (#58, QA01 × QA02)

O ensaio `supabase/tests/safety_ensaio.sql` roda antes da migração. Casos com `is_test = false` nas duas contas só durante o teste (volta para `true` no fim).

| ID | P | Passos | Esperado |
|---|---|---|---|
| SAF-01 | P0 | Perfil: renomear para um termo ofensivo (com acento e leet) | Recusado com a mensagem de nome não permitido; o nome antigo fica; nada gravado em `profiles` |
| SAF-02 | P0 | Trocar o nome da conta de teste à força com `select public.force_reset_name('<uid da conta>', 'review')` e reabrir o app | O nome vira `Comandante-xxxxxx`, o aviso "Seu nome foi trocado" aparece uma vez e não volta |
| SAF-03 | P0 | QA01 toca numa linha do ranking e denuncia (Nome ofensivo) | Linha em `player_reports` (`context = ranking`); repetir o mesmo motivo no dia mostra "já denunciou" |
| SAF-04 | P0 | Denunciar pela busca de amigos | Grava com `context = search` |
| SAF-05 | P0 | Terminar partida online e denunciar pelo Resultado | Grava com `context = result` e `match_id` da sala |
| SAF-06 | P1 | Com `reports_daily_cap = 1`, denunciar duas vezes por motivos diferentes | A segunda mostra o limite diário (voltar o valor para 10) |
| SAF-07 | P0 | QA01 bloqueia QA02, os dois procurando partida rápida; QA02 busca QA01; QA01 convida QA02; QA02 pede amizade | Não casam; a busca não acha; convite e pedido falham; a amizade, se havia, some |
| SAF-08 | P1 | QA01 desbloqueia QA02 (Ajustes → Jogadores bloqueados) | Tudo volta a funcionar |
| SAF-09 | P1 | Duas denúncias seguidas por contas diferentes dentro de 1 h | O John recebe só um push "Nova denúncia no Naval Battle" |
| SAF-10 | P1 | Ajustes: Política de privacidade, Regras da comunidade e Fale conosco (Android e iPhone) | Abrem o site na língua do jogo; "Fale conosco" abre a política (Contato), sem app de e-mail |
| PRIV-01 | P1 | Abrir `https://johncoelho.github.io/naval-battle/privacy.html#en` e `#es` sem login, com o navegador em outra língua (#128) | Todo o texto na língua da URL, mesmas 15 seções do pt-BR, sem depender da língua do navegador; contato abre `#contato-en` e `#contato-es` |
| SAF-11 | P1 | Cliente alterado manda provocação com texto livre | Nada aparece na partida |
| SAF-12 | P0 | App antigo (0.41.0) contra o novo, com bloqueio feito | O bloqueio vale (a partida rápida não casa os dois) |
| SAF-13 | P2 | `select * from public.purge_moderation();` com uma denúncia de 13 meses atrás | A antiga some, as recentes ficam |
| SAF-14 | P1 | Terceiro denunciante distinto contra o mesmo nome em 7 dias | O nome vira `Comandante-xxxxxx` e a vítima vê o aviso uma vez |

## 11. Partida rápida de qualquer tela (A × B)

| ID | P | Passos | Esperado |
|---|---|---|---|
| QO-01 | P1 | B: Ajustes → "Disponível para partida rápida" ligado; A procura partida rápida | B, em qualquer tela fora de partida, vê balão Aceitar / Agora não |
| QO-02 | P1 | B ignora 50s ou toca "Agora não" | Balão some e não volta para aquela sala |
| QO-03 | P1 | B aceita | Entra direto na partida de A |

### 11b. Adversário virtual na partida rápida (#105)

Pré-requisito: migração `bots_server` aplicada com o OK do John e `bots_enabled = 'test'` (só QA) durante o teste; no fim volta
para `'false'`. QA01 em `is_test = false` só durante o teste. Evidência só em contagem; nunca e-mail ou id em issue. Casos de
servidor: `supabase/tests/bots_ensaio.sql` (bloco que desfaz).

| ID | P | Passos | Esperado |
|---|---|---|---|
| BOT-01 | P0 | `bots_enabled = 'test'`, `bot_wait_seconds = 30` (agora só teto); QA01 abre partida rápida casual e espera sozinho | Entre 3 e 6 s entra em partida contra adversário com nome do pool, jogável até o fim; sem faixa de IA nem botão de treino |
| BOT-02 | P0 | QA02 com sala rápida do mesmo modo aberta; QA01 procura | QA01 entra na sala de QA02; nenhuma linha em `bot_matches` |
| BOT-03 | P0 | Bot esperado (30 s quase), QA02 abre sala aos ~25 s | Vale a partida humana; se o `cancel_quick_room` voltou `joined`, nenhum bot e nenhuma linha em `bot_matches` |
| BOT-04 | P0 | `bots_enabled = 'false'`; QA01 espera 45 s na casual e na ranqueada | Nunca entra bot; o treino com faixa de IA (#41) aparece aos 20 s como na 0.44.5 |
| BOT-05 | P0 | Ranqueada (QA01 com passe, `ranked_rating = R`), espera 3 a 6 s, vence o adversário depois de 75 s | `ranked_rating` e pontos da temporada de QA01 sobem no máximo 16 (metade do normal); nenhuma outra conta muda; com `bot_rewards_enabled = true` os dobrões (formula humana) e a milha da vitória (+5) entram, a partida custou 1 milha e o desafio do dia e as conquistas contam; bloco de ranking mostra os pontos |
| BOT-06 | P0 | Mesma partida, mas perde (ou sai pelo menu) | Perde o delta limitado; sair antes do fim é derrota |
| BOT-07 | P1 | `select bot_rating, level, ranked, status, won from bot_matches` da partida | `bot_rating` entre R-100 e R+100; nível fácil para conta nova |
| BOT-08 | P1 | 3 partidas: ver o intervalo entre jogadas do adversário | Nenhuma jogada em menos de 1,2 s; o intervalo varia; só provocações da lista (emoji ou frase pronta), nunca texto livre |
| BOT-09 | P1 | Conferir nomes das personas vistas | Passam no filtro, não são pessoa conhecida, não coincidem com `profiles.username`, não aparecem na busca de comandantes nem no ranking |
| BOT-10 | P0 | Limites do bot sem teto na fase de engajamento (`bot_ranked_daily_limit`, `bot_ranked_total_limit` e `bot_max_per_day` = 100000 desde 24/11/2026; antes 3, 10 e 10) | A quarta ranqueada do dia ainda recebe bot; para testar o corte, ponha 3 temporariamente e devolva 100000 |
| BOT-11 | P1 | Partida contra bot em andamento, `bots_enabled = 'false'` | A partida atual termina e fecha no servidor; a próxima busca já não tem bot, sem atualizar o app |
| BOT-12 | P1 | Versão 0.44.5 instalada com `bots_enabled = 'test'` | Nada quebra: só o treino de hoje |
| BOT-13 | P1 | 10 partidas contra bot: contar chamadas | No máximo `bot_wait_info`, `cancel_quick_room`, `bot_match_start` e o relato por partida; nenhuma linha nova em `online_matches` além da sala cancelada nem em `online_messages` |
| BOT-14 | P0 | Sala de amigo, código e convite mirado sem ninguém entrar | Nunca entra bot |
| BOT-15 | P0 | Chamar `record_ranked_bot_result` direto: sem linha aberta, antes de 75 s com vitória, repetida, de outra conta | Rejeita (`invalid`, `too_short`, `repeat`); Elo e ranking não mudam |
| BOT-16 | P1 | Modo avião no meio da partida contra bot ranqueada, volta no fim | Joga até o fim local; relato com até 3 tentativas; sem rede o resultado não relatado não vale ponto (a linha fecha como derrota pelo prazo) |
| BOT-17 | P1 | Resultado de partida contra bot (casual e ranqueada) | Sem "treino contra a IA" nem "nova partida"; revanche, "Ações de segurança" e "voltar ao convés" iguais aos da online (revanche: espera 2 a 6 s e "o adversário desistiu"); `docs/medicao-semanal.sql` devolve os mesmos números com e sem a partida |
| BOT-17b | P1 | Nome e botões do resultado contra bot (#119), casual e ranqueada, incluindo desistir (Encerrar) e revanche | O nome do adversário no cabeçalho da batalha ("VS. nome"), no comparativo do resultado e no convite de revanche é o mesmo da ficha "Adversário encontrado"; o resultado traz Revanche (ou "o adversário desistiu" só depois do tempo da revanche) e "Ações de segurança" (logado); nenhum "abandono" aparece sozinho antes de a partida acabar |
| BOT-18 | P0 | Busca rápida casual e ranqueada sozinho, bots ligados | Entra em 3 a 6 s (várias vezes: varia); tela de busca igual à da humana; "Adversário encontrado" com nome, retrato, patente (e pontos na ranqueada), mesmo layout da online, sem as palavras bot, IA ou virtual |
| BOT-19 | P1 | Cancelar a busca no instante em que o adversário entra (durante a chamada ao servidor) | Volta ao menu, nenhuma partida abre; a linha em `bot_matches` fecha como derrota e a milha gasta fica gasta (igual à sala cancelada) |
| BOT-20 | P1 | Batalha: cabeçalho, ritmo e posicionamento | "VS nome"; depois de confirmar a frota espera 2 a 6 s; jogadas com pausas ocasionais mais longas |
| BOT-21 | P1 | Tocar em 💬 e mandar emote ou frase pronta | Aparece na tela; o adversário responde de vez em quando só com emote ou frase da lista, nunca texto livre |
| BOT-22 | P1 | Resultado de partida contra o adversário (casual): vitória plausível | Dobrões pagos (fórmula humana, teto 500/dia somando online e bot, 250/dia do bot) e +1 milha; a entrada custou 1; XP, partidas, tiros, sequência, desafio do dia e medalhas contam como na online; botão de dobrar dobrões aparece |
| BOT-23 | P1 | Resultado: tocar em Revanche (várias vezes) | Botão "aguardando" por 2 a 6 s; em cerca de 30% abre nova partida (custa 1 milha, respeita as cotas); nas outras, "o adversário saiu"; "voltar ao convés" funciona |
| BOT-24 | P1 | "Ações de segurança" no popup e no resultado: denunciar e bloquear | Mesmo fluxo do humano e mesma mensagem final; nenhuma chamada de rede; a persona bloqueada não volta nas partidas seguintes da sessão |
| BOT-25 | P1 | 20 partidas casuais, jogador mediano | Jogador vence em torno de 60% (55% a 70%); nenhuma jogada absurda do adversário |
| BOT-26 | P0 | Chamar `award_match_any` direto: partida repetida, de outra conta, aberta, vitória < 75 s, vitória com menos de 17 acertos | `already`, `not_eligible`, `not_eligible`, `not_eligible`, `not_eligible`; nada é pago |
| BOT-27 | P1 | `bot_rewards_enabled = false` | Nada é pago e a tela mostra o mesmo "limite do dia" da online; as milhas da vitória também não entram |
| BOT-28 | P1 | Sem milha (saldo 0) | A busca já cai no popup de milhas como na online; a revanche também |
| BOT-29 | P1 | Convite de amigo: o convidado joga só contra o adversário virtual | O convite NÃO é liquidado (`referral_settle` não paga) |
| BOT-30 | P1 | Desafio da semana (`weekly_enabled = true`) com partidas contra o adversário | `weekly_progress_of` soma as partidas fechadas (ONLINE_PLAY_5) e as ranqueadas vencidas plausíveis (RANKED_WIN_3) |
| BOT-31 | P1 | App 0.44.6 com `bots_enabled = true` | Nunca recebe adversário virtual (`bot_match_start` devolve `off`); segue no treino |
| BOT-32 | P0 | Partida rápida casada com o adversário virtual (casual e ranqueada), posicionar a frota e confirmar; também a revanche contra o bot | Vai direto para a batalha, nunca abre "Passe o aparelho" (HandoffScreen); Voltar no posicionamento volta ao menu; partida online humana e modo local seguem como antes (local ainda passa o aparelho entre os comandantes) |
| BOT-33 | P1 | Resultado de partida contra o bot (casual e ranqueada), vitória e derrota (#139) | Selo discreto "Adversário virtual" abaixo da chamada e na coluna do bot do placar, com o mesmo nome da batalha; o popup "Adversário encontrado" continua sem selo; PT/EN/ES |
| BOT-34 | P1 | Resultado contra o bot: "Ver replay da mira" (#139) | Os tiros do bot aparecem em ordem sobre a sua frota, tocam sozinhos (anterior, próximo, rever); "Fechar replay" volta ao resultado; a contagem "Tiro N de M" bate com os tiros dele no placar |
| BOT-35 | P1 | Partida contra humano (casual e ranqueada) e abandono contra o bot (#139) | Humano: nenhum selo nem replay. Abandono: sem replay |
| BOT-36 | P1 | Fim de partida contra o adversário virtual, casual e ranqueada (#188) | Carta da batalha com dois tabuleiros como no ON-31 (a sua frota primeiro); o replay da mira continua logo abaixo da carta |
| BOT-37 | P1 | Fim de partida contra o adversário virtual, na carta da batalha, em EN, ES e PT (#189) | Rótulo da sua frota: "YOUR FLEET" / "TU FLOTA" / "SUA FROTA"; o do bot segue "<NOME>'S FLEET" / "FLOTA DE <NOME>" / "FROTA DE <NOME>". Nunca "YOU'S FLEET" nem "FROTA DE VOCÊ". Print de cada idioma |
| GHOST-01 | P0 | Sala `waiting` rápida de 5 dias sem presença do anfitrião; QA02 toca em Partida rápida | A sala não aparece nem aceita QA02; ele cria a própria sala ou cai no balão; nenhum WO falso |
| GHOST-02 | P0 | Sala `waiting` de código ou convite com mais de 2 dias | Fecha na limpeza; salas `7ebaf69c` e `bdabaaf2` aparecem como `abandoned` depois da migração |
| GHOST-03 | P1 | WO legítimo: anfitrião some depois de aceitar | Vitória por ausência com o texto do WO e a milha devolvida |

### 11c. Funil, gancho do fim da 1ª partida e pedido de avaliação (#137, #135, #136)

Pré-requisito: migração `funnel_counters` aplicada **antes** do app 0.48.0 (Release). Contagem pelo SQL de leitura
`select * from public.funnel_counters where day = public.brt_today() and not interno order by event, origin;` (service_role),
**antes e depois** de cada ação. Conta QA e de teste cai em `interno = true`: conferir a linha com `interno` verdadeiro, e que a
view `funnel_eventos_semanais` não a mostra. Evidência só em contagem; nunca e-mail ou id em issue.

| ID | P | Passos | Esperado |
|---|---|---|---|
| FUN-01 | P1 | Abrir a Loja pelo atalho do menu e pela moeda do topo | `store_viewed`/`menu` sobe 1 por abertura |
| FUN-02 | P1 | Convite: Amigos → "Compartilhar"; Ajustes → "Compartilhar o jogo" | `invite_shared`/`referral_card` e `invite_shared`/`settings_store` sobem 1 no toque (mesmo cancelando a folha do sistema) |
| FUN-03 | P1 | Tocar numa notificação de amigo online com o app fechado | `push_opened`/`friend_online` sobe 1 (Android) |
| FUN-04 | P1 | Convidado e aparelho sem rede executam as ações acima | Nada quebra; nada é contado |
| FUN-05 | P1 | Servidor sem a migração (ou evento fora da lista) | O app segue normal; nenhuma linha nova |
| FUN-07 | P0 | Servidor (bloco que desfaz): `funnel_open.sql` + `supabase/tests/funnel_open_ensaio.sql` na mesma execução (#186) | `RESULTADO (rollback)` igual ao esperado do cabeçalho do ensaio, sem nenhum `FALHOU` |
| FUN-08 | P1 | QA01, **instalação limpa** (desinstalar e instalar pela Play), abrir o app | `first_open`/`app` sobe 1 com `interno = false` (sem conta) |
| FUN-09 | P1 | Na boas-vindas tocar "Jogar como convidado" (QA02: "Entrar ou criar conta"); numa abertura seguinte tocar o outro botão | `welcome_guest` (ou `welcome_login`)/`welcome` sobe 1, `interno = false`; a 2ª escolha não conta |
| FUN-10 | P1 | Convidado termina a 1ª partida contra a IA (depois uma de 2 no aparelho) | `guest_first_match_done`/`ai` sobe 1; a 2ª partida não conta |
| FUN-11 | P0 | Entrar com a conta QA no mesmo aparelho | `login_ok`/`guest` (ou `welcome`) sobe 1 com `interno = true`; `first_open`, `welcome_*` e `guest_first_match_done` daquele aparelho passam de `interno = false` para `interno = true` (o não interno cai 1 cada); `funnel_eventos_semanais` não soma a conta de teste |
| FUN-12 | P1 | Sem rede: instalação limpa, abrir, escolher convidado; depois ligar a rede e reabrir (ou terminar uma partida) | Nada quebra; os eventos chegam no dia em que a rede volta, uma vez cada |
| FUN-13 | P2 | Atualizar pela Play um aparelho que já tinha a 0.49.4 com conta ou boas-vindas feita | Nenhum evento da abertura é enviado |
| FUN-06 | P2 | Célula com menos de 5 na view | `n` nulo; `funnel_convites_semanais` e `funnel_salas_fim_semanais` respondem ao service_role e não a anon nem authenticated |
| HOOK-01 | P1 | Conta nova, 1ª partida contra o adversário virtual, **vitória** | Cartão no resultado com "Vitória, comandante!"; ordem Desafio de amanhã, Revanche agora, Chamar um amigo; `first_match_end`/`bot_win` e `hook_shown`/`win` sobem 1 |
| HOOK-02 | P1 | Idem, **derrota** | Título "Frota afundada. A guerra não acabou."; ordem Revanche agora, Desafio de amanhã, Chamar um amigo; `bot_loss` e `hook_shown`/`loss` |
| HOOK-03 | P1 | Terminar uma 2ª partida (ou reabrir o app) | O cartão não volta; o botão de revanche é o de sempre |
| HOOK-04 | P1 | Tocar "Revanche agora" | Mesmo fluxo da revanche (espera, "saiu da sala" ou nova partida), sem tela extra; `hook_rematch` sobe 1 |
| HOOK-05 | P1 | Tocar "Desafio de amanhã" | O lembrete diário fica ligado (Ajustes), a permissão de notificação é pedida nessa hora (Android 13+) e o botão vira "Lembrete ligado…"; `hook_challenge` sobe 1; **sem recompensa nova** |
| HOOK-06 | P1 | Tocar "Chamar um amigo" (com conta) | Folha do sistema com o texto e o código de convite; `hook_invite` e `invite_shared`/`hook` sobem 1 |
| HOOK-07 | P2 | Sair no meio da 1ª partida contra o adversário virtual | Sem cartão; `first_match_end`/`bot_abandon` sobe 1 uma vez só por aparelho |
| HOOK-08 | P2 | Textos em PT, EN e ES | Nenhum texto do cartão usa a palavra "bot" nem promete valor de recompensa |
| HOOK-09 | P1 | iPhone: 1ª partida contra o adversário virtual | Cartão só com Revanche e, com conta, Chamar um amigo; **nenhum** pedido de permissão de notificação novo; `ios_live` não muda |
| HOOK-10 | P1 | Terminar a 1ª partida (cartão aparece), tocar "Revanche agora" e, na revanche, terminar a partida | Sem cartão na 2ª partida; ao voltar ao menu o pedido de avaliação e o check-in diário não ficam travados (`firstMatchHookOpen` falso) |
| REV-01 | P1 | Android: vitória nº 1 e nº 2 seguidas (a 2ª com 2 partidas concluídas) e voltar ao menu sem popup | Pedido de avaliação sai (a Play pode não mostrar o diálogo); `review_requested`/`win` sobe 1 |
| REV-02 | P1 | Vitória seguida de derrota e de vitória | Não pede (a derrota zera a sequência); com 3 vitórias na carreira pede |
| REV-03 | P1 | 1ª partida da conta, mesmo vencendo | Nunca pede na 1ª partida |
| REV-04 | P2 | Voltar ao menu com popup aberto (aviso, check-in) | Não pede; a vitória seguinte tenta de novo |
| REV-05 | P2 | iPhone (TestFlight) | **Não testado** pela regra da esteira (o diálogo do sistema não registra no TestFlight; `supported` só vale com o recibo de produção) |


### 11d. Batalha do Dia (#138)

| ID | P | Passos | Esperado |
|---|---|---|---|
| DAY-01 | P1 | QA01 e QA02 no mesmo dia: Menu → Batalha do Dia → posicionar → atirar nas mesmas casas | Mesmo número "#N" e mesmos acertos/erros nas mesmas casas nos dois aparelhos (frota inimiga idêntica) |
| DAY-02 | P1 | Mudar a data do aparelho para o dia seguinte (ou esperar a meia-noite de Brasília) | Número "#N+1", o botão volta a "Jogar" e o mar muda |
| DAY-03 | P1 | Aparelho em outro fuso (ex.: Lisboa) às 22h de Brasília | Mesmo número e mesmo mar de quem está no Brasil |
| DAY-04 | P1 | Terminar a batalha (vitória e, em outro dia, derrota) | Resultado mostra "Batalha do Dia #N" e "Compartilhar resultado" no lugar de "Nova partida"; a folha do sistema abre com o número, o resultado, os tiros e a linha de emoji (DAY-11), sem nome, e-mail, id, coordenada, grade posicional nem link |
| DAY-05 | P1 | Voltar ao menu depois de jogar | O botão mostra o placar ("afundou a frota em X tiros" ou "resistiu") e tocar compartilha; não dá para jogar de novo no mesmo dia |
| DAY-06 | P1 | Entrar na batalha e sair no meio (ou fechar o app) | A tentativa do dia está gasta: "Você já jogou hoje…", botão apagado |
| DAY-07 | P1 | Modo avião e convidado sem conta | Joga normalmente; nada quebra |
| DAY-08 | P2 | Sair da conta depois de jogar | Continua "já jogou hoje" (a marca é do aparelho) |
| DAY-09 | P2 | Textos em PT, EN e ES | Botão, legenda, placar e texto compartilhado no idioma, sem chave crua |
| DAY-10 | P0 | Com conta: anotar XP/patente, estatísticas da carreira, dobrões, milhas, desafio do dia e conquistas; terminar a Batalha do Dia (vitória) e voltar ao menu (#169, 0.48.4) | Nada muda; o resultado não mostra o relatório de carreira (XP, medalha) e não pede avaliação |
| DAY-11 | P0 | Terminar a Batalha do Dia com erros, acertos e ao menos um afundado, anotando a ordem; compartilhar em PT, EN e ES (#169, 0.48.4) | Depois do texto, linha em branco e um emoji por tiro na ordem jogada (🌊 erro, 🔥 acerto, 💥 afundado), 10 por linha; total de emojis = tiros; sem letra/número de casa, sem grade posicional e sem navio não atingido |
| DAY-12 | P2 | Atualizar da 0.48.3 no mesmo dia em que já jogou a Batalha do Dia (#169) | Continua "já jogou hoje" com o placar; compartilhar sai sem a linha de emoji (registro antigo), sem erro |

### 11e. Bandeira de nacionalidade (#124)

Pré-requisito: migração `profiles_country_code` (`supabase/country.sql`) aplicada **antes** do app 0.48.1 (Release).

| ID | P | Passos | Esperado |
|---|---|---|---|
| FLAG-01 | P1 | Aparelho em pt-BR, perfil sem nacionalidade: abrir o Perfil | "Sugerido: 🇧🇷 Brasil" com Confirmar, Trocar e Prefiro não mostrar; `profiles.country_code` continua nulo até Confirmar, depois 'BR' |
| FLAG-02 | P1 | Trocar → buscar "arg" → Argentina | A lista mostra Argentina; o campo vira "🇦🇷 Argentina" |
| FLAG-03 | P1 | "Prefiro não mostrar"; reabrir o Perfil e o app | Campo "Prefiro não mostrar", sem sugestão; `country_code` nulo |
| FLAG-04 | P1 | QA01 🇧🇷 e QA02 🇦🇷 na partida rápida online | "Adversário encontrado": QA01 vê "🇧🇷 x 🇦🇷" e "🇦🇷 ARGENTINA"; QA02 vê "🇦🇷 x 🇧🇷" e "🇧🇷 BRASIL" |
| FLAG-05 | P1 | Adversário sem bandeira | Popup igual ao de antes (sem linha de bandeira, sem espaço vazio) |
| FLAG-06 | P1 | 20 partidas contra o adversário virtual | Bandeira coerente com o nome (nome brasileiro 🇧🇷), parte sem bandeira, e varia |
| FLAG-07 | P1 | Placar geral e da temporada | Bandeira antes do nome de quem escolheu; sem bandeira, linha igual |
| FLAG-08 | P1 | App 0.48.0 (antigo) com a migração aplicada: jogar, sincronizar, abrir perfis | Nada falha; a bandeira gravada pela conta não é apagada |
| FLAG-09 | P1 | Ensaio SQL (Release) | `country_ensaio.sql` com todos os itens ok (código inválido ignorado, só o dono grava, app antigo não apaga) |
| FLAG-10 | P1 | Android mais antigo do QA e iPhone | A bandeira aparece como bandeira (não "BR" em letras nem quadrado) no Perfil, popup e placar; se falhar, volta ao John a decisão por imagem |
| FLAG-11 | P2 | PT, EN e ES | Rótulos e nomes de países no idioma, sem chave crua |

### 11f. Partida por turnos com amigo via link (#140)

Entrega 1 (0.48.9): só banco e regras, nada visível; `async_enabled = 'false'`. Pré-requisito: migração `async_matches`
(`supabase/async.sql`) aplicada com o OK do John. ASYNC-02 a ASYNC-15 valem a partir da entrega 2 (telas e links, com
`async_enabled = 'test'`) e da entrega 3 (push e expiração na rodada diária).

Entrega 2 (0.49.0): telas, links e página `j/`. Pré-requisitos: migração `async_status` aplicada (ensaio
`supabase/tests/async_status_ensaio.sql` verde), arquivos de verificação no ar em
`https://johncoelho.github.io/.well-known/` e `async_enabled = 'test'` só durante o teste (QA01/QA02 com `is_test = false`,
como sempre). ASYNC-05 (avisos), ASYNC-07 (teto de push) e ASYNC-23 (Universal Link no iPhone) ficam para a entrega 3; até lá a vez do outro aparece ao abrir a
partida, ao voltar do segundo plano e a cada 10 s com a tela aberta.

Entrega 3 (0.49.1): avisos por push e rodada diária. Pré-requisitos, nesta ordem: ensaio
`supabase/tests/async_push_ensaio.sql` verde (colado junto com `async.sql` antes da migração), migração `async_push`
(o arquivo `async.sql` inteiro; sobe `async_min_version` para 0.49.1), deploy da Edge `push` (lê `push_user_tokens`) e
os dois aparelhos na 0.49.1 da Play. Os avisos são em português e só chegam a aparelho com 0.49.1 ou mais nova. Para
ASYNC-05/07 o app de quem recebe fica fechado ou em segundo plano (com o app aberto o sistema não mostra o aviso; a
lista e o selo se atualizam sozinhos).

Ajuste do iPhone (0.49.3): entitlement `applinks:johncoelho.github.io` no app e no `REQUIRED_ENTITLEMENTS` do
`ios-release` (capacidade Associated Domains ligada no App ID em 29/11). ASYNC-23 roda com a 0.49.3 do TestFlight.

**Pendências antes de `async_enabled = 'true'` (OK do John):** (1) certificado v3.2 da Play no `assetlinks.json` do
repo `johncoelho.github.io` e `adb shell pm get-app-links` num Android 17; (2) ASYNC-23 verde no iPhone
(Associated Domains ligada no App ID e entitlement no app desde a 0.49.3); (3) Play Console → Segurança dos dados e App Store Connect →
rótulo de privacidade conferidos para nomes, frotas e tiros da partida por turnos; (4) `async_expire_due()` e
`purge_async()` já rodando na rodada diária (passo 0 da skill `esteira`, desde a 0.49.1) para a política de privacidade
valer.

| ID | P | Passos | Esperado |
|---|---|---|---|
| ASYNC-01 | P1 | Ensaio `supabase/tests/async_ensaio.sql` (Release; antes da migração, colado junto com `async.sql`) | Mensagem final sem `FALHOU`: frota validada no servidor, quem entra atira primeiro, acerto joga de novo e erro passa a vez (sequência `miss,hit,hit,sunk,miss`, a mesma do `AsyncRulesTest`), reenvio idempotente, terceiro e anon sem leitura, frota negada pela REST e pela RPC até o fim, prazo vencido sem mexer em dobrões, limites, tentativas e direitos |
| ASYNC-01b | P1 | App 0.48.9 com a migração aplicada e `async_enabled = 'false'` | Nada muda: online, sala de amigo e partida rápida iguais; nenhuma tela nova |
| ASYNC-02 | P1 | A cria, compartilha pelo WhatsApp; B com o app abre o link | Entra direto (Android e iPhone) |
| ASYNC-03 | P1 | B sem o app abre o link | Vai à loja certa; instala, toca de novo e entra |
| ASYNC-04 | P1 | B com app antigo abre o link | Leva a Atualizar, não entra |
| ASYNC-05 | P1 | QA01 cria e fecha o app; QA02 entra e erra o primeiro tiro | QA01 recebe "Desafio aceito" e "Sua vez"; tocar em qualquer um abre "Partidas por turnos" com a partida em "Sua vez". No banco: `push_outbox` com `kind` `async_joined` e `async_turn`, `min_version` 0.49.1 |
| ASYNC-06 | P1 | Acertar e errar na partida por turnos | Acerto joga de novo, erro passa a vez, igual ao tempo real |
| ASYNC-07 | P2 | QA02 erra, QA01 erra, QA02 erra de novo, tudo em menos de 30 min (QA01 com o app fechado) | QA01 recebe um "Sua vez" só; depois de 30 min do primeiro, o próximo erro de QA02 avisa de novo |
| ASYNC-08 | P1 | Fechar e reabrir o app | Estado e prazo iguais |
| ASYNC-09 | P1 | Prazo vencido (forçado no banco) | Expira com motivo `timeout`, saldo igual, quem esperava é avisado |
| ASYNC-10 | P1 | Fim da partida | Sem Elo, ranking ou dobrões; frota do adversário revelada só no fim |
| ASYNC-11 | P1 | Código errado repetido; link usado por terceiro | `rate_limited`; "já tem adversário" |
| ASYNC-12 | P1 | Jogador bloqueado abre o link | Não entra |
| ASYNC-13 | P1 | `async_enabled = 'false'` | Sem botão; link mostra "indisponível" |
| ASYNC-14 | P2 | B sem conta abre o link | Pede login e volta ao desafio |
| ASYNC-15 | P2 | Prévia do link no WhatsApp | Título e ícone |
| ASYNC-16 | P1 | Ensaio `supabase/tests/async_status_ensaio.sql` (Release; antes da migração, colado junto com o bloco `async_status` de `async.sql`) | Mensagem final sem `FALHOU`: `'false'` esconde, `'test'` só QA, `'true'` todos, versão abaixo de 0.49.0 recusada, nada gravado, anon sem acesso |
| ASYNC-17 | P1 | Conta comum com `async_enabled = 'test'`; conta QA com `'test'` | Comum: Online sem "Desafiar amigo por link" nem "Partidas por turnos", deque sem selo. QA: os dois botões aparecem |
| ASYNC-18 | P1 | QA01: Desafiar amigo por link → posicionar → Confirmar → Compartilhar link | Tela "Convite pronto" com o código de 8 caracteres; o compartilhamento leva `https://johncoelho.github.io/naval-battle/j/?c=CODIGO`; o convite aparece em "Aguardando o convidado" |
| ASYNC-19 | P1 | QA02 abre o link (App Link) e aceita | Popup "Fulano te desafiou (Clássico)"; Aceitar leva ao posicionamento; Confirmar abre a batalha com "Sua vez"; QA01 vê "Vez do amigo" na lista. `adb shell pm get-app-links aigamesfactory.navalbattleclassic` mostra `johncoelho.github.io: verified` |
| ASYNC-20 | P1 | Na batalha: tocar casa repetida, tocar fora da vez, perder a rede no tiro | Casa repetida e fora da vez não mandam nada; sem rede aparece "Sem ligação" e o tiro não some nem duplica ao voltar (o servidor aceita o mesmo número uma vez só) |
| ASYNC-21 | P1 | QA01 cancela um convite aberto; QA02 desiste de uma partida ativa (confirmação) | Convite vai para "Encerradas · Convite cancelado"; quem desistiu vê "Você desistiu", o outro "Vitória! Fulano desistiu", com a frota do adversário revelada; sem dobrões, milhas nem pontos |
| ASYNC-22 | P2 | Link com código inválido, link `navalbattle://j?c=` digitado no navegador, página `j/` aberta no computador | Página mostra "código inválido"; o esquema abre o app; no computador só os botões das lojas |
| ASYNC-23 | P2 | 0.49.3. iPhone (TestFlight): link no Notas/Mensagens e conferir `https://app-site-association.cdn-apple.com/a/v1/johncoelho.github.io` | O CDN da Apple devolve o arquivo com o app `G25AHMZJ7Y.br.com.navalbattle`; o toque abre o app direto. Se não abrir, a página mostra "Abrir no app" e o toque abre |
| ASYNC-24 | P2 | Voltar do sistema na lista, no convite pronto, na batalha e no posicionamento | Lista → Online; convite e batalha → lista; posicionamento desiste sem gravar nada |
| ASYNC-25 | P2 | PT, EN e ES em todas as telas novas e na página `j/` (idioma do navegador) | Textos no idioma, sem chave crua nem corte |
| ASYNC-26 | P1 | Ensaio `supabase/tests/async_push_ensaio.sql` (Release; antes da migração `async_push`, colado junto com `async.sql`) | Mensagem final sem `FALHOU`: só aparelho com 0.49.1 recebe (iPhone 0.49.0 da mesma conta fica de fora), "aceitou" não gasta o teto, "sua vez" com teto de 30 min por partida e destinatário, acerto não avisa, lembrete uma vez por prazo, expirou avisa só quem esperava, desistência e frota afundada avisam o outro, convite vencido avisa quem criou, funções internas sem acesso do app |
| ASYNC-27 | P1 | Com o app aberto em outra tela, o outro jogador erra | Sem aviso do sistema; o selo "Sua vez" do deque e a lista se atualizam; na batalha aberta o mar se atualiza |
| ASYNC-28 | P2 | Tocar no aviso no meio do posicionamento de um desafio novo | Continua no posicionamento (a frota não se perde); a lista é relida em segundo plano |
| ASYNC-29 | P2 | Forçar no banco `turn_deadline = now() + 10 h` e `host_push_at`/`guest_push_at` de quem tem a vez para 2 dias atrás; rodar `select public.async_expire_due();` duas vezes | Quem tem a vez recebe "Prazo acabando" uma vez só |
| ASYNC-30 | P2 | Desistir (QA01) e, noutra partida, afundar a frota toda (QA02); deixar um convite vencer (forçado no banco + `async_expire_due()`) | Quem venceu por desistência e quem perdeu a frota recebem "Partida encerrada"; quem criou o convite recebe "Desafio expirado" |

## 12. Economia, loja e personalização

| ID | P | Passos | Esperado |
|---|---|---|---|
| ECO-01 | P1 | Diário de bordo | Balão abre com prêmio; check-in +25 só uma vez por dia; desafio do dia conta e resgata +50 |
| ECO-01b | P0 | Diário de bordo em janela compacta (iPad rodando o app de iPhone, ou aparelho pequeno): abrir o Diário e NÃO rolar | Botão Fechar visível o tempo todo no rodapé (fixo, fora da rolagem); o conteúdo rola por cima; tocar Fechar fecha (#118) |
| ECO-02 | P1 | Milhas | 10/dia; cada partida online gasta 1; aviso em vermelho com 2 ou menos |
| LOJA-01 | P1 | Loja → abas cascos, camuflagens, habilidades, dobrões | Itens com preço; sem saldo: apagado, cadeado e "faltam ◆ X" |
| LOJA-02 | P1 | Comprar uma camuflagem | Cartão de confirmação com saldo antes/depois; item vai para o Estaleiro |
| LOJA-03 | P1 | Comprar cartucho de habilidade | Contador aumenta; usado em IA-06 |
| LOJA-04 | P1 | Aba Dobrões, conta de testador de licença, `beta_store_enabled = 'false'` (ver DOB-07) | Aparece só o Prêmio Beta; a vitrine paga não aparece |
| DOB-30 | P0 | Servidor (bloco que desfaz, `supabase/tests/dobroes_saldo_ensaio.sql`, 0.34.9, #34): abertura da carteira com servidor maior, aparelho maior, aparelho acima de 200.000, chamada repetida, compra pendente e compra que o aparelho já somou | Servidor maior vale; aparelho maior vale; acima do teto limita em 200.000; repetir não soma nem reabre; pendente entra uma vez; a que o aparelho já somou só ganha a entrega (sem soma dupla); `seeds=15/4/4` |
| DOB-31 | P0 | Servidor: conta com carteira e o cliente grava `credits`, `owned`, `fleets` (update e upsert, role `authenticated`) | `credits` e itens ficam como estavam (200, sem erro); `xp` e o resto da carreira são aceitos |
| DOB-32 | P0 | Servidor: conta SEM carteira (app antigo) | Cliente grava `credits` e é aceito; `award_online_match` devolve `no_wallet`; anúncio de vitória contra a IA segue igual |
| DOB-33 | P0 | Loja pelo servidor (`dobroes_buy`): pintura da oferta do dia, pintura repetida, cartucho 2× e item inexistente | Oferta custa 70% do preço; repetida devolve `owned` sem cobrar; cartucho cobra a cada compra; pintura de temporada/item incluso/inexistente = `not_found` |
| DOB-34 | P0 | Sem saldo: casco de 1.800, passe da temporada e pacote de milhas | Casco devolve `insufficient` sem mudar nada; passe e milhas falham com `dobroes_insufficient`, sem passe criado, sem milha somada e saldo igual |
| DOB-35 | P0 | Passe de Temporada com saldo (carteira aberta) | Debita 1.200, credita 500 de bônus, põe a pintura da estação nos itens e soma as 20 milhas |
| DOB-36 | P1 | Pacote de milhas com carteira | Debita `miles_pack_price` (100) uma vez |
| DOB-37 | P0 | Check-in e desafio do dia, duas chamadas cada | Um crédito por dia (+25 e +50), uma linha no razão |
| DOB-38 | P0 | Compra real (`apply_dobroes_purchase`) com carteira, duas vezes o mesmo token | Credita uma vez; a 2ª devolve `already` sem mexer; `dobroes_pending` mostra para o aviso "+N" |
| DOB-39 | P0 | Anúncio premiado (`apply_ad_reward`) com carteira, mesmo `transaction_id` duas vezes | Credita uma vez; a 2ª devolve `already` |
| DOB-40 | P0 | `award_online_match`: sem combate do adversário, vitória casual, repetida, ranqueada sem resultado e com derrota registrada, teto diário zerado e parcial, 4ª contra o mesmo adversário | `not_eligible`; `ok/172`; `already/172`; `no_result`; `ok/53` (o `winner_id` do servidor manda, não o relato); `capped/0`; `ok/100` parcial; `limit`. Teto diário real = 500 (`dobroes_online_daily_cap`) |
| DOB-41 | P0 | Anúncio de dobrar vitória com carteira: referência `ai:` e `online:` | `ai:` = `not_eligible` (a IA não paga); `online:` = valor do razão da sala (172, cortado em 150 pelo teto), `p_amount` ignorado |
| DOB-42 | P0 | `dobroes_open_all()` no bloco que desfaz (todas as contas) | Zero contas sem carteira depois; soma antes = soma depois (créditos + pendentes); só `service_role` executa |
| DOB-43 | P0 | Invariante e privilégios | Em toda carteira soma do razão = `credits`; `authenticated` não executa `dobroes_apply`, `dobroes_open_all` nem `dobroes_open_core` |
| DOB-44 | P0 | App 0.34.9, QA01 com saldo conhecido (anotar), primeira abertura com internet | O saldo mostrado é o mesmo (ou o maior entre servidor e aparelho); a loja funciona; conferir no banco `dobroes_wallets` (source `app`) e a linha `opening` do razão |
| DOB-45 | P0 | App 0.34.9: comprar uma pintura, um casco, um cartucho, aderir ao passe e comprar milhas, cada um uma vez | Saldo cai pelo preço (oferta do dia com 30% off); item vai para o Estaleiro; reabrir o app mostra o mesmo saldo; no banco, uma linha por compra no razão |
| DOB-46 | P0 | App 0.34.9 em modo avião: tocar em comprar na loja, passe e milhas | Aviso "Sem conexão: esta compra precisa da internet."; nada muda (nem saldo, nem item) |
| DOB-47 | P0 | Dois aparelhos (QA01 no 0.34.9 e outro no app antigo, se houver): ganho de IA e de partida online no antigo | Nada disso vale (o servidor ignora o saldo gravado); diário, desafio, compra e anúncio valem; o aparelho antigo volta ao saldo do servidor ao reabrir |
| DOB-48 | P0 | Partida contra a IA (vitória e derrota) no 0.34.9 | Resultado com XP e a nota de treino, sem linha de dobrões e sem o botão de dobrar; saldo igual |
| DOB-49 | P0 | Partida online QA01 × QA02 (casual e ranqueada, com tiros dos dois lados) | A linha de dobrões mostra "conferindo dobrões…" e depois "+N" igual ao do servidor; botão de dobrar aparece só na vitória com dobrões; saldo sobe N; sem combate: sem dobrões |
| DOB-50 | P1 | Partida online sem internet no fim (matar o sinal antes do resultado) e reabrir o app com internet | Aviso de que os dobrões serão conferidos depois; na próxima abertura o servidor paga uma vez (e não duplica se abrir de novo) |
| DOB-51 | P1 | Convidado com 500 dobrões que comprou uma pintura, depois cria conta ou entra pela 1ª vez | A pintura e o saldo (o maior com o do servidor) vão para a conta uma vez; sair da conta zera o saldo local; entrar em outra conta não leva dobrões |
| DOB-52 | P0 | Servidor: `dobroes_buy('charge', '2X', '<id>')` com o mesmo id duas vezes (resposta perdida) | Cobra uma vez (uma linha `store_charge` no razão); a repetição devolve `ok` com o saldo atual, sem cobrar; sem id, cada chamada cobra |
| DOB-53 | P0 | Servidor: `claim_feedback` de feedback aprovado (150 ou 300) sem e com carteira, e o 2º resgate | Sem carteira: devolve a linha e o saldo fica igual (o aparelho soma); com carteira: +N uma vez, uma linha `feedback` no razão; o 2º resgate não devolve linha |
| DOB-54 | P1 | App: tocar duas vezes seguidas em comprar (e confirmar) na loja | O segundo toque é ignorado, sem aviso de "sem conexão"; o botão Comprar fica desabilitado enquanto a compra corre |
| DOB-55 | P1 | App: partida online além de 3 contra o mesmo adversário, e depois do teto diário (500) | No `limit`: aviso "já foram 3 partidas recompensadas…" sem "+0"; no teto: aviso de limite diário de dobrões em pt/en/es |
| LOJA-06 | P1 | Aba Dobrões, testador, `beta_store_enabled = 'true'` (ver DOB-16) | Prêmio e, abaixo, "Pacotes pagos" com aviso de cobrança |
| LOJA-05 | P2 | Oferta do dia | Selo "-30%" no atalho; camuflagem no topo com desconto |
| EST-01 | P1 | Estaleiro: equipar casco e camuflagem | Frota do menu e da batalha mudam; prévia desliza pelas 5 classes |
| SEA-01 | P1 | Passe de temporada (gratuito) | Popup da estação pede aceite; aderir libera ranqueada |
| RANK-01 | P1 | Placar | Abas geral, temporada e Troféus; posição própria mesmo fora do topo |

### 12b. Compras de dobrões pela Google Play (#15)

Pré-requisitos (passos do John, no Play Console e no Supabase): os quatro produtos
`dobroes_bolsa`, `dobroes_bau`, `dobroes_cofre`, `dobroes_tesouro` ativos; QA01/QA02 e a lista
de testadores como testadores de licença; secret `PLAY_BILLING_SERVICE_ACCOUNT` na Edge
`dobroes-verify`. Sem eles, só DOB-10 vale. Para ligar a venda ou o Prêmio: os blocos SQL do
PR/commit de #15 (um por bloco). Compra real de teste nunca é cobrada: a Play marca como teste.
Desde 0.34.5 (#35), "testador" nos casos abaixo é conta com brinde: QA01, QA02 ou a conta do John
(`beta_eligible`); testador antigo da lista da Play ou `manual` se comporta como conta comum.

| ID | P | Passos | Esperado |
|---|---|---|---|
| DOB-01 | P0 | Venda real ligada (`real_billing_enabled = 'true'`), conta comum, Dobrões → toca num pacote | Quatro cards com o preço que a Play devolve (R$ 4,90 · 9,90 · 24,90 · 49,90); toque abre a folha da Play |
| DOB-02 | P0 | Concluir a compra de teste na folha da Play (conta de licença) | Saldo sobe exatamente a quantidade do pacote, uma vez; nenhuma cobrança |
| DOB-03 | P0 | Reabrir o app depois da compra (ou repetir a conferência) | Saldo não sobe de novo (um token, um crédito) |
| DOB-04 | P0 | Cancelar na folha da Play | Saldo não muda; nenhum erro aparece |
| DOB-05 | P1 | Fechar o app logo depois do pagamento, antes da conferência; reabrir | A compra é conferida e creditada sem o jogador tocar em nada |
| DOB-06 | P1 | Conta fora da lista de testadores com compra de teste | Nada é creditado (`not_beta`) |
| DOB-07 | P0 | Conta de testador (lista da Play), `premio_beta_enabled = 'true'`, aba Dobrões, toca "Pegar o Prêmio" | Abre sem a folha da Play; credita 6.500 uma vez ("6.500 dobrões entraram no seu cofre") |
| DOB-08 | P1 | Mesmo testador, tocar de novo no mesmo dia (ou repetir a RPC) | Aparece "Você já pegou o Prêmio de hoje" com o contador; não credita |
| DOB-09 | P1 | `premio_beta_enabled = 'false'`, conta de testador | Sem cartão do Prêmio; vitrine só se `beta_store_enabled` ligado; nada é cobrado |
| DOB-10 | P0 | Produto ausente na Play (ou Play fora) | Aba mostra "Dobrões indisponíveis agora"; nenhum cartão e nenhuma cobrança |
| DOB-11 | P2 | **Substituído na 0.45.2 (#118): no iPhone a aba Dobrões não existe; ver DOBIOS-04.** iPhone, aba Dobrões (0.33.4). (a) Conta de testador: pegar o Prêmio Beta; (b) conta de não-testador | (a) só o cartão do Prêmio, nenhum pacote; o saldo sobe 6.500 uma vez ao voltar ao app; repetir não soma. (b) "A compra de dobrões chega em breve.", sem pacote. Nada de loja simulada |
| DOB-12 | P0 | Comprar um pacote da vitrine (conta de licença), com a Play em "Processing", fechar o app (`am force-stop`) e desligar Wi-Fi e dados; depois religar e reabrir | Crédito cai uma vez ao reabrir; reabrir de novo não soma |
| DOB-13 | P0 | Servidor (bloco que desfaz): `apply_dobroes_purchase` duas vezes com o mesmo token | 1ª credita; 2ª `already` 0; token novo no mesmo dia `premio_done` 0 |
| DOB-14 | P0 | Servidor: compra de teste de conta fora de `allowed_players`; compra real com `real_billing_enabled = false` | `not_beta` 0; `billing_off` sem gravar. A conta QA (`source = 'qa'`) é elegível (#35) e não serve de conta "fora da licença": o ensaio usa QA02 sem linha em `allowed_players` |
| DOB-15 | P0 | Servidor: estado pendente (2), cancelado ou nulo; produto desconhecido; conta que não confere; promoção; teste de outro pacote sem origem (legado) | Nenhum credita (`not_purchased`, `unknown_product`, `account_mismatch`, `promo_refused`, `premio_only`) |
| DOB-16 | P0 | Testador com `beta_store_enabled = 'true'`: pacote da vitrine em licença de teste (origem `vitrine`) | Credita o pacote uma vez (`credited`); nenhuma cobrança |
| DOB-17 | P0 | Testador com `beta_store_enabled = 'false'`: pacote da vitrine em licença de teste | `billing_off`, nada gravado; Play devolve em 3 dias |
| DOB-18 | P0 | Conta `manual` em `allowed_players`, fora da licença da Play, com `beta_store_enabled = 'true'`: compra real (John, cobrança de verdade). Depois, com `beta_store_enabled = 'false'` e `real_billing_enabled = 'false'`: compra de novo | Credita o pacote 1×. Com as duas flags `'false'`: `billing_off`, nada gravado |
| DOB-19 | P0 | Servidor (bloco que desfaz): `claim_premio_beta()` com `premio_beta_enabled` `'false'` e `'true'`, duas vezes no mesmo dia | `off`; depois `premio` e `already`; `dobroes_pending` mostra 6.500 premio uma vez |
| DOB-20 | P1 | Servidor (bloco que desfaz): `dobroes_gate_licenca()` | Lista só testadores `play`/`manual` sem `device_checks` 0.33.3 ou mais novo; `app_version_at_least('0.33.10','0.33.3')` = true, `('0.33.2','0.33.3')` = false. QA (`source = 'qa'`) **não entra** no gate (`gate_qa=0`); o ensaio usa QA02 como `manual` (`gate_antes=1`, `gate_depois=0` com `device_checks` 0.33.3) e uma linha só com e-mail como `play` (`gate_play=1`). Caveat: na folha de compra da Play, tocar "Not now" não compra nem credita; nada chega ao servidor, então não conta como falha do gate nem da compra |
| DOB-24 | P0 | Servidor (bloco que desfaz, `supabase/tests/brindes_ensaio.sql`, 0.34.5, #35): `beta_eligible` e `claim_premio_beta` para QA, a conta do John, testador antigo (`play`/`manual`) e conta nova | QA 2/2 e John 1/1 elegíveis; testadores antigos 0 elegíveis; conta nova não; testador antigo recebe `not_beta` e a aba sem Prêmio nem vitrine; medalha Beta Tester e Prêmios já pagos iguais |
| DOB-21 | P1 | App 0.33.2 ou antes (sem `origem`), com a Edge atual: compra de teste de pacote | Compra de teste de pacote cai no legado (1× por dia pelo Tesouro); nada é cobrado; pacote de outro produto vira `premio_only` |
| DOB-22 | P0 | Licença QA01 (conta de teste da lista "Licenca QA"), app 0.33.3 ou mais novo, `beta_store_enabled = 'true'`: comprar cada um dos 4 pacotes da vitrine (origem `vitrine`), 1 vez cada | Cada pacote credita uma vez (`credited`): o saldo sobe a quantidade do pacote; a Play consome a compra (não fica pendente); nenhuma cobrança |
| DOB-23 | P0 | Reabrir a aba Dobrões com a compra presa da Bolsa de 18/10 (QA01, `dobroes_bolsa`, não consumida na Play). Depois, reabrir de novo | Credita 500 (`kind = test`) uma vez ao reabrir; reabrir de novo não soma. Se não entrar, conferir a Play antes de 3 dias (a Play devolve sozinha depois disso) |
| DOBIOS-01 | P0 | iPhone (TestFlight) com conta que **não** é testador → Loja → aba Dobrões (#62) | Mostra "A compra de dobrões chega em breve."; nunca fica em "Abrindo o cofre…" |
| DOBIOS-04 | P0 | iPhone 0.45.2, conta de testador/demonstração → Loja; convite de amigo marcando Ranqueada | Abas só Cascos, Camuflagens e Habilidades (sem Dobrões); nenhum texto com "beta", "teste fechado" ou "Google Play" |
| DOBIOS-02 | P0 | (até a 0.45.1) iPhone com conta de testador e Prêmio ligado → aba Dobrões → pegar | Prêmio Beta aparece como no Android; ao pegar, aviso "+N" e saldo sobe; de novo no mesmo dia mostra o retorno à meia-noite |
| DOBIOS-03 | P1 | Modo avião → abrir a aba Dobrões (iPhone e Android) | Aparece "Não consegui abrir o cofre..." com **Tentar de novo**; com a rede de volta, ao tocar a aba carrega |
| DOBIOS-10 | P0 | Servidor (bloco que desfaz): `supabase/tests/dobroes_ios_ensaio.sql`; `apply_dobroes_purchase_ios` Production com `real_billing_ios_enabled = 'false'` (conta comum e QA com as duas flags desligadas) | `billing_off`, nada gravado (`off_gravou=0`), `finish = false`; a flag nasce `false` |
| DOBIOS-11 | P0 | Servidor: flag ligada, mesma transação duas vezes; ler `dobroes_pending` | 1ª `credited` com a quantidade do produto e razão `purchase:real`; 2ª `already` 0, saldo igual; `pendente=1` |
| DOBIOS-12 | P0 | Servidor: transação revogada, produto fora dos 4, `appAccountToken` de outra conta | `not_purchased`, `unknown_product`, `account_mismatch`; nenhuma grava nem credita |
| DOBIOS-13 | P0 | Servidor: Sandbox em conta comum (flag geral ligada) e em QA com a vitrine beta desligada; repetir a comum | `sandbox_refused` nas duas, sem crédito; repetir dá `already` (grava só uma linha); `finish = true` |
| DOBIOS-14 | P0 | Servidor: Sandbox em QA com `beta_store_enabled = 'true'`; Production em QA com a flag geral desligada e a vitrine ligada | `credited` com `kind = 'test'`, `store = 'ios'`, `environment = 'Sandbox'` e razão `purchase:test`; a Production de QA credita como `real` |
| DOBIOS-15 | P0 | Servidor: regressão do Android (`apply_dobroes_purchase`, DOB-13 a DOB-23 e `dobroes_ensaio.sql`) depois da migração | Tudo como antes; nenhuma linha `store = 'play'` criada pelo ensaio do iPhone |
| DOBIOS-16 | P0 | Servidor: `apply_dobroes_refund_ios` com saldo suficiente, repetido, compra sem crédito e transação desconhecida | `refunded` com débito igual ao crédito e razão `refund:ios`; repetido `already_refunded` sem novo débito; sem crédito só marca; `unknown_purchase` |
| DOBIOS-17 | P0 | Servidor: estorno com saldo menor que a compra | Debita até zerar, saldo nunca negativo, diferença em `dobroes_refund_shortfall`; conta não é bloqueada |
| DOBIOS-18 | P1 | Servidor: `has_function_privilege` de `authenticated` e `anon` nas duas RPCs; Edge `apple-iap-notifications` com POST sem `signedPayload` válido; `dobroes-verify-ios` sem JWT | `false/false`; 400 e 401; nenhum segredo, JWS ou corpo da Apple nos logs |
| DOBIOS-19 | P1 | Edge (após o deploy, com os secrets): secrets ausentes e depois presentes; `deno test supabase/functions/_shared/appstore_test.ts` | Sem secrets: 503 `apple_unavailable`, log `secret_ausente`, nada gravado; com eles, transação inexistente devolve `not_found`; `deno test` verde |
| DOBIOS-21 | P0 | iPhone 0.47.0, `real_billing_ios_enabled = 'false'` (qualquer conta, inclusive testador/demonstração) → Loja | Só Cascos, Camuflagens e Habilidades; nenhum botão de compra; nenhum texto com "beta", "teste fechado" ou "Google Play" (igual à 0.45.2) |
| DOBIOS-22 | P0 | iPhone 0.47.0, flag ligada na conta de teste (Sandbox/TestFlight) → Loja → aba Dobrões | Aba aparece com os 4 pacotes e o **preço local da App Store**; sem aviso de cobrança da Play; desligar a flag e reabrir a Loja esconde a aba |
| DOBIOS-23 | P0 | iPhone 0.46.0, flag ligada: comprar um pacote; depois repetir a compra pendente (matar o app logo após pagar) | Credita 1x (aviso "+N", saldo sobe), só então a transação some das pendentes; reabrir o app não credita de novo |
| DOBIOS-24 | P1 | iPhone: cancelar a folha; Ask to Buy (pendente); modo avião logo depois de pagar | Cancelar não muda nada nem mostra erro; pendente mostra o texto neutro e entra quando aprovado; sem rede a compra fica aberta e é conferida na volta |
| DOBIOS-25 | P1 | Servidor: `supabase/tests/dobroes_ios_status_ensaio.sql` | `ios_desligada=false, ios_ligada=true, android_intacto=true` |
| DOBIOS-26 | P0 | Servidor: `supabase/tests/dobroes_ios_review_ensaio.sql` (depois de `dobroes_ios_review.sql`) | `publico_sem_flag=false, beta_vitrine_on=true, beta_vitrine_off=false, publico_flag_on=true, beta_flag_on=true, android_intacto=true` |
| DOBIOS-27 | P0 | iPhone 0.47.0, flag `real_billing_ios_enabled = 'false'`, `beta_store_enabled = 'true'`: conta de demonstração (`beta_eligible`) e conta comum → Loja | Demonstração vê a aba Dobrões e compra em Sandbox (`credited`, `kind = 'test'`); a conta comum não vê a aba |
| DOBIOS-28 | P0 | iPhone 0.47.0, `real_billing_ios_enabled = 'false'`, conta comum (sem `beta_eligible`) → Loja | Sem a aba Dobrões, sem botão de compra, nenhum texto com "beta", "Android" ou "Google Play" (#122) |
| DOBIOS-29 | P0 | iPhone 0.47.0, conta de revisão (`beta_eligible` + `beta_store_enabled = 'true'`), Sandbox → Loja → Dobrões; comprar cada um dos 4 pacotes | 4 cartões com o preço da Apple; `credited` 500 / 1.100 / 3.000 / 6.500, `kind = 'test'`, saldo exato; 2ª entrega da mesma transação `already` |
| DOBIOS-30 | P0 | iPhone 0.47.0, aba Dobrões aberta: varrer todo texto da vitrine, da folha de compra e das Novidades (pt, en, es) | Nenhum "beta", "Android", "Google Play" nem "Restaurar compras" |
| DOBIOS-31 | P0 | Android: regressão DOB-30 a DOB-55 com `real_ios_enabled = true` no servidor | Tudo como antes; nada novo na tela (0.47.0 só traz ajustes internos) |
| DOBIOS-32 | P1 | Apps 0.45.x e 0.46.x contra o servidor atual | Leem `dobroes_store_status` pelo nome das colunas e não quebram; sem diferença para o jogador |
| DOBIOS-33 | P1 | iPhone 0.47.0 com a lista StoreKit vazia (produtos sem estar prontos no App Store Connect ou simulador sem configuração) → aba Dobrões | Mostra "Dobrões indisponíveis agora…" e o botão **Tentar de novo**; tocar relê a lista; nunca tela em branco nem preço de reserva |
| DOBIOS-34 | P1 | iPhone 0.47.0, Edge `dobroes-verify-ios` fora do ar (sem secrets) → comprar em Sandbox | A compra não é finalizada (`finish` só depois do servidor); com a Edge de volta, a transação pendente entra uma vez só |
| DOBIOS-35 | P1 | App Store Connect → notificação de teste (estorno) para `apple-iap-notifications` | `refunded` com débito igual ao crédito (razão `refund:ios`); saldo nunca negativo |
| DOBIOS-20 | P1 | Fatia 2 (app, Sandbox em aparelho/TestFlight, só depois de ligar a flag `real_billing_ios_enabled` na conta de teste): comprar cada pacote com a conta QA; recusar na folha; Ask to Buy; modo avião no meio; reembolso por notificação de teste do App Store Connect | Credita 1x e só então finaliza; cancelar não grava; pendente fica sem finalizar e entra depois; Edge fora não perde a compra; o estorno debita pelo `apple-iap-notifications` |

#### Roteiro da #93: ligar a venda real de dobrões (Android)

Ordem fixa: um passo só começa com o anterior verde e a evidência colada na #93. Passos marcados
**[OK do John]** param até ele dizer sim naquele momento (regra "confirmar antes de rodar"); o time
nunca muda `real_billing_enabled`, `premio_beta_enabled`, `beta_store_enabled` nem a lista de licença
por conta própria. Evidência nunca leva e-mail, `user_id`, token de compra, JWT ou valor de secret:
só contagens, status, etapa e prints com e-mail borrado. Prints sobem por `tools/qa-evidencia.sh`.

| Passo | Quem | O que fazer | Esperado | Evidência na #93 |
|---|---|---|---|---|
| a) Pré-voo | Dev/QA | `bash tools/dobroes-prevoo.sh` (só leitura; confere flags, gate, carteiras, razão, produtos, migrações, `app_releases`, Edge e secret) | OK em divergência, produtos, migrações, `app_releases`, Edge e secret; `real_billing_enabled = false`. FALHA esperada até os passos seguintes: gate (decisão sobre quem ainda está sem 0.33.3) e contas sem carteira (passo f) | A saída inteira do script, com data e hora |
| b) DOB-30 a DOB-55 | QA | Servidor (DOB-30 a DOB-43, DOB-52, DOB-53): `supabase/tests/dobroes_saldo_ensaio.sql` no bloco que desfaz. Aparelho (DOB-44 a DOB-51, DOB-54, DOB-55) no QA01/QA02 com o app da Play | Todos como na tabela acima; o ensaio termina com a mensagem de rollback e nada fica gravado | A mensagem do ensaio; tabela caso a caso (OK/FALHA) com prints dos casos de aparelho |
| c) DOB-14 (só servidor) | QA | `supabase/tests/dobroes_ensaio.sql` no bloco que desfaz (linhas `nao_beta_teste` e `nao_beta_real`) | `nao_beta_teste=not_beta`, `nao_beta_real=billing_off`, nada gravado | A mensagem do ensaio |
| d) Prova do secret pela etapa gravada | QA | Se houver JWT de sessão QA01 obtido **sem digitar senha**: `POST` na Edge `dobroes-verify` com `{"product_id":"dobroes_bolsa","purchase_token":"<texto inválido de 20+ caracteres>","origem":"vitrine"}`. Sem esse JWT, a prova é a 1ª compra do passo e. Nos dois casos, ler Logs da Edge (evento `dobroes_verify_falha`) na janela da chamada | Secret funciona: resposta `not_found` ou `play_error` 400/410 com `compra_api` no log (passou do OAuth). Não funciona: `play_unavailable` 503 com etapa `secret_ausente`, `secret_invalido`, `chave_privada`, `oauth` ou `rede`; `compra_api` 401/403 = conta de serviço sem permissão financeira | Só o código HTTP, o `status` da resposta e a etapa do log |
| e) DOB-02, DOB-03, DOB-22 (licença) | QA | QA01 (testador de licença, `beta_store_enabled = 'true'`): comprar a Bolsa (DOB-02), reabrir o app (DOB-03), depois os 4 pacotes da vitrine (DOB-22). A compra de licença grava `kind = 'test'`, não `'real'` | Cada pacote credita 1× a quantidade; reabrir não soma; folha da Play diz que é teste (sem cobrança); a Play consome a compra | Print da folha da Play (cartão de teste) e do saldo; contagem `select kind, count(*), sum(credited) from dobroes_purchases where day = brt_today() group by kind` (sem `user_id`); linhas do razão (`reason`, `delta`) |
| f) **[OK do John]** `dobroes_open_all()` real | Release/Tech Lead | Antes: o ensaio DOB-42 (bloco que desfaz). Com o OK: `select public.dobroes_open_all();` como dono no SQL Editor. Depois: `bash tools/dobroes-prevoo.sh` de novo | Retorno = número de contas abertas (13/11: 138 sem carteira com saldo); pré-voo com 0 contas sem carteira e 0 divergentes | O número devolvido e a saída do pré-voo depois |
| g) DOB-18 | John + QA | Conta do John fora da licença, `beta_store_enabled = 'true'`: compra real da Bolsa (cobrança de verdade, feita pelo John). **[OK do John]** para a segunda parte, com `beta_store_enabled` e `real_billing_enabled` em `'false'`: comprar de novo | Credita 500 uma vez (`kind = 'real'`); com as duas flags `'false'`: `billing_off`, nada gravado. Voltar `beta_store_enabled` ao valor anterior no fim | Contagem por `kind` do dia; status da segunda tentativa; valores das flags antes e depois |
| h) **[OK do John + #92 concluída]** Ligar a venda e DOB-01 | Release | Só com a #92 fechada (perfil de pagamentos, DSA, impostos, reembolso) e o OK na hora: `update public.app_config set value = 'true' where key = 'real_billing_enabled';`. Depois, DOB-01 com conta comum (sem brinde), só até a folha da Play, sem concluir | Quatro cards com o preço da Play (R$ 4,90 · 9,90 · 24,90 · 49,90); toque abre a folha da Play | Valor da flag antes e depois, com data e hora; print dos 4 cards |
| i) Conferência do dia seguinte | QA/Release | Play Console → Pedidos do dia anterior x `select kind, count(*), sum(credited) from dobroes_purchases where day = brt_today() - 1 group by kind` e a lista de `order_id` com `kind = 'real'` (só os ids de pedido, sem conta) | Cada pedido cobrado na Play tem 1 linha `real` com o mesmo `order_id`; nenhuma linha `real` sem pedido; nenhum pedido reembolsado com saldo creditado (estorno: ver nota) | Contagem dos dois lados e a lista de `order_id` conferida (quantidade igual) |

Notas do Tech Lead (13/11): (1) o critério de aceite 1 da #93, feito com conta de licença, gera
`kind = 'test'` e não `'real'`; a linha `real` só aparece no passo g (compra do John) ou depois do
passo h. (2) Estorno (pedido reembolsado na Play) **não está implementado**: a Edge não lê as compras
anuladas, então um reembolso não tira os dobrões. Vira issue própria; até lá, o passo i confere o
reembolso à mão.

### 12h. Contas internas fora da medição (#96)

Servidor e relatório; nenhum caso de aparelho. Pré-requisito: migração `internal_accounts` aplicada com o OK
do John e a chave `internal_accounts` preenchida no banco (skill `beta-testers`). Evidência só em contagem:
nunca e-mail, user_id ou apelido em issue.

| ID | P | Passos | Esperado |
|---|---|---|---|
| MED-01 | P0 | Servidor (bloco que desfaz): `internal_accounts.sql` + `supabase/tests/internal_accounts_ensaio.sql` na mesma execução | `RESULTADO (rollback)` igual ao esperado do cabeçalho do ensaio, sem nenhum `FALHOU` (passada 1/1/0, D nasce interna, view t/t/f a 4.90, anon e authenticated negados, service_role lê 3, trava, `is_test_user` inalterado, medição só com C e alerta 1) |
| MED-02 | P0 | Depois da aplicação: `select kind, valor_brl, interna, teste from dobroes_purchases_com_origem where kind = 'real' order by data` (como dono do banco) | A compra real de 18/10 aparece com `interna = true` e `valor_brl` do pacote; a view não tem e-mail, `purchase_token` nem `order_id` |
| MED-03 | P0 | Rodar `docs/medicao-semanal.sql` (como no cabeçalho dela, workdir temporário) antes e depois de marcar a conta do dono | Linha `sem_interna`/`fechada`: `perfis_reais` cai 1 e `compras_real_externas_acum` e `receita_bruta_acum_brl` perdem a compra de 18/10 (R$ 4,90 a menos); `com_interna` continua com ela; alertas sem `COMPRA_REAL_EXTERNA` e `alerta_real_nao_marcada` = 0 |
| MED-04 | P0 | Com QA01 em `is_test = false` (durante um teste), rodar a medição | QA01 continua fora de `sem_interna` (é interna pelo `allowed_players` 'qa'); ao voltar `is_test = true`, nada muda na linha |

### 12d. Anúncios premiados opcionais (#29)

Pré-requisitos: `ads_enabled = 'true'` só durante o teste (volta a `'false'` no fim, sempre);
URL da Edge `ads-reward` no SSV dos 4 blocos do AdMob; QA01/QA02 em `allowed_players` com
`source = 'qa'` (anúncio de teste, rótulo "Test Ad"). **Nunca tocar em anúncio real** (clique
inválido suspende a conta AdMob). Servidor: `supabase/tests/ads_ensaio.sql` (bloco que desfaz).

| ID | P | Passos | Esperado |
|---|---|---|---|
| ADS-01 | P0 | `ads_enabled = 'false'`: vencer, abrir o Diário, ficar sem milha | Nenhum botão de anúncio aparece |
| ADS-02 | P0 | Ligado, **vitória online** (`online:<sala>`; contra a IA o servidor devolve `not_eligible`, a IA não paga) que rendeu 130: tocar "DOBRAR DOBRÕES" e assistir até o fim | +130 uma vez ("130 dobrões entraram no seu cofre"); o botão some daquela tela |
| ADS-03 | P0 | Vitória online que rendeu 205: dobrar | +150 (`ads_win_double_cap`) |
| ADS-04 | P0 | Duas vitórias online já dobradas hoje; vencer a terceira online | Sem botão de dobrar |
| ADS-05 | P0 | Derrota, 2 jogadores, rede local, vitória sem combate, vitória por ausência do outro (queda na batalha, saída no posicionamento e WO de quem não entrou, #85), online acima de 3 por adversário | Sem botão de anúncio |
| ADS-06 | P0 | Check-in feito: "DOBRAR CHECK-IN" e assistir; repetir no 7º dia | +25; no 7º dia continua +25 (o bônus de 300 não dobra) |
| ADS-07 | P0 | Desafio resgatado: dobrar | +50; o botão não volta no mesmo dia |
| ADS-08 | P0 | Saldo de milhas 0: "GANHAR 1 MILHA" e assistir | Saldo 1 (do servidor); entra numa partida online |
| ADS-09 | P1 | Duas milhas por anúncio hoje e saldo 0 de novo; abrir o aviso | "Limite de anúncios de hoje atingido."; sem botão |
| ADS-10 | P0 | Qualquer botão: fechar o anúncio antes do fim | "Anúncio fechado antes do fim: sem prêmio desta vez."; nada credita; o limite não diminui |
| ADS-11 | P1 | Sem rede ou sem anúncio disponível: tocar o botão | "Nenhum anúncio disponível agora…", sem popup de erro; "Continuar" funciona |
| ADS-12 | P0 | Servidor: `apply_ad_reward` sem assinatura (Edge), com vale de outra conta, vencido, usado ou inventado | Nada credita (`403`, `user_mismatch`, `expired`, `used`, `unknown_vale`); log da Edge só com etapa e motivo |
| ADS-13 | P0 | Servidor: o mesmo `transaction_id` duas vezes | Crédito uma vez (`already`); `dobroes_pending` com um token `ad:` |
| ADS-14 | P1 | Máximo do dia (6 anúncios ou 375 dobrões) | Nenhum botão; à meia-noite de Brasília os limites voltam |
| ADS-15 | P0 | QA01/QA02 ou o build `.preview`: abrir qualquer anúncio | Anúncio de teste do Google ("Test Ad") |
| ADS-16 | P2 | Região que exige consentimento (VPN UE): primeiro anúncio; depois Ajustes → "Privacidade dos anúncios" | Formulário do UMP antes do anúncio; o botão dos Ajustes o reabre (no Brasil: "Sem ajuste de privacidade…") |
| ADS-17 | P1 | Anúncio assistido com a confirmação atrasada (> 20 s) | "O prêmio entra assim que o Google confirmar."; o crédito aparece na próxima abertura, sem somar duas vezes |
| ADS-18 | P1 | iPhone: vencer, ficar sem milhas | Sem botão de anúncio |
| ADS-19 | P0 | Menor (build `.preview` com `-PageFake=teen` ou `child`): vencer e tocar no botão de anúncio | UMP sem formulário; anúncio de teste carrega; `npa=1` na requisição (o tratamento TEEN/CHILD é conferido no ADS-26); o prêmio credita normalmente |
| ADS-20 | P1 | Conta adulta (`-PageFake=adult`) e sem sinal (`-PageFake=unknown`, ou app da Play sem compartilhar) | Adulta: anúncio sem `npa` nem marca de menor. Sem sinal: igual a menor (não personalizado). Nenhum texto novo no jogo; o aviso da Play, se vier, só depois do toque no anúncio |
| ADS-21 | P1 | Servidor: `ads_min_app_version = '0.34.7'` e conta com último aparelho `0.34.6` (ensaio `ads_ensaio.sql`) | `ads_status` desligado e `ad_reward_start` devolve `off`; com `0.34.7` libera; chave vazia = sem gate. Ligar só com o OK do John |
| ADS-22 | P0 | App da Play 0.43.1 instalado: `adb shell dumpsys package aigamesfactory.navalbattleclassic` | Lista `com.google.android.gms.permission.AD_ID` e as três `ACCESS_ADSERVICES_*` (#40) |
| ADS-23 | P0 | Servidor (ensaio `ads_ensaio.sql`, casos `robo_off`, `qa_is_test_on`, `comum_true`, `teste_*`): com `'true'`, conta `is_test` fora do QA; QA com `is_test`; conta comum. Robô da Play (relatório de pré-lançamento) abrindo o app | Robô `off` e sem botão; QA `on` com anúncio de teste; conta comum `on` com bloco real. Com `'test'` nada muda |
| ADS-24 | P0 | Com `ads_enabled = 'test'` no app da Play (QA01/QA02 em emulador): fazer um anúncio em cada um dos 4 lugares (vitória online, check-in, desafio, milha) | Um vale `applied` com `transaction_id` em cada um dos 4 lugares (prova o SSV nos 4 blocos reais) |
| ADS-25 | P1 | Servidor: `'true'` com `ads_min_app_version = <versionName da #40>`; conta com último aparelho `0.43.0` (ensaio, casos `gate_0430`, `gate_0431`) e a produção antiga | 0.43.0 ou anterior (sem a AD_ID): `ads_status` e `ad_reward_start` `off`, sem botão; versão da #40: libera. Só virar `'true'` com o OK do John |
| ADS-26 | P0 | Tratamento de idade do AdMob (#53): um build `.preview` por faixa (`-PageFake=child`, `teen`, `adult`, `unknown`) em QA01 e QA02; vencer e tocar no botão de anúncio | Em cada faixa o anúncio de teste carrega, fecha com prêmio e o crédito entra. Mapeamento esperado: adulto UNSPECIFIED, `teen` e `unknown` TEEN, `child` CHILD (provado no teste de unidade `cadaFaixaTemOTratamentoDoAdMob`); sem log da faixa (a idade não vai para log). Adulto depois de menor na mesma sessão não se reproduz com `-PageFake` (fixo no build); garantido pelo `Builder` novo com UNSPECIFIED explícito a cada pedido |
| ADS-27 | P1 | Depois da migração `ad_reward_report` e do app 0.44.2 (QA01, anúncio de teste): (a) assistir até o fim; (b) fechar antes do fim; (c) modo avião no carregamento. Depois `docs/medicao-vales.sql` (ou `select client_outcome, status from ad_vales order by created_at desc limit 3`, como dono do banco) | (a) `earned` e `applied` em até 1 min; (b) `closed_early` e `pending` sem crédito; (c) `unavailable`. O fluxo e os avisos do jogador não mudam; app 0.44.1 ou anterior deixa `client_outcome` nulo. Ensaio do servidor: casos `report_*` de `ads_ensaio.sql` |
Nota do QA (04/11, 0.43.3): com carteira (#34) a vitória contra a IA (`ai:`) devolve `not_eligible`, porque a IA não paga; ADS-02, 03 e 04 valem para vitória **online** (`online:<sala>`). O `ads_ensaio.sql` agora usa salas online de ensaio nesses casos (#74). O ensaio agora zera `ads_min_app_version` dentro do bloco antes do caso `gate_vazio`, então ele dá `true` mesmo com o gate real da #40 ligado. No anúncio de teste do emulador não há botão de fechar antes do prêmio (o Voltar pula para o anúncio 2 e credita), então ADS-10 na tela é N/A; o servidor cobre (`fechou_nao_gasta=0`).
| REV-01 | P1 | Build debug `-PreviewFake=true` (dados limpos), carreira com 2 vitórias: vencer a 3ª partida contra a IA e voltar ao menu (#45) | O fluxo falso de avaliação roda uma vez ao voltar ao menu; nada aparece dentro da partida nem na tela de resultado |
| REV-02 | P1 | Logo depois, vencer outra partida e voltar ao menu (mesmo dia) | Não pede de novo (30 dias); o jogo segue normal |
| REV-03 | P1 | Dados limpos, 3 vitórias já feitas, perder a partida e voltar ao menu | Não pede depois de derrota |
| REV-04 | P0 | APK minificado (`assembleRelease -PqaSign`) com a lib real: vencer a 3ª partida e voltar ao menu | Abre o fluxo ou não mostra nada (cota da Google); o jogo não trava nem fecha, logcat sem `FATAL EXCEPTION` |

### 12c. Conferência de instalação por push (#26)

Conferência da lista da Play, só para o John (indicador; o número oficial é o do Play Console).
Rodar `select public.push_check_run();` (SQL) e depois `select * from public.testers_install_report();`.

| ID | P | Passos | Esperado |
|---|---|---|---|
| CHK-01 | P1 | Rodar a conferência com QA01 instalado | Conferência roda; nenhuma notificação aparece no QA01 |
| CHK-02 | P1 | Desinstalar o app no QA02 e rodar a conferência | Relatório mostra `desinstalado` para QA02 (prova do `validate_only`) |
| CHK-03 | P1 | Reinstalar no QA02, abrir, rodar a conferência | Relatório mostra `instalado` com o token novo; o antigo não conta |
| CHK-04 | P2 | Relatório completo | Uma linha por testador da lista da Play; sem iPhone, `manual` nem `qa` |
| CHK-05 | P1 | **PENDENTE do passo 0 na skill `esteira`** (o John inclui). Depois, rodada num dia com conferência: 1ª rodada (depois das 8 h) dispara; 2ª rodada, ~30 min depois | 1ª devolve "Conferência de instalação disparada"; 2ª devolve o resumo com contagens e usuários, sem e-mail; a 3ª rodada do dia devolve nada |
| CHK-06 | P1 | Token `unregistered` (QA02 desinstalado) e um envio real (ex.: FR-02 ou PUSH-01) | A `push` marca o token (não apaga a linha) e o envio seguinte pula esse token; reinstalar e registrar zera a marca |

### 12e. Conquistas e placar do Google Play Games (#48)

| ID | P | Passos | Esperado |
|---|---|---|---|
| PGS-01 | P0 | v0.40.0 da Play (IDs vazios), abrir e jogar uma partida contra a IA | App abre e joga; nenhuma tela do Play Games; Perfil sem o atalho "Conquistas"; logcat sem `FATAL EXCEPTION` |
| PGS-02 | P1 | **Só na versão de ativação**, QA01 como testador do Play Games: abrir o app | Aparece o "Bem-vindo de volta" do Play Games (conferir o login automático já na primeira abertura, sem botão de entrar) |
| PGS-03 | P1 | Ativação: vencer a 1ª partida contra a IA | Aviso de conquista "Primeira vitória" do Play Games |
| PGS-04 | P1 | Ativação: Perfil → Conquistas | Abre a lista do Play Games com o progresso de navios afundados (até 100) e a recuperação da carreira feita |
| PGS-05 | P1 | Ativação: ranqueada QA01 x QA02 | A pontuação da temporada aparece no placar "Ranqueada: melhor pontuação" |
| PGS-06 | P0 | APK minificado (`assembleRelease -PqaSign`) com a lib real | Nada some pelo R8: login, conquista e placar funcionam |

### 12f. Push no iPhone pelo APNs (#14)

Só pelo **TestFlight/App Store** (produção do APNs); o build sem assinatura e o build local do Xcode não recebem. Pré-requisito do John: Edge `push`
publicada. Regressão do Android junto: a QA01 recebe o mesmo envio.

| ID | P | Passos | Esperado |
|---|---|---|---|
| PSH-IOS-01 | P0 | Abrir o app no iPhone com a permissão concedida | `push_tokens` ganha uma linha `platform = 'ios'` com o token (hex de 64+ caracteres) |
| PSH-IOS-02 | P0 | Pedido de amizade ou convite de partida para o iPhone com o app fechado | Chega o aviso com o mesmo texto do Android; `push_outbox.result` traz `ios:200` (e `200` para o Android da conta) |
| PSH-IOS-03 | P0 | "Receber convites" desligado nos Ajustes → chegar um convite | Nenhum aviso no iPhone, como no Android |
| PSH-IOS-04 | P1 | Tocar no aviso "amigo online" (app fechado e em segundo plano) | O app abre na tela de Amigos; outros avisos só abrem o jogo |
| PSH-IOS-05 | P1 | `daily_invite` com iPhone registrado: o QA enfileira o aviso **só para uma conta** (nunca dispara o broadcast das 12h, que vai para todos); a janela 11h-15h e o limite de uma vez por dia são do remetente do broadcast | O iPhone recebe; tocar só abre o jogo |
| PSH-IOS-06 | P1 | Negar a permissão de aviso → fechar e abrir o app várias vezes | Não pede de novo; segue sem erro; o token continua registrado |
| PSH-IOS-07 | P1 | Linha de `push_outbox` com token iOS falso (`BadDeviceToken`) e outro aparelho na mesma conta | O token falso fica `check_status = 'unregistered'`; o outro aparelho recebe; `new_version` nunca vai ao iPhone |

### 12g. Batalha do Dia (#138)

Regras confirmadas pelo John no chat em 23/11/2026: uma tentativa por dia, sem recompensa, virada 00:00 de Brasília (UTC-3), grade só com tiros, convidado joga.

| ID | P | Passos | Esperado |
|---|---|---|---|
| BDD-01 | P0 | Dois aparelhos (QA01 e QA02), mesmo dia: abrir a Batalha do Dia e conferir o mar | Frota inimiga idêntica nos dois |
| BDD-02 | P0 | Passar o relógio para depois de 00:00 de Brasília do dia seguinte | Novo número do dia e mar diferente; botão liberado de novo |
| BDD-03 | P0 | Terminar a batalha e voltar ao menu | O botão mostra o resultado e não deixa jogar de novo no mesmo dia |
| BDD-04 | P0 | Começar a batalha e fechar o app no meio; reabrir | A tentativa do dia está gasta (não repete) |
| BDD-05 | P0 | Terminar a Batalha do Dia com conta: conferir dobrões, milhas, patente/XP, desafio do dia e conquistas | Nada muda (sem recompensa nenhuma) |
| BDD-06 | P0 | Compartilhar o resultado | Abre o menu do sistema; texto só com número do dia, placar e grade de tiros (acerto, erro, afundado); sem apelido, e-mail, id nem navio não atingido |
| BDD-06b | P0 | Terminar uma Batalha do Dia com acertos, erros e um afundado; compartilhar e comparar com a sequência jogada | O texto traz um emoji por tiro, na ordem jogada (acerto, erro, afundado); sem coordenadas, sem letra/número de casa, sem grade posicional e sem navio não atingido; mesmo resultado em PT, EN e ES |
| BDD-06c | P1 | Android: terminar a Batalha do Dia e compartilhar; abrir o link no fim da mensagem | O texto termina com o link da Play (`referrer` com `utm_source=batalha_do_dia`), depois de uma linha em branco; a ficha abre. No iPhone o texto sai sem link |
| BDD-06d | P1 | Terminar a Batalha do Dia com erros, acertos e um afundado (#138, 0.48.6) | A tela de resultado mostra, abaixo de "Batalha do Dia #N" e acima de "Compartilhar resultado", a mesma sequência de emoji do texto compartilhado (um por tiro, na ordem, 10 por linha); sem coordenada nem grade posicional. Registro antigo (0.48.1 a 0.48.3): sem a linha, sem espaço vazio |
| BDD-07 | P1 | Modo avião | A Batalha do Dia abre, joga e grava o resultado |
| BDD-08 | P1 | Sem conta (convidado) | Joga e compartilha sem exigir login |
| BDD-09 | P1 | Fuso do aparelho em outro país | Mesmo mar e mesmo número do dia de quem está em Brasília |

## 13. Ajustes, notificações, feedback e idioma

| ID | P | Passos | Esperado |
|---|---|---|---|
| SET-01 | P1 | Trilha e efeitos | Toggles separados funcionam na hora |
| SET-18 | P1 | Ajustes → "Música na batalha" (#170), no Android e no iPhone: (a) padrão; (b) Tema do menu, menu → posicionamento → batalha; (c) Tema do menu com um lado em 1 navio; (d) Combate com 1 navio; (e) trilha desligada; (f) segundo plano e volta na batalha; (g) fechar e reabrir; (h) PT, EN, ES | (a) Combate selecionado e trilha de combate com ondas, como antes; (b) a mesma faixa continua sem recomeçar nem silêncio e abaixa na batalha (tiros e alarmes audíveis por cima), ondas por baixo; (c) a música não muda; (d) entra a intensa; (e) silêncio nas duas opções e a escolha fica esmaecida; (f) para e retoma nas duas opções; (g) a opção persiste; (h) textos traduzidos, sem corte |
| SET-02 | P1 | Idioma EN e ES | Todas as telas visitadas trocam na hora, sem texto cortado; voltar para PT |
| SET-08 | P1 | Instalação nova (sem dados) com o aparelho em **English**; abrir o jogo (#131) | Menu, Ajustes e telas em EN; chip EN selecionado em Ajustes → Idioma |
| SET-09 | P1 | Instalação nova com o aparelho em **Español (México)**; depois repetir com **Español (Latinoamérica, es-419)** | Tudo em ES; chip ES selecionado |
| SET-10 | P1 | Instalação nova com o aparelho em **Português (Brasil)** | Tudo em PT; chip PT selecionado |
| SET-11 | P1 | Instalação nova com o aparelho em **Français** (ou outro idioma fora de pt, en, es) | Tudo em EN |
| SET-12 | P1 | Aparelho em English, jogador que **já escolheu PT** nos Ajustes (ou atualizou o app com PT gravado); fechar e abrir | Segue em PT |
| SET-13 | P1 | Aparelho em English, entrar em conta da nuvem com `lang_code = es` | O app mostra ES |
| SET-14 | P1 | Abrir em EN pela detecção, trocar para PT nos Ajustes, fechar e reabrir | Segue em PT (a detecção não sobrescreve) |
| SET-16 | P1 | Ajustes em **Español**, **English** e **Português**, em 1080x1920 e num aparelho estreito (360 dp): todas as linhas com selo ligado/desligado (#162) | O selo ("ACTIVADO", "DESACTIVADO", "DESLIGADO") fica numa linha, sem cortar palavra; o rótulo da esquerda é que quebra por palavras |
| SET-17 | P2 | iPhone (TestFlight): Ajustes; conta nova sem convite carregado, fim da 1ª partida contra o adversário virtual (#166) | Ajustes **sem** "Compartilhar o jogo"; no cartão do gancho, "Chamar um amigo" só aparece com conta e código de convite e abre a folha do sistema; nenhum botão fica mudo. Android: "Compartilhar o jogo" continua nos Ajustes e abre a folha com o link da Play |
| SET-15 | P1 | SET-08 a SET-11 no **iPhone** (Ajustes → Geral → Idioma e região) | Mesmos resultados do Android; "não testado" só se não houver aparelho |
| SET-03 | P1 | Testar notificação | Notificação chega em ~5s com o app em segundo plano |
| SET-04 | P1 | Bloquear notificações no sistema | Ajustes mostra aviso com atalho para o sistema |
| SET-06 | P1 | Ajustes → Online (conta nova ou existente) | "Avisar quando um amigo ficar online" aparece ligado; com "Receber convites" desligado fica inativo (#19) |
| SET-05 | P2 | Sobre → Novidades / Compartilhar | Lista de versões; compartilhar abre a folha do sistema com o link da loja |
| SET-07 | P1 | Sobre → Novidades, em PT, EN e ES (#31) | A primeira linha é a versão instalada (hoje 0.34.0) e a lista chega até ela (0.26.0 a 0.34.0), em ordem decrescente, textos no idioma escolhido; sem rede a tela abre igual |
| PUSH-01 | P1 | Com o app fechado em B, A faz FR-02/FR-05 | Notificação do sistema aparece em B; tocar abre o jogo |
| PUSH-02 | P2 | Tocar na notificação com o jogo minimizado (não fechado) | Volta para o jogo onde estava, sem passar pela abertura de novo |
| ABL-01 | P1 | Tático: ativar Barragem dupla e acertar o 1º tiro | A barragem continua valendo: um erro depois ainda dá o tiro extra |
| FB-01 | P1 | Feedback (logado) → tocar no **meio** da caixa de texto e digitar | Teclado abre em qualquer ponto da caixa; envio confirma; aparece em `public.feedback` |
| FB-02 | P2 | Feedback deslogado | Botão "Entrar ou criar conta" leva ao Perfil |
| LAUNCH-01 | P1 | Com `launch_notice_enabled = 'false'`, abrir o app (Android) em conta de testador e em conta nova | Nenhum aviso de lançamento (#36) |
| LAUNCH-02 | P1 | Ligar o interruptor (`'true'`), reabrir em conta da lista de testadores | Popup "Naval Battle Classic chegou à Google Play!" com o agradecimento (dobrões e brindes continuam; tudo pago a partir de agora), no deque, depois do popup de atualização e antes de temporada/feedback/Diário |
| LAUNCH-03 | P1 | Tocar em "Entendi" (ou no voltar do sistema), fechar e reabrir; depois abrir em outro aparelho com a mesma conta | Não volta (marca no servidor, `launch_notice_seen` com 1 linha) |
| LAUNCH-04 | P1 | Conta nova (fora da lista, sem aparelho iPhone, sem medalha com corte) | Popup com a boas-vindas, não o agradecimento |
| LAUNCH-05 | P1 | Convidado (sem login) | Boas-vindas; depois de "Entendi" não volta naquele aparelho |
| LAUNCH-06 | P1 | Durante partida e com convite de amigo na tela | O aviso não abre por cima; abre no deque depois |
| LAUNCH-07 | P1 | iPhone: conferido **só no servidor**, com o interruptor ligado dentro de um bloco que desfaz (ligar de verdade avisaria todo o Android) | `launch_notice_status` para ios devolve `enabled = false`; nenhum aviso no iPhone |
| LAUNCH-08 | P2 | Aviso e popup de nova temporada juntos | Aviso por cima; ao tocar "Entendi" o convite da temporada aparece embaixo, sem piscar |

## 13b. Smoke de regressão antes de promover (regra do John, 07/11)

"Antes de liberar pra Android, testa os fluxos básicos do app no emulador, para evitar quebrar a experiência." Vale para toda versão que mexe em **tema, fonte ou fluxo comum** (e foi exigido, de forma bloqueante, para a 0.43.6: #80 e #81). O QA roda no **Android, QA01/QA02, na versão da Alpha**, e só com o smoke atestado o Release pode promover (e ainda com o OK do John).

| # | Fluxo | Casos do plano | Esperado |
|---|---|---|---|
| 1 | Abrir e entrar | INST-03, AUTH-01, AUTH-03 | Abre, entra e continua logado |
| 2 | Menu | NAV-01, NAV-02 | Tudo visível e navegável |
| 3 | Vs IA completa: posicionar, atirar, terminar, resultado | IA-01 a IA-04 | Partida fecha e o relatório aparece |
| 4 | Dois jogadores no mesmo aparelho | LOC-01, LOC-02 | Tela de passagem e batalha funcionam |
| 5 | Partida online QA01 × QA02 por sala de amigo | ROOM-01, ROOM-02 e a partida até o fim | Pareia, joga e termina |
| 6 | Loja e aba Dobrões | LOJA-01, LOJA-04 ou LOJA-06 | Abas abrem; Dobrões não fica em branco nem carregando |
| 7 | Check-in diário | RET-02 | Prêmio do dia é creditado |
| 8 | Ajustes | SET-01, SET-02 | Toggles e idioma funcionam; versão visível |
| 9 | Amigos | FR-01 | Busca e lista funcionam |
| 10 | Placar | RANK-01 | Abas e posição própria aparecem |
| 11 | Aviso de atualização, sem regressão | UPD-10 a UPD-12 | Mesmo comportamento de antes |
| 12 | **Comparação visual antes/depois** (menu, batalha, loja, ajustes) | NAV-01, IA-03, LOJA-01, SET-01 | Por causa da troca de fontes: **sem texto cortado nem sobreposto**; prints lado a lado como evidência |

Evidência por fluxo (print), como nas demais aprovações. Falhou algum: nada é promovido; abre bug na Fila. Atestado: comentário `Smoke de regressão aprovado (versionCode N)` em cada issue da versão.

## 14. Limpeza (sempre ao fim)

| ID | Passos | Esperado |
|---|---|---|
| CLEAN-01 | Remover amizade A × B (ou manter, se o usuário quiser a dupla pronta) | Lista de amigos limpa |
| CLEAN-02 | Apagar o feedback de teste (FB-01) no Supabase, sem aprovar recompensa | Fila de feedback só com reais |
| CLEAN-03 | Desligar "Disponível para partida rápida" em B | Contas QA não recebem salas de jogadores reais |
| CLEAN-04 | Conferir que nenhuma sala online ficou aberta pelas contas QA | `online_matches` sem sala `waiting` delas |
| CLEAN-05 | Desativar as contas QA: `update public.profiles set is_test = true where id in (select id from auth.users where email in ('aigamesfactory.qa01@gmail.com','aigamesfactory.qa02@gmail.com'));` (ver Regras do ambiente). A passada `refresh_all_is_test` não mexe em conta QA (0.34.5, #35), então este passo é a única forma de desativar | QA01/QA02 `is_test = true`, fora do Placar público |

**Excluir conta (AUTH-06)** é destrutivo e só roda quando pedido de propósito: Perfil →
Excluir conta → confirmar → o jogo volta como convidado e o usuário some do servidor
(`auth.users`); entrar de novo com a mesma conta cria uma conta nova zerada.

---

## 15. Relatório

Ao fim, entregar em pt-BR:

1. **Resumo** — versão testada, data, quantos OK / FALHA / N/A, e se a versão está apta.
2. **Falhas** — tabela por prioridade: ID, o que aconteceu, passo para reproduzir, print.
3. **Observações** — coisas que não são falha mas valem atenção (lentidão, texto estranho).
4. **Limpeza** — o que foi desfeito no servidor.

Falha P0 ou P1 confirmada segue o fluxo normal: corrigir, bumpar versão, publicar e
rerodar só os casos afetados.
