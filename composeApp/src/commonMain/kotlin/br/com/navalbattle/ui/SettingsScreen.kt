package br.com.navalbattle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import br.com.navalbattle.AppState
import br.com.navalbattle.Screen
import br.com.navalbattle.audio.AppForeground
import br.com.navalbattle.data.DailyReminder
import br.com.navalbattle.data.TEST_DELAY_SECONDS
import br.com.navalbattle.data.appVersionLabel
import br.com.navalbattle.data.FunnelAction
import br.com.navalbattle.data.StoreLink
import br.com.navalbattle.data.platformName
import br.com.navalbattle.data.shareStoreListing
import br.com.navalbattle.design.Naval
import br.com.navalbattle.design.NavalType
import br.com.navalbattle.game.QuickOfferKind
import br.com.navalbattle.game.displayOther
import br.com.navalbattle.i18n.I18n
import br.com.navalbattle.i18n.K
import br.com.navalbattle.i18n.Lang
import br.com.navalbattle.i18n.t
import androidx.compose.material3.Text

/**
 * Preferências do jogo, num lugar só — antes o idioma vivia duplicado no Perfil,
 * o que confundia sobre onde mexer. Áudio e idioma aqui; opções de tabuleiro (cor
 * do oceano, espessura da grade) e notificações ficam para uma rodada futura, pois
 * exigem preferências novas correndo até o desenho do tabuleiro.
 */
