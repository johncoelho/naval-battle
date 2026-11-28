package br.com.navalbattle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.navalbattle.AppState
import br.com.navalbattle.AsyncNotice
import br.com.navalbattle.Screen
import br.com.navalbattle.audio.AppForeground
import br.com.navalbattle.data.AsyncListItem
import br.com.navalbattle.data.AsyncMatchView
import br.com.navalbattle.data.nowMillis
import br.com.navalbattle.data.openStoreListing
import br.com.navalbattle.design.Naval
import br.com.navalbattle.design.NavalType
import br.com.navalbattle.game.AsyncEndReason
import br.com.navalbattle.game.AsyncRules
import br.com.navalbattle.game.AsyncStatus
import br.com.navalbattle.i18n.K
import br.com.navalbattle.i18n.t
import kotlinx.coroutines.delay

/** Consulta da partida enquanto a vez é do outro e a tela está aberta (sem push até a entrega 3). */
private const val ASYNC_POLL_MS = 10_000L

/** Texto de quanto falta da jogada, pelo relógio do servidor; nulo sem prazo. */
internal fun asyncTimeLeft(deadlineMillis: Long?, serverNowMillis: Long, fetchedAtMillis: Long, nowMillis: Long): String? {
    // o tempo que passou desde a resposta é somado ao relógio do servidor (nunca ao do aparelho sozinho)
    val serverNow = serverNowMillis + (nowMillis - fetchedAtMillis).coerceAtLeast(0L)
    val left = AsyncRules.remainingMillis(deadlineMillis, serverNow) ?: return null
    val (h, m) = AsyncRules.remainingHoursMinutes(left)
    return t(K.ASYNC_TIME_LEFT, h, m)
}

/** Como terminou, do meu ponto de vista. */
internal fun asyncOutcomeKey(status: AsyncStatus, reason: AsyncEndReason?, iWon: Boolean?, iTimedOut: Boolean): K? = when {
    status == AsyncStatus.CANCELLED -> K.ASYNC_CANCELLED
    status == AsyncStatus.EXPIRED && reason == AsyncEndReason.INVITE_EXPIRED -> K.ASYNC_INVITE_EXPIRED
    status == AsyncStatus.EXPIRED -> if (iTimedOut) K.ASYNC_TIMEOUT_ME else K.ASYNC_TIMEOUT_THEM
    status == AsyncStatus.FINISHED && reason == AsyncEndReason.RESIGN -> if (iWon == true) K.ASYNC_WON_RESIGN else K.ASYNC_LOST_RESIGN
    status == AsyncStatus.FINISHED -> if (iWon == true) K.ASYNC_WON_SUNK else K.ASYNC_LOST_SUNK
    else -> null
}

// ------------------------------------------------------------------ lista

/** "Partidas por turnos": sua vez, vez do amigo, aguardando convidado e encerradas (7 dias), mais o código. */
@Composable
fun AsyncListScreen(state: AppState) {
    val async = state.async
    var codeInput by remember { mutableStateOf("") }
    val fetchedAt = remember(async.items) { nowMillis() }

    LaunchedEffect(Unit) { async.refreshList() }

    Column(
        Modifier
            .fillMaxSize()
            .navalSafeArea()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        ScreenTopBar(t(K.ASYNC_LIST_TITLE), t(K.ASYNC_CASUAL).uppercase())
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Gap(18)
            PrimaryButton(t(K.ASYNC_NEW), subtitle = t(K.ASYNC_NEW_SUB)) { async.startCreate() }

            val items = async.items
            val groups = listOf(
                K.ASYNC_SECTION_MY_TURN to items.filter { it.status == AsyncStatus.ACTIVE && it.myTurn },
                K.ASYNC_SECTION_THEIR_TURN to items.filter { it.status == AsyncStatus.ACTIVE && !it.myTurn },
                K.ASYNC_SECTION_OPEN to items.filter { it.status == AsyncStatus.OPEN },
                K.ASYNC_SECTION_OVER to items.filter { it.status.isOver }
            )
            if (items.isEmpty() && !async.listLoading) {
                Gap(20)
                AsyncPanel(Naval.line) {
                    Text(
                        t(if (async.listFailed) K.ASYNC_LIST_FAILED else K.ASYNC_LIST_EMPTY),
                        style = NavalType.body,
                        color = Naval.inkSoft
                    )
                }
            }
            groups.forEach { (title, rows) ->
                if (rows.isNotEmpty()) {
                    Gap(20)
                    HudLabel(t(title), if (title == K.ASYNC_SECTION_MY_TURN) Naval.amberStrong else Naval.muted)
                    rows.forEach { item ->
                        Gap(8)
                        AsyncRow(item, fetchedAt) { async.openMatch(item.matchId) }
                    }
                }
            }

            Gap(24)
            HudLabel(t(K.ASYNC_CODE_LABEL), Naval.muted)
            Gap(6)
            AsyncCodeField(codeInput) { codeInput = AsyncRules.normalizeCode(it).filter { c -> c.isLetterOrDigit() }.take(8) }
            async.notice?.let {
                Gap(6)
                HudLabel(t(it.key), Naval.danger)
            }
            Gap(10)
            SecondaryButton(t(K.ASYNC_CODE_GO), enabled = AsyncRules.isValidCode(codeInput)) {
                async.notice = null
                async.openCode(codeInput)
            }
            Gap(16)
        }
        Gap(8)
        SecondaryButton(t(K.BACK)) { state.screen = Screen.ONLINE }
    }
}

