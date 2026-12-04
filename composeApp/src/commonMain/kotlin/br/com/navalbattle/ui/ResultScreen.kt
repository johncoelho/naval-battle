package br.com.navalbattle.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import br.com.navalbattle.AppState
import br.com.navalbattle.OnlineAwardUi
import br.com.navalbattle.data.LinkState
import br.com.navalbattle.design.Naval
import br.com.navalbattle.game.DailyBattle
import br.com.navalbattle.game.ReportContext
import br.com.navalbattle.i18n.K
import br.com.navalbattle.i18n.t
import br.com.navalbattle.design.NavalType
import br.com.navalbattle.design.drawMedal
import br.com.navalbattle.design.drawShip
import br.com.navalbattle.game.BotReplay
import kotlinx.coroutines.delay
import br.com.navalbattle.game.AdPlace
import br.com.navalbattle.game.Award
import br.com.navalbattle.game.Match
import br.com.navalbattle.game.Medal
import br.com.navalbattle.game.Opponent
import br.com.navalbattle.game.Profile
import br.com.navalbattle.game.Rank
import br.com.navalbattle.game.isNetwork
import br.com.navalbattle.game.ShipClass
import br.com.navalbattle.game.Side

@Composable
fun ResultScreen(state: AppState, match: Match) {
    // em partida de rede o convidado joga do lado ENEMY do modelo: vitória, acerto e
    // frota restante são sempre do lado deste aparelho (mySide), nunca do PLAYER fixo —
    // senão o convidado reportava à ranqueada a vitória e os números do anfitrião
    val me = match.mySide
    val victory = match.winner == me
    val online = match.opponent == Opponent.ONLINE
    // mesmo aparelho ou rede local: os dois comandantes pelo nome, sem carreira.
    // Online tem o relatório completo, do ponto de vista de quem está neste aparelho
    val local = match.opponent == Opponent.LOCAL || match.opponent == Opponent.LAN
    val winnerSide = match.winner ?: Side.PLAYER

    // carreira (XP, medalhas, créditos) conta contra a IA e, desde a 0.14.0, online
    // também — com o limite diário por adversário (anti-farm). No local os dois usam
    // o mesmo perfil, então não conta. Fica num efeito para creditar uma única vez
    var award by remember(match) { mutableStateOf<Award?>(null) }
    var rewardCapped by remember(match) { mutableStateOf(false) }
    // vitória sem combate (#6): conta no histórico, mas não paga carreira nem desafio
    val noCombat = online && match.wonWithoutCombat(me)
    // adversario virtual (#105): relatorio como o da online, so XP na carreira, sem desafio, conquista nem milha
    val bot = match.bot != null
    // referência desta vitória para o "dobrar dobrões" (#29), fotografada antes de a sala fechar
    val adRef = remember(match) { state.adWinRef(match) }
    // Batalha do Dia (#138): placar do dia para o menu e o compartilhamento. Não paga nada (#169): sem registerMatch
    // (XP, patente, estatísticas), então também sem conquistas, relatório de carreira e pedido de avaliação (dependem
    // do award), e sem desafio do dia
    val daily = state.dailyBattleMatch === match
    val career = DailyBattle.countsForCareer(daily)
    LaunchedEffect(match) {
        state.clearReviewCandidate()
        if (daily) state.noteDailyBattleFinished(match)
        state.clearAdNotice(AdPlace.WIN)
        state.resetOnlineAward()
        // fim da 1a partida: funil e gancho (#135, #137), ANTES de a partida entrar na carreira (registerMatch abaixo)
        if (bot || online) {
            state.onMatchResult(match, state.profile.matches, bot, online, victory, match.forfeitedBySelf)
        }
        // contadores anonimos da abertura (#186): 1a partida do convidado e reenvio do que ficou pendente sem rede
        state.onOpenFunnelMatchEnd(match.opponent)
        // números que o servidor confere para pagar a partida online (contra a IA não há dobrões)
        var onlineArgs: IntArray? = null
        if (match.opponent == Opponent.AI) {
            // Batalha do Dia (#169): não entra na carreira; o placar já foi gravado acima
            if (career) award = state.profile.registerMatch(
                victory = victory,
                shotsFired = match.playerShots,
                hitsLanded = match.playerHits,
                shipsSunk = ShipClass.fleet.size - match.enemyBoard.remainingShips().size,
                turns = match.turnCount
            )
            // contra o bot o servidor fecha a partida (na ranqueada decide os pontos) e paga dobrões e milha como na
            // online (#112): numeros -> relato -> dobrões -> milha, tudo no AppState
            if (bot) {
                state.reportBotResult(
                    victory, match.playerShots, match.playerHits,
                    ShipClass.fleet.size - match.enemyBoard.remainingShips().size, match.turnCount
                )
            }
            // com conta conectada a carreira sobe sozinha depois de cada partida
        } else if (online) {
            // sem combate nem gasta uma das 3 partidas recompensadas contra o adversário
            if (!match.forfeitedBySelf && !noCombat) {
                if (state.claimOnlineReward()) {
                    award = state.profile.registerMatch(
                        victory = victory,
                        shotsFired = match.shotsOf(me),
                        hitsLanded = match.hitsOf(me),
                        shipsSunk = match.sunkBy(me),
                        turns = match.turnCount
                    )
                    onlineArgs = intArrayOf(match.shotsOf(me), match.hitsOf(me), match.sunkBy(me), match.turnCount)
                } else {
                    rewardCapped = true
                }
            }
            // ranqueada fecha o resultado no servidor (casual não mexe em nada lá).
            // Quem perdeu por ter ficado 60s em segundo plano agora TAMBÉM relata:
            // abandono é derrota cheia (acerto 0, sem alívio), não mais "partida que
            // não contou" — senão sair no meio virava saída grátis para não perder
            // ponto. Recompensa de carreira, essa sim, quem abandonou não leva
            if (match.forfeitedBySelf) {
                state.reportRankedResult(victory = false, accuracy = 0, shipsLeft = 0)
            } else {
                state.reportRankedResult(victory, match.accuracyOf(me), match.board(me).remainingShips().size)
            }
            // dobrões da partida: o servidor confere e paga (na ranqueada, só depois do relato acima,
            // porque ele usa o vencedor que ele mesmo registrou)
            onlineArgs?.let { state.awardOnlineDobroes(it[0], it[1], it[2], it[3], victory) }
            // milhas da vitória: depois do relato, porque na ranqueada o servidor só
            // paga a quem ele mesmo registrou como vencedor
            // (o servidor também barra a milha sem tiro, para o app antigo)
            if (victory && !match.forfeitedBySelf && !noCombat) state.awardWinMiles()
        }
        // avaliação na Play (#45): vitória já contada na carreira; o pedido sai ao voltar ao menu
        if (victory) award?.let { state.noteReviewCandidate(rankedUp = it.rankUp != null) }
        // derrota numa partida que conta zera a sequencia de vitorias do pedido (#136)
        else if (award != null || bot || online) state.noteReviewDefeat()
        // conquistas do Play Games (#48): só partida que valeu carreira (a mesma regra do registerMatch)
        award?.let { a ->
            state.reportMatchAchievements(
                victory = victory,
                online = online || bot,
                shipsLost = ShipClass.fleet.size - match.board(me).remainingShips().size,
                shipsSunk = a.shipsSunk,
                rankUp = a.rankUp
            )
        }
        // desafio do dia: conta contra a IA e online, como a carreira (nunca quem abandonou nem a Batalha do Dia, #169)
        if (career && (match.opponent == Opponent.AI || online) && !match.forfeitedBySelf && !noCombat) state.recordDailyMatch(match)
        // anúncio premiado (#29): só lê o servidor; o botão aparece se ele liberar
        if (victory && (online || bot) && state.onlineAwardAmount > 0) state.loadAds()
    }

    Column(
        Modifier
            .fillMaxSize()
            .navalSafeArea()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        PracticeBanner(state, match)
        ScreenTopBar(t(K.RESULT_TITLE), match.mode.label.uppercase())
        Gap(16)

        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                if (local) match.sideName(winnerSide).uppercase()
                else if (victory) t(K.RESULT_VICTORY).uppercase() else t(K.RESULT_DEFEAT).uppercase(),
                style = NavalType.display,
                color = if (local) commanderColor(winnerSide)
                else if (victory) Naval.amberStrong else Naval.danger
            )
            Gap(4)
            HudLabel(
                when {
                    local -> t(K.RESULT_WON_BATTLE)
                    victory -> t(K.CALL_VICTORY)
                    else -> t(K.CALL_DEFEAT_SUB)
                },
                Naval.inkSoft
            )
            // selo discreto (#139): so contra o bot, so no resultado; o popup "Adversario encontrado" nao ganha
            if (BotReplay.showBadge(match)) {
                Gap(8)
                BotBadge()
            }

            resultSections(local, online || bot, replay = BotReplay.offered(match)).forEach { section ->
                when (section) {
                    ResultSection.HEADLINE -> Unit
                    ResultSection.COMPARISON -> {
                        Gap(22)
                        Comparison(match)
                    }
                    ResultSection.CHART -> {
                        Gap(20)
                        BattleChart(state, match)
                    }
                    ResultSection.LOCAL_STATS -> {
                        Gap(16)
                        listOf(Side.PLAYER, Side.ENEMY).forEach { side ->
                            HudLabel(match.sideName(side).uppercase(), commanderColor(side))
                            StatRow(
                                t(K.RESULT_SHOTS_HITS),
                                "${match.shotsOf(side)} / ${match.hitsOf(side)} · ${match.accuracyOf(side)}%"
                            )
                            StatRow(
                                t(K.RESULT_SHIPS_LEFT),
                                "${match.board(side).remainingShips().size} / ${ShipClass.fleet.size}"
                            )
                            Gap(8)
                    }
                    StatRow(t(K.TURNS), match.turnCount.toString())
                    }
                    ResultSection.RANKING -> {
                        Gap(22)
                        if (state.onlineMatchRanked || state.botSession?.ranked == true) {
                            RankingBlock(state, match)
                        } else {
                            HudLabel(t(K.RESULT_CASUAL_NOTE), Naval.muted)
                    }
                    }
                    ResultSection.MILES -> {
                        // milhas náuticas: o custo da partida e, na vitória, o que entrou
                        Gap(16)
                        val gained = state.milesGained
                        if (gained != null && gained > 0) {
                            MilesLabel(t(K.MILES_GAINED, gained), color = Naval.amberStrong, style = NavalType.mono, iconSize = 18.dp)
                        } else if (state.walkoverMileRefunded) {
                            // vitória por ausência (#85): a milha gasta para entrar volta a quem ficou
                            MilesLabel(t(K.WO_REFUND), color = Naval.amberStrong)
                        } else {
                            MilesLabel(t(K.MILES_SPENT), color = Naval.muted)
                    }

                    if (match.endedByWalkover) {
                        // vitória por ausência (#85): texto próprio nos dois lados
                        Gap(16)
                        HudLabel(
                            if (victory) t(K.WO_WON) else "${t(K.WO_LOST)} · ${t(K.WO_LOST_SUB)}",
                            if (victory) Naval.muted else Naval.danger
                        )
                    } else if (noCombat) {
                        Gap(16)
                        HudLabel(t(K.RESULT_NO_COMBAT), Naval.muted)
                    }
                    if (rewardCapped) {
                        Gap(16)
                        HudLabel(t(K.RESULT_NO_REWARD_TODAY, Profile.ONLINE_REWARDS_PER_OPPONENT), Naval.muted)
                    }
                    }
                    ResultSection.SOLO_STATS -> {
                        Gap(20)
                        StatRow(t(K.RESULT_SHOTS_FIRED), match.playerShots.toString())
                        StatRow(t(K.RESULT_HITS), match.playerHits.toString())
                        StatRow(t(K.ACCURACY), "${match.accuracy}%")
                        StatRow(t(K.TURNS), match.turnCount.toString())
                    }
                    ResultSection.REPLAY -> {
                        // replay da mira do adversario virtual (#139): so partida terminada contra o bot, nunca abandono
                        Gap(22)
                        BotReplayPanel(state, match)
                    }
                    ResultSection.CAREER -> award?.let { a -> CareerReport(state, match, a) }
                }
            }
            Gap(16)
        }

        Gap(12)
        if (match.opponent.isNetwork() || bot) {
            // contra o adversario virtual a jornada e a da partida online (#112): revanche e "voltar ao convés" iguais
            if (state.firstMatchHookFor === match) FirstMatchHookCard(state, match, victory) else RematchSection(state, match)
        } else if (daily) {
            // um mar por dia: no lugar de "Nova partida", o placar para compartilhar e a sequência de tiros em emoji
            // (#138: a mesma do texto compartilhado; sem coordenada, grade posicional nem dado pessoal)
            state.dailyBattleRecord?.let { r ->
                HudLabel(t(K.DAILY_BATTLE, DailyBattle.number(r.day)).uppercase(), Naval.amberStrong)
                DailyBattle.emojiLines(r)?.let { lines ->
                    Gap(8)
                    Text(lines, style = NavalType.body, color = Naval.ink, textAlign = TextAlign.Center)
                }
            }
            Gap(8)
            PrimaryButton(t(K.DAILY_BATTLE_SHARE)) { state.shareDailyBattle() }
        } else {
            PrimaryButton(t(K.RESULT_NEW_MATCH)) { state.newMatch(match.opponent) }
        }
        // anúncio premiado opcional (#29): secundário, abaixo da ação principal, nunca prende o resto
        val credits = if (online || bot) state.onlineAwardAmount else 0  // contra a IA são zero: não há o que dobrar
        if (state.adWinShows(match, credits, adRef)) {
            Gap(8)
            AdButton(state, AdPlace.WIN, t(K.AD_DOUBLE_WIN), t(K.AD_WATCH_PLUS, state.adWinAmount(credits))) {
                state.watchAd(AdPlace.WIN, adRef, credits)
            }
        }
        state.adNotice(AdPlace.WIN)?.let {
            Gap(6)
            HudLabel(it, Naval.amberStrong)
        }
        if ((online || bot) && state.canActOnOpponent) {
            Gap(8)
            SecondaryButton(t(K.SAFETY_ACTIONS)) { state.openOpponentActions(ReportContext.RESULT) }
        }
        Gap(8)
        SecondaryButton(t(K.BACK_TO_DECK)) { state.quitToMenu() }
    }
}