@Composable
fun SettingsScreen(state: AppState) {
    val profile = state.profile
    // "Privacidade dos anúncios" (#29) só aparece com anúncio ligado no servidor
    LaunchedEffect(Unit) { state.loadAds() }
    // lista de bloqueados (#58)
    LaunchedEffect(profile.signedIn) { if (profile.signedIn) state.loadBlocks() }
    val uri = LocalUriHandler.current

    Column(
        Modifier
            .fillMaxSize()
            .navalSafeArea()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        ScreenTopBar(t(K.SETTINGS_TITLE), "")
        Gap(22)

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            HudLabel(t(K.SETTINGS_AUDIO))
            Gap(10)
            SettingsToggleRow(
                label = t(K.SETTINGS_MUSIC),
                on = state.musicOn
            ) { state.musicOn = !state.musicOn }
            // "Música na batalha" (#170): só vale com a trilha ligada; desligada, fica esmaecida
            Gap(10)
            HudLabel(t(K.SETTINGS_BATTLE_MUSIC), if (state.musicOn) Naval.ink else Naval.muted)
            Gap(6)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeChip(
                    label = t(K.SETTINGS_BATTLE_MUSIC_COMBAT),
                    selected = state.musicOn && !profile.battleMusicIsTheme,
                    enabled = state.musicOn,
                    modifier = Modifier.weight(1f)
                ) { profile.setBattleMusicTheme(false) }
                ModeChip(
                    label = t(K.SETTINGS_BATTLE_MUSIC_THEME),
                    selected = state.musicOn && profile.battleMusicIsTheme,
                    enabled = state.musicOn,
                    modifier = Modifier.weight(1f)
                ) { profile.setBattleMusicTheme(true) }
            }
            Gap(10)
            SettingsToggleRow(
                label = t(K.SETTINGS_SFX),
                on = profile.sfxOn
            ) { profile.setSfx(!profile.sfxOn) }
            if (profile.signedIn) {
                Gap(8)
                SettingsToggleRow(
                    label = t(K.SETTINGS_REMINDER),
                    on = profile.reminderOn
                ) { state.setReminder(!profile.reminderOn) }
                HudLabel(t(K.SETTINGS_REMINDER_SUB), Naval.muted)
            }
            NotificationTools()

            Gap(26)
            HudLabel(t(K.SETTINGS_ONLINE))
            Gap(10)
            if (!profile.signedIn) {
                // sem conta não há partida online — a opção nem aparece, só o porquê
                HudLabel(t(K.SETTINGS_QUICK_OFFER_SIGN_IN), Naval.muted)
            } else {
                SettingsToggleRow(
                    label = t(K.SETTINGS_ACCEPT_INVITES),
                    on = profile.acceptInvites
                ) { profile.changeAcceptInvites(!profile.acceptInvites) }
                Gap(6)
                HudLabel(t(K.SETTINGS_ACCEPT_INVITES_SUB), Naval.muted)
                Gap(10)
                // sem convites o servidor também não avisa: a opção fica inativa
                SettingsToggleRow(
                    label = t(K.SETTINGS_FRIEND_ONLINE),
                    on = profile.friendOnlinePush && profile.acceptInvites,
                    enabled = profile.acceptInvites
                ) { profile.changeFriendOnlinePush(!profile.friendOnlinePush) }
                Gap(6)
                HudLabel(t(K.SETTINGS_FRIEND_ONLINE_SUB), Naval.muted)
                Gap(10)
                SettingsToggleRow(
                    label = t(K.SETTINGS_QUICK_OFFER),
                    on = profile.quickOfferEnabled
                ) { profile.setQuickOffer(!profile.quickOfferEnabled) }
                Gap(6)
                HudLabel(t(K.SETTINGS_QUICK_OFFER_SUB), Naval.muted)
                if (profile.quickOfferEnabled) {
                    // ranqueada só depois de aceitar a temporada corrente — mesma trava
                    // do seletor da tela Online
                    val rankedOpen = !state.seasonPopupNeeded
                    val kind = if (!rankedOpen) QuickOfferKind.CASUAL else profile.quickOfferKind
                    Gap(10)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ModeChip(
                            label = t(K.ONLINE_MODE_CASUAL),
                            selected = kind == QuickOfferKind.CASUAL,
                            modifier = Modifier.weight(1f)
                        ) { profile.chooseQuickOfferKind(QuickOfferKind.CASUAL) }
                        ModeChip(
                            label = t(K.ONLINE_MODE_RANKED),
                            selected = kind == QuickOfferKind.RANKED,
                            enabled = rankedOpen,
                            modifier = Modifier.weight(1f)
                        ) { profile.chooseQuickOfferKind(QuickOfferKind.RANKED) }
                        ModeChip(
                            label = t(K.SETTINGS_QUICK_OFFER_BOTH),
                            selected = kind == QuickOfferKind.BOTH,
                            enabled = rankedOpen,
                            modifier = Modifier.weight(1f)
                        ) { profile.chooseQuickOfferKind(QuickOfferKind.BOTH) }
                    }
                    if (!rankedOpen) {
                        Gap(6)
                        HudLabel(t(K.ONLINE_MODE_RANKED_LOCKED), Naval.muted)
                    }
                }
            }

            Gap(26)
            HudLabel(t(K.SETTINGS_LANGUAGE))
            Gap(10)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Lang.entries.forEach { option ->
                    ModeChip(
                        label = option.label,
                        selected = I18n.lang == option,
                        modifier = Modifier.weight(1f)
                    ) {
                        I18n.lang = option
                        profile.setLang(option.code)
                    }
                }
            }

            Gap(26)
            HudLabel(t(K.SETTINGS_SAFETY))
            Gap(10)
            if (profile.signedIn) {
                HudLabel(t(K.SAFETY_BLOCKED_LIST), Naval.inkSoft)
                Gap(6)
                if (state.blockedPlayers.isEmpty()) {
                    HudLabel(t(K.SAFETY_BLOCKED_EMPTY), Naval.muted)
                } else {
                    state.blockedPlayers.forEach { blocked ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .background(Naval.surface2)
                                .border(1.dp, Naval.lineSoft)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                displayOther(blocked.username, t(K.COMMANDER)),
                                style = NavalType.mono,
                                color = Naval.ink,
                                modifier = Modifier.weight(1f)
                            )
                            HudLabel(
                                t(K.SAFETY_UNBLOCK),
                                Naval.amberStrong,
                                Modifier
                                    .border(1.dp, Naval.line)
                                    .clickable { state.unblockPlayer(blocked.userId) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Gap(10)
            }
            SecondaryButton(t(K.SETTINGS_PRIVACY)) { uri.openUri(privacyUrl()) }
            Gap(8)
            SecondaryButton(t(K.SETTINGS_RULES)) { uri.openUri(communityRulesUrl()) }
            Gap(8)
            SecondaryButton(t(K.SETTINGS_CONTACT), t(K.SETTINGS_CONTACT_SUB)) { uri.openUri(contactUrl()) }

            Gap(26)
            HudLabel(t(K.SETTINGS_ABOUT))
            Gap(10)
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                HudLabel(t(K.SETTINGS_VERSION), Naval.inkSoft)
                HudLabel(appVersionLabel, Naval.amberStrong)
            }
            Gap(10)
            SecondaryButton(t(K.SETTINGS_RELEASE_NOTES)) { state.screen = Screen.RELEASE_NOTES }
            Gap(8)
            SecondaryButton(t(K.GUIDED_REPLAY), t(K.GUIDED_REPLAY_SUB)) { state.startGuidedMatch(replay = true) }
            Gap(8)
            // sem link de loja (iPhone fora da App Store) o botão some em vez de ficar mudo (#166)
            if (StoreLink.available(platformName)) {
                SecondaryButton(t(K.SETTINGS_SHARE_STORE), t(K.SETTINGS_SHARE_STORE_SUB)) {
                    state.logFunnel(FunnelAction.INVITE_SHARED_SETTINGS_STORE)
                    shareStoreListing()
                }
                Gap(8)
            }
            SecondaryButton(t(K.SETTINGS_FEEDBACK), t(K.SETTINGS_FEEDBACK_SUB)) { state.openFeedback(Screen.SETTINGS) }
            // anúncio premiado (#29): reabre o consentimento do Google (UMP); só com anúncio ligado
            if (state.adPrivacyShows) {
                Gap(8)
                SecondaryButton(t(K.AD_PRIVACY), t(K.AD_PRIVACY_SUB)) { state.openAdPrivacy() }
                state.adPrivacyNotice?.let {
                    Gap(6)
                    HudLabel(it, Naval.muted)
                }
            }
        }

        Gap(14)
        SecondaryButton(t(K.BACK)) { state.screen = Screen.MENU }
    }
}