@Composable
private fun AsyncRow(item: AsyncListItem, fetchedAt: Long, onClick: () -> Unit) {
    val mine = item.status == AsyncStatus.ACTIVE && item.myTurn
    Column(
        Modifier
            .fillMaxWidth()
            .background(Naval.surface2)
            .border(1.dp, if (mine) Naval.amber else Naval.line)
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        val who = item.opponentName?.let { t(K.ASYNC_VS, it) } ?: t(K.ASYNC_INVITE_LINE, item.code.orEmpty())
        Text(who, style = NavalType.button, color = Naval.ink, modifier = Modifier.fillMaxWidth())
        val detail = asyncOutcomeKey(item.status, item.endReason, item.iWon, item.iTimedOut)
            ?.let { key -> t(key, item.opponentName ?: "?") }
            ?: asyncTimeLeft(item.deadlineMillis, item.serverNowMillis, fetchedAt, nowMillis())
        detail?.let {
            Text(it, style = NavalType.monoSmall, color = if (mine) Naval.amberStrong else Naval.muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
        }
    }
}

// ------------------------------------------------------------------ convite pronto

/** Depois de criar: o código grande e o botão de compartilhar o link. */
@Composable
fun AsyncInviteScreen(state: AppState) {
    val async = state.async
    Column(
        Modifier
            .fillMaxSize()
            .navalSafeArea()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        ScreenTopBar(t(K.ASYNC_LIST_TITLE), t(K.ASYNC_CASUAL).uppercase())
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Gap(18)
            Text(t(K.ASYNC_INVITE_TITLE).uppercase(), style = NavalType.display, color = Naval.ink)
            Gap(12)
            AsyncPanel(Naval.green) {
                HudLabel(t(K.ASYNC_INVITE_CODE), Naval.muted)
                Gap(6)
                Text(async.inviteCode.orEmpty(), style = NavalType.display, color = Naval.amberStrong)
                Gap(10)
                Text(t(K.ASYNC_INVITE_BODY), style = NavalType.body, color = Naval.inkSoft)
            }
            Gap(20)
            PrimaryButton(t(K.ASYNC_SHARE), subtitle = t(K.ASYNC_SHARE_SUB)) { async.shareInvite() }
            Gap(8)
            async.inviteMatchId?.let { id ->
                SecondaryButton(t(K.ASYNC_CANCEL_INVITE)) {
                    async.cancelInvite(id)
                    async.openList()
                }
            }
        }
        Gap(8)
        SecondaryButton(t(K.ASYNC_TO_LIST)) { async.openList() }
    }
}

// ------------------------------------------------------------------ batalha

/**
 * Batalha por turnos: o mar do adversário (toque para atirar na minha vez) e a minha frota com os tiros que
 * levei. Sem habilidades (só Clássico). Atualiza ao abrir, ao voltar do segundo plano e a cada 10 s enquanto
 * a vez é do outro.
 */