/**
 * A parte de carreira do relatório — apuração do XP, condecorações, patente e a
 * frota de volta ao porto. Igual contra a IA e online: sempre do lado deste
 * aparelho ([Match.mySide]).
 */
@Composable
private fun CareerReport(state: AppState, match: Match, a: Award) {
    val afloat = match.board(match.mySide).remainingShips().size

    Gap(26)
    // dobrões: contra a IA não há (treino); online vem do servidor, que confere a partida
    val creditsText: String? = when (state.onlineAward) {
        OnlineAwardUi.CHECKING -> t(K.RESULT_CREDITS_CHECKING)
        OnlineAwardUi.PAID -> "+${state.onlineAwardAmount}"
        OnlineAwardUi.RETRY -> "—"
        // limite por adversário ou teto do dia: sem "+0" mudo, o aviso explica logo abaixo
        OnlineAwardUi.LIMIT, OnlineAwardUi.CAPPED, OnlineAwardUi.NONE -> null
    }
    ScoreTally(a, creditsText, coin = state.onlineAward == OnlineAwardUi.PAID)
    if (match.opponent == Opponent.AI && match.bot == null) {
        Gap(8)
        HudLabel(t(K.RESULT_AI_TRAINING), Naval.muted)
    } else if (state.onlineAward == OnlineAwardUi.RETRY) {
        Gap(8)
        HudLabel(t(K.RESULT_CREDITS_RETRY), Naval.muted)
    } else if (state.onlineAward == OnlineAwardUi.LIMIT) {
        Gap(8)
        HudLabel(t(K.RESULT_NO_REWARD_TODAY, Profile.ONLINE_REWARDS_PER_OPPONENT), Naval.muted)
    } else if (state.onlineAward == OnlineAwardUi.CAPPED) {
        Gap(8)
        HudLabel(t(K.RESULT_DAILY_CAP), Naval.muted)
    }

    Gap(26)
    MedalCase(
        Medal.earnedIn(
            award = a,
            ownShipsLeft = afloat,
            fleetSize = ShipClass.fleet.size,
            matchesBefore = state.profile.matches - 1,
            streakAfter = state.profile.streak
        )
    )

    Gap(26)
    CareerPanel(state, a)

    Gap(26)
    FleetRoll(match, state, afloat)
    Gap(8)
    HudLabel(t(K.RESULT_CREDITS_HINT), Naval.muted)
}

