# Histórico e decisões

Linha do tempo das **decisões** do Naval Battle: o que foi decidido, quando e por quê. O
[CHANGELOG](CHANGELOG.md) diz *o que mudou* em cada versão; este arquivo diz *por que o projeto
é como é*. Se uma sessão de trabalho se perder, isto + [MEMORY.md](MEMORY.md) +
[CLAUDE.md](CLAUDE.md) bastam para retomar.

**Como manter:** toda decisão nova (de produto, técnica ou de processo) entra aqui no mesmo commit
em que é aplicada, na fase atual, no formato `data · decisão — porquê`. Decisão revertida não é
apagada: ganha uma linha nova dizendo o que mudou e por quê.

---

## Fase 0 · Origem (12–13/09/2026)

- **12/09 · Jogo nativo em Kotlin Multiplatform + Compose**, Android primeiro e iOS "no horizonte" —
  uma base de código para as duas lojas, sem reescrever telas.
- **12/09 · Nenhuma imagem no APK: toda arte em Canvas.** APK leve, arte escalável de 16 dp a tela
  cheia, e item de loja barato de criar (pintura e casco são parâmetros, não desenhos novos).
- **12/09 · Identidade "Command HUD"**: centro de comando naval noturno, verde-radar e âmbar para
  ação. Um único tema escuro, de propósito.
- **12/09 · Regra das dependências: não ter.** Rede com `HttpURLConnection` + `org.json`, fonte do
  sistema, persistência em `SharedPreferences`. Toda biblioteca precisa se pagar.
- **13/09 · Supabase como back-end** (Auth + Postgres com RLS): conta, carreira na nuvem e depois o
  modo online, sem servidor próprio para manter.
- **13/09 · Três idiomas desde cedo** (pt-BR, en, es) com cada frase nas três línguas na mesma linha
  de `Strings.kt` — tradução faz parte de criar a tela.
- **13/09 · "Acertou, joga de novo"** vira a regra de turno nos dois modos (batalha naval clássica).
- **13/09 · Rede local por NSD/mDNS e sockets**, não Nearby Connections: sem Play Services, sem
  permissão de localização, e o mesmo protocolo do Bonjour serve ao iOS.
- **12/09 · GitHub `johncoelho/naval-battle`**; CI publica APK na release rolante `latest`, e o site
  aponta sempre para ela (link nunca muda).

## Fase 1 · Conta, online e iOS (13–19/09)

- **13/09 · Login com Google** (Credential Manager no Android) caindo na mesma carreira do e-mail
  (gatilho no Supabase).
- **13–14/09 · Primeiro build iOS e `.ipa` sem assinatura** instalável por Sideloadly — testadores de
  iPhone sem pagar Apple Developer.
- **14/09 · Modo online pela REST do Supabase** (sala de amigo com código, partida rápida, amigos),
  mesmo protocolo de linha da rede local, com polling — sem WebSocket nem servidor de jogo.
- **15–17/09 · Publicação automática na Play** (Gradle Play Publisher + conta de serviço): todo push
  na `main` vira versão na faixa de teste. **17/09 · Autonomia total no release**: o fluxo segue
  sozinho até a Play; o John só testa no aparelho.
- **16–17/09 · Regras de release** depois de erros reais: todo commit sobe `versionCode` (a Play
  recusa repetido) e escreve as notas "Novidades" (testadores acompanham versão a versão).
- **17/09 · Navegador:** o painel embutido só para tarefa 100% autônoma; o que o John acompanha vai
  no Chrome dele.
- **19/09 · Ranqueada, temporadas por estação e placar**; servidor decide o vencedor.
- **19/09 · Imersão do Submarino removida** — escondia acerto como água e parecia bug. Regra:
  nenhuma mecânica passiva pode disfarçar o estado real de uma célula.
- **19/09 · Botões com título e legenda empilhados**, nunca lado a lado (espremia em botão estreito).
- **19/09 · Menu e Configurações redesenhados**; opções de tabuleiro (cor do oceano, grade) adiadas
  para o backlog.

## Fase 2 · Teste fechado e economia (20/09–06/10)

- **22/09–01/10 · Feedback recompensado e badges** (Beta Tester, Colaborador). Aprovação de
  feedback é **sempre manual, com o OK do John** (04/10, depois de eu aprovar um sozinho).
- **01/10 · Beta tester entra pela lista do Play Console**, levada à mão; a fila do site só registra.
- **02/10 · Melhorias de CX** a partir de avaliação heurística de um especialista (planilha).
- **04/10 · Economia aprovada:** "Créditos" viram **Dobrões**; loja de dobrões **simulada** só para
  beta testers (até R$ 50/dia, nenhum cartão real); **milhas náuticas** (10/dia, 1 por partida
  online, vitória ranqueada +5, casual +1, teto 50); billing real depois, pela Google Play Billing.
- **04/10 · Passe de temporada** (gratuito ou pago em dobrões) como requisito da ranqueada.
- **05/10 · Diário de bordo** (check-in de 7 dias + desafio do dia), valores no servidor.
- **05/10 · Janela de versão nova** lendo `app_releases`; no Android só quando a Play confirma.

## Fase 3 · Lançamento do teste fechado (07–08/10)

- **07/10 · Deque de comando novo**, modo como etapa do fluxo, 2 jogadores na horizontal.
- **07/10 · Ícone "Acerto no casco"** e abertura nova. Lição: na ficha da Play, subir asset com nome
  novo e conferir pela URL — nome igual escondeu que o ícone não tinha sido trocado.
- **07/10 · Push de verdade no Android** (Firebase Cloud Messaging; envio pelo Supabase com `pg_net`
  e Edge Function). Push é **genérico**: todo aparelho recebe avisos gerais, com ou sem conta.
- **07/10 · Amigos com presença**: convite só para quem está online, fora de partida e com
  "Receber convites" ligado (padrão ligado). Ranqueada entre amigos liberada **só no beta**
  (`friend_ranked_enabled`). Partida rápida oferecida a um disponível por vez.
- **07/10 · Página de beta tester** no site com situação da liberação; liberação na Play segue
  manual e o aviso ao testador é só pela página.
- **08/10 · Excluir conta pelo app** (exigência da App Store 5.1.1).
- **08/10 · iPhone na App Store:** conta Apple Developer paga (pessoa física). Login com Google
  mantido por enquanto (Apple depois), loja de dobrões simulada mantida, e **o `.ipa` do Sideloadly
  continua ativo** até a versão da Apple ter tudo.

## Fase 4 · Qualidade e processo (09–10/10)

- **09/10 · Emuladores QA01/QA02** com Play Store e contas Google de teste (logadas pelo John;
  senhas nunca são digitadas por IA). Pixel_6 sem loja fica para prévia de desenvolvimento.
- **09/10 · Bateria de testes completa vira SPEC fixa** (`docs/QA_TEST_PLAN.md`, skill
  `qa-full-test`): dois aparelhos primeiro, depois um; limpeza do servidor e relatório no fim.
  Contas QA não jogam contra jogadores reais e saem do placar ao final.
- **09/10 · Teste fechado:** 12 testadores inscritos; contagem de 14 dias seguidos até poder pedir
  produção (previsão 23/10). Contas QA não contam para esse mínimo.
- **09–10/10 · Ranqueada soma zero** (0.30.0): o vencedor ganha exatamente o que o perdedor perde;
  saíram bônus de desempenho, piso de +5 e alívio — inflavam ~6 pontos por partida e o bônus batia
  no teto sempre. A força do adversário é a de **antes** da partida (antes dependia de quem relatava
  primeiro). Só **3 ranqueadas por dia contra o mesmo adversário** valem pontos (anti-farm).
- **10/10 · Revanche online em sala nova**: cobra milha e pontua de novo (antes reaproveitava a sala
  e saía de graça e sem pontos).