/**
 * Teste de notificação e aviso de bloqueio: sem isso não dá para saber, no aparelho,
 * se o lembrete diário não chegou por regra (check-in já feito) ou por permissão negada.
 */
@Composable
private fun NotificationTools() {
    var allowed by remember { mutableStateOf(true) }
    var sent by remember { mutableStateOf(false) }
    // relê ao voltar dos ajustes do sistema
    LaunchedEffect(AppForeground.active, sent) {
        if (AppForeground.active) DailyReminder.checkAllowed { allowed = it }
    }
    Gap(10)
    SecondaryButton(
        t(K.SETTINGS_NOTIF_TEST),
        subtitle = t(if (sent) K.SETTINGS_NOTIF_TEST_SENT else K.SETTINGS_NOTIF_TEST_SUB, TEST_DELAY_SECONDS),
        modifier = Modifier.fillMaxWidth()
    ) {
        DailyReminder.sendTest(t(K.REMINDER_TEST_TITLE), t(K.REMINDER_TEST_BODY))
        sent = true
    }
    if (!allowed) {
        Gap(8)
        HudLabel(t(K.SETTINGS_NOTIF_BLOCKED), Naval.danger)
        Gap(6)
        SecondaryButton(t(K.SETTINGS_NOTIF_OPEN), modifier = Modifier.fillMaxWidth()) {
            DailyReminder.openSystemSettings()
        }
    }
}

@Composable
private fun SettingsToggleRow(label: String, on: Boolean, enabled: Boolean = true, onToggle: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Naval.surface2)
            .border(1.dp, Naval.lineSoft)
            .clickable(enabled = enabled) { onToggle() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // o rotulo toma a largura que sobra e quebra por palavras; o selo nunca quebra (#162: "ACTIVA/DO" em espanhol)
        Text(label, style = NavalType.mono, color = if (enabled) Naval.ink else Naval.muted, modifier = Modifier.weight(1f))
        GapW(12)
        Box(
            Modifier
                .background(if (on) Naval.surface3 else Naval.surface)
                .border(1.dp, if (on) Naval.amber else Naval.line)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                (if (on) t(K.SETTINGS_ON) else t(K.SETTINGS_OFF)).uppercase(),
                style = NavalType.monoSmall,
                color = if (on) Naval.greenBright else Naval.muted,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