/**
 * Os dois comandantes lado a lado, número contra número — este aparelho sempre à
 * esquerda. O melhor valor de cada linha acende na cor de quem o fez.
 */
@Composable
private fun Comparison(match: Match) {
    val me = match.mySide
    val them = me.other()
    SectionHead(t(K.RESULT_COMPARE))
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Spacer(Modifier.weight(1.4f))
        Text(
            match.sideName(me).uppercase(),
            style = NavalType.monoSmall,
            color = commanderColor(me),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Text(
            match.sideName(them).uppercase(),
            style = NavalType.monoSmall,
            color = commanderColor(them),
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
    // placar da partida (#139): o selo acompanha o nome do bot, alinhado a coluna dele
    if (BotReplay.showBadge(match)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
            Spacer(Modifier.weight(2.4f))
            Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { BotBadge() }
        }
    }
    CompareRow(t(K.RESULT_SHOTS_FIRED), match.shotsOf(me), match.shotsOf(them), higherIsBetter = null)
    CompareRow(t(K.RESULT_HITS), match.hitsOf(me), match.hitsOf(them))
    CompareRow(t(K.ACCURACY), match.accuracyOf(me), match.accuracyOf(them), suffix = "%")
    CompareRow(
        t(K.RESULT_SHIPS_LEFT),
        match.board(me).remainingShips().size,
        match.board(them).remainingShips().size
    )
    CompareRow(t(K.RESULT_TALLY_SUNK), match.sunkBy(me), match.sunkBy(them))
    Box(Modifier.fillMaxWidth().height(1.dp).background(Naval.lineSoft))
    StatRow(t(K.TURNS), match.turnCount.toString())
}

/** [higherIsBetter] nulo: linha neutra (mais tiros não é melhor nem pior por si só). */
@Composable
private fun CompareRow(label: String, mine: Int, theirs: Int, suffix: String = "", higherIsBetter: Boolean? = true) {
    Box(Modifier.fillMaxWidth().height(1.dp).background(Naval.lineSoft))
    val iLead = higherIsBetter != null && mine > theirs
    val theyLead = higherIsBetter != null && theirs > mine
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        HudLabel(label, Naval.muted, Modifier.weight(1.4f))
        Text(
            "$mine$suffix",
            style = NavalType.mono,
            color = if (iLead) Naval.greenBright else Naval.ink,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
        Text(
            "$theirs$suffix",
            style = NavalType.mono,
            color = if (theyLead) Naval.danger else Naval.ink,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}

/**
 * Bloco de ranking da ranqueada: quantos pontos a partida deu e de onde eles
 * vieram (base Elo pela força do adversário + bônus de desempenho ou alívio),
 * pontos e posição da temporada antes → depois, e o retrospecto da temporada.
 * O "depois" vem sempre do servidor, que decide o vencedor; o "antes" da posição
 * foi lido ao conectar (ver [AppState.rankBefore]).
 */
@Composable
private fun RankingBlock(state: AppState, match: Match) {
    val outcome = state.rankedOutcome
    val seasonLabel = state.currentSeason?.let { t(seasonNameKey(it.seasonKey.substringAfterLast('-'))) }
        ?: outcome?.seasonName.orEmpty()
    SectionHead(t(K.RESULT_RANKING), if (seasonLabel.isBlank()) null else t(K.RESULT_RANKING_SEASON, seasonLabel))

    when {
        state.rankedReport == AppState.RankedReport.PENDING || state.rankedReport == AppState.RankedReport.IDLE ->
            HudLabel(t(K.RESULT_RANKING_PENDING), Naval.muted)

        outcome == null ->
            HudLabel(t(K.RESULT_RANKING_FAILED), Naval.danger)

        else -> {
            if (match.forfeitedBySelf) {
                HudLabel(t(K.RESULT_RANKING_ABANDON), Naval.danger)
                Gap(8)
            }
            // relato novo: o servidor diz em `accepted`; o total diferente de zero também
            // prova (o relato repetido volta accepted=false) e cobre uma leitura de booleano
            // que falhe em alguma plataforma
            // o relato repetido devolve os pontos já gravados na sala (desde a #85), então quem
            // perdeu por ausência e voltou depois também vê o que perdeu (pontos != 0)
            val fresh = outcome.accepted || outcome.pointsDelta != 0
            if (!fresh && match.endedByWalkover) {
                // WO sem pontos: o limite de 1 WO pontuado por dia contra o mesmo adversário (ou conta de teste)
                HudLabel(t(K.RESULT_RANKING_WO_LIMIT), Naval.muted)
                Gap(8)
            } else if (!fresh) {
                HudLabel(t(K.RESULT_RANKING_REPEAT), Naval.muted)
                Gap(8)
            } else if (outcome.pointsDelta == 0 && outcome.basePoints == 0) {
                // anti-farm do servidor: passou do limite de ranqueadas do dia contra
                // este adversário — a partida conta para a carreira, não para o placar
                HudLabel(t(K.RESULT_RANKING_PAIR_LIMIT), Naval.muted)
                Gap(8)
            } else {
                // soma zero desde a 0.30.0: o total é a base Elo. O bônus só aparece em
                // relato antigo que ainda veio com ele
                val won = outcome.pointsDelta > 0
                SignedRow(t(K.RESULT_RANKING_BASE), outcome.basePoints, first = true)
                if (outcome.bonusPoints != 0) {
                    SignedRow(t(if (won) K.RESULT_RANKING_BONUS else K.RESULT_RANKING_MERCY), outcome.bonusPoints)
                }
            }

            Gap(10)
            val positive = outcome.pointsDelta >= 0
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Naval.surface2)
                    .border(1.dp, if (positive) Naval.amber else Naval.line)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudLabel(t(K.RESULT_RANKING_DELTA), if (positive) Naval.amberStrong else Naval.muted)
                Text(
                    signed(outcome.pointsDelta),
                    style = NavalType.display,
                    color = if (positive) Naval.amberStrong else Naval.danger
                )
            }

            Gap(10)
            val pointsBefore = if (fresh) outcome.seasonPoints - outcome.pointsDelta
            else state.rankBefore?.rating ?: outcome.seasonPoints
            StatRow(t(K.RESULT_RANKING_POINTS), "$pointsBefore → ${outcome.seasonPoints}")

            val before = state.rankBefore?.position
            val after = outcome.seasonPosition.toLong()
            StatRow(
                t(K.RESULT_RANKING_POSITION),
                "${before?.let { t(K.LEADERBOARD_POSITION, it) } ?: "—"} → ${t(K.LEADERBOARD_POSITION, after)}"
            )
            if (before != null && after in 1 until before) {
                HudLabel(t(K.RESULT_RANKING_UP, before - after), Naval.greenBright)
                Gap(4)
            }
            StatRow(t(K.RESULT_RANKING_RECORD), "${outcome.seasonMatches} · ${outcome.seasonWins}")
        }
    }
    Gap(10)
    SecondaryButton(t(K.RESULT_RANKING_VIEW)) { state.openLeaderboardFromResult() }
}

/** Linha da composição dos pontos — sinal explícito, verde soma, vermelho tira. */
@Composable
private fun SignedRow(label: String, value: Int, first: Boolean = false) {
    if (!first) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Naval.lineSoft))
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label.uppercase(), style = NavalType.monoSmall, color = Naval.inkSoft, modifier = Modifier.weight(1f))
        Text(
            if (value == 0) "—" else signed(value),
            style = NavalType.button,
            color = when {
                value > 0 -> Naval.greenBright
                value < 0 -> Naval.danger
                else -> Naval.muted
            }
        )
    }
}