- **10/10 · Base de conhecimento para IA**: `CLAUDE.md` (porta de entrada), `HISTORY.md` (este),
  `MEMORY.md` (memória sintetizada), especificação técnica dentro do README, design system no
  Claude Design ([Naval Battle Command HUD](https://claude.ai/artifact/LCZELzjB8RFDv2pdGo7HNg)) e
  processos repetíveis como skills em `.claude/skills/`.
- **10/10 · Camada nova na stack só com aprovação do John**, registrada no README e aqui.
- **10/10 · Testes de unidade** (`composeApp/src/commonTest`, `kotlin.test` — aprovado pelo John):
  regra de jogo nova ganha teste e bug de lógica corrigido ganha teste de regressão. Três falhas da
  semana (barragem, pontuação, revanche) eram de lógica pura e teriam sido pegas antes.
- **10/10 · Trava de release no CI** (`tools/release-check.sh`): push que mexe no app sem versão nova,
  iOS alinhado, notas da Play ou CHANGELOG falha antes do build. Disciplina vira garantia.
- **10/10 · SPEC com critérios de aceite** para feature média/grande; cada critério vira caso no
  `QA_TEST_PLAN.md`. **Uma versão por assunto** (revisão mais rápida, causa óbvia se quebrar).
- **10/10 · Backlog inteiro no GitHub Issues**; o MEMORY guarda só assuntos em andamento e decisões.
  Issues são criadas e operadas sem navegador (`gh` ou MCP do GitHub), por preferência do John. A
  regra antiga "5 issues abertas = trabalhar sozinho" deixou de valer: o John prioriza; só bug que
  quebra o jogo pode ser pego sem pedir.
- **10/10 · Backlog migrado para o GitHub Issues** (#6–#18, criadas pelo `gh` logado pelo John) e
  trava de release + testes de unidade ligados no CI (aplicado com o OK dele).
- **10/10 · Esteira agêntica**: papéis de time (Suporte, PO, Tech Lead, Dev, Release, QA, Game
  Designer) como agentes em `.claude/agents/`, rodada recorrente (skill `esteira`) e quadro kanban no
  GitHub Projects. **Bug entra direto na Fila e é resolvido logo; melhoria só com aprovação do John**
  (substitui "só bug que quebra o jogo sem pedir"). Fila serial com push direto na `main` e revisão
  do Tech Lead antes de todo push; PRs e paralelismo só quando a fila pedir.
- **10/10 · Mudar regra aplicada é melhoria, não bug** — precisa da aprovação do John mesmo quando a
  regra parece errada ou explorável (caso da #6, vitória por desistência rendendo XP e dobrões). Bug
  é só o código não fazer o que a regra documentada diz.
- **10/10 · Agente publica sozinho o que já foi liberado** — palavras do John: "se o desenvolvimento
  já foi aprovado por mim não vejo pq o agente não publicar sozinho, desde que todos testes
  automatizados tenham dado certo". Condições: item liberado (bug pela regra, melhoria aprovada),
  APROVADO do Tech Lead, testes e `release-check` verdes. Primeira entrega da esteira: #7 (0.30.3).
- **10/10 · Um lote por release** (substitui "uma versão por assunto", da mesma manhã) — palavras do
  John: "se tiverem mais pontos para serem resolvidos na fila, sugiro fazer todos sempre no mesmo
  release, senão vai demorar mto". Cada versão passa pela revisão do Google; um commit por item
  mantém a causa fácil de achar.
- **10/10 · QA anexa print de evidência** em todo fechamento, passou ou falhou (pedido do John):
  mais fácil corrigir e mais claro quando deu certo. Prints no branch `qa-evidencias` (público, fora
  do CI), enviados por `tools/qa-evidencia.sh`.
- **10/10 · Esteira roda sozinha**: tarefas agendadas em modo automático (configurado pelo John no app),
  `defaultMode: auto` no projeto, e regras que ele adicionou para o push na `main` e o SQL do Supabase
  (o Release registra cada versão em `app_releases`). Antes, as rodadas paravam esperando permissão.
- **13/10 · Contas QA ativas só durante o teste** (decisão do John): o QA põe `is_test = false` no
  início e `true` no fim, sempre. Assim dá para testar o que mexe no ranking sem poluí-lo; os pontos
  do teste ficam invisíveis fora da sessão, nada é zerado e as contas nunca são removidas.
  Substitui "contas QA saem do placar" (09/10). A #24 (deixá-las sempre valendo) foi cancelada.
- **13/10 · Android só pela Play Store oficial** (#25, pedido do John: "vamos manter só a play store
  oficial"): o site deixa de oferecer o APK direto e todo caminho de Android leva ao teste fechado. A
  loja é o caminho mais seguro (assinatura oficial, atualização automática) e o APK avulso já não era
  necessário. O iPhone segue com o `.ipa` do Sideloadly até o TestFlight (08/10). O CI continua gerando o
  APK na release `latest`; parar de publicá-lo mexe em workflow e vira outra issue, com o OK do John.
- **15/10 · Push diário convidando para jogar** (pedido do John: todo jogador jogar todo dia): tarefa
  agendada `push-diario-naval-battle` às 12h (o lembrete local do Diário já é às 19h), uma mensagem
  provocativa por dia da semana, via `push_broadcast` (kind `daily_invite`). Travas: só envia entre
  11h e 15h e no máximo uma vez por dia. Só Android por enquanto (push no iPhone é a #14).
- **17/10 · Pendência do design system: cartão do Prêmio no artefato Claude Design** (#15) — o cartão
  está em `docs/DESIGN_SYSTEM.md`, mas o artefato ainda não recebeu o cartão nem o estado "Indisponível
  agora" da vitrine. Registrado em `docs/design-system/PENDENCIAS.md`; atualizar pela skill
  `design-system`, passo 3.
- **17/10 · Compras reais de dobrões aprovadas** (#15; perfil de pagamentos da Play verificado):
  camada nova **Google Play Billing** aprovada; pacotes de 04/10 (Bolsa R$ 4,90/500, Baú R$ 9,90/1.100,
  Cofre R$ 24,90/3.000, Tesouro R$ 49,90/6.500); sem teto diário. A loja simulada e o limite de
  R$ 50/dia saem: o beta tester ganha o **Pacote Prêmio Beta** (Tesouro, 1×/dia) pelo fluxo real da
  Play como testador de licença, sem cobrança. Venda para jogador comum só depois da produção
  (venda ligada: aguarda OK do John).
- **17/10 · Compra de dobrões: o servidor decide, o aparelho só aplica** (#15, 0.33.0) — porquê: o
  crédito não pode depender do que o aparelho diz. Compra conferida na API da Play pela Edge
  `dobroes-verify` (com a conta de serviço do secret `PLAY_BILLING_SERVICE_ACCOUNT`; hoje a permissão
  financeira está no `play-publisher-ci`, troca por conta só de billing aguarda o John), crédito uma
  vez por token, consumo feito pelo servidor logo depois, entrega ao aparelho por
  `dobroes_pending`/`dobroes_ack` (o aparelho guarda os tokens já somados). Interruptores
  `real_billing_enabled` e `premio_beta_enabled` nascem desligados (aguarda OK do John para ligar
  qualquer um dos dois). **Estado real conferido em 18/10:** `premio_beta_enabled` está `'true'` em
  produção, ligada antes do lote 0.33.3; quem ligou não se sabe pelo repositório, e o John confirma na
  issue #28. Não foi alterada no lote. **Limite conhecido:** o saldo ainda é `profiles.credits` gravado pelo
  aparelho: por isso a venda para jogador comum não liga antes da parte (e) do #15 (saldo
  autoritativo). Entrega sem soma dupla no aparelho: saldo e conjunto de compras entregues vão no
  mesmo lote (`Prefs.putBatch`, uma escrita no SharedPreferences do Android); no iPhone o
  NSUserDefaults não tem transação, mas a compra não roda ali. Loja simulada e `buy_beta_pack` viram `store_retired` (o app 0.32.x não credita).
- **17/10 · Falha da conferência de compra registra etapa e motivo, nunca segredo** (#27, 0.33.1) —
  porquê: a Edge respondia 503 sem registro (secret, JSON, chave e OAuth caíam no mesmo caso) e a
  compra do QA não creditava sem diagnóstico. Uma linha JSON por falha, com etapa e motivo fixo ou
  status HTTP. Não se loga `err.message` (o `JSON.parse` e a URL da rede podem trazer segredo ou token
  da compra) nem corpo da Google. Resposta ao app inalterada; a rede da compra passa de 500 para 502.
  Sobe versão porque o push na `main` publica; o app não muda.
- **17/10 · iPhone sem loja de dobrões** (recomendação aplicada, aguarda OK do John; #15 parte h,
  StoreKit fora do lote) — a aba fica fechada no iPhone, sem a simulada e sem o Prêmio; o `.ipa`
  segue com a versão antiga do jogo até lá.
- **17/10 · Saldo no aparelho com a venda desligada** (recomendação aplicada, aguarda OK do John) —
  porquê: enquanto o saldo for `profiles.credits` gravado pelo aparelho, uma venda aberta seria
  adulterável; por isso `real_billing_enabled` nasce desligado e a venda só liga depois do saldo
  autoritativo no servidor (#15 parte e).
- **17/10 · Conferência de instalação por push de validação** (#26, 0.33.0) — porquê: o número de
  testadores do Play Console não diz quem instalou. A Edge `push-check` pede ao FCM `validate_only`
  (o Google confere o token sem entregar nada a aparelho) e grava só o status; não apaga token (quem
  apaga é a função `push`, com 404). Relatório só da lista da Play; iPhone, `manual` e `qa` ficam fora.
- **17/10 · Conferência diária sem pg_cron, pendente do passo 0 na skill `esteira`** (#26, 0.33.2) —
  porquê: a conferência só rodava quando alguém executava o SQL. Sem pg_cron (extensão nova) e sem
  mexer em `.github/workflows` (exige OK do John), a escolha é o passo 0 da rodada da esteira:
  `push_check_daily()` em duas fases, porque o `pg_net` só envia depois do commit (dispara numa rodada,
  devolve o resumo na seguinte). Estado: a função está no banco e no repositório, mas **a edição da
  skill `esteira` foi negada pelo classificador de permissão** e não foi tentada de novo; até o John
  incluir o passo 0, a conferência é manual.
- **17/10 · Desinstalado é marcado, não apagado** (#26, 0.33.2; revisa o item de 0.33.0 acima) — porquê:
  apagar o token com 404 perdia o sinal "desinstalado" e fazia o relatório dizer "sem aparelho
  registrado", que é falso para quem desinstalou (visto no QA do 0.33.0). Agora a `push` marca
  `unregistered` e os envios pulam o token; reinstalar zera a marca. Relatório e resumo, sem e-mail.
- **18/10 · Prêmio Beta sai da Play e vira resgate no servidor** (#28, 0.33.3; substitui o desenho de
  17/10 "Prêmio pela Play como compra de testador") — porquê: a Play trata testador de licença por
  conta inteira. Toda compra dele vira teste, e o prêmio grátis não podia coexistir com pacote pago
  cobrado de verdade na mesma conta. Agora `claim_premio_beta()` credita 6.500 1× por dia (Brasília),
  com token estável por conta e dia; o prêmio não depende de a Play listar o produto.
- **18/10 · Vitrine paga para testador nasce desligada (`beta_store_enabled`)** (#28, 0.33.3) — porquê:
  sem o secret `PLAY_BILLING_SERVICE_ACCOUNT`, um pacote pago cobraria e não creditaria. O pedido era
  "já agora"; a recomendação do Tech Lead, levada à rodada, é ligar só depois do secret e dos 4
  produtos. Desvio registrado; o John liga quando estiver pronto.
- **18/10 · Compra de teste da vitrine credita o pacote; o caminho legado do Prêmio fica só para o
  app antigo** (#28, 0.33.3) — porquê: a origem `vitrine` chega na Edge. Sem origem (0.33.0 a
  0.33.2) a regra antiga do Tesouro 1× por dia continua, e sai quando esses apps saírem.
- **18/10 · Gate antes de tirar testador da licença** (#28, 0.33.3) — porquê: quem ficar fora da
  lista de teste de licença com app antigo seria cobrado no Prêmio pela Play. `dobroes_gate_licenca()`
  lista quem ainda não tem 0.33.3 em `device_checks`; a lista de licença só muda com essa consulta vazia.
- **18/10 · iPhone mostra só o Prêmio Beta na aba Dobrões; pacotes pagos ficam ocultos** (#30, 0.33.4) —
  porquê: sem a Play não há venda, e o Prêmio não depende da Play (é resgate no servidor). Antes a aba
  inteira fechava no iPhone e o Prêmio sumia junto. A vitrine é gateada pela Play (`billing.available`),
  não pelo servidor: nunca aparece no iPhone, mesmo com a venda ligada. Pedido e aprovado pelo John na #30.
- **18/10 · Anúncios premiados opcionais aprovados** (#29): camada nova **SDK Google Mobile Ads
  (AdMob)** aprovada pelo John; só anúncio que o jogador escolhe ver, para ganhar algo ou multiplicar
  um prêmio (nada de anúncio forçado nem banner). Recompensa decidida pelo servidor (SSV). Conta
  AdMob criada por ele; app e blocos configurados; `app-ads.txt` na raiz `johncoelho.github.io`.
- **18/10 · Anúncios premiados implementados atrás de `ads_enabled = 'false'`** (#29, 0.34.0) — porquê:
  o servidor e o app sobem juntos e testáveis com anúncio de teste, e o John liga quando a Play Console
  ("Contém anúncios", Segurança dos dados) estiver pronta, longe do pedido de produção. Correções do
  Tech Lead aplicadas: Edge `ads-reward` com `verify_jwt` desligado (o Google não manda JWT; a
  segurança é a assinatura); assinatura conferida sobre a query crua; o vale guarda o valor no
  servidor; limite contado na aplicação (fechar o anúncio não gasta); `dobroes_purchases` reaproveitada
  com `kind = 'ad'` (um caminho de crédito só); milha sob o lock e com `miles_cap`; SDK e UMP só depois
  do primeiro toque; unidade de teste em debug, `.preview`, QA e na conta do John.
- **18/10 · `play-services-ads` 25.2.0 em vez da 25.5.0** (#29) — porquê: da 25.3.0 em diante o SDK traz
  metadata Kotlin 2.3 e não compila com o Kotlin 2.1.0 do projeto. Subir Kotlin mexe em Compose
  Multiplatform e no iOS; `-Xskip-metadata-version-check` esconderia incompatibilidade de qualquer
  biblioteca. Decisão do coordenador com o John presente: ficar na maior 25.x que compila (a medição
  inicial apontou 25.3.0; com o código usando o SDK, a 25.3.0 também falhou e ficou a 25.2.0).
- **18/10 · Permissão `AD_ID` fora do app enquanto o anúncio está desligado** (#29, 0.34.0) — porquê: o
  SDK injeta a permissão e a Play recusa o envio quando a declaração de ID de publicidade diz "não
  usa"; a declaração só muda perto da ativação. Consequência: ligar os anúncios exige uma versão nova
  que devolva a `AD_ID` e a declaração de ID de publicidade/Segurança dos dados atualizada na Play;
  virar `ads_enabled` sozinho não basta (sem `AD_ID` o anúncio sai com ID de publicidade zerado).
- **18/10 · Conta de teste de anúncio fora do repositório** (#29) — porquê: o John está na lista da
  Play, não em `manual`, e o repositório é público. QA vem de `allowed_players.source = 'qa'`; o John,
  de `app_config.ads_test_emails`, preenchido direto no banco.
- **18/10 · Vitória por ausência do outro não dobra** (#29) — porquê: a SPEC exclui; `Match.wonByAbsence`
  marca o `abandon` do lado que ficou. Ref da vitória: id gerado no aparelho contra a IA (o servidor
  limita a 2 por dia e 150) e id da sala no online (o servidor confere participação e tiro).
- **18/10 · Loja beta com as duas opções** (#28): prêmio diário grátis resgatado no servidor (sem
  Play) e pacotes pagos com cobrança real para os testadores; lista de licença só com as contas QA.
- **18/10 · Edge `dobroes-verify` redeployada com `p_origin`** (#28, correção sem versão de app) —
  porquê: a versão 5 em produção não tinha o commit 828eda1 (`origem` e `p_origin`), então a compra
  de teste de pacote caía no legado (`premio_only`) e não creditava (QA da 0.33.4, critério 3). A
  conferência de 18/10 afirmou "versão 5 igual ao repositório" sem comparar o código; isso estava
  errado, e o erro fica registrado. Corrigido com `supabase functions deploy` (versão 6) e diff vazio
  contra o repositório. Proposta do desenho, aguarda OK do John: depois de qualquer mudança em Edge, conferir implantado = repositório.
- **19/10 · iPhone não bloqueia a esteira**: o iOS só é compilado para adiantar; passou no QA do
  Android, a issue sai da fila. Teste em iPhone fica no backlog (John).
- **19/10 · Anúncios em modo "teste"**: `ads_enabled` ganha o valor `'test'` (liga só para as contas de
  anúncio de teste: QA e `ads_test_emails`), para o QA testar sem jogador real ver botão. Ligado em
  `'test'` agora; `'true'` (todos) só com o OK do John e a versão com a AD_ID de volta.
- **19/10 · Conta de teste recebe bloco real só em emulador** (#32, 0.34.3) — porquê: o bloco de
  exemplo não dispara o SSV, então o QA nunca via o vale `applied`. No emulador o Google já trata o
  aparelho como teste (sem clique real), e o bloco real é a única forma de o SSV creditar. Aparelho
  físico segue com o exemplo, e a produção ('true') não muda. Desenho aprovado pelo Tech Lead.
  Pré-requisito: a URL do SSV colada nos 4 blocos do AdMob (pendente do John).
- **10/10 · Ambiente de teste do banco (branch do Supabase) adiado** — por ora, testes que desfazem
  tudo em produção (skill `supabase-change`).
- **10/10 · Vitória sem combate não rende carreira** (#6, 0.31.0): combate = o vencedor deu pelo
  menos 1 tiro ou usou 1 habilidade, mesma definição no app (`Match.wonWithoutCombat`) e no
  servidor (`award_win_miles` conta `ACT|`/`ABIL|` em `online_messages`). Fecha a brecha de XP,
  dobrões e milha de graça com um amigo saindo no posicionamento. A ranqueada fica de fora para
  não quebrar a soma zero (HISTORY 09–10/10); anular para os dois lados seria outra issue.
- **10/10 · Push "amigo online"** (#19, 0.31.0), padrão ligado como o "Receber convites", com
  anti-spam no servidor (1 por par a cada 3 h, até 5 por dia, em `app_config`) porque push demais
  faz o jogador desligar todas as notificações e perder os convites. Dispara só na transição fora
  → online dentro do `touch_presence`; erro de push nunca derruba a presença. O terceiro argumento
  nulo (app antigo) não muda a opção, para o app antigo não religar o que o jogador desligou.
- **10/10 · Presença da partida online: cálculo separado da chamada de rede** (#8, 0.31.0): a batida
  presa na rede (até ~30 s) segurava o "sem conexão" e o relógio do turno disparava sozinho.
- **10/10 · "Criar senha" para conta só Google** (#9, 0.31.1), aprovado pelo John no lugar de só
  esconder a opção (esconder deixaria o jogador sem jeito de entrar por e-mail se perder o Google).
  Quem decide é o servidor (`account_has_password()`), não `app_metadata.providers`: o GoTrue não
  acrescenta `email` aos provedores quando a conta OAuth cria senha, então a lista mentiria depois.
  Não pede reautenticação: a sessão Google é a prova de identidade e o "Secure password change" do
  Auth está desligado (conferido pelo John). Sem resposta do servidor vale "Trocar senha".
- **10/10 · Superestrutura da linha substitui a da classe e mastro fica dentro do casco** (#21,
  0.31.2): torre e chaminés da linha eram desenhadas por cima da ilha da classe e o mastro eram três
  riscos finos sobre a água; nos prints do John (Loja → Cascos e Camuflagens) isso lia como falha de
  desenho em todas as linhas. Agora torre e chaminés da linha ocupam o lugar das da classe (nunca as
  duas) e há no máximo um mastro por navio, com verga curta dentro do convés. A Fantasma mantém as
  chaminés da classe (orquestrador da esteira: não mudar a silhueta comprada além do que o bug
  pede); porta-aviões não recebe torre de linha (cairia na pista). A decisão do desenho fica numa
  função pura (`superstructurePlan`) para ser testável sem teste de pixel.
- **10/10 · Desenho animado não cria Brush por quadro e separa o estático do animado** (#22, 0.31.3):
  jogador relatou animação travada no Android. O menu criava centenas de degradês por quadro e a
  varredura do radar redesenhava o tabuleiro inteiro; no Android cada `Brush` novo é um shader novo
  na thread principal (no iPhone, Skia/Metal e ProMotion disfarçavam). Escolhido cachear com
  `drawWithCache` e separar camadas com `graphicsLayer` (girar a camada da varredura em vez de
  redesenhar), sem dependência nova e sem mudar nada visível. Virou padrão no README → Especificação
  técnica.
- **11/10 · Contas dos testes automáticos do Google ficam fora do ranking e da partida rápida** (#23,
  0.32.0): cada envio à Play criava contas da revisão (Firebase Test Lab) que entravam no placar.
  O app relata `firebase.test.lab` e só o servidor marca `profiles.is_test`, num sentido só. Na
  partida rápida, **separar em vez de bloquear** (padrão do desenho, sem resposta do John): o robô
  continua achando partida entre robôs, sem erro novo para a revisão. **Log de diagnóstico sem modelo
  do aparelho** (`device_checks` guarda só conta, versão, plataforma e a marca), para não mexer na
  seção de Segurança dos dados da Play. Limpeza das contas antigas só com a lista conferida pelo John.
- **12/10 · Só testador registrado vale como jogador** (#23, 0.32.1): a revisão da 0.32.0 criou conta
  sem `firebase.test.lab` e com Gmail comum, então nem a marca do aparelho nem o domínio separam robô
  de gente. Decisão do John: vale quem está na lista "Testadores fechados" da Play, quem abre o app
  no iPhone (o `.ipa` não passa pela revisão do Google) ou quem é exceção manual dele; o resto é
  `is_test`. **Lista no banco (`allowed_players`), nunca no repositório**, que é público: a migração
  cria só a estrutura e os e-mails são carregados por SQL não versionado. **Interruptor
  `allowlist_enforced`** para a estrutura subir inerte e a carga vir depois, sem janela marcando todo
  mundo. **QA01/QA02 como conta de teste** (ranqueada de QA deixa de valer pontos; a fórmula do Elo
  fica coberta pelo bloco que desfaz). **`test_lab` vira só diagnóstico** com a regra ligada. iPhone
  vale pela plataforma informada pelo app: risco aceito durante o beta.
- **18/10 · Novidades com uma linha por minor, sem patch** (#31, 0.34.1): a tela parou na 0.25.0 porque
  a lista não ganhou linha ao subir as minors. Correção: linhas 0.26.0 a 0.34.0 com os textos de
  `app_releases`, e a regra da minor no `dev-cycle` e no `play-store-release`, com `ReleaseNotesTest`
  para quebrar se faltar linha. **Ler `app_releases` pela tela continua pendente** (é melhoria; o John
  decide se a fonte passa a ser o banco e se a linha vira por patch).

## Fase 5 · Produção na Play (25/10)

- **25/10 · Produção enviada para revisão** — versão 91 (0.34.4), liberação total, todos os países
  (177 + resto do mundo, o jogo tem pt/en/es). Acesso à produção liberado depois dos 14 dias do teste
  fechado (respostas do questionário no histórico da conversa).
- **25/10 · Jogador válido na produção** (#35, aprovado pelo John) — porquê: com a allowlist ligada,
  todo jogador da loja viraria `is_test`. Regra nova: todo mundo vale; só robôs da Google e contas QA
  ficam de fora. Testadores registrados ficam com o que já ganharam; o brinde novo passou a ser só de
  QA e do John (item abaixo).
- **25/10 · Fim dos brindes, exceto QA01, QA02 e o John** (#35, decisão do John, substitui a de manter o
  Prêmio para testadores, tomada no mesmo dia) — testadores ficam com tudo o que ganharam; daqui para
  frente todo mundo paga por tudo. Prêmio Beta e grátis só para as 2 contas QA e a conta do John
  (e-mail só no banco). **Implementado na 0.34.5:** `beta_eligible()` = conta QA
  (`allowed_players.source = 'qa'`) ou e-mail de `app_config.beta_gift_emails` (valor só no banco,
  como `ads_test_emails`). Vale para o Prêmio Beta, a vitrine beta e o Prêmio legado pela Play.
  Saldo, itens e medalha Beta Tester já ganhos não mudam. Ensaio em `supabase/tests/brindes_ensaio.sql`.
- **25/10 · Aviso de lançamento na entrada do jogo, só no Android (#36, 0.34.6)** — o John quer agradecer
  aos testadores do beta e avisar que, daqui para frente, tudo é pago (exceto QA01, QA02 e a conta dele).
  Popup uma vez por conta, ligado por `app_config.launch_notice_enabled` (nasce `'false'`; liga quando a
  Play aprovar a produção, sem versão nova). Duas variações: testador (lista play/manual/qa, aparelho
  iPhone, ou medalha Beta Tester com corte) e jogador novo. Não usa `beta_eligible()`, que desde a 0.34.5
  vale só para QA e John. Com `beta_ends_at` vazio a medalha não conta, porque a medalha é dada a toda
  conta nova enquanto não há corte.
- **25/10 · O aviso de lançamento não aparece no iPhone, com nenhum texto (#36)** — decisão do John, que
  substituiu a ideia de um título neutro no iOS: o texto é sobre a Google Play e o iPhone segue por
  .ipa. Feito nos dois lados: o app no iOS nem consulta o servidor, e `launch_notice_status` devolve
  `enabled = false` para a plataforma `ios` (vale também para qualquer versão que pergunte).
- **25/10 · `is_test` só por robô da Google; todo jogador da loja vale** (#35, 0.34.5) — porquê: a lista
  deixou de decidir quem é jogador. Robô = e-mail de login `nome.00000@gmail.com` (ou `firebase.test.lab`);
  conta QA fica fora da rotina. Ensaio em `supabase/tests/allowlist_ensaio.sql`. Passada
  `refresh_all_is_test(true)` rodada em 25/10: 0 contas mudaram (15 jogadores, 122 teste).
- ~~**25/10 · Prêmio Beta continua só para testadores** (decisão do John, de 3fe3750) — 6.500/dia, 1×/dia,
  para quem está em `allowed_players` (play/manual/qa); conta nova da loja não recebe.~~ Substituída pela
  decisão de 7afa37e (fim dos brindes, exceto QA e John).
- **25/10 · Depois do lançamento, ninguém novo entra como `play` na lista** (#35, aceite da decisão do
  John) — porquê: a lista deixa de ser a porta de entrada da conta de jogador (todo mundo vale) e a
  lista da Play não dá mais brinde (só QA e o John). Fica para o gate da licença e a conferência de
  instalação de quem já estava no teste fechado.
- **25/10 · Beta fecha na aprovação da produção** (#35) — porquê: o John decidiu; `beta_ends_at` fica nulo até lá.
- **25/10 · Saldo de dobrões no servidor, carteira por conta** (#34, 0.34.9) — porquê: com venda aberta o
  saldo gravado pelo aparelho seria adulterável. A virada é por conta (a carteira abre quando o 0.34.9 entra,
  ou por `dobroes_open_all()`), porque ligar para todos de uma vez quebraria quem ainda está no app antigo.
  O gatilho ignora a gravação do cliente em vez de falhar, para o upsert do app antigo seguir dando 200.
- **25/10 · Contra a IA são zero dobrões, em qualquer resultado** (#34, decisão 4 do John) — porquê: o servidor
  não vê a partida contra a IA, então ela não pode ser autoritativa; vira treino (XP sim, dobrões não).
- **25/10 · Convidado guarda carteira local só para cosméticos** (#34, decisão 5) — leva para a conta uma vez,
  no primeiro login; sair da conta zera o saldo local de quem tinha carteira, para não duplicar dobrões.
- **25/10 · Abertura pelo MAIOR valor entre servidor e aparelho, até 200.000** (#34, decisão 6) — porquê: nunca
  perde saldo que não sincronizou; admite ganho único de quem editou o aparelho, a mesma brecha que já existia.
- **25/10 · Ganho online no app antigo, em conta com carteira, só conta depois de atualizar** (#34, decisão 7)
  — porquê: caso raro de dois aparelhos; o servidor ignora o saldo que o app antigo grava.
- ~~**25/10 · "Pode ligar sozinho" a venda aberta** (#34, decisão 8 do John) — com a 0.34.9 na **produção** e o QA
  aprovado, a esteira roda `dobroes_open_all()` e liga `real_billing_enabled = 'true'` sem perguntar; antes,
  confere no Play Console que os 4 produtos estão ativos em todos os países.~~ Substituída em 13/11 (#93): os dois
  passos pedem o OK do John na hora.
- **25/10 · Venda aberta só depois do saldo no servidor** (#34) — `real_billing_enabled` segue
  desligado na produção até o saldo autoritativo; nada cobra sem creditar enquanto isso.

---


- **26/10 · iPhone na App Store, sem teste fechado** — a conta Apple foi ativada; a Apple não exige os 14
  dias do Google, então o app vai direto para a revisão (TestFlight é opcional). Configurado no console:
  App ID `br.com.navalbattle` (push, Sign in with Apple, Game Center), app no App Store Connect, ficha em
  pt-BR, 6 capturas, classificação +13 (12 no Brasil), preço grátis, 173 países (China continental e Vietnã
  fora: jogo online exige licença). Falta: chave da API (John), publicar a privacidade e o contato da
  revisão (John), pipeline #56, política #57, denunciar/bloquear #58 (App Store 1.2).
- **27/10 · iPhone enviado para a revisão da App Store** — versão 0.42.2, build 8 (assinatura automática
  pela chave da API, plano B do `ios-release.yml`; o plano A, ad hoc, o Xcode 26 recusa). Ficha com versão
  0.42.2, contato e notas da revisão, modo convidado sem login obrigatório. A Apple leva até 48 h. Pendente
  do John (não trava): chave do Entrar com a Apple e 3 segredos no Supabase (revogação ao excluir conta).
- **27/10 · TestFlight para os jogadores de iPhone** (decisão do John): grupo externo "iPhone" com os 2
  testadores atuais (Bina e gurizilla); build 0.42.2 (8) em revisão beta da Apple (até 1 dia), e os convites
  saem depois dela. Vale para todo iPhone novo (skill `beta-testers`). QA do iPhone sem Mac próprio: #60.
- **27/10 · Skill `cartographer` instalada no projeto** (pedido do John, para gastar menos tokens): gera
  `docs/CODEBASE_MAP.md` por subagentes Sonnet e evita releitura do código a cada sessão. Revisada antes
  (script local de contagem de tokens, ignora `.env`, sem rede). **`claude-mem` e `headroom` não foram
  instalados**: o primeiro é plugin com gancho que grava tudo (inclusive segredos) e gasta modelo para
  comprimir; o segundo, como "skill", é uma cópia de 6 estrelas com scripts de autor desconhecido (o
  Headroom de verdade é um proxy, outra camada de stack).
- **25/10 · Play Age Signals 0.0.4 entra na stack: ECA Digital exige ler a faixa etária vinda da loja; a
  idade não sai do aparelho** (#49, aprovado pelo John; 0.34.7) — porquê: os termos da API proíbem usar o
  dado em publicidade, perfilamento ou analytics; desligar a personalização para menor é cumprimento da lei.
  No Prefs fica só a faixa convertida e a hora. API beta que já mudou na 0.0.4 (`requestAgeSignalsAccess` +
  `checkAgeSignals`): versão fixa; trocar só com novo teste. Decisões aplicadas (recomendação do Tech Lead,
  o John pode mudar): idade desconhecida conta como menor (anúncio não personalizado; custa eCPM); o aviso da
  Play só aparece no primeiro toque em anúncio; `ads_min_app_version` no servidor, pronta e **não ligada**.
  iPhone fora até a App Store (Declared Age Range da Apple, issue própria).
- **25/10 · Sem item aleatório pago, nunca (ECA Digital)** (#49) — pacotes, Prêmio, anúncio, diário e oferta
  do dia são determinísticos; recompensa ou compra de conteúdo aleatório fica proibida.
- **25/10 · Revoke de `anon` explícito: o `from public` não basta no Supabase** (#52) — porquê: o schema `public` dá `EXECUTE` direto a `anon`, `authenticated` e `service_role` em toda função nova, e `revoke ... from public` não remove esse grant. As 6 RPCs antigas (check-in, desafio, temporada, milhas, feedback) ficaram executáveis por `anon`, sem vazamento (recusam `auth.uid()` nulo), mas como defesa extra passaram a `from public, anon`. As ~35 linhas `from public;` restantes viram auditoria à parte.
- **25/10 · Produção com liberação gradual e promoção pelo Release** (#39, aprovado pelo John) — porquê: com
  a produção no ar, o push na `main` continua indo só para a Alpha; a versão que o QA aprovou vai para a
  produção em 20% → 50% → 100% (≥ 24 h cada, contadas do *Published*) sem passo manual dele. Workflow manual
  `promote-production.yml` + `tools/play-rollout.sh` pela API de edições, com o versionCode explícito (o
  `promoteReleaseArtifact` do Gradle Play Publisher promove o último da faixa e pegaria a versão errada se outro
  lote subisse durante o QA). Sem cron: toda decisão passa pela esteira, que comenta na issue. Halt automático
  (falha > 1,09% ou ANR > 0,47% com ≥ 100 usuários, ou P0) sem esperar o John. Variável `PLAY_PRODUCTION_LIVE`
  fica `false` até o *Published* da produção 91, para não substituir um envio em revisão. Etapa "Em produção"
  no quadro: o QA deixa de fechar a issue. iOS fora (segue o `.ipa`).
- **25/10 · Vitals só travam no ALARME; falta de dado não segura a liberação** (#51, aprovado pelo John) — porquê: o halt automático precisava ler falha e ANR e o único acesso era o secret no GitHub; ação `vitals` (só leitura, Reporting API, janela de 3 dias). Com a base de hoje quase nenhuma versão chega a 100 usuários por dia, então exigir `OK` deixaria tudo parado em 20%: `SEM_DADOS` e `POUCOS_USUARIOS` não travam o `advance`. O run só fica vermelho se a leitura falhar, para o Release não confundir "não li" com "alarme".
- **25/10 · AD_ID volta e o gate vira a versão da #40 na virada: a liberação gradual da Play conduz os anúncios** (#40, aprovado pelo John) — porquê: só a versão da #40 (0.43.1) tem a `AD_ID` (da 0.34.7 à 0.43.0 o anúncio sairia com o ID zerado, sem teste) e o SDK 25.5 com R8 só vem da 0.34.13; com o gate, Alpha → 20% → 50% → 100% liga o anúncio na mesma proporção, sem chave nova. Etapas: E0 declarações do Play Console (John); E1 push, migração e QA ADS-01 a ADS-25 com `'test'` e um vale `applied` com `transaction_id` por lugar; E2 `ads_min_app_version = versionName da #40` e depois `ads_enabled = 'true'`, 24 h de observação; E3 promoção pela #39. Interruptor: `ads_enabled = 'test'`. As `ACCESS_ADSERVICES_*` ficam (decisão do John).
- **26/10 · Robôs da Play sem anúncio: tráfego inválido** (#40) — porquê: clique de robô do relatório de pré-lançamento em bloco real conta como tráfego inválido e põe a conta do AdMob em risco. Servidor: `ads_on_for` exclui `is_test` com `'true'`, exceto QA (migração `ads_robot_off`); app: `AdRules.offerAds` esconde tudo em aparelho do Test Lab.
- **26/10 · Push da #40 espera a produção aprovada pelo Google** (decisão do John) — porquê: as declarações do Play Console (anúncios, ID de publicidade, Segurança dos dados) ficam para o dia da aprovação, e a Play recusa `.aab` com `AD_ID` antes delas. A versão é definida na hora do push, com rebase.
- **01/11 · #40 refeita sobre a 0.43.0: 0.43.1 (versionCode 114)** (esteira) — porquê: o branch da 0.36.1 ficou 46 commits atrás e a política de privacidade já ganhou, na main, a seção completa de anúncios; o conteúdo do commit foi reaplicado no `esteira/issue-40-v2` (manifest com `AD_ID`, `AdRules.offerAds`, migração `ads_robot_off`, ensaio e QA ADS-22 a ADS-25), o gate da virada passa a ser `0.43.1` e as notas/CHANGELOG da 0.36.1 foram descartadas. A declaração "ID de publicidade = Sim" do Play Console fica para imediatamente antes do push; nada de banco muda (a migração já está aplicada e inerte com `ads_enabled = 'test'`).
- **25/10 · R8 ligado, área segura única e telas grandes** (#37, aprovado pelo John com as 9 recomendações do
  Tech Lead) — porquê: o painel da Play recomendou as três coisas. R8: regras mínimas porque não usamos
  Supabase-kt, Ktor nem serialização e não há reflexão; Age Signals e Credential Manager têm keep manual; o
  mapping vai dentro do `.aab` (sem mexer no `android.yml`). Edge-to-edge: `systemBars` + `displayCutout` num
  modificador só (`navalSafeArea`), porque `systemBars` sozinho não inclui o recorte, que em paisagem cai sobre o
  conteúdo; `safeDrawing` ficou de fora porque soma o teclado e o Android/iOS já sobem a tela (deslocamento dobrado). Telas grandes: sem `screenOrientation` no manifesto (o Android 16 ignora a trava ≥ 600 dp); celular
  segue em retrato por código; conteúdo limitado a 600 dp (`Naval.contentMaxWidth`); batalha lado a lado em
  paisagem larga, decidida por função pura testada. `-PqaSign` assina o release com a chave de depuração só
  para o QA rodar o minificado no emulador. Fora: o aviso do SDK de anúncios (#38) e iPad.
- **25/10 · Subida de versão maior da stack: Kotlin 2.3.21, Compose Multiplatform 1.10.3, AGP 8.13.2, Gradle 8.14.3 e `play-services-ads` 25.5.0** (#38, 0.34.13) — aprovada pelo John em 25/10. Porquê: a Play apontava a API obsoleta `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` vinda do SDK de anúncios 25.2.0; a 25.3+ traz metadata Kotlin 2.3, e o R8 do AGP 8.7 é anterior a esse metadata. Substitui a decisão de 18/10 (ficar na 25.2.0). Compose 1.10.3 e não 1.12.2: é o último que publica `iosX64` (o 1.12.2 também exige stdlib 2.2.20 e Gradle 9.5). AGP 8.13.2 e não 9.x (AGP 9 quebra o plugin KMP); Gradle 8.14.3 porque o AGP 8.13 exige 8.13+. Kotlin 2.3.21 e não 2.4.x, como aprovado. Subiram junto, por obrigação: `kotlinx-coroutines` e Material3 (1.9.0) vêm do Compose; entra `hsdp` 2.0.1 transitivo do SDK. Ajustes de código: atalhos `compose.*` trocados por coordenadas do catálogo (CMP 1.10 os marca obsoletos), `-Xexpect-actual-classes` (o Kotlin 2.3 repetia o aviso Beta em cada expect/actual de classe) e `quadraticBezierTo` → `quadraticTo`. Mantidos: Firebase BOM 33.7.0, Billing 9.1.0, UMP 4.0.0 (já a última), Age Signals 0.0.4. Sem mudança em `.github/workflows` (JDK 21 e `macos-latest` servem; se o Xcode do runner quebrar o Kotlin/Native, fixar o Xcode no `ios.yml` exige o OK do John). Ordem: #37 (R8) primeiro, esta depois, para o R8 já ser testado com a stack nova.
- **26/10 · API de idade do AdMob e hash do wrapper do Gradle** (#53, #54, 0.34.14) — porquê: o SDK 25.5 obsoletou
  TFUA e TFCD em favor de `setAgeRestrictedTreatment`. O mapeamento fica em `AgeRules` (puro, testado): adulto
  UNSPECIFIED (explícito, a config do SDK é global), adolescente e desconhecido TEEN, criança CHILD; desconhecido
  não vira CHILD (mudaria a regra da #49) nem UNSPECIFIED (afrouxaria a proteção do menor). `npa=1` e a classificação
  máxima continuam (não obsoletos), e a marca do UMP deriva do tratamento para as duas nunca se contradizerem.
  `distributionSha256Sum` no wrapper porque o Gradle baixado sem hash é uma brecha pequena da cadeia de build.

- **26/10 · Treino contra a IA na partida rápida (#41) e "Depois" do aviso de atualização por versão (#46), 0.35.0.**
  O jogador sozinho na fila há 20 s treina contra a IA sem sair da busca: engajamento sem fila vazia. A IA é
  sempre identificada como IA (faixa fixa) e o treino que é trocado pela online é descartado e nunca conta —
  senão virava farm de XP. Contra a IA segue zero dobrões. As mensagens do adversário que chegam nos 3 s do
  aviso são guardadas e repetidas na partida online, para não corromper a partida da IA nem perder a frota dele.
  A IA segue como "Inimigo", identificada só pela faixa; nome e arte próprios ficam fora do escopo.
  O "Depois" passou de booleano da sessão a versão dispensada (o aviso volta com versão maior) e a consulta no
  retorno ao app tem piso de 5 min, para folha de compra e login não martelarem o servidor nem a Play.
- **26/10 · Primeira partida guiada e presente de boas-vindas** (#43, aprovado pelo John, 0.36.0) — porquê: quem
  chega não sabe a regra "quem acerta atira de novo" e abandona cedo. Presente de ◆150 + 5 milhas (abaixo dos 200
  sugeridos: a IA paga zero e uma vitória online rende cerca de 100), pago ao terminar **ou pular**, porque o servidor
  não vê a partida contra a IA. Decidido e pago no servidor (`claim_welcome_gift`, `dobroes_apply` com `reason`
  `welcome`, que é a trava de uma vez só), fora do teto de 500/dia (que protege só a partida online repetível). Só
  conta criada depois da migração; QA ignora a data para poder testar; `is_test` não recebe. A IA fácil é o mesmo `Ai`
  com tiro aleatório (sem camada nova). `welcome_gift_reset` não apaga a linha do razão: renomeia o `reason` para
  `welcome_reset`, assim a soma do razão continua igual ao saldo.

- 26/10 · Aviso de retorno é notificação LOCAL, não push do servidor (#42) — o servidor não tem agendador e o
  aparelho já agenda o lembrete diário e sabe quando foi aberto; funciona sem rede, sem FCM e no iPhone, sem camada
  nova. Só com conta e "Lembrete diário" ligado; 2 dias troca o texto das 19h, 5 dias um aviso às 12h (e o das 19h
  daquele dia não sai), no máximo 1 aviso de retorno a cada 7 dias, depois nada até abrir o app.
- 26/10 · Prêmio de retorno de ◆100 + 3 milhas no check-in após 5 dias ou mais, carência de 30 dias (#42) — decidido
  e pago no servidor (`dobroes_apply`, `reason = 'return'`), fora do teto online de 500/dia (trava própria), valor
  fixo mostrado antes do resgate, `is_test` não recebe. Sem carteira (legado) o servidor só registra e paga as milhas.
  `doubloons` do check-in segue só check-in + semana (o app antigo mostra isso); o retorno vai em colunas novas.
- **26/10 · Convide um amigo** (#44, aprovado pelo John, 0.38.0) — porquê: indicação de amigo é o canal de entrada mais
  barato e o jogo é social. **Código digitado, sem link mágico:** ler o código da instalação exigiria a Install Referrer
  API (dependência nova). ◆100 para cada lado na 1ª partida online com combate dos dois lados (mesma regra do
  `award_online_match`), pago no servidor com `reason` próprio, fora do teto de 500/dia. Antifraude no servidor: um
  resgate por convidado, conta de até 7 dias, nunca o próprio código, `is_test` e QA fora (QA só com
  `referral_allow_qa`), e quem convida ganha no máximo 1 por dia e 10 no total (no máximo ◆1.000 por pessoa na vida;
  passou do limite a amizade fica e o convidado recebe). Tentativas de código inválido têm contador por dia (10), por isso
  `referral_redeem` devolve `too_many` em vez de lançar erro (um erro desfaria o contador). Alfabeto de 32 símbolos.
  Desvios do desenho aceitos pelo Tech Lead: alfabeto de 32 símbolos; status `too_many` e tabela `referral_tries`; QA ignora a idade
  da conta com `referral_allow_qa`; colunas `settled_at` e `inviter_paid_at`; só vale sala criada depois do resgate; quem convida
  sem carteira fica `pending` e é pago em `referral_status`; `referral_settle` após toda recompensa online; link da Play nas duas
  plataformas; `referral_enabled` e `referral_bad_tries_per_day` em `app_config`.
- 26/10 · Play In-App Review 2.0.2 entra na stack; pedido de avaliação só depois de vitória (#45, aprovado pelo John em
  25/10) — porquê: a nota na Play pesa na descoberta e a ficha só tinha o botão de Ajustes. Biblioteca Java/Kotlin 1.x, só
  `androidMain`, com as regras de R8 na AAR. Momento positivo: ao voltar ao menu depois da 3ª vitória (ou da seguinte, se o
  momento passou) ou de subir de patente; 1 pedido a cada 30 dias e 3 na vida; sem pergunta prévia (a política da Google
  proíbe filtrar quem avalia) e sem pedir em Firebase Test Lab. iPhone: sem pedido (o .ipa não vem da App Store). O botão
  que abre a ficha (`openStoreListing`) segue em Ajustes → Sobre. Desvio do desenho: `is_test` não é conferido, só
  `isTestLabDevice()` (o app não conhece a marca da conta).
- **26/10 · Política de privacidade e regras da comunidade reescritas (#57)** — a página antiga dizia "nada de anúncio, nada
  de rastreamento" e só citava e-mail/Google, e ela é a política usada na Apple e na Play. `site/privacy.html` agora é um
  arquivo só com `#pt` (referência), `#en` e `#es` (o app abre a âncora da língua; a #40 rebaseia um arquivo só), com tabela
  por plataforma, inventário de dados (finalidade, base legal LGPD art. 7º, quem recebe, retenção), transferência
  internacional (art. 33), direitos (art. 18), menores, denúncias e a seção de anúncios inteira (a #40 não mexe mais na
  política). Supabase confirmado em `ca-central-1` (Canadá) pelo painel, e a página diz isso. O texto das denúncias (#58) já
  está nela, marcado como vindo na 0.42.0, porque a Apple (1.2) exige a página antes do botão. `site/terms.html` nova:
  regras da comunidade com tolerância zero e bloqueio na hora, filtro e troca automática de nome; as demais denúncias são analisadas assim que possível (prazo fixo de 24 h descartado: quem lê é o John pela triagem, e a proteção imediata é o bloqueio, o filtro e a troca automática). Sem e-mail novo: o contato é o que o site já usa.
  **Exceção de processo:** mudança só em `site/` não sobe versão e vai com `[skip ci]` (o `android.yml` falharia com o mesmo
  `versionCode`); em seguida `gh workflow run pages.yml --ref main` publica, e se confere a página no ar pela URL.
- **26/10 · Conquistas e placar do Google Play Games, entrando desligados (#48, 0.41.0)** — dependência nova
  aprovada pelo John em 25/10: `play-services-games-v2` 21.0.0 (o desenho citava `play-games-services-v2`, que não
  existe no Maven do Google; o artefato certo é `play-services-games-v2`), só em `androidMain`; o iPhone fica com o
  `expect/actual` vazio (Game Center depois da App Store). Porquê inerte: os IDs só existem depois do Play Console;
  sem `pgsAppId` e `games-ids.xml` o SDK nem inicia (`GameServices.supported`), então a versão pode ir para a Play antes
  da configuração. Conferido: APK minificado abre e joga com o `APP_ID` vazio e o R8 não pede regra nova. 7 conquistas e
  1 placar (espelho do Supabase; conquista não vale moeda). Desvios do desenho: a recuperação usa `setSteps`
  (idempotente, repetir não soma duas vezes) e roda a cada autenticação do Play Games, para também refazer o que se
  perdeu offline; o app não guarda vitórias online, frota intacta nem vitórias ranqueadas da carreira, então essas três
  começam a contar da ativação. A vitória ranqueada conta pelo servidor (`basePoints > 0` de `record_ranked_result`).

- **26/10 · Desafio da semana** (#47, aprovado pelo John, 0.40.0) — porquê: o desafio do dia confia no progresso enviado
  pelo app, o que não serve para um prêmio maior (◆250 + 5 milhas, mais que o dobro do check-in diário e perto da semana
  completa de check-in, 475). **Só missões que o servidor consegue provar**, em rodízio fixo pelo número da semana (nada
  aleatório, ECA Digital): 5 partidas online com combate dos dois lados, check-in em 5 dias, 3 ranqueadas vencidas com combate dos dois lados e sem conflito de resultado. "Afundar
  30 navios" e vitória casual ficaram de fora: o servidor não vê a partida contra a IA nem o vencedor da casual. Semana de
  segunda 00h a domingo 23h59 de Brasília. Pago por `dobroes_apply(..., 'weekly', <segunda>)`, que é a trava de uma vez só,
  **fora** do teto de 500/dia (somar ao teto puniria quem resgata no dia em que joga online); `is_test` não recebe; sem
  carteira devolve `no_wallet` e o `claim` grava o valor realmente pago (milhas até o `miles_cap`). Locks
  `weekly:<uid>` -> `dobroes:<uid>` -> perfil. Índices em `online_matches (host_id, created_at)` e `(guest_id, created_at)`
  para a contagem por sala, criados com CREATE INDEX normal e não CONCURRENTLY (este não roda em transação, que é como a
  migração roda, e a tabela é pequena). **Sem limite por adversário** (o `award_online_match` tem): o prêmio é de no máximo
  ◆250 por semana e a ONLINE_PLAY_5 já exige combate dos dois lados, então combinar contas rende pouco. **RANKED_WIN_3**
  exige a mesma prova de combate e `not result_conflict` (vitória sem jogada ou com resultado em conflito não conta).
- **26/10 · Pipeline do iPhone para a App Store sem fastlane** (#56) — porquê: fastlane seria camada nova (Ruby, gems) e o
  `xcodebuild` do runner basta. Archive com assinatura ad hoc local `CODE_SIGN_IDENTITY=-` (a assinatura automática no archive usa perfil de desenvolvimento,
  que pede aparelho registrado) e **assinatura em nuvem só na exportação**, com a chave da API do App Store Connect (papel
  Admin; App Manager não cria o certificado de distribuição gerenciado). O envio é o próprio export com `destination = upload`;
  plano B `altool`. Número de build = `run_number` do workflow (nunca renomear sem somar deslocamento). Trava
  `IOS_APPSTORE_LIVE` como a `PLAY_PRODUCTION_LIVE`. `APPLE_TEAM_ID` (`G25AHMZJ7Y`) é variável de repositório, não segredo. O `.ipa` do
  Sideloadly (`ios.yml`) segue.

- **26/10 · Denunciar, bloquear e filtro de nome** (#58, 0.42.0) — porquê: a App Store (1.2) e a política de conteúdo da Play exigem filtro, denúncia, bloqueio e
  contato num app com nome visível a outros. **O ranking não esconde bloqueado**: o placar é público e a colocação precisa ser a mesma para todos (esconder a linha
  deixaria o `my_rank` incoerente); bloquear trata de contato, não de placar. Só o suspenso sai. **O filtro nunca dá erro no servidor** (mantém o nome anterior):
  o app antigo grava a carreira num upsert só e um erro perderia o XP. **Troca automática do nome com 3 denunciantes distintos em 7 dias** (fora `is_test`): é a
  resposta rápida que a Apple cobra, sem prometer prazo de 24 h; o resto das denúncias o John vê pelo `feedback-triage`, e nada além da troca de nome é aplicado
  sem o OK dele. O nome trocado à força não volta por 30 dias (senão o app antigo o reenviaria). **Lista de termos no repositório e no app**: o repositório é
  público, mas a lista vai no app de qualquer jeito; fica em dois lugares (servidor decide, app responde na hora) e o teste de paridade falha no CI se divergirem.
  Denúncia sem texto livre (motivo fixo) e sem contexto de chat (o app não tem). Retenção de 12 meses (`purge_moderation`, rodada diária) e `name_resets` em
  cascata, como a política publicada na #57 promete. "Fale conosco" abre a política (seção Contato) em vez de `mailto:`: o e-mail do John não vai para o código
  público. Push de denúncia ao John: 1 por hora, texto fixo, e-mail só no banco. Conferência antes de apagar a view `leaderboard`: nenhuma versão do app a leu
  (busca no histórico do git) e ela ignorava o RLS.

## Fase 6 · iPhone na App Store (26/10)

- **26/10 · Entrar com a Apple no iPhone** (#13, P0 aprovado pelo John; desenho do Tech Lead nos comentários 6425057925 e
  6425081134) — porquê: a diretriz 4.8 da App Store exige uma opção de login equivalente quando há Google. Decisões:
  (1) **só iPhone**, `AppleAuth.supported = false` no Android: a Apple exigiria Services ID e um secret que vence a cada 6
  meses, custo sem ganho, e a 4.8 vale só para a App Store; quem criou conta pela Apple e quer o Android usa Criar senha (#9).
  (2) **Vincula por e-mail verificado** (comportamento padrão do Supabase, igual ao Google): ninguém perde conta, e o relay
  "ocultar meu e-mail" vira conta separada (no pior caso nasce uma conta a mais). Essa era a decisão em aberto da SPEC.
  (3) **Nonce**: sha256 hex para a Apple e o cru para o Supabase. (4) `AuthenticationServices` + `UIKitView`, nenhuma camada
  nova na stack. (5) **Nome da Apple** só se o convidado não tinha nome e a carreira da nuvem é nova (`appleInitialName`), aplicado
  **depois** da fusão e com sufixo `nome-xxxx` se o servidor recusar; a sessão segue com o nome da nuvem, porque
  "Comandante" repetido quebraria o `unique` de `profiles.username` e a sincronização (revisão do Tech Lead, volta 1). (6) **Exclusão**: nenhum token da Apple é guardado; a revogação reautentica na hora e a Edge `apple-revoke`
  (ES256 por WebCrypto, sem biblioteca) troca o código e revoga. A exclusão **nunca** trava: cancelar a janela da Apple
  cancela a exclusão, mas falha técnica, Edge fora do ar ou **Edge sem os secrets** (`not_configured`) seguem e apagam a conta,
  porque a 5.1.1 obriga a exclusão. (7) Entitlement `com.apple.developer.applesignin` no `iosApp.entitlements`; o `ios.yml`
  (Sideloadly) segue zerando `CODE_SIGN_ENTITLEMENTS`, então ali o botão aparece e dá `AUTH_APPLE_UNAVAILABLE`, aceito porque o
  `.ipa` é transitório. (8) Botão oficial da Apple com duas exceções registradas no design system (princípios 2 e 3).
  (9) O console foi feito em 26/10 (App ID com Sign in with Apple, provedor Apple no Supabase só com o Client ID
  `br.com.navalbattle` e secret vazio); a chave `.p8` e os secrets da Edge ficam com o John, e a #13 sai sem eles.

- **27/10 · Nome repetido no merge e no sync: fallback `nome-xxxx` no cliente, servidor intacto** (#59, 0.42.2) — porquê: o upsert de `profiles` não tem `on conflict (username)`, então um nome já usado dava `duplicate key` e, com o resultado ignorado, a carreira nunca mais sincronizava. Decisões: (1) o cliente só reconhece a recusa por nome repetido (`CloudResult.Fail.usernameTaken`) e tenta `nome-xxxx` e o nome da nuvem, a mesma ordem do login com a Apple (#13); rede ou sessão nunca renomeiam. (2) Nada de lógica nova no servidor: `set_username`, a regra dos 30 dias e o filtro de nome (#58) continuam sendo quem decide a troca deliberada; este é só o caminho do upsert automático. (3) AUTH_UPLOADED só com o servidor aceitando, e `lastPushed` só avança nesse caso.
- **27/10 · iPhone: plano A recusado, plano B é o padrão** (#56) — porquê: o archive com assinatura ad hoc do Xcode (`CODE_SIGN_IDENTITY=-`) é proibido pelo SDK do iOS 26.5
  (`Ad Hoc code signing is not allowed`, Xcode 26.6 do runner), então o workflow passa a usar assinatura automática gerenciada pela chave da API, que exige 1 aparelho
  registrado no time; sem aparelho, cai para archive sem assinatura + `codesign` (ferramenta, que não tem essa trava) com as entitlements do projeto, e o export
  re-assina com o certificado de distribuição da Apple. Entrada `assinatura` no `workflow_dispatch` para testar cada saída sem novo commit.

- **01/11 · Sair da conta volta o aparelho a convidado: "Convidado", 0 dobrões, merge convidado→conta inalterado** (#64, 0.42.3) — porquê: a carreira (nome, avatar, XP, itens) sobrava no aparelho e a próxima conta a herdava ou a subia por cima. (1) Nome genérico "Convidado" (`K.GUEST`), o de uma instalação nova; "Comandante" é de quem tem conta. (2) O merge (a carreira de maior XP vence) não muda: mudar regra que já vale é melhoria; como o convidado volta com 0 XP, entrar em outra conta sempre adota a da nuvem. (3) Sem dobrões ao sair (0, não os 500 da instalação nova) e itens padrão: fecha o ciclo "sai e entra para ganhar 500". (4) Allowlist do que fica (`ProfileKeys.KEEP_ON_SIGN_OUT`): chave nova de carreira é apagada por padrão; compras da Play já entregues, faixa etária e cota de avaliação também ficam, porque são do aparelho. (5) Nada é apagado sem a carreira e a fila de prêmios na nuvem; sem rede, aviso com Tentar de novo / Sair mesmo assim / Cancelar. (6) Ordem `signOut()` e depois `resetToGuest()` e guarda de conta no merge evitam a corrida com `autoSync`/`mergeWithCloud`. (7) Não limpa retroativamente quem já está como convidado com resto de carreira (sem sessão não dá para saber se é carreira de quem nunca teve conta). "Zerar carreira" (`reset()`) segue apagando idioma e som com o `prefs.clear()`: fora do escopo, candidato a issue.
- **01/11 · Campo do nome acompanha o nome salvo e o alvo empilhado usa a altura medida** (#61, #66, 0.42.3) — porquê: (#61) `remember { profile.name }` copiava o nome só na montagem; `followSaved` troca só o que o jogador não editou. (#66) constantes estimadas de topo e de frota davam ~157 dp à frota no dobrável; a altura real da área (`BoxWithConstraints`) manda, com 50 dp de cabeçalho e 200 dp de tabuleiro (e 340 dp de habilidades no Tático) como mínimos, a conferir no BIG-11.

- **01/11 · iPhone: aba Dobrões pergunta ao servidor, push pelo APNs direto e vínculo manual por id_token** (#62, #14, #63, 0.43.0) — porquê: (#62) a "aba vazia" não era falta de feature: o `Cloud.ios.kt` não foi atualizado na 0.33.4 e devolvia `Fail`, deixando "Abrindo o cofre…" para sempre; corrigido espelhando o Android e dando à aba um estado de falha com "Tentar de novo" (`doubloonAisleView`), que vale também no Android. (#14) caminho (a) do Tech Lead, sem camada nova: `UserNotifications`/`UIKit` no app e `fetch` do Deno (HTTP/2 por ALPN) com JWT ES256 na Edge `push`, reaproveitando `APPLE_TEAM_ID` da `apple-revoke` e lendo `APNS_KEY_ID`/`APNS_KEY_P8` (cai nos `APPLE_SIWA_*` se a chave tiver APNs ligado; senão o John cria uma chave APNs); token recusado é **marcado** `unregistered` (como na #26), não apagado; `new_version` não vai ao iPhone porque a versão da Play não é a da App Store; `registerForRemoteNotifications` é extensão do cinterop (precisa de `import platform.UIKit.registerForRemoteNotifications`) e o Kotlin a chama direto, só o token volta pelo `AppDelegate`/`PushBridge`. (#63) vínculo **manual** por `id_token` com a sessão no cabeçalho (duas provas), sem fusão de contas e sem SQL; na 1ª autorização da Apple o popup "Já joga com Google?" vem **antes** de trocar o token por sessão, para não deixar conta vazia órfã. Limitação aceita: excluir pelo Android uma conta com Apple vinculada não revoga na Apple (a Apple não existe no Android). Risco conhecido, para issue própria: `mailer_autoconfirm = true` permite pré-cadastro com o e-mail de outra pessoa. Deploy da Edge e opções do Auth ficaram com o John.

- **01/11 · Jogada em rede validada por lado e partida ressincronizada pela reconstrução do log da sala** (#67, 0.43.2) — porquê: a entrega confiável (fila com `client_seq`) sozinha não impedia os dois aparelhos de discordarem da vez: `Match.act` aplicava um `ACT` fora da vez como tiro do outro lado, a consulta por `id > último` podia pular uma linha (o `id` é `identity`) e não havia saída com os dois em AGUARDE. Decidido (Tech Lead): `Match.act(coord, by)` e `canAct` validam quem joga; só jogada válida é enviada; o log em `online_messages` (igual para os dois, pois a ordem por `id` não muda depois de gravada) vira a fonte da verdade em `replayNetworkMatch`, chamada na hora ao receber jogada fora da vez e por um vigia de 30 s; a consulta usa piso 2 consultas atrás + ids vistos (`PollCursor`). Só cliente, sem SQL, protocolo ou camada nova. Limitação aceita: com app antigo do outro lado o novo não consegue forçar o antigo a se corrigir (a saída segue sendo "Encerrar").
- **02/11 · Textos com dois valores usam `%1`/`%2`, e um teste varre todas as chaves** (#43, 0.43.3) — porquê: `t(key, a, b)` só troca `%1`/`%2` e `t(key, a)` só `%s`; três textos de boas-vindas (`GUIDED_OFFER_BODY`, `GIFT_GUEST`, `GIFT_GOT`) tinham dois `%s` e mostravam "%s" na tela, sem ninguém notar porque o servidor creditava certo. Regra: um valor = `%s`; dois ou mais = `%1`, `%2`, `%3`. `PlaceholderTest` reprova `%s` repetido, mistura de estilos e placeholder sobrando em qualquer chave/idioma.
- **04/11 · iPhone só por TestFlight; `.ipa` e Sideloadly removidos do pipeline, do site e do app** (0.43.4) — porquê: o John decidiu que os usuários de iPhone usam o jogo só pelo TestFlight; o `.ipa` sem assinatura não tinha Login com a Apple (entitlement), push (APNs de produção) nem avaliação, expirava em 7 dias e mantinha dois caminhos de instalação para documentar e testar. O `ios.yml` segue só testando e compilando (o verde dele não libera mais `ios_live`: esse só liga depois do `ios-release.yml` verde com envio ao TestFlight daquela versão, para o iPhone não receber aviso de atualização que não existe); a release `latest` fica só com o APK; o site leva ao link público do TestFlight (https://testflight.apple.com/join/PvGjjszH, grupo externo "iPhone", sem cadastro nem convite por e-mail; o formulário de beta tester fica só para o Android); o aviso de atualização do iPhone diz "Atualize pelo app TestFlight".

- **04/11 · Skill `ciclo-agentico`: a cadeia agêntica é a regra padrão** (#75, aprovada pelo John) — porquê: a cadeia parou de funcionar porque o agente principal passou a executar inline, sem issue; agora todo pedido que altere algo vira issue e cartão antes, o principal (PM) só entende, registra, delega e confere, e só devolve ao John com Tech Lead, CI, QA (com evidência) e PO (atestação) fechados. Os 7 agentes ganharam "Alma" (missão, o que decide, o que nunca faz, entrega, devolve, limites). O quadro segue sendo o GitHub Projects/Issues (o John citou Bitbucket por engano). Regra de **Espera**: quem depende de outro agente fica em espera declarada ("Aguardando <agente X> terminar para fazer <Y>") e o PM só age no meio do caminho se o John pedir no chat. Produção (`promote`/`advance`) e flags seguem só com o OK explícito do John, com QA aprovado e PO atestado; a regra #39 define etapas, 24 h, vitals e halt (halt por ALARME/P0 é exceção protetora).

- **04/11 · Carteira com `Mutex` (quem chega espera) e retry do presente com o app aberto** (#72, 0.43.5) — porquê: `ensureWallet` devolvia falso se outra chamada já abria a carteira, e o login com o Google disparava `checkFeedbackRewards`/`checkSeasonEnd` que pegavam a trava antes do `afterIdTokenLogin`; o presente ficava pendente até reabrir. Espera + 3 retries (3 s, 10 s, 30 s) + resgate ao voltar do segundo plano; `welcomeClaiming` evita dois pedidos juntos. Servidor intacto (`claim_welcome_gift` já é idempotente).
- **04/11 · "Sair da conta": prêmio `no_result` antigo não bloqueia, e o aviso diz a causa** (#73, 0.43.5) — porquê: `award_online_match` só paga a ranqueada quando o cliente reenvia depois de o vencedor ser registrado, então `no_result` não pode ser descartado na hora; vale a regra de 10 min (idade em campo opcional da fila; fila antiga sem idade não bloqueia). `CloudResult.Fail.network` separa rede de recusa do servidor, com texto próprio. A causa de fundo ainda depende do log `NB-SIGNOUT` do QA.
- **04/11 · Modelo e esforço escolhidos por demanda; Tech Lead com `sonnet` de padrão** (#76, 0.43.5) — porquê: economizar tokens sem perder qualidade; o `model` do cabeçalho é só o padrão e o PM sobe para `opus` (desenho, segurança) ou desce para `haiku` (conferência objetiva) em cada delegação. A #74 é só manutenção de plano de testes e ensaios SQL.

- **04/11 · `app_config.ads_test_emails` esvaziada a pedido do John** (#40) — porquê: validar o anúncio real no aparelho dele (agora com `ads_enabled = 'true'` e gate `0.43.1`, ele passa a ver anúncio real); contas QA continuam de teste por `is_test = true`. Risco avisado: clicar no próprio anúncio é clique inválido e pode gerar penalidade no AdMob.

- **07/11 · Site do iPhone aponta para a App Store** (#81) — porquê: a 0.42.2 foi liberada na loja e o site (desde a 0.43.4) mandava o jogador comum ao TestFlight; o app antigo abre `site/#ios` ao ver atualização. O TestFlight ficou só como linha discreta para beta testers.
- **07/11 · Fontes do design system embarcadas nas duas plataformas (Roboto e Roboto Mono via compose resources)** (#80) — porquê: `SansSerif`/`Monospace` do sistema resolviam para fontes de métricas diferentes no iPhone (San Francisco e um mono largo) e o HUD saía "achatado"; sem biblioteca nova (o `compose.components.resources` já estava no stack). Um caminho de código só no `commonMain` (`design/Fonts.kt`, `LocalNavalFonts`), **a pedido do John, pela manutenção**: ele recusou uma fonte só no iPhone, que deixaria dois códigos diferentes. No Android a sans quase não muda (já era Roboto) e o mono passa do mono do sistema para o Roboto Mono. TTF estáticos com subset Latin (~0,38 MB, teto de 1 MB). Roboto Mono está sob OFL 1.1 no repositório oficial (o desenho dizia Apache 2.0).
- **07/11 · `ios_live` = versão já na App Store (confirmada pelo `lookup` do iTunes), não upload ao TestFlight** (#81) — porquê: a 0.42.2 foi lançada na loja e o aviso mandava ao `.ipa`. O botão do iPhone abre a página do jogo na App Store (`itms-apps://`, com o endereço web de reserva) e a dica diz "Atualize pela App Store.". Supera a #71.
- **07/11 · iPhone no site: App Store + TestFlight para testadores — pedido do John** (#82) — porquê: o TestFlight tinha virado linha discreta na #81, mas testadores precisam achar o link fácil. A seção do iPhone (`index.html`) e o FAQ de `beta.html` mostram dois botões: "Baixar na App Store" (principal) e "Sou testador: entrar no beta (TestFlight)" (secundário). Só site, sem versão do app. Complementa a #81.

- **09/11 · Vitória por ausência (WO) no posicionamento online: 60 s sem sinal desde a entrada, regra no servidor** (#85; desenho do Tech Lead no comentário 6716200361; decisões 1 a 3 do John em chat, 4 a 8 pelo padrão) — porquê: o adversário aceitava o balão e não entrava (sala fantasma ou app fechado) e quem ficou esperava para sempre; toda a proteção de ausência valia só na batalha. (1) **60 s** sem sinal desde a entrada (a mesma ordem da pausa e da queda; 20 batidas de 3 s de folga). (2) **Ranqueada:** quem ficou ganha o Elo normal, sem XP, dobrões nem desafio (regra da #6), com **no máximo 1 WO pontuado por par por dia** (`ranked_wo_daily_pair_limit`) contra duas contas combinando WO. (3) **O ausente leva derrota cheia** (soma zero, coerente com abandono). Padrões: a milha gasta volta a quem ficou, uma vez por sala; casual e sala de amigo também têm WO, sem pontos nem prêmios; sem penalidade extra a reincidente (medir antes); textos "Vitória por ausência" e "Você não entrou a tempo" (sem "KO", que no jogo lembra dano); escopo só "não entrou" (posicionamento lento com presença é outra issue). Decisão técnica: o servidor decide e escreve `QUIT|WO`/`DROP|WO` na sala, então o app antigo de quem ficou resolve sem atualizar (via heartbeat); sem cron nem camada nova. Sinal = presença ou mensagem depois de `joined_at` (não `updated_at`, que o heartbeat move). O Elo foi extraído de `record_ranked_result` para `apply_ranked_side` com o ensaio ON-11 antes e depois. Tudo em `supabase/walkover.sql` (substitui funções de `online.sql` e `safety.sql`, como o `safety.sql` já fazia com as dele). **Trade-off conhecido (partida rápida com anfitrião em segundo plano):** com `quick_host_fresh_seconds` = 20, o anfitrião do app novo em segundo plano some da oferta em ~20 s; se a sala ainda estiver visível quando o convidado entrar, ele tem só 60 s para voltar (na ranqueada, perder o WO é derrota cheia). Plano B, sem novo deploy: subir `quick_host_fresh_seconds` em `app_config`.
- **13/11 · Contas internas fora da medição por uma coluna própria, `profiles.is_internal`, e não por `is_test`** (#96; desenho do Tech Lead no comentário 6865256323; John: "pode seguir com o #96") — porquê: a compra real de 18/10 era do próprio dono e entrou na receita da linha de base (#94). `is_test` muda o jogo (placar, temporada, partida rápida, brindes) e `refresh_is_test` desmarcaria a conta do dono na passada seguinte; o dono tem de jogar normalmente. Predicado único `is_internal_account(id)` = `is_internal` OU QA em `allowed_players` (QA conta mesmo com `is_test = false` durante o teste). Regra: nada de jogo lê `is_internal`. A conta é marcada pela chave `app_config.internal_accounts`, vazia no repositório (público) e preenchida só no banco, como `beta_gift_emails`; a marca só soma. Na medição semanal (#94) a conta interna deixa de ser `beta_eligible` (que é regra de brinde e não pega QA com `is_test = false`) e passa a ser `is_internal_account`; `sem_interna` exclui `is_test` e internas, e a coluna `alerta_real_nao_marcada` avisa compra real de conta não marcada, e a view privada `dobroes_purchases_com_origem` (só `service_role`, sem e-mail, token nem `order_id`) mostra quem é. O preço de tabela passou para `dobroes_products.price_cents`, fonte única da view e da medição.

- **13/11 · Venda de dobrões: roteiro fixo a) a i) e pré-voo por script; `dobroes_open_all()` e `real_billing_enabled` só com o OK do John na hora** (#93; desenho do Tech Lead na issue) — porquê: o "pode ligar sozinho" de 25/10 (decisão 8 da #34) foi superado pela regra "confirmar antes de rodar" (31/10) e pela ordem de 13/11 (dinheiro é prioridade, mas ligar a venda e gastar pedem o OK dele). O pré-voo (`tools/dobroes-prevoo.sh`) junta numa saída só o que antes era conferido à mão (flags, gate, carteiras, razão, produtos, migrações, `app_releases`, Edge igual ao repositório, secret presente) e nunca lê valor de secret nem dado de conta. Duas lacunas registradas: a compra de licença grava `kind = 'test'` (o critério 1 da #93 não gera `real`) e o estorno não está implementado (vira issue própria; até lá, conferência manual no dia seguinte).
- **13/11 · Medição semanal: semana fechada de segunda a domingo (Brasília), conta interna = `beta_eligible`, presença "no momento da consulta"** (#94; correções do Tech Lead à query do Game Designer) — porquê: janela móvel de 7 dias mudava com a hora da consulta e não dava para comparar semanas; "quem comprou `kind = 'real'`" marcava interna por comportamento (a primeira compra real de um jogador viraria interna); `last_seen_at` guarda só a última visita, então DAU/WAU/MAU e retorno não existem por semana passada e vão rotulados `_agora`. Token `unregistered` não conta como push ativo. Só agregados na saída (o repositório é público). A troca para `is_internal_account` vem com a #96.
- **14/11 · Anúncio premiado: o app relata o desfecho ao servidor (`ad_vales.client_outcome` + `ad_reward_report`) antes de qualquer correção, e a ordem vale/anúncio não muda** (#95; desenho do Tech Lead no comentário 6883275757) — porquê: dos 8 vales de contas reais, 6 ficaram `pending` sem `transaction_id`, o que é compatível com abandono, sem preenchimento ou falha de exibição e não com "SSV caiu", mas o banco não distingue os casos. Instrumentação aditiva (RPC só do dono, só vale pendente, grava uma vez, melhor esforço no app); só `earned` + vencido abre correção na Edge. Criar o vale só depois do carregamento muda o fluxo e fica para uma segunda volta, com dado.
- **14/11 · Link de convite com origem pelo `referrer` da Play, sem Install Referrer** (#88; Tech Lead) — porquê: o Play Console já mostra instalações por origem sem biblioteca; ligar a origem ao perfil exigiria `com.android.installreferrer`, camada nova que precisa do OK do John e fica fora. A origem é só o canal (`convite`), nunca o código nem a pessoa.
- **14/11 · Subida de versão do lote: 0.44.2 (não 0.44.1)** — porquê: a 0.44.1 (121) já estava na `main` com as contas internas (#96); o lote do #95/#88 é a seguinte.
- **14/11 · Sinal do WO por recência (presença ou mensagem nos últimos 30 s, `walkover_fresh_seconds`), e não por "depois da entrada" nem por janela fixa após o join** (#85, bug do ON-23; desenho do Tech Lead no comentário 6883891480; John: "FAÇA TUDO, ESTOU DANDO ok EM TUDO") — porquê: o HELLO e a primeira batida do join chegam 0,2 s depois do `joined_at`, então qualquer sinal "posterior à entrada" fazia o convidado que sumiu valer para sempre; uma janela fixa de N s depende de adivinhar o que é automático, enquanto a recência só pergunta se ele ainda bate. Corrige só no servidor; o cliente (faixa e contagem) vira melhoria separada.
- **14/11 · Reembolso segue a política da Play (48 h pelo app), sem prometer nada sobre o saldo (estorno não implementado, #93); contato do site continua `joncqs@gmail.com`; rodapé "Termos de uso e regras da comunidade"** (#92 item 4, #88; OK do John no chat: "aprovo os três pontos, mantém o e-mail") — porquê: a ficha da Play e a lei do consumidor já regem a compra, então o site só aponta para elas; trocar o e-mail ficou de fora por decisão dele.
- **14/11 · Retenção de verdade por `activity_days` (conta x dia, só `user_id` e `day`), gravada dentro da `touch_presence`, 90 dias, views só service_role com célula < 5 anulada** (#97 bloco B; desenho do Tech Lead, OK do John "vai em frente") — porquê: `last_seen_at` guarda só a última visita e superestima D1/D7/DAU; o app já bate o ponto a cada minuto, então gravar no servidor não exige versão nova do app nem camada nova. A tabela grava todas as contas e a exclusão de teste e internas (#96) é na leitura, para marcar uma conta depois corrigir o histórico. Série real começa no dia seguinte à aplicação (`activity_series_start`). D1 = "abriu o app com conta e com rede", não "jogou" (IA conta pelo `in_match`; convidado e sem rede não). Partidas contra bot (#105) ficam à parte em `bot_matches`; o ponto de encaixe está em `behavior.sql` e a tabela não foi criada.
- **15/11 · Bot na partida rápida: opção C, cliente + servidor que julga, desligado por padrão** (#105; John "vamos de C" e "vai em frente"; Tech Lead A1 a A7) — porquê: 76 % das salas rápidas dos últimos 30 dias ficaram sem par e quem espera sozinho não volta. O bot é a IA de `Ai.kt` no aparelho (sem contas falsas, sem cron nem Edge) e entra só depois de `bot_wait_seconds` (30 casual, 45 ranqueada) com busca real; o servidor emite a partida (`bot_match_start`, relógio dele), fecha antes a sala (`cancel_quick_room`, para um humano que entre no mesmo instante não dar WO ao anfitrião pela #85) e na ranqueada aplica só o Elo do jogador (metade do normal, teto 16, vitória só depois de 75 s, 3 por dia e 10 na vida). Sem aviso em tela, por decisão do John. Kill switch `bots_enabled = 'false'`, ligável primeiro só para contas QA (`'test'`). O treino manual da #41 (com faixa de IA) continua como era quando o bot está desligado.
- **15/11 · EXCEÇÃO consciente a "o servidor é autoritativo" (HISTORY 25/10) e à soma zero da ranqueada (#6), só para a ranqueada contra bot** (#105, A4) — porquê: a partida roda no aparelho e o resultado é autodeclarado; o servidor julga o que dá (partida emitida por ele, duração mínima, relato único, cota contada no início, abandono = derrota imposta) e limita o dano ao Elo do próprio jogador: no máximo 10 partidas x 16 pontos = 160 pontos por conta. Dobrão, milha, desafio, prêmio e o Elo de outras contas ficam fora; `apply_ranked_side` não foi tocada (acabou de ser validada na #85) e `apply_ranked_bot_side` repete a fórmula (o ensaio prova que com pct = 100 o delta é igual).
- **15/11 · `bot_matches` guarda `user_id`: inventário de privacidade e `purge_bots()` de 90 dias na rodada diária** (#105) — porquê: mesma política da `activity_days` (#97); sem política RLS, só RPC e service_role; persona só para a medição.
- **15/11 · 0.44.6 (patch), com notas da Play neutras ("ajustes internos na busca de partida rápida")** (#105) — porquê: com a chave desligada nada muda para o jogador, então não há linha nova nas Novidades; as notas públicas não anunciam o bot, coerente com "sem aviso", e ficam como ponto para o Tech Lead e o John olharem antes de ligar.
- **15/11 · Contra o bot passam a valer: 1 RPC de leitura extra (`bot_wait_info`, a cada busca) e 4 por partida contra bot (cancelar, iniciar, relatar), acima do limite de 2 do critério 14; revanche e "nova partida" ocultas no resultado do bot; derrota ranqueada vale em qualquer duração (só a vitória exige 75 s)** (#105; Tech Lead) — porquê: o app precisa ler esperas e cotas sem gastar cota, a sala tem de ser cancelada antes do bot (A1), a revanche revelaria o bot e uma derrota curta não tem ganho a evitar. Persona gravada só se casar com `[[:alnum:]_ .-]{1,40}`; o relato do resultado roda no escopo do app e não se perde se o jogador sair da tela.
- **15/11 · Termos e privacidade do adversário virtual aprovados e aplicados em `site/`** (#105; John: "Aprovo os textos e pode ligar os bots") — porquê: a ficha e os termos precisam dizer que nem toda partida online é contra pessoa, já que não há aviso em tela. Seção nova "Adversário virtual e pontos" em `terms.html`, linha nova na tabela e histórico em `privacy.html` (pt/en/es). Conferido contra `supabase/bots.sql`: o texto do rascunho foi ajustado para dizer também que guardamos o nome fictício da persona (validado no servidor, de lista do jogo) e a força sorteada a partir da do jogador; retenção de 90 dias por `purge_bots()` confirmada. Frases de ficha aprovadas (a aplicar nas consoles pelo Release, fora deste commit): Play "Partidas online contra jogadores reais e, quando não há ninguém, contra um adversário virtual do jogo." (EN/ES no rascunho); App Store, notas de revisão: "Some online matches use a game-controlled virtual opponent; ranked points from them are capped per account." Não chamar de "IA" na ficha; não escrever "jogadores simulados" nem "milhares de jogadores online" se o número incluir o adversário virtual. Risco aceito de equidade: pontos mais fáceis, limitados pela metade do Elo e pelo teto de 160 pontos por conta.
- **15/11 · Pontos de partida ranqueada contra bot contam na `ranked_season_stats` (a classificação que paga prêmio da temporada)** (#105; decisão do John) — porquê: o ranking estava parado por falta de partidas (12 dias sem ranqueada concluída) e o bot mantém o placar vivo. Fecha a pendência de decisão do John sobre pontos de bot.
- **15/11 · Bots ligados a 100% (`bots_enabled='true'`, `bot_percent=100`) antes do fim do QA nos emuladores** (#105; OK do John no chat: "libera logo essa versao para jogar com BOTS" e "liga a 100%"; gravado pelo PM) — porquê: o fim de semana inteiro de espera já tinha passado e o John quis a versão 0.44.6 (versionCode 126, Alpha) com bots já; o QA segue em paralelo e qualquer P0 do bot desliga a chave em `app_config`.
- **16/11 · Rotina semanal da medição (#94) é um script, não um workflow: `tools/medicao-semanal.sh` imprime o comentário e `--postar` comenta na #86** — porquê: o critério pede tabela com variação e aviso de gatilho toda semana, sem painel novo e sem escrever no banco; a consulta só sabe DAU/WAU/MAU no momento, então a "semana anterior" e as sequências (WAU >= 60 por 2 semanas, DAU >= 30 por 4) vêm de um marcador HTML no último comentário da #86, em vez de tabela nova. O aviso ao PO é a seção GATILHO do comentário (sem menção a ninguém). Sem `.github/workflows` nem tarefa agendada: o dia e a hora são do John.
- **16/11 · Ficha da Play: texto da copy aprovada fica versionado em `assets/store/listing-pt-BR.txt`; aplicar no console continua com o John** (#87; John aprovou os rascunhos em 14/11 e a captura 4 v2) — porquê: a lição de que nome de arquivo igual escondeu assets não trocados pede uma fonte única e conferível pela URL pública; nenhum agente tem login no Play Console, então o repositório guarda o texto (curta de 78 caracteres, completa de 2537) e a ordem das 4 capturas com o sha256 da 4, e o QA confere a ficha pública depois que o John aplicar.
- **18/11 · Compra de dobrões no iPhone (#65, fatia 1, servidor): validação pela chamada autenticada à App Store Server API, sem validar a cadeia x5c do JWS; duas Edges novas, tudo desligado** (John aprovou em 18/11, com a stack; desenho do Tech Lead no comentário da issue) — porquê: o JWS que vem do aparelho (ou do POST da Apple) não é crido; a Edge só lê o `transactionId` e reconsulta Get Transaction Info (TLS com a Apple + JWT ES256 assinado com a nossa chave, WebCrypto do Deno), então a verdade é a resposta da API. Validar a cadeia x5c exigiria parser X.509 próprio (o WebCrypto não valida cadeia) ou a biblioteca oficial da Apple (camada nova, não pedida); como a cadeia não acrescenta garantia sobre a chamada autenticada, fica dispensada, também nas notificações (a Edge reconsulta a API e só age com `revocationDate` confirmado). `dobroes-verify-ios` (`verify_jwt` ligado) e `apple-iap-notifications` (`verify_jwt` desligado, como a `ads-reward`); a `dobroes-verify` do Android não muda. Banco aditivo em `supabase/dobroes_ios.sql`: `dobroes_purchases` ganha `store`/`environment`/`refunded_at`, `real_billing_ios_enabled='false'`, `apply_dobroes_purchase_ios` (PK `ios:<transactionId>`; Sandbox nunca credita conta real, só `beta_eligible` + `beta_store_on()`, kind `test`; `sandbox_refused` finaliza para a transação não voltar para sempre) e `apply_dobroes_refund_ios` (debita até zerar, nunca negativo; a diferença vai para `dobroes_refund_shortfall`, sem bloquear a conta). Guideline 2.1: a conta de demonstração da revisão da Apple precisa ser `beta_eligible`. Secrets só por nome (`APPLE_IAP_KEY_ID`, `APPLE_IAP_ISSUER_ID`, `APPLE_IAP_KEY_P8`). Ponte Swift (StoreKit 2) e app ficam para a fatia 2.
- **18/11 · QA do iPhone no simulador do runner macOS, com Maestro (CLI de CI, versão fixa) em `ios-qa.yml` manual e roteiro em `tools/ios-qa/`** (#116; John aprovou no chat a melhoria, mexer em `.github/workflows` e a ferramenta: "use o que for melhor") — porquê: não há Mac nem aparelho para provar que a partida contra a IA nunca mostra "Passe o aparelho". Maestro (recomendação do Tech Lead) toca na tela sem alvo de teste novo no `.pbxproj` nem mudança no app; XCUITest ficou de plano B (risco ao `ios-release.yml`). Fora do app e do build da loja; sem segredo; commit só de CI/docs com `[skip ci]` e sem versão. Primeiro ensaio no runner pendente.
- **20/11 · iPhone sem texto de beta nem aba Dobrões até a #65 (StoreKit); Prêmio Beta só no Android** (#118, P0; 0.45.2) — porquê: a Apple recusou a 0.44.6 por 2.2 (texto "teste fechado" no convite de amigo e Prêmio Beta visível à conta de demonstração) e 2.1(b) (aba "compra de dobrões chega em breve" sem IAP). Desenho do Tech Lead, só `commonMain`, sem camada nova nem banco; a conta de demonstração pode seguir `beta_eligible` (vê pacotes na #65, não o Prêmio). Varredura `IosVisibleTextTest` impede texto de beta/Google Play no iPhone. Revoga "no iPhone também vale o Prêmio" (#30).
- **20/11 · Partida contra o adversário virtual ignora linha de rede e nunca é trocada por outra partida** (#119, P2; 0.45.3) — porquê: o QA viu nome e botões do resultado diferentes na 0.45.1; o nome vem sempre de `Match.bot` (imutável) e não foi reproduzido, mas `onLine` aceitava QUIT atrasado da sala fechada (virava abandono e escondia Revanche) e `startBotMatch` podia abrir por cima de partida aberta. Guardas em `BotRules` (`acceptsNetworkLine`, `openAfterStart`) com teste. Se o QA ainda reproduzir na 0.45.3, anotar o caminho exato (casual, ranqueada, revanche, Encerrar).
- **18/11 · Push único de convite para partida rápida: só português, privacidade atualizada; segmentado por versão (Opção A do Tech Lead), não para todos os tokens** (#117; John seguiu a recomendação do PO e deu OK explícito para mexer na política; depois aprovou a Opção A) — porquê: a partida rápida precisa de jogadores ao mesmo tempo, mas o adversário virtual só existe na 0.45.0+ (2 de 298 tokens ativos em 18/11) e o iPhone público (0.43.6) nunca terá. A política (pt/en/es) cita "convites para jogar uma partida rápida". Sem mudar o app: `push_outbox` ganha `min_version`/`max_version_excl`/`platform` e a Edge `push` filtra por `device_checks` (`supabase/push_segment.sql`). Convite: Android com 0.45.0+ conhecida (desconhecida fica de fora). Aviso "Atualize o Naval Battle" (`new_version`): Android < 0.45.0 ou desconhecida; os dois são exclusivos por token. Contas robô/Test Lab fora. Os SQL de envio (`tools/push-convite-partida-rapida.sql`, `tools/push-atualize-0451.sql`) **não foram executados**: exigem OK do John na hora e a 0.45.1 na produção; 1 push por dia, sem somar ao `daily_invite`. Opção B (versão no `register_push_token`) fica para depois.

- **22/11 · Funil de uso por contadores diários, sem identificador de pessoa, e linha nova na política de privacidade** (#137, plano #132; John: "aprovo o lote 0.48.0 e a linha na política"; 0.48.0) — porquê: o plano de engajamento precisa saber se o gancho, o convite e a loja funcionam, mas uma tabela de eventos (a `app_events` da #153) convidaria a guardar `user_id` e hora e viraria dado pessoal. O desenho do Tech Lead guarda só (dia, evento, origem, plataforma, interno) com `n`, vocabulário fechado e células menores que 5 anuladas; a exclusão de conta de teste e interna é na gravação (não há id para excluir depois). Regra: evento novo = migração do catálogo e linha no teste; coleta nova pede revisão da política.
- **22/11 · Gancho no fim da 1ª partida contra o adversário virtual, sem recompensa nova e sem pedir permissão de notificação no iPhone** (#135; 0.48.0) — porquê: ~70% somem no D1 e o fim da 1ª partida é o melhor momento para dar motivo de voltar. O "desafio de amanhã" é o lembrete diário que já existe (economia intocada: Dobrões já sobram); no iPhone só Revanche e Chamar amigo, para não pedir permissão (Apple 5.1.1) nem condicionar recurso a notificação; textos com "adversário virtual", nunca "bot".
- **22/11 · Pedido de avaliação: 2 vitórias seguidas ou 3 na carreira, nunca na 1ª partida; iPhone dormente até a App Store** (#136, #148 duplicada; 0.48.0) — porquê: pedir antes de a pessoa ver valor derruba a nota e a Apple rejeita abuso; a 1ª partida é do gancho. `SKStoreReviewController` só com o recibo de produção, porque no TestFlight o diálogo não registra avaliação.
- **22/11 · Véu de popup engole o toque** (#164, bug P1; 0.48.0) — porquê: o toque fora do painel atravessava o véu escuro e podia acionar um botão da tela de baixo; `Modifier.consumeVeilTouch()` nos oito popups que ainda não tinham `clickable` no véu.

## Artefatos de referência (SPECs e designs aprovados)

| Data | Artefato |
|---|---|
| 12/09 | [Naval Battle Command HUD (identidade original)](https://claude.ai/artifact/WdSLhmvbjnQYzaReknNSxv) · [Dossier](https://claude.ai/artifact/Pcdsg1xpn2RoHxp7WwotuK) |
| 13/09 | [Abertura](https://claude.ai/artifact/2kXiRcpFYMX3MYkawGdEKC) |
| 19/09 | [Menu novo](https://claude.ai/artifact/VRcHhTMUSPBK9AiJXhutC8) · [Novos navios e avatares](https://claude.ai/artifact/NRpMj2RPSMinLaPxnXVLC9) · [Habilidades táticas](https://claude.ai/artifact/5kA2HEWerfeqvWhjvvpkPT) |
| 25/09 | [SPEC — Feedback bonificado, badges e beta testers](https://claude.ai/artifact/YWMhFe4bN1tATRcf7qY6wP) |
| 01/10 | [SPEC — Melhorias de CX](https://claude.ai/artifact/XDau1ZjhVFr9Z3XviZ6Kfx) |
| 04/10 | [SPEC — Estaleiro, partida rápida, convites e relatório online](https://claude.ai/artifact/2kDikuwrR2iksYRzwUoy3e) · [Release notes de CX](https://claude.ai/artifact/Vx4GHqWLfri4KXN9JDMPmr) |
| 07/10 | [Ícone e banner da loja](https://claude.ai/artifact/TLxxU2YrJJiFiigziHuaE4) |
| 10/10 | [Design system — Naval Battle Command HUD](https://claude.ai/artifact/LCZELzjB8RFDv2pdGo7HNg) |
- **15/11 e 16/11 · Adversário virtual com jornada igual à do humano, espera de 3 a 6 s, tendência de vitória ao jogador, revanche e recompensas; lote 0.45.0 junto com a sala fantasma (#112, #113)** (John: "a gente visa engajamento; demorar e ocultar as telas da experiência completa não nos ajuda"; "tendência a dar a vitória ao humano para ele ficar feliz com o jogo"; "ok aos quatro"; urgente terminar os bots no dia) — porquê: com 30/45 s de espera e a partida caindo direto no posicionamento, o jogador desistia antes e o bot se denunciava. Sorteio de 3 a 6 s (`BotRules.waitMillis`; `bot_wait_seconds*` virou só teto), popup "Adversário encontrado" com ficha de `BotPersonas.look`, "VS nome", emotes nos dois sentidos (só lista fechada), "Ações de segurança" locais, revanche (30% aceita, via `bot_rematch_start`) e ajuste `catchUpError` (~60% de vitória do jogador; o tiro ruim é um tiro aleatório válido, nunca jogada absurda). Revoga a nota de 15/11 do #105 "revanche e nova partida ocultas no resultado do bot" e a de "só XP, sem dobrões, milhas, desafio e conquistas contra o bot" (decisão do John, desenho do Tech Lead opção B: o servidor paga com prova em `bot_matches`, teto compartilhado de 500 dobrões por dia com o online humano e teto próprio de 250 para o bot, a ranqueada fica a 50% do Elo; convite de amigo não conta bot; bot só para app >= 0.45.0; kill switch `bot_rewards_enabled`). Versão única 0.45.0 (minor nova) para ter uma revisão do Google só. Termos, privacidade e fichas serão reescritos por outro agente e precisam ir ao ar antes de ligar `bot_rewards_enabled` para todos. Fora desta versão: aviso de rede e de segundo plano durante a partida contra o bot (o humano tem, o bot não), reserva dos 40 nomes no servidor (auditoria 28).
- **16/11 · Sala fantasma da partida rápida: servidor só mostra e aceita sala viva** (#113, P0; QA02 casou com sala de 11/11 e ganhou WO falso) — porquê: o app procura sala lendo a tabela `online_matches` direto (mais antiga primeiro) e entra com `join_online_match`, e só a `find_quick_offer` (balão) olhava idade e presença; salas `waiting` esquecidas nunca eram fechadas. A regra mora na política de leitura e no `join_online_match` (vale para o app antigo) e a `sweep_empty_rooms` limpa as velhas (`supabase/ghost_rooms.sql`).
- **16/11 · Adversário virtual posiciona "como uma IA normal": sem fase intermediária nem espera de posicionamento** (#114, P0; 0.45.1) — porquê: a "espera do bot posicionar" (2 a 6 s, #112) deixava a partida em posicionamento e o `PlacementScreen` abria a tela local "Passe o aparelho" para o bot; por decisão do John o bot segue o fluxo da IA de sempre (`confirmPlacement` abre a batalha na hora). Removidos `beginBotBattle`, `beginBotBattleSoon` e `BotRules.placementMillis`; a espera de 3 a 6 s da busca e a jornada humana (popup, VS, emotes, revanche) ficam como estavam.
- **15/11 · Termos e privacidade reescritos: partida contra o adversário virtual rende recompensas (dobrões, milhas, desafios, conquistas, XP e estatísticas) e pontos, com limites por conta e por dia, sem prometer valores; não conta para convite de amigo** (#105; John no chat: "ok aos quatro"; desenho do Tech Lead em `scratchpad/desenho-recompensas-bot.md`, seção 5) — porquê: o item "sem dobrões, milhas, desafios, conquistas nem prêmios contra o adversário virtual" fica falso quando o app 0.45.0 passar a pagar a partida como online humana (ranqueada a 50 % do Elo, teto de 16 pontos por partida, 3 por dia, 10 na vida), e dobrões são vendidos por dinheiro real, então os termos precisam ser verdadeiros mesmo sem aviso em tela. A privacidade passa a listar os campos novos de `bot_matches` (tiros, acertos, afundados, turnos, dobrões e milhas pagos; retenção de 90 dias mantida), com contrato (recompensas e pontos) e legítimo interesse (antifraude). Convite de amigo fica de fora por pagar um terceiro (vetor de contas falsas). Divulgação mantida ("nem toda partida online é contra uma pessoa"; nunca "IA" nem "jogadores simulados"). Commit pronto em `site/` e docs, SEM push: o site só publica quando os bots forem ligados com recompensas.
- **20/11 · Compra de dobrões no iPhone, fatia 2 (app 0.46.0): ponte Swift de StoreKit 2 com a vitrine escondida até a flag `real_billing_ios_enabled` abrir** (#65; John: "agilizar", desenho do Tech Lead de 18/11) — porquê: a 0.45.x tem de ir para a Apple sem expor IAP antes de os 4 produtos estarem aprovados (rejeição 2.1b, #118); por isso a aba e a vitrine do iPhone dependem da flag do servidor (via `dobroes_store_status.real_ios_enabled`) e da ponte, e a vitrine beta e o aviso de cobrança da Play ficam só no Android. A ponte usa callbacks por método (`onItem`/`onDone`) e não lambdas, porque o Kotlin exporta `(T) -> Unit` como bloco que devolve `KotlinUnit`; o fluxo (comprar, enviar, finalizar só com `finish=true`) fica em `commonMain` para testar com ponte falsa, já que o Swift não tem teste na CI.
- **20/11 · iPhone: binário sem "Android", "Google Play", "Play Store" nem "Play Games" (app 0.46.1)** (Apple 2.3.10 na 0.45.3/build 41) — porquê: a Apple pediu para remover do binário referências a outra plataforma. Textos que valiam nas duas lojas viraram neutros (Novidades 0.27/0.39/0.41, vínculo com Google, compra pendente); o link do convite de amigo vem de `expect val storeInviteLink` (Play no Android, App Store no iPhone), tirando `play.google.com` do binário iOS. `IosVisibleTextTest` barra esses termos; só ficam fora os textos filtrados por plataforma. "Entrar com Google" continua (recurso legítimo). Versão 0.46.1 e não 0.45.4 porque a `main` já estava na 0.46.0.
- **20/11 · Revisão da Apple (2.1(b)), Plano B: abrir a aba Dobrões do iPhone por conta (`beta_eligible` com a vitrine beta ligada), sem ligar a flag global `real_billing_ios_enabled`** (#65; John: "enviar tudo de uma vez", Opção 1 do Tech Lead) — porquê: o revisor compra em Sandbox e o servidor só credita Sandbox para conta `beta_eligible`, mas a aba só abria com a flag, que é global: ligá-la mostraria a venda a todo aparelho com a 0.46.0 e, com o app em Production, venderia de verdade antes de Paid Apps, impostos, chave .p8 e URLs de notificação conferidos (dinheiro real, decisão do John). Mudança só no servidor (`dobroes_ios_review.sql`), sem novo build; desligar de volta: reaplicar o corpo anterior.

- **20/11 · Capturas de revisão da compra pelo simulador do runner macOS, nunca por Android nem montagem** (#65/#118; CI e tools, sem versão) — porquê: a Apple exige uma captura por produto com a compra do app no iOS; o John não tem iPhone e gravação do Android ou imagem montada enganaria a revisão (2.3.10). `ios-qa.yml` ganhou `modo=capturas-iap`: app real, conta de demonstração por secret (`IOS_REVIEW_EMAIL`/`IOS_REVIEW_PASSWORD`), sem vídeo nem junit para não guardar a senha. O simulador não tem a App Store, então o preço vem de uma sessão do StoreKitTest com `tools/ios-qa/NavalIAP.storekit` (flag de compilação `QA_STOREKIT`, fora de qualquer build da loja).
- **21/11 · Capturas da compra com o StoreKit Configuration dentro do `iosApp.xcodeproj` (alvo de UI `iosAppShots`, esquema `iosApp-Shots`) e portão de preço; app 0.47.0 só com ajustes** (#122, fatia da #65; desenho do Tech Lead, John aprovou a fatia) — porquê: não existe catálogo simulado no app (saiu na 0.33); os $0,99 das capturas eram os produtos reais do App Store Connect, porque a configuração StoreKit só vale para o app que o teste lança como alvo (o projeto `StoreShots` separado lançava o app por bundle id). Sem preço de reserva nem "Restaurar compras" (2.3.10, 3.1.1; consumível não exige). "Tentar de novo" quando a Apple devolve lista vazia, nunca tela em branco. O portão acaba com ensaios às cegas. Plano B (`QAStoreKit` em processo) se a injeção não funcionar em 1 ensaio; se nenhum der em 2 rodadas, a vitrine com os preços reais da Apple serve (nunca montagem nem Android). Mexe em `.github/workflows/ios-qa.yml` só neste ponto.
- **21/11 · Capturas com o preço real da Apple, sem insistir na injeção do `.storekit`** (#122; decisão do PM, ensaio 11 do `ios-qa`) — porquê: o `xcodebuild test` não aplicou a StoreKit Configuration do plano (vitrine com $0.99 a $7.99, produtos do App Store Connect na loja dos EUA do simulador). A Apple precisa ver o preço que o StoreKit real devolve, então o portão passou de "R$ 4,90" para "4 pacotes, cada um com preço do StoreKit; lista vazia ou sem preço falha". Nunca montagem nem imagem de Android. Só teste e docs, sem versão.
- **21/11 · PM não executa nem tarefa pequena: tabela de papéis na esteira** (John reforçou duas vezes) — porquê: o PM acabou disparando workflows, lendo logs de CI e mexendo em dados de teste sozinho. `docs/ESTEIRA.md` ganha "Quem faz o quê (PM não executa)"; a skill `ciclo-agentico` e o `CLAUDE.md` apontam para ela, e um hook `PreToolUse` (`.claude/hooks/pm-guard.py`) nega ao PM as ferramentas de execução (subagentes livres, falha aberta). Única exceção: consulta de estado só leitura para responder ao John.
- **23/11 · Não vender cargas táticas; lote do plano #132 na Fila depois do ensaio do iPad** (#158, #133, #139, #140, #151; John no chat) — porquê: "nunca vender vantagem de tiro" segue sem exceção (#141 a #144 sem cargas táticas, Fase 3 só desenho). Lote #133, #151, #139, #140 começa só depois do ensaio do iPad verde e da 0.48.2 enviada à Apple (P0 #167). Envio de campanha e publicação de ficha continuam com OK do John; #138 intocada.
- **23/11 · Resultado compartilhado da Batalha do Dia = sequência de tiros em ordem, um emoji por tiro, sem coordenadas nem grade posicional; sem XP, patente, conquistas nem desafio do dia nessa partida** (#138, #169; John no chat) — porquê: como o mar do dia é igual para todos, coordenadas ou grade revelariam a posição da frota a quem ainda não jogou; e a Batalha do Dia não dá recompensa de carreira. Caso BDD-06b no `docs/QA_TEST_PLAN.md` (12g).
- **24/11 · Pedidos do marketing pós-pausa da mídia: #174, #175(a) e #140 aprovados; #173 só Play Console (biblioteca adiada); #176 adiada — custo/benefício** (John no chat) — porquê: #174 vai junto com a #169 (Dev faz a #169 primeiro); #175 é só texto/arte/agendamento na Play, virada de 01/12 00:00 UTC; #140 como prioridade de melhoria logo depois dos bugs; Install Referrer e Game Center/Play Games exigiriam camada nova na stack.
- **24/11 · Decisões: produção Android após QA da 0.48.5 (20/50/100, um passo por dia); #112 é defeito; #140 lote próprio; #124 no lote seguinte com texto de privacidade aprovado; #128 tradução fiel sem revisão jurídica; #133 e #116 adiadas**
- **22/11 · O app abre no idioma do aparelho: pt, en e es direto, qualquer outro idioma cai em inglês; quem já escolheu mantém** (#131, P1, bloqueia a campanha das Américas #123; 0.47.2) — porquê: o app abria em português para jogador dos EUA e do México (`Profile.kt` gravava `"pt"` por padrão e nada lia o aparelho). Fallback em inglês porque é o idioma comum do público das Américas (padrão do PO, o John pode mudar). `expect fun deviceLanguage()` com `actual` no Android e no iPhone, sem camada nova; só vale sem `K_LANG` gravado e o valor detectado é gravado na hora. `Info.plist` ganhou `CFBundleLocalizations` (pt, en, es). Quem nunca trocou o idioma passa a ver o do aparelho; conta antiga na nuvem com `lang_code = "pt"` segue em português ao entrar em aparelho em inglês, porque a nuvem manda (SET-13; não é regressão, mudar vira issue à parte). Só o primeiro idioma da lista do aparelho conta. Push em português fica fora (issue à parte).
- **22/11 · Nada vai à Apple sem ensaio de revisão verde e sem varredura do binário** (#118, 0.47.1) — porquê: a Apple recusou três vezes seguidas (2.2 beta, 2.1(b) IAP não encontrado, e a 0.47.0 por 2.1(b) "Comprar Passe" sem resposta mais 2.3.10 "Google Play" no binário) porque só corrigíamos o que ela citava e nunca rodávamos o que o revisor roda: o app no iPad, com a conta demo, tocando em cada botão. O `IosVisibleTextTest` protegia o que "é visível", não o que "está no binário", e isentava as chaves "só Android" e todas as `LAUNCH_*`. Decidido (desenho do Tech Lead): (1) o Passe vira "Entrar com N dobrões" e todo toque termina num popup visível (o aviso no fim do cartão rolável, fora da tela do iPad, era o "botão mudo"); (2) texto de Google Play/beta sai do `commonMain` (`expect/actual platformGatedText`, vazio no iPhone) e `BinaryTextTest` varre todas as chaves, sem exceção, contra `tools/ios-forbidden-terms.txt`; varredura do binário com `strings` em relatório até a allowlist fechar; (3) modo `ensaio-revisao` no `ios-qa.yml` (iPad Air 11" M3, resposta em até 10 s por toque, varredura de texto das telas) e o portão no `ios-release.yml` entra só como aviso até o John liberar; (4) skill `apple-review`: as notas de revisão saem só do que o ensaio provou. **O que o ensaio não pega:** o iPadOS do revisor pode diferir do runtime do runner, a StoreKit Configuration não vale no `xcodebuild` (a folha da compra pode não abrir no simulador, e então a nota não afirma a folha) e a folha de login do Apple ID nunca é fotografada. Correção do Tech Lead no mesmo dia: o ensaio do Passe não admite "não exercitado" (dois ensaios, `sem-saldo` e `com-saldo`, com a demo preparada por `tools/ios-qa/demo-estado.sql`; nunca ensaiar depois do envio) e a varredura em relatório não pode quebrar a `main`. **Swift ainda não rodou no CI: o primeiro ensaio e a primeira varredura estão pendentes** (o `ReviewRehearsalUITests.swift` nunca foi compilado; o limiar de rótulos e as heurísticas se calibram no 1º run). O 1º ensaio no iPad (22/11) achou a "Primeira missão" desenhada por cima do Passe (ordem de composição, e o véu dela não consumia o toque): agora cede a vez ao Passe. É a hipótese mais concreta para o "botão sem resposta" da Apple; não provada, porque a Apple não disse o que viu. Decisão do Tech Lead: o banner do Passe encolhe para 120 dp em janela baixa (< 700 dp úteis; a janela de iPhone 375x667 dentro do iPad e iPhones pequenos), em vez de fixar o CTA no rodapé: o botão que a Apple tocou tem de estar à vista sem rolar e a mudança é mínima. A trava `IOS_SCAN_ENFORCE=true` foi ligada com OK do John no chat em 22/11. Registrar aqui o que a próxima recusa mostrar que ele não pegou.
- **22/11 · Batalha do Dia sem servidor e sem prêmio: semente pela data de Brasília (UTC-3 fixo), sorteio próprio, uma tentativa por dia gravada no aparelho e placar sem grade** (#138, 0.48.1; desenho do Tech Lead) — porquê: sem prêmio, trapaça (relógio adiantado, reinstalar) não tira nada de ninguém, então não vale servidor nem camada nova; o fuso fixo evita que viajante e quem está no Brasil vejam mares diferentes; o SplitMix64 próprio evita que uma troca do `Random(seed)` da biblioteca mude o mar entre versões; a grade de tiros (ideia do Marketing) ficou de fora porque, com o mesmo mar para todos, ela entrega a posição dos navios a quem ainda não jogou. Entrar na batalha já gasta a tentativa, para abandonar não virar "tentar de novo". A partida conta como qualquer partida contra a IA (XP e desafio do dia), só que uma vez por dia.
- **23/11 · iPhone parte da `main` 0.48.1, sem mesclar a branch da 0.47.1 (#118)** — a branch era antiga e divergia; só o atalho da loja no Passe e o ensaio sem falso verde foram portados na 0.48.2 (138), por decisão do John no chat.
- **24/11 · Diário de bordo ganha Fechar fixo no rodapé (#118, 0.48.3)** — porquê: no iPad, que roda o app de iPhone numa janela 375x667, o Fechar ficava abaixo da dobra do cartão rolável e o revisor da Apple, que vê o Diário abrir ao sair do Passe, não tinha como fechá-lo sem tocar na faixa estreita do véu; o ensaio do com-saldo ficou preso nele. A Primeira Missão (COMEÇAR/PULAR) cabe na janela e não mudou.
- **24/11 · Batalha do Dia: sem recompensa e com a sequência de tiros em emoji (#169, cobre a #138; 0.48.4; desenho do Tech Lead)** — porquê: a 0.48.1 contava a partida como qualquer uma contra a IA (XP, patente, estatísticas, conquistas e desafio do dia) e compartilhava só número, resultado e tiros, ao contrário do que o John confirmou em 23/11. A tela de resultado agora consulta `DailyBattle.countsForCareer` e não chama `registerMatch` nem `recordDailyMatch` (sem `award`, conquistas, relatório de carreira e pedido de avaliação também ficam de fora); sem retroação. A ordem dos tiros vem de `Match.playerShotLog` (lista comum, sem estado do Compose) e fica no registro local como `dia:1:tiros:SEQ`; o registro de 3 partes continua válido (compartilha sem emoji) e sequência estragada só some, sem apagar o "já jogou hoje". Emoji 🌊/🔥/💥, 10 por linha só por legibilidade; sem legenda, para não criar texto novo nas três línguas. Sem servidor, banco nem `app_config`.
- **24/11 · Privacidade em EN/ES (#128): já estava completa, nada a traduzir; URLs diretas `privacy.html#en` e `#es` ficam como as das fichas** (John aprovou tradução fiel sem revisão jurídica) — porquê: a conferência de `site/privacy.html` achou as 3 línguas com as mesmas 15 seções, 25 linhas de tabela, 19 itens, 14 destaques, 7 links e as mesmas menções a Supabase e AdMob; a âncora (`#pt`, `#en`, `#es`) vale antes da língua do navegador. Sem mudança de texto, então sem `pages.yml` nem versão.
- **24/11 · Link da Play no placar compartilhado da Batalha do Dia, só no Android, com `utm_campaign=batalha_do_dia`** (#174; pedido do marketing, John aprovou; desenho do Tech Lead) — porquê: medir no Play Console as instalações vindas do compartilhamento. `dailyBattleStoreLink` no padrão do `storeInviteLink` (#88) e `DailyBattle.shareText(..., storeLink)` acrescenta o link ao fim em todos os caminhos; no iPhone o `actual` é vazio (sem link da Play no binário, 2.3.10; a #166 decide a loja da Apple). Install Referrer no app continua fora (camada nova). Sem servidor.
- **24/11 · Sessão vencida no online leva ao login, não a "Sem ligação" (#160, 0.48.6; desenho do Tech Lead)** — porquê: o QA de 24/11 confirmou refresh token revogado no ambiente, mas o app tinha defeito próprio: `createRoom`, a partida rápida e o entrar por código descartavam o `expired` do 401 e mostravam falha de rede, e o Placar abria vazio. Regra única: sessão que não renova = `K.AUTH_EXPIRED` + Perfil, em toda chamada online. `OnlineLink` ganhou `LinkState.AUTH_EXPIRED` e usa `withSession`; o refresh devolve `CloudResult` para separar refresh recusado de falta de rede (rede não derruba para o login). Disparo uma vez por refresh token (`SessionExpiryGate`), em vez de flag a rearmar, porque sessão nova traz refresh novo. Chamada em segundo plano (`authed`) não tira ninguém de partida nem de tela fora do menu. `OnlineLink` passou a depender da interface `OnlineRoomApi` porque `CloudApi` é `expect class` e não dá para falsificar no `commonTest`. Sem servidor, banco, texto novo nem dependência.
- **24/11 · Criar `app_releases.android_prod` (true quando a versão chega a 100% na produção da Play; `android_live` segue = publicado na Alpha + aviso de versão) e adiar a #168 (registros do jogo para o banco da fábrica de jogos)** (#178; John no chat) — porquê: separar "na Alpha" de "na produção" no banco; a #168 pede integração externa que não vale agora. Regra: o Release marca `android_prod = true` (só a versão, `where version_code = N`) depois do `advance` 100%; migração `app_releases_android_prod` com backfill da 128.
- **22/11 · Bandeira de nacionalidade: lista fechada de 77 países, emoji do sistema, opcional e sugerida pela região do idioma do aparelho; o servidor ignora código inválido sem erro** (#124, 0.48.6; desenho do Tech Lead, ideia do John; texto da privacidade aprovado pelo John em 24/11) — porquê: lista fechada não abre texto livre (nada novo a moderar na 1.2 da Apple) e, com só membros da ONU mais os observadores, evita a discussão de território disputado; emoji não pesa no app nem pede imagem com licença; a região sai da etiqueta de idioma que o app já lê (#131), sem código de plataforma novo e nunca pelo IP; o gatilho que ignora em vez de falhar segue o `filter_profile_name`, porque um erro derrubaria o upsert da carreira inteira. O app só manda o campo quando o jogador escolheu, para o app antigo e o aparelho novo não apagarem a bandeira da nuvem. As personas do adversário virtual não ganharam nomes em espanhol nesta entrega (o pool fixo de 40 tem teste); por isso só há BR, PT, US e GB nelas. Ranking e evento por país ficam para depois (Game Designer: hoje quase todos os jogadores são do Brasil). Linha nova na política de privacidade (pt, en, es).
- **24/11 · Limites de partidas contra o adversário virtual removidos na fase de engajamento (`bot_max_per_day` 10 -> 100000, `bot_ranked_daily_limit` 3 -> 100000, `bot_ranked_total_limit` 10 -> 100000 em `app_config`)** — porquê: poucos jogadores online, e quem joga muito ficava sem adversário (a conta do John bateu o diário e quase o total). Os três entram porque `bot_max_per_day` também barra a ranqueada (`ranked_ok` depende de `casual_ok`); o SQL só compara com `<`, sem valor "ilimitado", então 100000 vale como sem limite e a lógica não mudou. Sem retroação no Elo já dado; o teto de adulteração da ranqueada contra bot (160 pontos por conta) deixa de existir, mas o delta por partida segue em 50% e no máximo 16. Seguem valendo os tetos de dobrões (500 por dia, 250 do bot), as regras de vitória plausível e a milha por partida. **Para voltar: `update app_config set value = '10' where key = 'bot_max_per_day'`, `'3'` para `bot_ranked_daily_limit` e `'10'` para `bot_ranked_total_limit`.** Ensaio em bloco que desfaz: conta com 10 ranqueadas no dia recebia `limit` e, com os novos valores, `ok`. Migração `bot_limits_engagement_phase`.
- **25/11 · Selo "Adversário virtual" só no resultado e no placar local da partida contra o bot, mais replay da mira da IA no resultado; o popup "Adversário encontrado" continua sem selo** (#139, 0.48.7; John 22/11 sobre o selo, PO 25/11: "classificação" = resultado + placar local, o bot nunca vai ao ranking do servidor) — porquê: descobrir depois que era bot tira confiança, e o replay mostra o jogo. Isso muda o "nunca rotulada" da #112 só nessas duas telas; a espera e o popup seguem como os do humano. O replay usa só os tiros já guardados (`Match.aiShotLog`), não é oferecido em partida abandonada, e o texto não afirma o que a IA "enxerga" (o teste `BotReplayTest` só prova que, com as mesmas marcas, a mira não depende da frota).
- **25/11 · Ranqueada contra o bot sem limites durante a fase de engajamento (opção C); volta a 10/3/10 quando a fase acabar** (#180; John no chat: "deixa sem limites conforme combinamos") — porquê: o banco já está assim (c3352ca, limites em 100000); o critério de volta continua o registrado antes.
- **25/11 · Links de convite da partida por turnos com amigo ficam hospedados no GitHub Pages do repo (site do `pages.yml`); #140 no topo da Fila como próximo lote** (#140; John no chat: "hospeda os links no githubpages") — porquê: sem camada nova na stack e sem custo; reaproveita o site já publicado.
- **25/11 · Partida por turnos (#140): a 1ª versão só tem o modo Clássico** (John no chat, decisão 1 do desenho do Tech Lead) — porquê: o Tático exigiria resolver as habilidades no servidor e cuidar para nenhuma delas disfarçar célula; fica para uma 2ª versão.
- **25/11 · Expiração da partida por turnos sem pg_cron: verificada ao abrir a partida (nas RPCs) e na rodada diária da esteira** (#140, decisão 2) — porquê: pg_cron seria extensão nova (camada) só para o aviso chegar na hora; o estado mostrado é sempre o certo, só o aviso de "expirou" pode atrasar até um dia. A mudança na skill `esteira` entra na entrega 3.
- **25/11 · Sem Play Install Referrer na partida por turnos** (#140, decisão 3) — porquê: seria biblioteca nova; quem instalou pelo link toca nele de novo ou digita o código. Reavaliar com a medição.
- **25/11 · Partida por turnos sem recompensa: sem dobrões, milhas, Elo, convite de amigo, diário ou semanal** (#140, decisão 4) — porquê: segue o "casual, sem pontos" de 22/11; expirar também não debita nada.
- **25/11 · Partidas por turnos apagadas 30 dias depois do fim (`async_retention_days`), com a política de privacidade atualizada quando o recurso for ligado** (#140, decisão 5) — porquê: retenção mínima para a lista de encerradas e para o suporte.
- **28/11 · #140 entrega 1 (0.48.9): banco em tabelas próprias, separadas de `online_matches`, e frota que nunca desce ao cliente durante a partida** (desenho do Tech Lead) — porquê: o app antigo lê `online_matches` direto e veria a partida por turnos como sala aberta; no online de hoje as frotas viajam entre os aparelhos ("mar vazado"). Quem entra atira primeiro (está online; quem criou pode não estar) e cada tiro renova o prazo de 72 h. Tudo atrás de `async_enabled = 'false'`; a migração `async_matches` só vai ao banco com o OK do John.
- **28/11 · Partida por turnos: desligar `async_enabled` não encerra partida em andamento** (#140, entrega 1; Tech Lead na revisão) — porquê: a flag barra criar, ver o convite e entrar; quem já está jogando termina a partida, em vez de ficar preso numa partida congelada.
- **28/11 · Partida por turnos que expira por prazo não tem vencedor** (#140, entrega 1; Tech Lead na revisão) — porquê: modalidade casual, sem pontos; fica registrado só o motivo `timeout` e quem deixou o prazo vencer (`timed_out_user`), e nada é creditado nem debitado.
- **28/11 · John aceitou as 4 escolhas do Dev na #140** (flag desligada bloqueia só criar, ver o convite e entrar; cada tiro renova as 72 h; expiração sem vencedor; `async_min_version` = 0.49.0) — porquê: seguem o desenho do Tech Lead e o "casual, sem pontos"; registradas como decisão do produto, não só do Dev.
- **28/11 · Fim da fase de engajamento = fim da temporada 2026-primavera: os limites do bot voltam a 10/3/10** (`bot_max_per_day` 10, `bot_ranked_daily_limit` 3, `bot_ranked_total_limit` 10) em 01/12 00:00 UTC, por tarefa agendada — porquê: sem limite, o prêmio da temporada poderia ser decidido por volume de partidas contra o bot.
- **28/11 · #181 (só humanos) adiada; feedback b3fa3e81 recusado** — porquê: levar a #139 (selo do adversário virtual e replay) à produção e reavaliar com 3 ou mais relatos em 2 semanas; o bot no feedback é comportamento previsto.
- **28/11 · #140 entrega 2 (0.49.0): hospedagem dos links dividida entre dois sites do GitHub Pages** (desenho do Tech Lead, complemento do registro de 25/11) — porquê: o `site/` do `pages.yml` responde em `johncoelho.github.io/naval-battle/` e guarda a página `j/` (versionada com o app), mas o Android (`assetlinks.json`) e a Apple (`apple-app-site-association`) só leem `/.well-known/` na raiz do domínio, servida pelo repo de usuário `johncoelho/johncoelho.github.io`. Lá ficam só `.nojekyll` e os dois arquivos de verificação; sem domínio próprio, sem custo, sem camada nova. Nunca pôr CNAME em nenhum dos dois repos sem migrar os links (o 301 quebra a verificação).
- **28/11 · #140 entrega 2: o app pergunta a liberação por uma RPC própria (`async_status`), sem gravar nada** — porquê: a flag `'test'` depende de `is_qa_account`, que só o servidor sabe; sem a função (migração não aplicada) ou com a flag desligada o app esconde botão, lista e selo, então nada aparece pela metade. Alternativa descartada: sondar com `async_create` de frota vazia (funciona, mas usa a RPC errada para a pergunta).
- **28/11 · #140 entrega 2: código do link guardado só na memória até o login** (o desenho previa o `Prefs`) — porquê: o caminho comum (entrar ou criar conta com o app aberto) já volta ao desafio; se o app fechar no meio, a página do link já diz para tocar nele de novo. Evita chave nova no aparelho só para isso.
- **28/11 · #140 entrega 2: a batalha por turnos relê a partida inteira a cada tiro e a cada 10 s enquanto a vez é do outro** — porquê: são no máximo 200 tiros; reler tudo é mais simples e sempre certo (o servidor decide), e não mexe no `Match` de tempo real. O posicionamento reaproveita a tela de sempre, com o `Match` só como prancheta.
- **29/11 · #140 entrega 3 (0.49.1): avisos da partida por turnos pela fila de push de sempre, com `user_id` e `min_version` na mesma linha** — porquê: o desenho pedia que um aparelho antigo da mesma conta não recebesse aviso que não sabe abrir, e a Edge só filtrava versão no aviso sem destinatário. Em vez de camada nova, a Edge `push` ganhou um caminho para linha com conta e versão (`push_user_tokens`, mesma regra do segmentado da #117); com a Edge antiga o aviso vai a todos os aparelhos da conta (degrada sem quebrar). `async_min_version` sobe para 0.49.1, a versão que abre o aviso.
- **29/11 · #140 entrega 3: "aceitou seu desafio" não gasta o teto de 30 min** — porquê: quem entra atira primeiro; se o primeiro tiro errar logo depois, o "sua vez" seria engolido pelo teto e quem criou não saberia que é a vez dele (ASYNC-05 pede os dois avisos). O teto vale só para "sua vez"; fim da partida e expiração também ignoram o teto.
- **29/11 · #140 entrega 3: aviso de "prazo acabando" (24 h antes) só pela rodada diária da esteira, uma vez por prazo** — porquê: sem pg_cron (decisão de 25/11) não há quem dispare na hora; com a rodada diária, todo prazo passa por uma rodada dentro das 24 h finais. A hora do último aviso (`host_push_at`/`guest_push_at`) marca que o lembrete daquele prazo já saiu, sem coluna nova. `async_expire_due()` e `purge_async()` entraram no passo 0 da skill `esteira`.
- **29/11 · #140 entrega 3: tocar no aviso da partida por turnos não tira o jogador do posicionamento nem da batalha por turnos** — porquê: no posicionamento a frota montada se perderia; na batalha a tela já se atualiza sozinha. Nos dois casos a lista é relida em segundo plano; nas demais telas o toque leva à lista.
- **29/11 · Replay da mira da IA logo abaixo da carta da batalha, não no fim da coluna** (#139, 0.49.2) — porquê: o QA da 0.48.8 não o achou porque era o último bloco, depois de ranking, milhas e carreira; o código já gravava os tiros. Partida rápida e revanche usam uma fábrica só (`BotReplay.newBotMatch`) para o teste cobrir a mesma rota do app.
- **29/11 · #140: Universal Link do convite no iPhone (0.49.3) com o perfil gerado pela assinatura automática** — porquê: com a capacidade Associated Domains ligada no App ID, o perfil de distribuição que o `xcodebuild -allowProvisioningUpdates` gera na hora já a inclui (não há perfil fixo em segredo); o `REQUIRED_ENTITLEMENTS` passa a exigir a entitlement para nada ir à Apple sem ela.
- **30/11 · #185: avisos de push (`push_outbox`) apagados aos 30 dias por `purge_push_outbox()` na rodada diária, com ou sem `sent_at`** — porquê: a política de privacidade passou a prometer 30 dias para os avisos enviados (token segue enquanto a conta existir); a linha que nunca foi enviada (a chamada da Edge falhou no `queue_push`, sem retry) também sai, senão ficaria para sempre. Sem índice em `created_at`: tabela pequena, delete diário varre tudo. Ninguém lê a tabela pelo cliente, então não há impacto no app.
- **30/11 · #186: contadores anônimos da abertura e da boas-vindas na `funnel_counters` da #137, com RPC aberto a anon** — porquê: a Play contou 78 primeiras aberturas e só 44 perfis nasceram nas semanas de pico; sem login não havia como separar convidado de quem desistiu. Contador diário sem `user_id`, aparelho, hora ou texto (o mesmo modelo, sem tabela nova); a chave pública é contida pelo vocabulário fechado e pelo teto diário (`funnel_open_daily_cap`). Conta de teste não infla: o Test Lab não envia e, no 1º login de conta de teste/interna, o servidor move para `interno` o que a instalação já tinha contado (backlog sem identificador, só `evento/origem@dia`). Instalação antiga não envia (a 1ª abertura dela já passou). Linha "Contadores de uso" da política aprovada pelo John em 30/11 ("sim para a 186").
- **30/11 · #126: texto final das fichas EN/ES versionado em `assets/store/listing-en-US.txt` e `listing-es-419.txt`** — porquê: o John aprovou o texto de `docs/rascunhos/fichas-americas.md` ("sim para a 126"); o rascunho segue fora do repositório com as notas internas, e o arquivo versionado leva só o texto da loja, no formato da ficha pt-BR. Envio nos consoles e capturas continuam com Release e QA.
- **30/11 · Chave `.p8` da API da Apple ignorada pelo git (`*.p8`)** — porquê: a chave fica em `assets/store/appleStore/` no checkout do John e nunca pode ir ao repositório; o `.gitignore` impede o `git add` acidental.
- **30/11 · #183: o texto do modo Tático cita "2x Tiro" (o rótulo do botão da barra) em vez de "barragem dupla"** — porquê: o jogador via um nome na tela de modos e outro na barra de habilidades; PT e ES usam "2x Tiro" e EN "2x Shot", iguais a `ABILITY_DOUBLE`. O aviso `ABILITY_DOUBLE_FULL` ("Barragem dupla") fica como está.
- **01/12 · #188: Carta da batalha do resultado com um tabuleiro por frota; lado a lado com célula >= 16 dp (vão de 12 dp), senão empilhado; a frota de quem está no aparelho primeiro** — porquê: o `overlay` desenhava as duas frotas no mesmo mapa e o navio de uma cobria os acertos da outra, sem dar para saber de quem era cada navio nem qual célula foi atingida. 16 dp é a menor célula legível: 360 dp de tela empilha, 393/411 dp já fica lado a lado e a carta cabe perto da Revanche (captura da Play). A largura vem da seção (`BoxWithConstraints`), não da tela. O `overlay` do `BoardView` saiu por não ter outro chamador. John aprovou a opção "cada frota no próprio tabuleiro" em 01/12.
- **03/12 · #191: linhas do cartão Carreira em `FlowRow` com 12 dp reservados (`CareerLine`): lado a lado quando cabem, senão o segundo texto desce inteiro** — porquê: a `Row` com `SpaceBetween` sem peso colava os textos em PT e ES; empilhar sempre gastaria uma linha onde sobra espaço, e dar peso a um dos lados quebraria a patente no meio da palavra em tela estreita. Sem biblioteca de teste de interface (seria camada nova), a regressão é travada no fonte e o visual no IA-09.
- **04/12 · #170: opção "Música na batalha" nos Ajustes, padrão Combate, alternativa Tema do menu no volume do combate e sem variante intensa; preferência só no aparelho (`music_battle`, fica ao sair da conta)** — porquê: um jogador pediu a música do menu na partida (feedback aprovado pelo John em 24/11); a trilha de combate da 0.42.0 continua o padrão para não mudar a decisão de um combate contido, e o tema entra mais baixo para os tiros e alarmes ficarem à frente. A escolha de faixa saiu do `App.kt` para a função pura `musicFor`, coberta por teste.
- **04/12 · Decisões do John no chat ("segue as recomendações"), registradas pelo Dev da #192:** (1) as capturas de iPhone EN/ES da App Store saem de um modo novo do CI, com autorização para mexer em `.github/workflows` só para criar esse modo; (2) o texto de Novidades proposto foi aprovado; (3) a ficha em português (#151) fica fora deste envio — porquê: o time não tem iPhone e a ficha en-US/es-MX (#126) precisa de capturas no idioma; o envio à Apple segue como etapa separada do Release, só com OK do John.
- **04/12 · #192: capturas EN/ES no modo `capturas-loja` do `ios-qa.yml`, como convidado e sem conta; tela 4 = relatório de 2 jogadores no mesmo aparelho (Clássico), não a revanche contra o adversário virtual** — porquê: o repositório é público (log e artefato visíveis), então o modo não usa conta nem segredo; contra a IA sem conta o relatório não tem carta nem revanche, e a revanche só existe em rede ou contra o bot (que exige conta e grava em produção). O PO escolheu a opção A do desenho do Tech Lead (carta com as duas frotas e "Nova partida", um simulador, sem banco). Para não sujar os contadores anônimos da #186, o workflow semeia as etapas do funil antes da 1ª abertura e prova no plist, depois do teste, que nada saiu. A grade é Canvas sem acessibilidade: o teste se calibra pelos avisos dos tiros em vez de pixel fixo. Grupo de concorrência próprio para não cancelar um ensaio de revisão em andamento.
- **04/12 · #195: a dica das habilidades sai da rolagem; no celular vai abaixo da faixa inteira, na largura toda, e a reserva sobe para 360 dp só no celular** — porquê: como último item da coluna rolável, em meia largura ela passava de 2 linhas com 1 reservada e saía cortada no iPhone, sem nada indicar a rolagem. Só aumentar a reserva dependeria de acertar a métrica da fonte em cada tela e idioma e custaria mais alvo; na largura toda ela cabe em 1 ou 2 linhas e, fora da rolagem, fica inteira mesmo quando a lista precisa rolar. Tablet e dobrável ficam em 340 dp para não encolher o alvo (BIG-11). Na revisão, o Tech Lead apontou que a dica fixa é medida antes da faixa e, em tela baixa ou fonte grande, zerava habilidades e frota: nesses casos (faixa menos 32 dp × fonte abaixo de 70 dp) ela volta para o fim da lista que rola, porque usar uma habilidade vale mais que a legenda fixa.
- **05/12 · #198: o topo da batalha cede à esquerda e nunca quebra à direita; o piso do alvo tático cede com fonte grande; o Confirmar do posicionamento fica fixo no rodapé** — porquê: em 360x640 dp com fonte 2x o "TURNO 01" quebrava por letra, as habilidades sumiam (o piso de 250 dp do alvo zerava a faixa) e o Confirmar saía da tela. Reduzir o tabuleiro do posicionamento no celular mudaria telas que hoje cabem; rolar só a parte de cima e fixar os botões resolve sem tocar no tamanho quando há folga. O tabuleiro de arrastar fica dentro da rolagem: o gesto dele consome o arrasto, e a rolagem só existe quando a tela não comporta o conteúdo.