@Composable
fun AsyncBattleScreen(state: AppState) {
    val async = state.async
    val v = async.view
    var confirmResign by remember { mutableStateOf(false) }
    val fetchedAt = remember(v) { nowMillis() }

    LaunchedEffect(v?.matchId, v?.myTurn, v?.status, AppForeground.active) {
        val id = v?.matchId ?: return@LaunchedEffect
        if (!AppForeground.active) return@LaunchedEffect
        if (v.status == AsyncStatus.ACTIVE && v.myTurn) return@LaunchedEffect
        if (v.status.isOver) return@LaunchedEffect
        while (true) {
            delay(ASYNC_POLL_MS)
            async.refreshMatch(id)
        }
    }
    LaunchedEffect(AppForeground.active) {
        if (AppForeground.active) v?.matchId?.let { async.refreshMatch(it) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .navalSafeArea()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        ScreenTopBar(
            v?.opponentName?.let { t(K.ASYNC_VS, it) } ?: t(K.ASYNC_LIST_TITLE),
            t(K.ASYNC_CASUAL).uppercase()
        )
        Gap(10)
        if (v == null) {
            AsyncPanel(Naval.line) {
                HudLabel(t(async.notice?.key ?: K.ASYNC_CHALLENGE_LOADING), if (async.notice != null) Naval.danger else Naval.muted)
            }
            Box(Modifier.weight(1f))
            SecondaryButton(t(K.ASYNC_BACK_LIST)) { async.closeMatch() }
            return@Column
        }

        AsyncStatusPanel(v, async.lastHit, async.firing, fetchedAt)
        async.notice?.let {
            Gap(6)
            HudLabel(t(it.key), Naval.danger)
        }
        Gap(10)

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val big = minOf(maxWidth.value, maxHeight.value * 0.62f).coerceAtLeast(160f)
            val small = (big * 0.52f).coerceAtLeast(120f)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                HudLabel(t(K.ASYNC_ENEMY_SEA, v.opponentName ?: "?"), Naval.muted, Modifier.fillMaxWidth())
                Gap(4)
                val canFire = AsyncRules.isMyTurn(v.status, v.myTurn) && !async.firing
                BoardView(
                    board = async.enemyBoard,
                    skin = state.skin,
                    showShips = v.status.isOver,
                    interactive = canFire,
                    modifier = Modifier.size(big.dp)
                ) { coord -> async.fire(coord) }
                Gap(12)
                HudLabel(t(K.ASYNC_MY_SEA), Naval.muted, Modifier.fillMaxWidth())
                Gap(4)
                BoardView(
                    board = async.myBoard,
                    skin = state.skin,
                    showShips = true,
                    sweep = false,
                    modifier = Modifier.size(small.dp)
                )
            }
        }

        Gap(10)
        when (v.status) {
            AsyncStatus.ACTIVE -> SecondaryButton(
                t(K.ASYNC_RESIGN),
                subtitle = t(K.ASYNC_RESIGN_SUB, v.opponentName ?: "?")
            ) { confirmResign = true }
            AsyncStatus.OPEN -> if (v.iAmHost) SecondaryButton(t(K.ASYNC_CANCEL_INVITE)) { async.cancelInvite(v.matchId) }
            else -> Unit
        }
        Gap(8)
        SecondaryButton(t(K.ASYNC_BACK_LIST)) { async.closeMatch() }
    }

    if (confirmResign) {
        AsyncVeil {
            HudLabel(t(K.ASYNC_RESIGN_CONFIRM), Naval.danger)
            Gap(10)
            Text(t(K.ASYNC_RESIGN_SUB, v?.opponentName ?: "?"), style = NavalType.body, color = Naval.inkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Gap(20)
            PrimaryButton(t(K.ASYNC_KEEP)) { confirmResign = false }
            Gap(8)
            SecondaryButton(t(K.ASYNC_RESIGN)) {
                confirmResign = false
                async.resign()
            }
        }
    }
}

@Composable
private fun AsyncStatusPanel(v: AsyncMatchView, lastHit: Boolean, firing: Boolean, fetchedAt: Long) {
    val over = asyncOutcomeKey(v.status, v.endReason, v.iWon, v.iTimedOut)
    val name = v.opponentName ?: "?"
    val (text, color) = when {
        over != null -> t(over, name) to (if (v.iWon == true) Naval.greenBright else Naval.inkSoft)
        firing -> t(K.ASYNC_FIRING) to Naval.amberStrong
        v.status == AsyncStatus.OPEN -> t(K.ASYNC_WAITING_GUEST, v.code.orEmpty()) to Naval.inkSoft
        v.myTurn && lastHit -> t(K.ASYNC_HIT_AGAIN) to Naval.amberStrong
        v.myTurn -> t(K.ASYNC_YOUR_TURN) to Naval.amberStrong
        else -> t(K.ASYNC_THEIR_TURN, name) to Naval.inkSoft
    }
    AsyncPanel(if (v.myTurn && v.status == AsyncStatus.ACTIVE) Naval.amber else Naval.line) {
        Text(text, style = NavalType.button, color = color, modifier = Modifier.fillMaxWidth())
        if (!v.status.isOver) {
            asyncTimeLeft(v.deadlineMillis, v.serverNowMillis, fetchedAt, nowMillis())?.let {
                Gap(4)
                Text(it, style = NavalType.monoSmall, color = Naval.muted, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.End)
            }
        }
    }
}