private fun signed(value: Int): String = if (value > 0) "+$value" else value.toString()

/**
 * Revanche em rede: reaproveita a mesma ligação em vez de criar uma partida do zero —
 * os dois lados precisam tocar no botão antes de a partida recomeçar, senão um dos
 * dois ficaria parado numa tela de posicionamento vazia esperando o outro.
 */
@Composable
internal fun RematchSection(
    state: AppState,
    match: Match,
    label: K = K.RESULT_REMATCH,
    primary: Boolean = true,
    onTap: () -> Unit = {}
) {
    // cada transporte guarda o próprio estado de ligação (linkState pra LAN,
    // onlineLinkState pra internet) — usar sempre linkState fazia toda partida
    // online cair aqui achando que a ligação tinha caído, mesmo conectada
    val connected = if (match.bot != null) !state.opponentQuit else when (match.opponent) {
        Opponent.LAN -> state.linkState == LinkState.CONNECTED
        Opponent.ONLINE -> state.onlineLinkState == LinkState.CONNECTED
        else -> false
    }
    when {
        !connected ->
            HudLabel(t(if (state.opponentQuit) K.RESULT_OPPONENT_QUIT else K.RESULT_REMATCH_LOST_LINK), Naval.danger)

        state.rematchRequestedByMe ->
            if (primary) PrimaryButton(t(K.RESULT_REMATCH_WAITING), enabled = false) {}
            else SecondaryButton(t(K.RESULT_REMATCH_WAITING), enabled = false) {}

        else -> {
            if (state.rematchRequestedByOpponent) {
                HudLabel(
                    t(K.RESULT_REMATCH_INVITE, match.sideName(match.mySide.other())),
                    Naval.amberStrong
                )
                Gap(8)
            }
            if (primary) PrimaryButton(t(label)) { onTap(); state.requestRematch() }
            else SecondaryButton(t(label)) { onTap(); state.requestRematch() }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        HudLabel(label, Naval.muted)
        Text(value, style = NavalType.mono, color = Naval.ink)
    }
}

/**
 * A conta do XP aberta, parcela por parcela. A fórmula sempre existiu em
 * [br.com.navalbattle.game.Profile.registerMatch]; o que faltava era mostrá-la —
 * a linha que ficou em zero aparece igual, porque é ela que diz onde dava para
 * ter ganho mais.
 */
@Composable
private fun ScoreTally(a: Award, creditsText: String?, coin: Boolean) {
    SectionHead(t(K.RESULT_TALLY))
    TallyRow(
        label = t(K.RESULT_TALLY_BASE),
        calc = if (a.victory) t(K.RESULT_TALLY_VICTORY) else t(K.RESULT_TALLY_DEFEAT),
        value = a.base,
        first = true
    )
    TallyRow(t(K.RESULT_TALLY_PRECISION), "${a.precision}% × 2", a.precisionBonus)
    TallyRow(t(K.RESULT_TALLY_SUNK), "${a.shipsSunk} × 15", a.sunkBonus)
    TallyRow(
        label = t(K.RESULT_TALLY_BLITZ),
        calc = t(K.RESULT_TALLY_BLITZ_CALC, a.turns, Profile.BLITZ_TURNS),
        value = a.blitzBonus
    )

    Gap(10)
    Row(
        Modifier
            .fillMaxWidth()
            .background(Naval.surface2)
            .border(1.dp, Naval.green)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            HudLabel(t(K.RESULT_TALLY_XP), Naval.green)
            Gap(2)
            Text("+${a.xp} XP", style = NavalType.display, color = Naval.greenBright)
        }
        if (creditsText != null) {
            Column(horizontalAlignment = Alignment.End) {
                HudLabel(t(K.RESULT_TALLY_CREDITS), Naval.muted)
                Gap(2)
                if (coin) {
                    CoinLabel(creditsText, style = NavalType.title, iconSize = 20.dp)
                } else {
                    Text(creditsText, style = NavalType.monoSmall, color = Naval.muted)
                }
            }
        }
    }
}

@Composable
private fun TallyRow(label: String, calc: String, value: Int, first: Boolean = false) {
    if (!first) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Naval.lineSoft))
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(label.uppercase(), style = NavalType.monoSmall, color = Naval.inkSoft)
            GapW(8)
            Text(calc, style = NavalType.monoSmall, color = Naval.muted)
        }
        Text(
            if (value == 0) "—" else "+$value",
            style = NavalType.button,
            color = if (value == 0) Naval.muted else Naval.greenBright
        )
    }
}

/** As seis condecorações — as ganhas em âmbar, as que faltam apagadas com o requisito. */
@Composable
private fun MedalCase(earned: Set<Medal>) {
    SectionHead(t(K.RESULT_MEDALS), "${earned.size} / ${Medal.entries.size}")
    Medal.entries.chunked(3).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { medal -> MedalChip(medal, medal in earned, Modifier.weight(1f)) }
        }
        Gap(8)
    }
}

@Composable
private fun MedalChip(medal: Medal, earned: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(if (earned) Naval.surface3 else Naval.surface2)
            .border(1.dp, if (earned) Naval.amber else Naval.line)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(Modifier.size(38.dp)) {
            drawMedal(medal, Offset(size.width / 2f, size.height / 2f), size.minDimension * 0.92f, earned)
        }
        Gap(6)
        Text(
            t(medal.key).uppercase(),
            style = NavalType.monoSmall,
            color = if (earned) Naval.inkSoft else Naval.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        if (!earned) {
            Gap(3)
            Text(
                medalRequirement(medal),
                style = NavalType.monoSmall,
                color = Naval.line,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun medalRequirement(medal: Medal): String = when (medal) {
    Medal.SHARPSHOOTER -> t(medal.requirementKey, Medal.SHARP_ACCURACY)
    Medal.BLITZ -> t(medal.requirementKey, Profile.BLITZ_TURNS)
    else -> t(medal.requirementKey)
}

/**
 * Patente com a barra cheia até onde a carreira estava e o trecho desta partida
 * emendado em verde na ponta — é o que mostra o quanto o combate empurrou.
 */
@Composable
private fun CareerPanel(state: AppState, a: Award) {
    val profile = state.profile
    SectionHead(t(K.RESULT_CAREER))
    Column(
        Modifier
            .fillMaxWidth()
            .background(Naval.surface2)
            .border(1.dp, if (a.rankUp != null) Naval.amber else Naval.line)
            .padding(14.dp)
    ) {
        CareerLine {
            Text(profile.rank.label.uppercase(), style = NavalType.title, color = Naval.amberStrong)
            Text("${profile.xp} XP", style = NavalType.mono, color = Naval.inkSoft)
        }
        Gap(10)
        val floor = profile.rank.xp
        val next = Rank.next(profile.xp)
        val span = ((next?.xp ?: profile.xp) - floor).coerceAtLeast(1)
        val now = ((profile.xp - floor).toFloat() / span).coerceIn(0f, 1f)
        val before = ((profile.xp - a.xp - floor).toFloat() / span).coerceIn(0f, now)
        Box(
            Modifier
                .fillMaxWidth()
                .height(10.dp)
                .background(Naval.bg)
                .border(1.dp, Naval.line)
        ) {
            // o ganho desta partida fica por baixo, ocupando até o total de agora;
            // a parte antiga entra por cima, então só a emenda aparece em verde
            Box(Modifier.fillMaxWidth(now).height(10.dp).background(Naval.greenBright))
            Box(Modifier.fillMaxWidth(before).height(10.dp).background(Naval.amber))
        }
        Gap(8)
        CareerLine {
            HudLabel(t(K.RESULT_XP_THIS_MATCH, a.xp), Naval.greenBright)
            HudLabel(
                if (next == null) t(K.PROFILE_CAREER_DONE)
                else t(K.PROFILE_XP_TO, next.xp - profile.xp, next.label).uppercase(),
                Naval.muted
            )
        }
        a.rankUp?.let { r ->
            Gap(10)
            Text(t(K.RESULT_PROMOTED, r.label).uppercase(), style = NavalType.mono, color = Naval.amberStrong)
        }
    }
}

/**
 * Textos nas pontas, com 12 dp reservados entre eles: o `spacing` entra na conta da quebra do
 * `FlowRow`, e o `SpaceBetween` só posiciona (#191).
 */
private object CareerSpread : Arrangement.Horizontal {
    override val spacing = 12.dp

    override fun Density.arrange(totalSize: Int, sizes: IntArray, layoutDirection: LayoutDirection, outPositions: IntArray) {
        with(Arrangement.SpaceBetween) { arrange(totalSize, sizes, layoutDirection, outPositions) }
    }
}

/**
 * Linha do cartão Carreira com um texto em cada ponta (#191): lado a lado só quando os dois cabem
 * com o vão; senão o segundo desce inteiro para a linha de baixo. Numa `Row` sem peso os textos
 * longos se encostavam.
 */
@Composable
private fun CareerLine(content: @Composable () -> Unit) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = CareerSpread,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) { content() }
}

/** A frota no fim do combate: quem voltou e quem ficou no mar, com a arte de bordo. */
@Composable
private fun FleetRoll(match: Match, state: AppState, afloat: Int) {
    SectionHead(
        t(K.RESULT_YOUR_FLEET),
        t(K.RESULT_AFLOAT_OF, afloat, ShipClass.fleet.size),
        if (afloat == 0) Naval.danger else Naval.greenBright
    )
    ShipClass.fleet.forEach { type ->
        val ship = match.board(match.mySide).ships.firstOrNull { it.type == type }
        val sunk = ship == null || match.board(match.mySide).isSunk(ship)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(bottom = 7.dp)
                .background(Naval.surface2)
                .border(1.dp, if (sunk) Naval.line else Naval.green)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Canvas(Modifier.size(width = 74.dp, height = 16.dp)) {
                drawShip(
                    type = type,
                    center = Offset(size.width / 2f, size.height / 2f),
                    lengthPx = size.width,
                    thicknessPx = size.height,
                    vertical = false,
                    skin = state.skin,
                    alpha = if (sunk) 0.4f else 1f
                )
            }
            GapW(10)
            Text(
                type.label.uppercase(),
                style = NavalType.monoSmall,
                color = if (sunk) Naval.muted else Naval.inkSoft,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (sunk) t(K.RESULT_SHIP_SUNK).uppercase() else t(K.RESULT_SHIP_AFLOAT).uppercase(),
                style = NavalType.monoSmall,
                color = if (sunk) Naval.danger else Naval.greenBright
            )
        }
    }
}

/** Selo discreto "Adversário virtual" (#139): contorno fino e texto apagado, sem competir com o resultado. */
@Composable
private fun BotBadge() {
    Text(
        t(K.BOT_BADGE).uppercase(),
        style = NavalType.monoSmall,
        color = Naval.muted,
        modifier = Modifier.border(1.dp, Naval.line).padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/**
 * Replay da mira do adversário virtual (#139): os tiros dele, em ordem, sobre a frota deste jogador. Usa só os tiros
 * já guardados na partida; toca sozinho passo a passo e dá para avançar, voltar ou fechar.
 */
@Composable
private fun BotReplayPanel(state: AppState, match: Match) {
    val shots = match.aiShotLog
    var open by remember(match) { mutableStateOf(false) }
    if (!open) {
        SecondaryButton(t(K.BOT_REPLAY_OPEN), t(K.BOT_REPLAY_OPEN_SUB)) { open = true }
        return
    }
    var step by remember(match) { mutableStateOf(0) }
    var playing by remember(match) { mutableStateOf(true) }
    // toca sozinho: um tiro a cada 450 ms ate o fim (leve: so troca o passo, o tabuleiro e refeito por passo)
    LaunchedEffect(match, playing, step) {
        if (playing && step < shots.size) {
            delay(450)
            step++
        } else if (step >= shots.size) {
            playing = false
        }
    }
    val board = remember(match, step) { BotReplay.boardAt(match.playerBoard.ships, shots, step) }
    SectionHead(t(K.BOT_REPLAY_TITLE), t(K.BOT_REPLAY_STEP, step, shots.size))
    BoardView(
        board = board,
        skin = state.skin,
        showShips = true,
        sweep = false,
        markTint = commanderColor(Side.ENEMY),
        modifier = Modifier.fillMaxWidth()
    )
    Gap(10)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SecondaryButton(t(K.BOT_REPLAY_PREV), enabled = step > 0, modifier = Modifier.weight(1f)) {
            playing = false
            step = (step - 1).coerceAtLeast(0)
        }
        if (step >= shots.size) {
            SecondaryButton(t(K.BOT_REPLAY_AGAIN), modifier = Modifier.weight(1f)) {
                step = 0
                playing = true
            }
        } else {
            SecondaryButton(t(K.BOT_REPLAY_NEXT), modifier = Modifier.weight(1f)) {
                playing = false
                step = (step + 1).coerceAtMost(shots.size)
            }
        }
    }
    Gap(8)
    SecondaryButton(t(K.BOT_REPLAY_CLOSE)) { open = false }
}

/** Cabeçalho de seção: rótulo, fio até a margem e um valor opcional à direita. */
@Composable
private fun SectionHead(label: String, trailing: String? = null, trailingColor: Color = Naval.amberStrong) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        HudLabel(label, Naval.muted)
        GapW(10)
        Box(Modifier.weight(1f).height(1.dp).background(Naval.line))
        trailing?.let {
            GapW(10)
            Text(it.uppercase(), style = NavalType.monoSmall, color = trailingColor)
        }
    }
    Gap(10)
}