// ------------------------------------------------------------------ popup do desafio

/** "Fulano te desafiou (Clássico)": Aceitar / Agora não; ou o aviso (indisponível, entrar, atualizar...). */
@Composable
fun AsyncChallengePopup(state: AppState) {
    val async = state.async
    val c = async.challenge ?: return
    AsyncVeil {
        HudLabel(t(K.ASYNC_CHALLENGE_TITLE), Naval.muted)
        Gap(10)
        when {
            c.loading -> Text(t(K.ASYNC_CHALLENGE_LOADING), style = NavalType.body, color = Naval.inkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            c.notice != null -> {
                Text(t(c.notice.key), style = NavalType.body, color = Naval.inkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Gap(20)
                when (c.notice) {
                    AsyncNotice.SIGN_IN -> {
                        PrimaryButton(t(K.ASYNC_SIGN_IN_GO)) { async.signInForChallenge { state.openLogin(Screen.MENU) } }
                        Gap(8)
                    }
                    AsyncNotice.UPDATE_REQUIRED -> {
                        PrimaryButton(t(K.ASYNC_UPDATE_GO)) {
                            async.closeChallenge()
                            openStoreListing()
                        }
                        Gap(8)
                    }
                    else -> Unit
                }
                SecondaryButton(t(K.ASYNC_CLOSE)) { async.closeChallenge() }
            }
            else -> {
                Text(t(K.ASYNC_CHALLENGE_BODY, c.hostName.orEmpty()), style = NavalType.body, color = Naval.inkSoft, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Gap(20)
                PrimaryButton(t(K.ASYNC_ACCEPT), subtitle = t(K.ASYNC_ACCEPT_SUB)) { async.acceptChallenge() }
                Gap(8)
                SecondaryButton(t(K.ASYNC_DECLINE)) { async.closeChallenge() }
            }
        }
    }
}

// ------------------------------------------------------------------ peças

@Composable
private fun AsyncVeil(content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Naval.bg.copy(alpha = 0.86f))
            .consumeVeilTouch()
            .navalSafeArea()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier
                .navalPanelWidth()
                .background(Naval.surface2)
                .border(1.dp, Naval.amber)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) { content() }
    }
}

@Composable
private fun AsyncPanel(border: Color, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(Naval.surface2)
            .border(1.dp, border)
            .padding(14.dp)
    ) { content() }
}

@Composable
private fun AsyncCodeField(value: String, onChange: (String) -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .background(Naval.surface2)
            .border(1.dp, if (value.isBlank()) Naval.line else Naval.green)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = true,
            textStyle = NavalType.mono.copy(color = Naval.ink),
            cursorBrush = SolidColor(Naval.amberStrong),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth()
        ) { inner ->
            Box(Modifier.fillMaxWidth()) {
                if (value.isEmpty()) Text(t(K.ASYNC_CODE_HINT), style = NavalType.button, color = Naval.muted)
                inner()
            }
        }
    }
}

/** Entradas da partida por turnos na tela Online: só com a liberação (`async_enabled` + versão). */
@Composable
fun AsyncOnlineEntries(state: AppState) {
    val async = state.async
    if (!async.visible) return
    Gap(8)
    SecondaryButton(t(K.ASYNC_ENTRY), subtitle = t(K.ASYNC_ENTRY_SUB)) { async.startCreate() }
    Gap(8)
    val turns = async.myTurnCount
    SecondaryButton(
        t(K.ASYNC_LIST_BUTTON),
        subtitle = if (turns > 0) t(K.ASYNC_YOUR_TURN_COUNT, turns) else t(K.ASYNC_LIST_BUTTON_SUB)
    ) { async.openList() }
}