/**
 * Carta da batalha (#188): encerrada a partida as duas frotas se revelam, cada uma no próprio
 * tabuleiro, com os tiros que levou na cor do dono. A de quem está no aparelho vem primeiro.
 * Lado a lado quando a célula fica legível ([chartSideBySide]); senão, empilhadas.
 */
@Composable
private fun BattleChart(state: AppState, match: Match) {
    HudLabel(t(K.RESULT_CHART))
    Gap(6)
    val sides = chartSides(match.mySide)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // só a largura: dentro do verticalScroll a altura é infinita
        if (chartSideBySide(maxWidth.value)) {
            Column(Modifier.fillMaxWidth()) {
                // rótulos numa linha própria: apelido de duas linhas não desalinha os tabuleiros
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CHART_GAP_DP.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    sides.forEach { side -> FleetLabel(match, side, Modifier.weight(1f)) }
                }
                Gap(6)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CHART_GAP_DP.dp)
                ) {
                    sides.forEach { side -> FleetBoard(state, match, side, Modifier.weight(1f)) }
                }
            }
        } else {
            Column(Modifier.fillMaxWidth()) {
                sides.forEachIndexed { i, side ->
                    if (i > 0) Gap(14)
                    FleetLabel(match, side, Modifier.fillMaxWidth())
                    Gap(6)
                    FleetBoard(state, match, side, Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun FleetLabel(match: Match, side: Side, modifier: Modifier) {
    Text(
        match.fleetLabel(side).uppercase(),
        style = NavalType.monoSmall,
        color = commanderColor(side),
        maxLines = 2,
        modifier = modifier
    )
}

@Composable
private fun FleetBoard(state: AppState, match: Match, side: Side, modifier: Modifier) {
    // a frota do dono e os tiros que ela recebeu; navio afundado esmaece só aqui
    BoardView(
        board = match.board(side),
        skin = state.skin,
        showShips = true,
        sweep = false,
        markTint = commanderColor(side),
        modifier = modifier
    )
}
