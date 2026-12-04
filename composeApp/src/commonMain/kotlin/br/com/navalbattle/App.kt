package br.com.navalbattle

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlin.random.Random
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import br.com.navalbattle.audio.AppForeground
import br.com.navalbattle.audio.MusicPlayer
import br.com.navalbattle.audio.musicFor
import br.com.navalbattle.audio.THEME_PLAYLIST
import br.com.navalbattle.data.BuyOutcome
import br.com.navalbattle.data.Funnel
import br.com.navalbattle.data.FunnelAction
import br.com.navalbattle.data.OpenEvent
import br.com.navalbattle.data.OpenFunnel
import br.com.navalbattle.data.OpenSlot
import br.com.navalbattle.data.DobroesStoreStatus
import br.com.navalbattle.data.StoreBilling
import br.com.navalbattle.data.verifyThenSettle
import br.com.navalbattle.data.AdValeStatus
import br.com.navalbattle.data.AdsStatus
import br.com.navalbattle.data.RewardedAds
import br.com.navalbattle.data.StoreProduct
import br.com.navalbattle.data.CloudApi
import br.com.navalbattle.data.MilesStatus
import br.com.navalbattle.data.AppRelease
import br.com.navalbattle.data.appVersionName
import br.com.navalbattle.data.isNewerVersion
import br.com.navalbattle.data.DailyReminder
import br.com.navalbattle.data.ReminderMessage
import br.com.navalbattle.data.ReminderTexts
import br.com.navalbattle.game.DailyBattle
import br.com.navalbattle.game.FirstMatchHook
import br.com.navalbattle.game.HookAction
import br.com.navalbattle.game.ProfileKeys
import br.com.navalbattle.game.AwardFlushReport
import br.com.navalbattle.game.SignOutDecision
import br.com.navalbattle.game.SignOutReason
import br.com.navalbattle.game.SignOutResult
import br.com.navalbattle.game.SignOutRules
import br.com.navalbattle.game.WalkoverRules
import br.com.navalbattle.game.ReminderKind
import br.com.navalbattle.game.ReturnReminder
import br.com.navalbattle.game.epochDayOf
import br.com.navalbattle.data.PushInbox
import br.com.navalbattle.data.DeepLinkInbox
import br.com.navalbattle.ui.AsyncBattleScreen
import br.com.navalbattle.ui.AsyncChallengePopup
import br.com.navalbattle.ui.AsyncInviteScreen
import br.com.navalbattle.ui.AsyncListScreen
import br.com.navalbattle.ui.AsyncPlacementScreen
import br.com.navalbattle.data.DailyStatus
import br.com.navalbattle.data.SeasonEnd
import br.com.navalbattle.data.SeasonPassStatus
import br.com.navalbattle.data.CloudProfile
import br.com.navalbattle.data.CloudResult
import br.com.navalbattle.data.BlockedPlayer
import br.com.navalbattle.data.CommanderHit
import br.com.navalbattle.data.FeedbackUpdate
import br.com.navalbattle.data.FriendProfile
import br.com.navalbattle.data.Friendship
import br.com.navalbattle.data.GameServices
import br.com.navalbattle.data.AppleAuth
import br.com.navalbattle.data.AppleAuthResult
import br.com.navalbattle.data.DeleteAccountResult
import br.com.navalbattle.data.appleInitialName
import br.com.navalbattle.data.NameSaveOutcome
import br.com.navalbattle.data.saveProfileWithNameFallback
import br.com.navalbattle.data.shouldRevokeApple
import br.com.navalbattle.data.linkFailureText
import br.com.navalbattle.data.offerExistingAccount
import br.com.navalbattle.data.GoogleAuth
import br.com.navalbattle.data.GoogleAuthResult
import br.com.navalbattle.data.LanGame
import br.com.navalbattle.data.LanLink
import br.com.navalbattle.data.LeaderboardEntry
import br.com.navalbattle.data.LinkState
import br.com.navalbattle.data.CloudRoomApi
import br.com.navalbattle.data.SessionExpiryGate
import br.com.navalbattle.data.MyRank
import br.com.navalbattle.data.OnlineLink
import br.com.navalbattle.data.OnlineMessage
import br.com.navalbattle.data.OnlineMatch
import br.com.navalbattle.data.OpponentProfile
import br.com.navalbattle.data.SeasonInfo
import br.com.navalbattle.data.SeasonTrophy
import br.com.navalbattle.data.AgeSignals
import br.com.navalbattle.data.Prefs
import br.com.navalbattle.data.shareText
import br.com.navalbattle.data.PrefsBatch
import br.com.navalbattle.data.Protocol
import br.com.navalbattle.data.FriendPresence
import br.com.navalbattle.data.PushMessaging
import br.com.navalbattle.data.RankedOutcome
import br.com.navalbattle.data.Session
import br.com.navalbattle.data.appVersionLabel
import br.com.navalbattle.data.checkUpdateAvailable
import br.com.navalbattle.data.dailyBattleStoreLink
import br.com.navalbattle.data.platformName
import br.com.navalbattle.data.deviceCheckKey
import br.com.navalbattle.data.StoreReview
import br.com.navalbattle.data.isTestLabDevice
import br.com.navalbattle.data.nowMillis
import br.com.navalbattle.data.openStoreListing
import br.com.navalbattle.data.send
import br.com.navalbattle.design.FleetLine
import br.com.navalbattle.design.Paint
import br.com.navalbattle.design.Skin
import br.com.navalbattle.design.Naval
import br.com.navalbattle.design.NavalTheme
import br.com.navalbattle.game.Ability
import br.com.navalbattle.game.BlockOutcome
import br.com.navalbattle.game.NameFilter
import br.com.navalbattle.game.ReportContext
import br.com.navalbattle.game.ReportOutcome
import br.com.navalbattle.game.ReportReason
import br.com.navalbattle.game.UsernameOutcome
import br.com.navalbattle.game.displayOther
import br.com.navalbattle.game.isKnownTaunt
import br.com.navalbattle.game.parseBlockResult
import br.com.navalbattle.game.parseReportResult
import br.com.navalbattle.game.parseUsernameResult
import br.com.navalbattle.game.AchievementCareer
import br.com.navalbattle.game.AchievementEvent
import br.com.navalbattle.game.LaunchNoticeDecision
import br.com.navalbattle.game.LaunchVariant
import br.com.navalbattle.game.launchNoticeDecision
import br.com.navalbattle.game.launchNoticeKey
import br.com.navalbattle.game.achievementsFor
import br.com.navalbattle.game.backfill
import br.com.navalbattle.game.leaderboardScore
import br.com.navalbattle.game.AdPhase
import br.com.navalbattle.game.AdPlace
import br.com.navalbattle.game.AdRules
import br.com.navalbattle.game.AgeBand
import br.com.navalbattle.game.AgeRules
import br.com.navalbattle.game.ReviewPrompt
import br.com.navalbattle.game.AdShowOutcome
import br.com.navalbattle.game.DoubloonPack
import br.com.navalbattle.game.Badge
import br.com.navalbattle.game.EarnedBadge
import br.com.navalbattle.game.Coord
import br.com.navalbattle.game.FleetCodec
import br.com.navalbattle.game.GameMode
import br.com.navalbattle.game.GuidedEvent
import br.com.navalbattle.game.GuidedStep
import br.com.navalbattle.game.Rank
import br.com.navalbattle.game.ReferralInvite
import br.com.navalbattle.game.ReferralOutcome
import br.com.navalbattle.game.isValidReferralCodeShape
import br.com.navalbattle.game.normalizeReferralCode
import br.com.navalbattle.game.referralOutcome
import br.com.navalbattle.game.referralUnseenTotal
import br.com.navalbattle.game.WelcomeGift
import br.com.navalbattle.game.WeeklyOutcome
import br.com.navalbattle.game.WeeklyStatus
import br.com.navalbattle.game.weeklyCanClaim
import br.com.navalbattle.game.weeklyOutcome
import br.com.navalbattle.game.WelcomeOutcome
import br.com.navalbattle.game.nextGuidedStep
import br.com.navalbattle.game.shouldOfferGuided
import br.com.navalbattle.game.welcomeOutcome
import br.com.navalbattle.game.welcomeRetryDelayMs
import br.com.navalbattle.game.welcomeShouldRetry
import br.com.navalbattle.game.Match
import br.com.navalbattle.game.ReplayLine
import br.com.navalbattle.game.replayNetworkMatch
import br.com.navalbattle.game.sameBattleState
import br.com.navalbattle.game.shouldResync
import br.com.navalbattle.game.Opponent
import br.com.navalbattle.game.Phase
import br.com.navalbattle.game.PendingCredit
import br.com.navalbattle.game.ChargeRequest
import br.com.navalbattle.game.OnlineAwardQueue
import br.com.navalbattle.game.PendingAward
import br.com.navalbattle.game.PendingCredits
import br.com.navalbattle.game.QuickPractice
import br.com.navalbattle.game.BotLevel
import br.com.navalbattle.game.BotPersonas
import br.com.navalbattle.game.BotProfile
import br.com.navalbattle.game.BotRules
import br.com.navalbattle.game.BotReplay
import br.com.navalbattle.game.UpdatePrompt
import br.com.navalbattle.game.Wallet
import br.com.navalbattle.game.PremioState
import br.com.navalbattle.game.SeasonResult
import br.com.navalbattle.game.avisoCompra
import br.com.navalbattle.game.avisoPremio
import br.com.navalbattle.game.avisoTexto
import br.com.navalbattle.game.seasonJoinOutcome
import br.com.navalbattle.game.seasonJoinPrecheck
import br.com.navalbattle.game.seasonJoinPrice
import br.com.navalbattle.game.premioState
import br.com.navalbattle.game.vitrineIosVisivel
import br.com.navalbattle.game.vitrineVisivel
import br.com.navalbattle.game.isNetwork
import br.com.navalbattle.game.Profile
import br.com.navalbattle.game.QuickOfferKind
import br.com.navalbattle.i18n.I18n
import br.com.navalbattle.i18n.K
import br.com.navalbattle.i18n.Lang
import br.com.navalbattle.i18n.t
import br.com.navalbattle.game.Side
import br.com.navalbattle.ui.LanScreen
import br.com.navalbattle.ui.ScreenFrame
import br.com.navalbattle.ui.SystemBackHandler
import br.com.navalbattle.ui.BattleScreen
import br.com.navalbattle.ui.HandoffScreen
import br.com.navalbattle.ui.FeedbackFormScreen
import br.com.navalbattle.ui.FeedbackPopup
import br.com.navalbattle.ui.DailyPopup
import br.com.navalbattle.ui.ModePick
import br.com.navalbattle.ui.ModePickerSheet
import br.com.navalbattle.ui.FeedbackRewardPopup
import br.com.navalbattle.ui.GuidedOfferPopup
import br.com.navalbattle.ui.WelcomeGiftPopup
import br.com.navalbattle.ui.FriendsScreen
import br.com.navalbattle.ui.InviteBanner
import br.com.navalbattle.ui.LaunchNoticePopup
import br.com.navalbattle.ui.MilesPopup
import br.com.navalbattle.ui.RankedLockedPrompt
import br.com.navalbattle.ui.SeasonEndPopup
import br.com.navalbattle.ui.LeaderboardScreen
import br.com.navalbattle.ui.OnlineWaitingDialog
import br.com.navalbattle.ui.OpponentFoundPopup
import br.com.navalbattle.ui.MenuScreen
import br.com.navalbattle.ui.NamesScreen
import br.com.navalbattle.ui.OnlineScreen
import br.com.navalbattle.ui.PlacementScreen
import br.com.navalbattle.ui.ProfileScreen
import br.com.navalbattle.ui.NameResetPopup
import br.com.navalbattle.ui.PlayerSafetyHost
import br.com.navalbattle.ui.QuickOfferBanner
import br.com.navalbattle.ui.QuickOfferNotice
import br.com.navalbattle.ui.ReferralPopup
import br.com.navalbattle.ui.SettingsScreen
import br.com.navalbattle.ui.ReleaseNotesScreen
import br.com.navalbattle.ui.ResultScreen
import br.com.navalbattle.ui.SeasonPopup
import br.com.navalbattle.ui.SeasonResultPopup
import br.com.navalbattle.ui.ShipyardScreen
import br.com.navalbattle.ui.StoreScreen
import br.com.navalbattle.ui.SplashScreen
import br.com.navalbattle.ui.UpdatePopup
import br.com.navalbattle.ui.WelcomeScreen

/** Amigo visto há até 2 minutos conta como online (o app bate o ponto a cada minuto). */
const val ONLINE_SECS = 120

enum class Screen {
    SPLASH, WELCOME, MENU, SHIPYARD, STORE, PROFILE, SETTINGS, RELEASE_NOTES, LAN, ONLINE, NAMES,
    PLACEMENT, HANDOFF, BATTLE, RESULT, FRIENDS, LEADERBOARD, FEEDBACK,

    /** Partida por turnos com amigo (#140): lista, posicionamento, convite pronto e batalha. */
    ASYNC_LIST, ASYNC_PLACEMENT, ASYNC_INVITE, ASYNC_BATTLE
}

/** Para onde o "Voltar" do sistema leva em cada tela da partida por turnos (nulo = não trata aqui). */
internal fun asyncBackTarget(screen: Screen): Screen? = when (screen) {
    Screen.ASYNC_LIST -> Screen.ONLINE
    Screen.ASYNC_INVITE, Screen.ASYNC_BATTLE -> Screen.ASYNC_LIST
    else -> null
}

/** Tela que o toque num push abre, pelo `kind` que a Edge Function manda (#19); nulo = só abre o jogo. */
internal fun screenForPushKind(kind: String): Screen? = when (kind) {
    "friend_online" -> Screen.FRIENDS
    in asyncPushKinds -> Screen.ASYNC_LIST
    else -> null
}

/** Avisos da partida por turnos (#140), gravados pelas funções de supabase/async.sql. */
internal val asyncPushKinds = setOf("async_joined", "async_turn", "async_finished", "async_expired", "async_reminder")

/**
 * Push da partida por turnos tocado: leva à lista, menos no meio do posicionamento (perderia a frota) ou
 * de uma batalha por turnos (ela já se atualiza sozinha).
 */
internal fun asyncPushOpensList(current: Screen): Boolean =
    current != Screen.ASYNC_PLACEMENT && current != Screen.ASYNC_BATTLE

/** Chave (no Prefs do aparelho) dos tokens de dobrões já somados (#15). */
/** Prefixo do alvo de seguranca que e o adversario virtual (#112): nunca vai ao servidor. */
private const val VIRTUAL_PREFIX = "virtual:"

private const val DELIVERED_KEY = ProfileKeys.DOBROES_DELIVERED
private const val AWARDS_KEY = "online_awards_pending"
private const val CHARGE_REQUEST_KEY = "charge_request_pending"

/** Situação da recompensa de dobrões da partida online na tela de resultado (#34). */
enum class OnlineAwardUi { NONE, CHECKING, PAID, LIMIT, CAPPED, RETRY }

/** Faixa etária guardada (ADULT, TEEN, CHILD, UNKNOWN) e a hora da leitura (#49). Nunca a idade. */
private const val AGE_BAND_KEY = ProfileKeys.AGE_BAND
private const val AGE_CHECKED_KEY = ProfileKeys.AGE_CHECKED_AT
private const val REVIEW_LAST_KEY = ProfileKeys.REVIEW_LAST_ASK
private const val REVIEW_COUNT_KEY = ProfileKeys.REVIEW_ASK_COUNT
private const val REVIEW_STREAK_KEY = ProfileKeys.REVIEW_WIN_STREAK
private const val HOOK_SEEN_KEY = ProfileKeys.HOOK_FIRST_BOT_SEEN
private const val FUNNEL_FIRST_MATCH_KEY = ProfileKeys.FUNNEL_FIRST_MATCH
private const val FUNNEL_DEVICE_INTERNAL_KEY = ProfileKeys.FUNNEL_DEVICE_INTERNAL
private const val REVIEW_SETTLE_MS = 800L

/** Espera da confirmação do Google depois do anúncio (#29): 10 consultas a cada 2 s, cerca de 20 s. */
private const val AD_CONFIRM_TRIES = 10
private const val AD_CONFIRM_STEP_MS = 2000L

/** Qual popup de convite (#44) está aberto e com que dados. */
enum class ReferralPopupKind { ACCEPTED, INVITEE_PAID, INVITER_PAID }

data class ReferralPopupData(val kind: ReferralPopupKind, val name: String, val amount: Int)

class AppState(val profile: Profile, private val cloud: CloudApi) {
    var screen by mutableStateOf(Screen.SPLASH)

    /** Partida por turnos com amigo (#140): telas e RPCs `async_*`, atrás de `async_enabled`. */
    val async = AsyncPlay(
        profile,
        cloud,
        object : AuthedCaller {
            override suspend fun <T> authed(block: suspend (Session) -> CloudResult<T>): CloudResult<T> =
                this@AppState.authed(block)
        },
        scope = { uiScope },
        navigate = { screen = it }
    )

    /** Aba em que a Loja abre: 0 cascos, 1 camuflagens, 2 habilidades (o Estaleiro manda direto pra aba certa). */
    var storeAisle by mutableStateOf(0)

    /** Dia corrido de Brasília (UTC-3) — chave da oferta do dia, a mesma o dia todo. */
    private val brtDay: Long get() = (nowMillis() - 3 * 3_600_000L) / 86_400_000L

    /** Camuflagem com desconto hoje (nula se o comandante já tem todas). */
    val dailyOffer: Paint?
        get() = Paint.dailyOffer(brtDay) { profile.owns(it) }

    fun openStore(aisle: Int = 0, origin: FunnelAction = FunnelAction.STORE_VIEWED_OTHER) {
        storeAisle = aisle
        screen = Screen.STORE
        logFunnel(origin)
    }

    /**
     * Conta uma acao do funil (#137): so um contador diario no servidor, sem esperar e sem erro para o jogador.
     * Convidado e aparelho sem sessao: descartado.
     */
    fun logFunnel(action: FunnelAction) {
        Funnel.log(uiScope, profile.currentSession() != null) {
            authed { s -> cloud.logFunnelEvent(s, action.event, action.origin, platformName) }
        }
    }
    var mode by mutableStateOf(GameMode.entries.firstOrNull { it.name == profile.lastMode } ?: GameMode.CLASSIC)

    /** Etapa "Escolha o modo" aberta — de onde veio decide o que acontece depois. */
    var modePick by mutableStateOf<ModePick?>(null)

    /** Abre a escolha de modo antes de começar a forma de jogar escolhida no deque. */
    fun pickMode(target: ModePick) {
        modePick = target
    }

    /** Muda o modo e guarda como o último usado (vem marcado da próxima vez). */
    fun chooseMode(value: GameMode) {
        mode = value
        profile.setLastMode(value.name)
    }

    fun confirmMode(value: GameMode) {
        val target = modePick ?: return
        modePick = null
        chooseMode(value)
        when (target) {
            ModePick.Ai -> newMatch(Opponent.AI)
            ModePick.Local -> newMatch(Opponent.LOCAL)
            ModePick.LAN -> screen = Screen.LAN
            is ModePick.Friend -> {
                val ranked = friendRanked && friendRankedAllowed
                // ranqueada exige adesão à temporada: sem passe, mostra o aviso da temporada
                if (ranked && !canPlayRanked) {
                    rankedLockedPrompt = true
                    return
                }
                createOnlineRoom(invitedId = target.friendId, ranked = ranked)
                screen = Screen.ONLINE
            }
        }
    }
    var match by mutableStateOf<Match?>(null)

    /** O visual em uso — linha de casco e camuflagem — vem do perfil gravado no aparelho. */
    val skin: Skin
        get() = Skin(Paint.of(profile.equipped), FleetLine.of(profile.equippedFleet))

    /** Quem deve pegar o aparelho para posicionar a própria frota. */
    var handoffSide by mutableStateOf(Side.PLAYER)

    /** Trilha ligada. Os efeitos de combate continuam tocando de qualquer jeito. */
    var musicOn by mutableStateOf(profile.musicOn)

    /** Já existe uma versão mais nova publicada na faixa em que o comandante está. */
    var updateAvailable by mutableStateOf(false)

    /** Novidades das versões publicadas depois da instalada — a janela de atualização lista. */
    var updateNotes by mutableStateOf<List<AppRelease>>(emptyList())
        private set

    /**
     * Junta a tabela de novidades do servidor com a loja. Android: avisa quando a Play
     * confirma a atualização para este aparelho (a janela não aparece enquanto o
     * Google revisa) — ou, instalado fora da Play, quando a tabela tem versão nova.
     * iPhone: a tabela decide (ios_live só é marcado quando a App Store já oferece a versão,
     * conferido pelo lookup do iTunes: itunes.apple.com/lookup?id=6827258132&country=br).
     */
    suspend fun checkForUpdate() {
        // no retorno ao app vale no máximo uma consulta a cada 5 min (UpdatePrompt)
        val now = nowMillis()
        if (!UpdatePrompt.shouldRecheck(lastUpdateCheckAt, now)) return
        lastUpdateCheckAt = now
        val notes = (cloud.recentReleases(platformName) as? CloudResult.Ok)?.value.orEmpty()
            .filter { isNewerVersion(it.versionName, appVersionName) }
        val store = checkUpdateAvailable()
        updateNotes = notes
        newestUpdateVersion = UpdatePrompt.newestOf(notes.map { it.versionName })
        updateAvailable = when {
            store != null -> store
            else -> notes.isNotEmpty()
        }
    }

    private var lastUpdateCheckAt = 0L

    /** Maior versão nova vista na última consulta; nula quando só a loja avisa. */
    var newestUpdateVersion by mutableStateOf<String?>(null)
        private set

    /** O popup de atualização deve estar na tela: há versão nova e ela ainda não foi dispensada. */
    val updatePopupPending: Boolean
        get() = UpdatePrompt.shouldShowUpdate(updateAvailable, newestUpdateVersion, dismissedUpdateVersion)

    /** "Depois" / "Atualizar": só volta quando surgir versão maior que esta. */
    fun dismissUpdatePopup() {
        dismissedUpdateVersion = UpdatePrompt.dismissMark(newestUpdateVersion)
    }

    /** Toque na faixa do menu: mostra o popup de novo. */
    fun reopenUpdatePopup() {
        dismissedUpdateVersion = null
    }

    /**
     * Para onde ir depois da abertura: direto ao deque para quem já tem conta ou já
     * escolheu jogar como convidado; senão, pergunta uma vez na tela de boas-vindas.
     */
    fun afterSplash() {
        startOpenFunnel()
        screen = if (profile.signedIn || profile.welcomeDone) Screen.MENU else Screen.WELCOME
        maybeOfferGuided()
    }

    // ---------------- primeira partida guiada e presente de boas-vindas (#43) ----------------

    /** Passo da guiada em curso; nulo fora dela (ou depois de pular/terminar). */
    var guidedStep by mutableStateOf<GuidedStep?>(null)
        private set

    /** "Primeira missão" aberta no menu: começar ou pular. */
    var guidedOffer by mutableStateOf(false)
        private set

    /** Presente pago agora: o popup mostra o valor devolvido pelo servidor. */
    var welcomeGiftPaid by mutableStateOf<WelcomeGift?>(null)
        private set

    /** Convidado terminou a guiada: o popup diz para entrar na conta; o resgate fica guardado. */
    var welcomeGuestNotice by mutableStateOf(false)
        private set

    private var guidedReplay = false

    /** Chamado ao chegar ao menu: oferece a guiada a quem nunca jogou e ainda não a fez nem pulou. */
    fun maybeOfferGuided() {
        if (screen != Screen.MENU || match != null) return
        if (shouldOfferGuided(profile.matches, profile.guidedDone)) guidedOffer = true
    }

    /** Começa a guiada: Clássico contra a IA no nível fácil, sem mexer no último modo escolhido. */
    fun startGuidedMatch(replay: Boolean = false) {
        guidedOffer = false
        guidedReplay = replay
        botSession = null
        opponentProfile = null
        mode = GameMode.CLASSIC
        match = Match(GameMode.CLASSIC, Opponent.AI, easyAi = true)
        guidedStep = GuidedStep.PLACE
        screen = Screen.PLACEMENT
    }

    /** "Pular", na oferta ou em qualquer passo: encerra as dicas e entrega o presente. */
    fun skipGuided() {
        guidedOffer = false
        if (guidedStep == null) {
            // pulou na oferta, sem partida: só marca e resgata
            finishGuided()
        } else {
            guidedEvent(GuidedEvent.SKIPPED)
        }
    }

    fun guidedEvent(event: GuidedEvent) {
        val current = guidedStep ?: return
        val next = nextGuidedStep(current, event)
        if (next == GuidedStep.DONE) finishGuided() else guidedStep = next
    }

    private fun finishGuided() {
        guidedStep = null
        if (guidedReplay) {
            guidedReplay = false
            return
        }
        profile.markGuidedDone()
        uiScope?.launch { runWelcomeClaim() }
    }

    fun closeWelcomePopups() {
        welcomeGiftPaid = null
        welcomeGuestNotice = false
    }

    /** Há um pedido do presente em andamento: o login e o retry não pedem duas vezes ao mesmo tempo (#72). */
    private var welcomeClaiming = false

    /** Há uma sequência de novas tentativas rodando; uma por vez (#72). */
    private var welcomeRetryRunning = false

    /** Pede o presente ao servidor. Convidado guarda o pedido para o primeiro login. */
    suspend fun runWelcomeClaim() {
        if (!profile.signedIn) {
            profile.savePendingWelcome(true)
            welcomeGuestNotice = true
            return
        }
        if (welcomeClaiming) return  // a segunda resposta (already) não pode apagar o pendente/popup da primeira
        welcomeClaiming = true
        try {
            claimWelcomeOnce()
        } finally {
            welcomeClaiming = false
        }
    }

    private suspend fun claimWelcomeOnce() {
        if (!ensureWallet()) {
            profile.savePendingWelcome(true)
            scheduleWelcomeRetry()
            return
        }
        val gift = (authed { session -> cloud.claimWelcomeGift(session) } as? CloudResult.Ok)?.value
        val outcome = welcomeOutcome(gift)
        if (welcomeShouldRetry(outcome)) {
            profile.savePendingWelcome(true)
            scheduleWelcomeRetry()
            return
        }
        profile.savePendingWelcome(false)
        if (outcome == WelcomeOutcome.PAID && gift != null) {
            profile.setServerBalance(gift.balance)
            loadMiles()
            welcomeGiftPaid = gift
        }
    }

    /**
     * Com o app aberto, tenta pagar de novo o presente que ficou pendente (até 3 vezes, 3s, 10s e 30s) em vez de
     * esperar a reabertura (#72). Reconfere a conta antes de cada pedido: sair no meio cancela a sequência.
     */
    private fun scheduleWelcomeRetry() {
        if (welcomeRetryRunning) return
        val scope = uiScope ?: return
        welcomeRetryRunning = true
        val account = profile.accountId
        scope.launch {
            try {
                var attempt = 0
                while (true) {
                    val wait = welcomeRetryDelayMs(attempt) ?: break
                    delay(wait)
                    if (!profile.signedIn || profile.accountId != account || !profile.welcomePending) break
                    runWelcomeClaim()
                    if (!profile.welcomePending) break
                    attempt++
                }
            } finally {
                welcomeRetryRunning = false
            }
        }
    }

    /** Depois de entrar, abrir o app ou voltar do segundo plano com conta: resgata o presente que ficou pendente. */
    suspend fun claimPendingWelcome() {
        if (profile.welcomePending && profile.signedIn) runWelcomeClaim()
    }

    // ---------------- convide um amigo (#44) ----------------

    /** Código de convite desta conta; nulo até o servidor responder (ou sem conta). */
    var referralCode by mutableStateOf<String?>(null)
        private set

    /** Convites que esta conta fez e o que já rendeu (`referral_status`). */
    var referralInvites by mutableStateOf<List<ReferralInvite>>(emptyList())
        private set

    /** Popup aberto: convite aceito, convidado premiado ou quem convidou premiado. */
    var referralPopup by mutableStateOf<ReferralPopupData?>(null)
        private set

    suspend fun loadReferralCode() {
        if (!profile.signedIn || referralCode != null) return
        referralCode = (authed { s -> cloud.referralMyCode(s) } as? CloudResult.Ok)?.value?.takeIf { it.isNotBlank() }
    }

    /** Digita o código de um amigo. A forma errada nem vai à rede; o servidor decide o resto e cria a amizade. */
    suspend fun redeemReferral(text: String): ReferralOutcome {
        if (!isValidReferralCodeShape(text)) return ReferralOutcome.INVALID
        val r = (authed { s -> cloud.referralRedeem(s, normalizeReferralCode(text)) } as? CloudResult.Ok)?.value
        val outcome = referralOutcome(r)
        if (outcome == ReferralOutcome.OK && r != null) {
            referralPopup = ReferralPopupData(ReferralPopupKind.ACCEPTED, r.inviterName, 0)
            refreshFriendships()
        }
        return outcome
    }

    /** Depois da recompensa online: o servidor paga o convite se esta sala valer (1ª partida com combate). */
    private suspend fun settleReferral(matchId: String) {
        val r = (authed { s -> cloud.referralSettle(s, matchId) } as? CloudResult.Ok)?.value ?: return
        if (r.status == "paid" && r.doubloons > 0) {
            profile.setServerBalance(r.balance)
            referralPopup = ReferralPopupData(ReferralPopupKind.INVITEE_PAID, "", r.doubloons)
        }
    }

    /** Ao abrir o menu com conta: lê os convites feitos e avisa dos prêmios ainda não vistos. */
    suspend fun loadReferralStatus() {
        if (!profile.signedIn) return
        val list = (authed { s -> cloud.referralStatus(s) } as? CloudResult.Ok)?.value ?: return
        referralInvites = list
        val total = referralUnseenTotal(list)
        if (total > 0) {
            refreshBalance()
            if (referralPopup == null) referralPopup = ReferralPopupData(ReferralPopupKind.INVITER_PAID, "", total)
        }
    }

    fun closeReferralPopup() {
        val popup = referralPopup ?: return
        referralPopup = null
        if (popup.kind == ReferralPopupKind.INVITER_PAID) {
            referralInvites = referralInvites.map { it.copy(unseen = false) }
            uiScope?.launch { authed { s -> cloud.referralAck(s) } }
        }
    }

    fun newMatch(opponent: Opponent) {
        botSession = null
        opponentProfile = null
        match = Match(mode, opponent)
        // no modo local os dois se identificam antes de posicionar as frotas
        screen = if (opponent == Opponent.LOCAL) Screen.NAMES else Screen.PLACEMENT
    }

    /**
     * Única troca de mãos do jogo: cobre a tela entre o posicionamento de um
     * comandante e o do outro. A batalha em si corre toda na mesma tela.
     */
    /** Mesmo aparelho, horizontal: troca o quadro de cada comandante de lado ("⇄"). */
    var localSidesSwapped by mutableStateOf(false)

    fun handoffToPlacement(side: Side) {
        handoffSide = side
        screen = Screen.HANDOFF
    }

    fun quitToMenu() {
        // avisa o outro aparelho antes de fechar, para ele não ficar esperando a
        // vez de alguém que já saiu — quem ficou leva a vitória na hora
        when (match?.opponent) {
            Opponent.LAN -> {
                link.send(Protocol.QUIT)
                // send() escreve numa thread à parte; um respiro curto garante que o
                // aviso saia no fio antes de fecharmos o socket embaixo dele
                val scope = uiScope
                if (scope != null) {
                    scope.launch { delay(200); closeLink() }
                } else {
                    closeLink()
                }
            }

            Opponent.ONLINE -> {
                // sair de uma ranqueada antes do fim é derrota cheia (critério 4 de
                // record_ranked_result) — o relato usa o id da sala já fotografado,
                // então segue mesmo com o link fechado logo abaixo
                val m = match
                if (m != null && m.phase != Phase.RESULT && onlineMatchRanked && !rankedResultSent) {
                    uiScope?.launch { reportRankedResult(victory = false, accuracy = 0, shipsLeft = 0) }
                }
                onlineLink.send(Protocol.QUIT)
                onlineLink.finish("abandoned")
                closeOnline()
            }

            else -> if (practiceWhileSearching) {
                // sair do treino para o menu fecha a sala rápida
                onlineLink.finish("abandoned")
                closeOnline()
            }
        }
        // adversario virtual (#105): sair antes do fim e derrota (na ranqueada, o servidor aplica o Elo)
        botSession?.let { bs ->
            if (match?.phase != Phase.RESULT && !botReported) {
                uiScope?.launch { reportBotResultFor(bs, false) }
                logAbandonedFirstMatch(vsBot = true)
                noteReviewDefeat()
            }
        }
        if (match?.opponent == Opponent.ONLINE && match?.phase != Phase.RESULT) {
            logAbandonedFirstMatch(vsBot = false)
            noteReviewDefeat()
        }
        firstMatchHookFor = null
        match = null
        guidedStep = null
        guidedReplay = false
        screen = Screen.MENU
        askReviewSoon()
    }

    // ---------------- Batalha do Dia (#138) ----------------

    private val dailyBattlePrefs = Prefs()

    /** Último dia jogado e o resultado, só do aparelho. Nulo = nunca jogou. */
    var dailyBattleRecord by mutableStateOf(DailyBattle.decode(dailyBattlePrefs.getString(ProfileKeys.DAILY_BATTLE, "")))
        private set

    /** A partida em curso é a Batalha do Dia (identidade da partida) e de que dia (fixo ao começar, vale virar a meia-noite). */
    var dailyBattleMatch by mutableStateOf<Match?>(null)
        private set
    private var dailyBattleDay = 0L

    val dailyBattleToday: Long get() = DailyBattle.dayOf(nowMillis())

    val dailyBattlePlayedToday: Boolean get() = DailyBattle.playedToday(dailyBattleRecord, dailyBattleToday)

    private fun saveDailyBattle(r: DailyBattle.Record) {
        dailyBattleRecord = r
        dailyBattlePrefs.putString(ProfileKeys.DAILY_BATTLE, DailyBattle.encode(r))
    }

    /** Abre o posicionamento da Batalha do Dia: Clássico contra a IA com o sorteio do dia (frota inimiga igual para todos). */
    fun startDailyBattle() {
        val today = dailyBattleToday
        if (DailyBattle.playedToday(dailyBattleRecord, today)) return
        botSession = null
        opponentProfile = null
        val m = Match(GameMode.CLASSIC, Opponent.AI, random = DailyBattle.random(today))
        dailyBattleDay = today
        dailyBattleMatch = m
        match = m
        screen = Screen.PLACEMENT
    }

    /** A batalha começou: gasta a tentativa do dia (abandonar ou fechar o app no meio não dá outra). */
    fun noteDailyBattleStarted(m: Match) {
        if (m !== dailyBattleMatch || DailyBattle.playedToday(dailyBattleRecord, dailyBattleDay)) return
        saveDailyBattle(DailyBattle.started(dailyBattleDay))
    }

    /** Fim da Batalha do Dia: grava o placar (vitória, tiros e a sequência deles, #169) para o menu e o compartilhamento. */
    fun noteDailyBattleFinished(m: Match) {
        if (m !== dailyBattleMatch || m.winner == null) return
        val won = m.winner == m.mySide && !m.forfeitedBySelf
        saveDailyBattle(DailyBattle.finished(dailyBattleDay, won, m.shotsOf(m.mySide), DailyBattle.sequenceOf(m.playerShotLog)))
    }

    /** Compartilha só o placar do dia (número, resultado, tiros e um emoji por tiro, sem coordenada, e o link da Play no Android) pela folha do sistema. */
    fun shareDailyBattle() {
        val r = dailyBattleRecord ?: return
        DailyBattle.shareText(r, I18n.lang, dailyBattleStoreLink)?.let { shareText(it) }
    }

    // ---------------- avaliação na Play (#45) ----------------

    private val reviewPrefs = Prefs()

    /** Vitória que acabou de ser contada na carreira; o pedido só sai ao voltar ao menu. */
    private var reviewCandidate: Boolean? = null  // nulo = sem vitória pendente; valor = subiu de patente

    /** Nova partida (resultado novo): descarta vitória pendente de antes, para derrota nunca herdar o pedido. */
    fun clearReviewCandidate() {
        reviewCandidate = null
    }

    /** A tela de resultado avisa: a vitória já entrou na carreira (e se subiu de patente). Soma à sequência de vitórias (#136). */
    fun noteReviewCandidate(rankedUp: Boolean) {
        reviewCandidate = rankedUp
        reviewPrefs.putInt(REVIEW_STREAK_KEY, reviewPrefs.getInt(REVIEW_STREAK_KEY, 0) + 1)
    }

    /** Derrota (ou saída) numa partida que conta: a sequência de vitórias do pedido de avaliação volta a zero (#136). */
    fun noteReviewDefeat() {
        if (reviewPrefs.getInt(REVIEW_STREAK_KEY, 0) != 0) reviewPrefs.putInt(REVIEW_STREAK_KEY, 0)
    }

    /**
     * Ao voltar ao menu depois de uma vitória, avalia [ReviewPrompt.shouldAsk] e pede a avaliação
     * da Play. Espera o menu assentar; com outro popup na tela, fora do menu ou com o app em
     * segundo plano, desiste sem gravar nada (a próxima vitória tenta de novo). As marcas vão
     * antes do pedido; nada bloqueia o jogo e a falta de retorno é normal.
     */
    private fun askReviewSoon() {
        val rankedUp = reviewCandidate ?: return
        reviewCandidate = null
        if (!StoreReview.supported) return
        uiScope?.launch {
            delay(REVIEW_SETTLE_MS)
            if (screen != Screen.MENU || match != null || !AppForeground.active) return@launch
            if (otherPopupShowing || dailyPopupOpen) return@launch
            val now = nowMillis()
            val ask = ReviewPrompt.shouldAsk(
                totalWins = profile.wins,
                rankedUp = rankedUp,
                wonLast = true,
                lastAskMillis = reviewPrefs.getString(REVIEW_LAST_KEY, "").toLongOrNull() ?: 0L,
                askCount = reviewPrefs.getInt(REVIEW_COUNT_KEY, 0),
                now = now,
                isTest = isTestLabDevice(),
                winStreak = reviewPrefs.getInt(REVIEW_STREAK_KEY, 0),
                careerMatches = profile.matches
            )
            if (!ask) return@launch
            reviewPrefs.putBatch(PrefsBatch().apply {
                putString(REVIEW_LAST_KEY, now.toString())
                putInt(REVIEW_COUNT_KEY, reviewPrefs.getInt(REVIEW_COUNT_KEY, 0) + 1)
            })
            // conta PEDIDOS feitos, nao dialogos exibidos (a loja nao avisa se mostrou)
            logFunnel(if (rankedUp) FunnelAction.REVIEW_REQUESTED_RANKUP else FunnelAction.REVIEW_REQUESTED_WIN)
            StoreReview.request {}
        }
    }

    // ---------------- gancho do fim da 1ª partida (#135) e funil (#137) ----------------

    /** Partida cujo cartão do gancho está na tela de resultado (nula = nenhum). Marca gravada ao exibir. */
    var firstMatchHookFor by mutableStateOf<Match?>(null)
        private set

    /** O "Desafio de amanhã" do cartão já foi tocado nesta exibição (o lembrete ficou ligado). */
    var hookChallengeDone by mutableStateOf(false)
        private set

    /** O cartão está na tela: conta como popup aberto, então o pedido de avaliação e o check-in diário esperam. */
    val firstMatchHookOpen: Boolean get() = firstMatchHookFor != null && screen == Screen.RESULT

    /**
     * Chamada pela tela de resultado ANTES de a partida entrar na carreira ([careerMatches] = partidas concluídas
     * até aqui). Decide o gancho ([FirstMatchHook.shouldShow]) e conta o `first_match_end` do funil, uma vez por
     * aparelho. [vsBot] só vale com o adversário virtual; [online] é partida contra humano pela internet.
     */
    fun onMatchResult(match: Match, careerMatches: Int, vsBot: Boolean, online: Boolean, victory: Boolean, abandoned: Boolean) {
        // cartao da partida anterior nunca fica velho (revanche): so este caminho volta a exibi-lo
        firstMatchHookFor = null
        if ((vsBot || online) && careerMatches == 0 && reviewPrefs.getInt(FUNNEL_FIRST_MATCH_KEY, 0) == 0) {
            reviewPrefs.putInt(FUNNEL_FIRST_MATCH_KEY, 1)
            logFunnel(FunnelAction.firstMatchEnd(vsBot, victory, abandoned))
        }
        val seen = reviewPrefs.getInt(HOOK_SEEN_KEY, 0) == 1
        if (!FirstMatchHook.shouldShow(careerMatches, seen, vsBot, abandoned, isTestLabDevice())) return
        reviewPrefs.putInt(HOOK_SEEN_KEY, 1)
        hookChallengeDone = false
        firstMatchHookFor = match
        logFunnel(if (victory) FunnelAction.HOOK_SHOWN_WIN else FunnelAction.HOOK_SHOWN_LOSS)
    }

    /** Toque numa das ações do cartão: conta o evento (origem = resultado) e roda a ação. */
    fun onHookAction(action: HookAction, victory: Boolean) {
        when (action) {
            HookAction.REMATCH -> {
                logFunnel(if (victory) FunnelAction.HOOK_REMATCH_WIN else FunnelAction.HOOK_REMATCH_LOSS)
            }
            HookAction.CHALLENGE -> {
                logFunnel(if (victory) FunnelAction.HOOK_CHALLENGE_WIN else FunnelAction.HOOK_CHALLENGE_LOSS)
                // o "desafio de amanha" e o lembrete diario que ja existe: liga e pede a permissao agora, em contexto,
                // depois do toque (no iPhone o cartao nem oferece a acao)
                setReminder(true)
                hookChallengeDone = true
            }
            HookAction.INVITE -> {
                logFunnel(if (victory) FunnelAction.HOOK_INVITE_WIN else FunnelAction.HOOK_INVITE_LOSS)
                logFunnel(FunnelAction.INVITE_SHARED_HOOK)
            }
        }
    }

    // ---------------- contadores anonimos da abertura (#186) ----------------

    private var openFunnelSending = false

    private fun openSlots(): Map<OpenSlot, Int> = OpenSlot.entries.associateWith { reviewPrefs.getInt(it.key, 0) }

    /**
     * Abertura do app: na instalacao nova marca o `first_open` (instalacao antiga fica toda encerrada, nada sai) e
     * envia o que estiver pendente. Chamada antes de decidir entre boas-vindas e menu ([afterSplash]).
     */
    private fun startOpenFunnel() {
        if (!OpenFunnel.enabled(testLabDevice)) return
        val legacy = OpenFunnel.isLegacy(profile.signedIn, profile.welcomeDone, profile.matches)
        OpenFunnel.onOpen(reviewPrefs.getInt(OpenSlot.FIRST.key, 0), legacy).forEach { (slot, value) ->
            reviewPrefs.putInt(slot.key, value)
        }
        flushOpenFunnel()
    }

    /** Uma etapa da abertura aconteceu: so a 1a vez por instalacao conta; envia ja (sem rede, fica pendente). */
    fun recordOpen(event: OpenEvent) {
        if (!OpenFunnel.enabled(testLabDevice)) return
        OpenFunnel.record(reviewPrefs.getInt(event.slot.key, 0), event)?.let { reviewPrefs.putInt(event.slot.key, it) }
        flushOpenFunnel()
    }

    /** Fim de qualquer partida: a 1a do convidado conta; e a hora de reenviar o que ficou pendente sem rede. */
    fun onOpenFunnelMatchEnd(opponent: Opponent) {
        val event = if (profile.signedIn) null else OpenFunnel.guestMatch(opponent)
        if (event != null) recordOpen(event) else flushOpenFunnel()
    }

    /** Login que deu certo (e-mail, conta nova, Google, Apple): origem = ja era convidado ou veio da boas-vindas. */
    private fun recordLoginOk() = recordOpen(OpenFunnel.loginEvent(guestChosen = profile.welcomeDone))

    /**
     * Envia as etapas pendentes, uma por vez, sem esperar e sem erro para o jogador. Falhou (sem rede, servidor sem a
     * funcao): para e tenta de novo na proxima abertura ou no proximo fim de partida. Conta no dia em que chega.
     */
    private fun flushOpenFunnel() {
        val scope = uiScope ?: return
        if (openFunnelSending || !OpenFunnel.enabled(testLabDevice)) return
        if (OpenFunnel.toSend(openSlots()).isEmpty()) return
        openFunnelSending = true
        scope.launch {
            try {
                // um por vez, relendo o estado: o que acontecer durante o envio (ex.: login) entra na mesma rodada
                while (true) {
                    val event = OpenFunnel.toSend(openSlots()).firstOrNull() ?: break
                    val today = brtDay
                    val backlog = if (event.slot == OpenSlot.LOGIN) OpenFunnel.backlog(openSlots(), today) else emptyList()
                    val interno = reviewPrefs.getInt(FUNNEL_DEVICE_INTERNAL_KEY, 0) == 1
                    val r = if (profile.currentSession() != null) {
                        authed { s -> cloud.logFunnelOpen(s, event.event, event.origin, platformName, interno, backlog) }
                    } else {
                        cloud.logFunnelOpen(null, event.event, event.origin, platformName, interno, backlog)
                    }
                    if (r !is CloudResult.Ok) break
                    if (r.value) reviewPrefs.putInt(FUNNEL_DEVICE_INTERNAL_KEY, 1)
                    reviewPrefs.putInt(event.slot.key, OpenFunnel.sent(event, today, r.value))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // fica pendente; nada a fazer
            } finally {
                openFunnelSending = false
            }
        }
    }

    /** Conta um fim de partida abandonada (saiu no meio) como `first_match_end`, uma vez por aparelho e só com carreira zerada. */
    private fun logAbandonedFirstMatch(vsBot: Boolean) {
        if (profile.matches != 0 || reviewPrefs.getInt(FUNNEL_FIRST_MATCH_KEY, 0) != 0) return
        reviewPrefs.putInt(FUNNEL_FIRST_MATCH_KEY, 1)
        logFunnel(FunnelAction.firstMatchEnd(vsBot, won = false, abandoned = true))
    }

    // ---------------- partida na rede local ----------------

    /** Corrotina da interface, para trazer as mensagens da rede para a thread da tela. */
    var uiScope: CoroutineScope? = null

    var linkState by mutableStateOf(LinkState.IDLE)
        private set
    var foundGames by mutableStateOf<List<LanGame>>(emptyList())
        private set

    /** Revanche em rede: os dois lados precisam pedir antes de a partida recomeçar. */
    var rematchRequestedByMe by mutableStateOf(false)
        private set
    var rematchRequestedByOpponent by mutableStateOf(false)
        private set

    /** O adversário saiu da partida (QUIT) — o relatório diz isso em vez de "ligação caiu". */
    var opponentQuit by mutableStateOf(false)
        private set

    private val link = LanLink()

    private fun onMain(block: () -> Unit) {
        val scope = uiScope
        if (scope == null) block() else scope.launch { block() }
    }

    /**
     * Anuncia a partida no Wi-Fi e espera alguém entrar. Quem hospeda joga primeiro.
     * [gameName] é só o rótulo que aparece na busca do outro aparelho — o nome do
     * comandante em si viaja à parte, no aperto de mão inicial.
     */
    fun hostGame(gameName: String) {
        link.close()
        linkState = LinkState.HOSTING
        val label = gameName.trim().take(24).ifBlank { t(K.LAN_DEFAULT_NAME, profile.displayName) }
        link.host(
            name = label,
            onState = { s -> onMain { onLinkState(s, Side.PLAYER) } },
            onLine = { line -> onMain { onLine(line) } }
        )
    }

    fun searchGames() {
        link.close()
        foundGames = emptyList()
        linkState = LinkState.SEARCHING
        link.search(
            onFound = { list -> onMain { foundGames = list } },
            onState = { s -> onMain { linkState = s } }
        )
    }

    fun joinGame(game: LanGame) {
        link.join(
            game = game,
            onState = { s -> onMain { onLinkState(s, Side.ENEMY) } },
            onLine = { line -> onMain { onLine(line) } }
        )
    }

    fun closeLink() {
        link.close()
        linkState = LinkState.IDLE
        foundGames = emptyList()
        rematchRequestedByMe = false
        rematchRequestedByOpponent = false
    }

    /** Conectou: abre a partida deste lado e se apresenta ao adversário. */
    private fun onLinkState(state: LinkState, side: Side) {
        linkState = state
        if (state != LinkState.CONNECTED) return
        startLanMatch(side)
    }

    /** Abre uma partida em rede — na primeira ligação e em toda revanche seguinte. */
    private fun startLanMatch(side: Side) {
        opponentProfile = null
        opponentQuit = false
        val m = Match(mode, Opponent.LAN, mySide = side)
        m.setName(side, profile.displayName)
        match = m
        link.send(Protocol.hello(profile.displayName, mode.name))
        screen = Screen.PLACEMENT
    }

    // ---------------- partida online (internet) ----------------

    var onlineLinkState by mutableStateOf(LinkState.IDLE)
        private set

    /** A última sala de convite falhou porque o amigo recusou (lido junto com FAILED). */
    val onlineInviteDeclined: Boolean get() = onlineLink.inviteDeclined

    /** Código da sala de amigo, para mostrar na tela enquanto espera alguém entrar. */
    var onlineCode by mutableStateOf<String?>(null)
        private set

    /**
     * true quando a sala aberta mirou um amigo específico — nesse caso o código é só
     * controle interno (o convidado recebe o convite direto por popup, sem precisar
     * digitar nada), então a tela de espera não deve mostrá-lo.
     */
    var onlineInvitedFriend by mutableStateOf(false)
        private set

    var friendResults by mutableStateOf<List<CommanderHit>>(emptyList())
        private set
    var friendships by mutableStateOf<List<Friendship>>(emptyList())
        private set

    private val onlineLink: OnlineLink by lazy {
        OnlineLink(CloudRoomApi(cloud), uiScope!!) { renewResult() }.also { link ->
            link.onResync = { log, stamp -> onMain { onResyncLog(log, stamp) } }
        }
    }

    /**
     * Cria uma sala de amigo — quem cria sempre joga primeiro. Com [invitedId], mira
     * a sala num amigo específico: ele vê o convite como banner em qualquer tela do
     * jogo, em vez de precisar digitar um código.
     */
    fun createOnlineRoom(invitedId: String? = null, ranked: Boolean = false) {
        val session = profile.currentSession() ?: return
        if (!hasMileOrPrompt()) return
        onlineLink.close()
        onlineCode = null
        onlineInvitedFriend = invitedId != null
        onlineLink.createRoom(
            session = session,
            mode = mode.name,
            invitedId = invitedId,
            ranked = ranked,
            onState = { s, side -> onMain { onOnlineState(s, side) } },
            onCode = { code -> onMain { onlineCode = code } },
            onLine = { line -> onMain { onLine(line) } }
        )
    }

    /**
     * Procura uma partida rápida aberta; se não achar, fica esperando a própria.
     * Ranqueada só pareia com outra ranqueada — o toggle [rankedMode] decide, mas
     * só vale de verdade se a temporada corrente já foi aceita (ver [seasonPopupNeeded]).
     */
    fun startQuickMatchOnline() {
        val session = profile.currentSession() ?: return
        if (!hasMileOrPrompt()) return
        onlineLink.close()
        onlineCode = null
        onlineInvitedFriend = false
        practiceWhileSearching = false
        practiceSwitchSide = null
        botSession = null
        quickSearchStartedAt = nowMillis()
        val rankedSearch = rankedMode && !seasonPopupNeeded
        onlineLink.quickMatch(
            session = session,
            mode = mode.name,
            ranked = rankedSearch,
            onState = { s, side -> onMain { onOnlineState(s, side) } },
            onLine = { line -> onMain { onLine(line) } }
        )
        // adversario virtual (#105): so arma se o servidor ligar para esta conta; app/servidor antigo = nada acontece
        val suppress = botSuppressNextArm
        botSuppressNextArm = false
        if (!suppress) armBotWatch(rankedSearch)
    }

    /** Entra numa sala de amigo pelo código que ele compartilhou por fora do jogo. */
    fun joinOnlineByCode(code: String) {
        val session = profile.currentSession() ?: return
        if (!hasMileOrPrompt()) return
        onlineLink.close()
        onlineLink.joinByCode(
            session = session,
            code = code,
            onState = { s, side -> onMain { onOnlineState(s, side) } },
            onLine = { line -> onMain { onLine(line) } }
        )
    }

    fun closeOnline() {
        onlineLink.close()
        botWatchJob?.cancel()
        botWatchJob = null
        botExpected = false
        quickSearchStartedAt = 0L
        practiceWhileSearching = false
        practiceSwitchSide = null
        practiceLines.clear()
        onlineLinkState = LinkState.IDLE
        onlineCode = null
        onlineInvitedFriend = false
        rematchRequestedByMe = false
        rematchRequestedByOpponent = false
        selfPausedAtMillis = null
        stopOpponentPauseWatch()
    }

    /** Cancela a busca de partida rápida ou a sala aberta esperando alguém aceitar. */
    fun cancelOnlineWait() {
        if (onlineLinkState != LinkState.SEARCHING && onlineLinkState != LinkState.HOSTING) return
        onlineLink.finish("abandoned")
        closeOnline()
    }

    /** Aviso "sua sessão expirou" no Perfil, enquanto o refresh recusado não for trocado por um login novo (#160). */
    var sessionExpiredNotice by mutableStateOf<String?>(null)
        private set

    private val sessionExpiryGate = SessionExpiryGate()

    /**
     * Único caminho da sessão que não renova (#160): sala, partida rápida, entrar por código e chamadas
     * por [authed] caem aqui. Para o link e o `botWatch` e abre o Perfil com o aviso [K.AUTH_EXPIRED]; a
     * conta continua no aparelho, só a sessão caiu. [background] (chamada que o jogador não pediu, como o
     * Placar ou a sincronização) não tira ninguém de partida nem de tela que não seja de menu.
     */
    private val sessionExpiredScreens = setOf(Screen.MENU, Screen.ONLINE, Screen.FRIENDS, Screen.LEADERBOARD, Screen.ASYNC_LIST)

    private fun onSessionExpired(background: Boolean = false) {
        sessionExpiredNotice = t(K.AUTH_EXPIRED)
        if (background && (match != null || screen !in sessionExpiredScreens)) return
        closeOnline()
        if (match == null) screen = Screen.PROFILE
    }

    private fun onOnlineState(state: LinkState, side: Side) {
        if (state == LinkState.AUTH_EXPIRED) {
            onSessionExpired()
            return
        }
        // o cancelamento da sala para o bot (#105) fecha a sala `waiting`; o laco do anfitriao le "abandoned" e
        // avisaria falha: nao e falha, quem decide o que fazer e o fluxo do bot
        if (botCancelling && state == LinkState.FAILED) return
        onlineLinkState = state
        if (state == LinkState.FAILED && practiceWhileSearching) {
            // a busca caiu durante o treino: o treino vira partida comum contra a IA
            closeOnline()
            return
        }
        if (state != LinkState.CONNECTED) return
        if (practiceWhileSearching) {
            // alguém entrou durante o treino contra a IA (#41): aviso de 3 s e troca para a online
            beginPracticeSwitch(side)
            return
        }
        if (match?.opponent == Opponent.AI && quickSearchStartedAt == 0L) {
            // CONNECTED que chegou depois do "Parar de procurar": fecha a sala e não troca de tela
            onlineLink.finish("abandoned")
            closeOnline()
            return
        }
        startOnlineMatch(side)
    }

    // ---------------- treino contra a IA enquanto a partida rápida procura (#41) ----------------

    /** Quando a busca da partida rápida começou (0 = sem busca rápida); a oferta do treino nasce aos 20 s. */
    var quickSearchStartedAt by mutableStateOf(0L)
        private set

    /** Treinando contra a IA com a sala rápida ainda aberta. */
    var practiceWhileSearching by mutableStateOf(false)
        private set

    /** Lado do convidado que entrou durante o treino: enquanto não nulo, o aviso de 3 s está na tela. */
    var practiceSwitchSide by mutableStateOf<Side?>(null)
        private set

    /** Mensagens do adversário que chegam durante o aviso — repetidas na partida online depois da troca. */
    private val practiceLines = mutableListOf<String>()

    /** A sala rápida segue aberta (OnlineLink não é tocado) e abre uma partida normal contra a IA. */
    fun startPracticeWhileSearching() {
        if (onlineLinkState != LinkState.SEARCHING && onlineLinkState != LinkState.HOSTING) return
        if (!QuickPractice.practiceOfferVisible(quickSearchStartedAt, nowMillis(), quickSearchStartedAt > 0L)) return
        practiceWhileSearching = true
        newMatch(Opponent.AI)
    }

    /** "Parar de procurar": fecha a sala; o treino vira partida comum contra a IA. */
    fun stopSearchKeepPractice() {
        if (!practiceWhileSearching) return
        onlineLink.finish("abandoned")
        closeOnline()
    }

    private fun beginPracticeSwitch(side: Side) {
        practiceSwitchSide = side
        practiceLines.clear()
        onlineLink.opponentId?.let { id -> uiScope?.launch { loadOpponentProfile(id) } }
        uiScope?.launch {
            delay(QuickPractice.switchDelayMillis)
            // se a sala fechou nesse meio-tempo (Parar de procurar, sair), não troca
            if (practiceSwitchSide != side || onlineLinkState != LinkState.CONNECTED) return@launch
            val buffered = practiceLines.toList()
            practiceLines.clear()
            practiceWhileSearching = false
            practiceSwitchSide = null
            // o treino é descartado: nenhum registerMatch (só a tela de resultado grava)
            if (QuickPractice.onOpponentJoined(true) == QuickPractice.JoinAction.AUTO_SWITCH) {
                startOnlineMatch(side)
                buffered.forEach { onLine(it) }
            }
        }
    }

    // ---------------- adversario virtual na partida rapida (#105) ----------------

    /** A partida contra o adversario virtual em curso (ou recem-terminada, para a tela de resultado); nula fora dela. */
    class BotSession(val id: String, val ranked: Boolean, val persona: String)

    var botSession by mutableStateOf<BotSession?>(null)
        private set

    /** O servidor ligou o bot para esta busca: o treino manual (#41) nao e oferecido, o bot entra sozinho. */
    var botExpected by mutableStateOf(false)
        private set

    private var botWatchJob: Job? = null
    private var botCancelling = false
    private var botSuppressNextArm = false
    private var botReported = false
    private var botLastPersona: String? = null

    /** Personas bloqueadas pelo jogador nesta sessao (lista local, sem rede): nao voltam a ser sorteadas (#112). */
    var blockedPersonas by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Ficha mostrada no "adversario encontrado" da partida contra o adversario virtual (#112); nunca rotulada. */
    var botOpponentProfile by mutableStateOf<OpponentProfile?>(null)
        private set
    var botOpponentRanked by mutableStateOf(false)
        private set

    /**
     * Depois da espera da modalidade (`bot_wait_seconds` / `bot_wait_seconds_ranked`, lidas do servidor) sem ninguem
     * entrar, joga contra o bot. So na partida rapida procurando de verdade; sala de amigo, codigo e convite nunca
     * passam por aqui. Qualquer falha (servidor antigo, chave desligada, cota) = nada acontece e o treino de hoje
     * segue como esta.
     */
    private fun armBotWatch(ranked: Boolean) {
        botWatchJob?.cancel()
        val scope = uiScope ?: return
        botWatchJob = scope.launch {
            val info = (authed { s -> cloud.botWaitInfo(s) } as? CloudResult.Ok)?.value ?: return@launch
            val modeOk = if (ranked) info.rankedOk else info.casualOk
            if (!BotRules.shouldArm(true, info.on, modeOk, practiceWhileSearching)) return@launch
            botExpected = true
            // sorteio de 3 a 6 s por busca (#112); o valor do servidor so encurta (teto)
            val waitMs = BotRules.waitMillis(if (ranked) info.waitRankedSeconds else info.waitCasualSeconds)
            while (true) {
                if (!botStillSearching()) {
                    botExpected = false
                    return@launch
                }
                val left = quickSearchStartedAt + waitMs - nowMillis()
                // a sala so existe depois das tentativas de entrar em uma sala aberta (matchId nulo antes disso)
                if (left <= 0L && AppForeground.active && onlineLink.matchId != null) break
                delay(if (left > 1000L) 1000L else 300L)
            }
            startBotMatch(ranked)
        }
    }

    private fun botStillSearching(): Boolean =
        quickSearchStartedAt > 0L && !practiceWhileSearching && match == null &&
            (onlineLinkState == LinkState.SEARCHING || onlineLinkState == LinkState.HOSTING)

    /**
     * Cancela a sala (sem corrida com quem entra), pede ao servidor a partida contra bot e a abre. So `cancelled`
     * seguido de `ok` vira bot; `joined` segue como partida humana; qualquer outra resposta recomeca a busca sem bot.
     */
    private suspend fun startBotMatch(ranked: Boolean) {
        val roomId = onlineLink.matchId ?: return
        val roomMode = onlineLink.roomMode ?: mode.name
        botCancelling = true
        var start: br.com.navalbattle.data.BotStart? = null
        val persona = BotPersonas.pick(last = botLastPersona, playerName = profile.displayName, blocked = blockedPersonas)
        val cancel: String?
        try {
            cancel = (authed { s -> cloud.cancelQuickRoom(s, roomId) } as? CloudResult.Ok)?.value
            when (BotRules.afterCancel(cancel)) {
                BotRules.AfterCancel.HUMAN_JOINED -> {
                    // alguem entrou na frente: o laco do anfitriao ja traz o CONNECTED, a partida e humana
                    botCancelling = false
                    botExpected = false
                    return
                }
                BotRules.AfterCancel.KEEP_SEARCHING -> {
                    botCancelling = false
                    restartSearchWithoutBot()
                    return
                }
                BotRules.AfterCancel.START_BOT -> Unit
            }
            // o comandante cancelou a busca no meio da chamada: a sala ja esta fechada, nada a iniciar
            if (quickSearchStartedAt == 0L) return
            start = (authed { s -> cloud.botMatchStart(s, roomMode, roomId, persona, appVersionName) } as? CloudResult.Ok)?.value
        } finally {
            botCancelling = false
        }
        val botId = start?.id
        if (start == null || !BotRules.startAccepted(start.outcome) || botId == null) {
            restartSearchWithoutBot()
            return
        }
        // nem se uma partida (treino) abriu durante a chamada: nunca troca uma partida em andamento (#119)
        if (!BotRules.openAfterStart(quickSearchStartedAt > 0L, match == null)) {
            // o jogador cancelou a busca durante a chamada: a partida nao abre e a linha do servidor fecha (auditoria #112, P1-2)
            botExpected = false
            uiScope?.launch { authed { s -> cloud.botMatchReport(s, botId, false) } }
            return
        }
        botLastPersona = persona
        opponentQuit = false
        rematchRequestedByMe = false
        rematchRequestedByOpponent = false
        onlineLink.finish("abandoned")
        closeOnline()
        opponentProfile = null
        onlineMatchRanked = false
        rankedResultSent = false
        rankedOutcome = null
        rankedReport = RankedReport.IDLE
        rankBefore = null
        botReported = false
        botSession = BotSession(botId, start.ranked, persona)
        GameMode.entries.firstOrNull { it.name == roomMode }?.let { mode = it }
        match = BotReplay.newBotMatch(mode, persona, start.level)
        // ficha do "adversario encontrado" (#112): perto do nivel do jogador, igual a de um humano, sem rotulo
        if (start.ranked) uiScope?.launch { loadRankBefore() }
        // pontos da ficha = os do adversario sorteado pelo servidor (bot_rating), sem esperar rede
        val look = BotPersonas.look(persona, BotLevel.of(start.level), profile.xp, start.rating, exact = true)
        botOpponentProfile = OpponentProfile(persona, "", look.avatarId, look.xp, look.rating, BotPersonas.countryOf(persona))
        botOpponentRanked = start.ranked
        // a partida custa 1 milha, debitada pelo servidor (`bot_match_start`): le o saldo novo
        uiScope?.launch { loadMiles() }
        screen = Screen.PLACEMENT
    }

    /** A sala foi fechada mas o bot nao saiu (cota, chave desligada, erro): procura de novo, agora sem esperar bot. */
    private fun restartSearchWithoutBot() {
        botExpected = false
        botSuppressNextArm = true
        onlineLink.finish("abandoned")
        startQuickMatchOnline()
    }

    /** A tela de resultado chama ao terminar a partida contra o bot: fecha no servidor (ranqueada: o servidor julga os pontos). */
    fun reportBotResult(victory: Boolean, shots: Int, hits: Int, sunk: Int, turns: Int) {
        val bs = botSession ?: return
        // no escopo do app, nao no efeito da tela: sair do resultado nao cancela o relato da vitoria.
        // Ordem (#112): numeros -> relato (fecha a linha) -> dobroes -> milha da vitoria; o servidor confere cada passo
        uiScope?.launch {
            authed { s -> cloud.botMatchStats(s, bs.id, shots, hits, sunk, turns) }
            reportBotResultFor(bs, victory)
            awardOnlineDobroes(shots, hits, sunk, turns, victory, forId = bs.id)
            if (victory) awardWinMiles(forId = bs.id)
        }
    }

    private suspend fun reportBotResultFor(bs: BotSession, victory: Boolean) {
        if (botReported) return
        botReported = true
        if (!bs.ranked) {
            authed { s -> cloud.botMatchReport(s, bs.id, victory) }
            return
        }
        rankedReport = RankedReport.PENDING
        var result: br.com.navalbattle.data.BotRankedResult? = null
        // duas tentativas curtas: sem rede o resultado ranqueado nao relatado nao vale pontos (o servidor fecha como derrota)
        for (attempt in 0 until 3) {
            result = (authed { s -> cloud.recordRankedBotResult(s, bs.id, victory) } as? CloudResult.Ok)?.value
            if (result != null) break
            delay(4_000L)
        }
        val ranked = result?.ranked?.takeIf { result.outcome != "invalid" }
        rankedOutcome = ranked
        rankedReport = if (ranked != null) RankedReport.DONE else RankedReport.FAILED
        if (ranked != null && BotRules.rankedCounts(result?.outcome)) {
            if (GameServices.supported) GameServices.submitRanked(leaderboardScore(ranked.seasonPoints))
        }
        loadMyRank(leaderboardSeasonMode)
    }

    private fun startOnlineMatch(side: Side) {
        // o modo é o da sala (quem a abriu escolheu) — o convite e o balão mostram
        // esse modo antes de aceitar, então a partida tem que bater com o que foi dito
        onlineLink.roomMode?.let { room -> GameMode.entries.firstOrNull { it.name == room }?.let { mode = it } }
        val m = Match(mode, Opponent.ONLINE, mySide = side)
        m.setName(side, profile.displayName)
        match = m
        opponentQuit = false
        rankedResultSent = false
        rankedOutcome = null
        rankedReport = RankedReport.IDLE
        rankBefore = null
        // a sala é fotografada aqui: quando o adversário sai, o closeOnline zera o
        // OnlineLink (id da sala, ranqueada, adversário) antes da tela de resultado
        // abrir — sem isso quem vencia por abandono nunca relatava a vitória
        onlineMatchId = onlineLink.matchId
        onlineMatchRanked = onlineLink.ranked
        onlineOpponentId = onlineLink.opponentId
        botExpected = false
        botSession = null
        opponentProfile = null
        milesGained = null
        spendMileFor(onlineMatchId)
        if (onlineMatchRanked) uiScope?.launch { loadRankBefore() }
        onlineLink.send(Protocol.hello(profile.displayName, mode.name))
        onlineLink.opponentId?.let { id -> uiScope?.launch { loadOpponentProfile(id) } }
        startResyncWatch()
        startWalkoverWatch()
        screen = Screen.PLACEMENT
    }

    /** Procura comandantes pelo início do nome, para mandar pedido de amizade. */
    /** Busca em andamento e o último termo já respondido — a tela mostra o status da busca. */
    var friendSearching by mutableStateOf(false)
        private set
    var friendSearchedFor by mutableStateOf("")
        private set

    suspend fun searchCommander(query: String) {
        if (query.isBlank()) {
            friendResults = emptyList()
            friendSearchedFor = ""
            return
        }
        val session = profile.currentSession() ?: return
        friendSearching = true
        val r = cloud.searchCommander(session, query)
        friendResults = (r as? CloudResult.Ok)?.value.orEmpty()
        friendSearchedFor = query
        friendSearching = false
    }

    suspend fun sendFriendRequest(hit: CommanderHit) {
        val session = profile.currentSession() ?: return
        cloud.sendFriendRequest(session, hit.id, profile.displayName, hit.username)
        refreshFriendships()
    }

    suspend fun respondFriendRequest(friendship: Friendship, accept: Boolean) {
        val session = profile.currentSession() ?: return
        cloud.respondFriendRequest(session, friendship.id, accept)
        refreshFriendships()
    }

    suspend fun removeFriendship(friendship: Friendship) {
        val session = profile.currentSession() ?: return
        cloud.removeFriendship(session, friendship.id)
        refreshFriendships()
    }

    /** Avatar escolhido por cada pessoa da lista de amigos, por id — vazio até carregar. */
    var friendAvatars by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    suspend fun refreshFriendships() {
        val session = profile.currentSession() ?: return
        val r = cloud.listFriendships(session)
        friendships = (r as? CloudResult.Ok)?.value.orEmpty()
        (cloud.friendAvatars(session) as? CloudResult.Ok)?.value?.let { friendAvatars = it }
        (cloud.friendRankedAllowed(session) as? CloudResult.Ok)?.value?.let { friendRankedAllowed = it }
        loadBlocks()
        refreshFriendPresence()
    }

    // ---------------- denunciar e bloquear (#58) ----------------

    /** Passo do popup de segurança: ações, motivo da denúncia, confirmação do bloqueio ou o resultado. */
    enum class SafetyStep { ACTIONS, REASON, BLOCK_CONFIRM, RESULT }

    /** Quem o popup mostra: o jogador, de onde veio o toque e, se foi numa partida, a sala. */
    data class SafetyTarget(val userId: String, val name: String, val context: ReportContext, val matchId: String? = null)

    var safetyTarget by mutableStateOf<SafetyTarget?>(null)
        private set
    var safetyStep by mutableStateOf(SafetyStep.ACTIONS)
        private set
    var safetyResult by mutableStateOf<String?>(null)
        private set
    var safetyBusy by mutableStateOf(false)
        private set

    /** Jogadores que esta conta bloqueou (lista dos Ajustes e estado do botão Bloquear/Desbloquear). */
    var blockedPlayers by mutableStateOf<List<BlockedPlayer>>(emptyList())
        private set

    fun isBlocked(userId: String): Boolean =
        if (userId.startsWith(VIRTUAL_PREFIX)) userId.removePrefix(VIRTUAL_PREFIX) in blockedPersonas
        else blockedPlayers.any { it.userId == userId }

    /** Denunciar e bloquear só existe com conta (o servidor precisa saber quem pede) e nunca contra si mesmo. */
    fun canActOn(userId: String): Boolean =
        profile.signedIn && userId.isNotBlank() && userId != profile.accountId

    suspend fun loadBlocks() {
        val session = profile.currentSession() ?: run { blockedPlayers = emptyList(); return }
        (cloud.myBlocks(session) as? CloudResult.Ok)?.value?.let { blockedPlayers = it }
    }

    /** Abre o popup padrão de Denunciar / Bloquear para [userId]; o nome passa pelo filtro antes de ser mostrado. */
    fun openPlayerActions(userId: String, name: String, context: ReportContext, matchId: String? = null) {
        if (!canActOn(userId)) return
        safetyResult = null
        safetyStep = SafetyStep.ACTIONS
        safetyTarget = SafetyTarget(userId, displayOther(name, t(K.COMMANDER)), context, matchId)
    }

    /** O adversário da partida online atual pode ser denunciado/bloqueado (tem conta e id conhecido). */
    val canActOnOpponent: Boolean
        get() = match?.bot?.let { profile.signedIn } ?: (onlineOpponentId?.let { canActOn(it) } == true)

    /** Abre o popup para o adversário da partida online, com a sala junto da denúncia. */
    fun openOpponentActions(context: ReportContext) {
        // adversario virtual (#112): o mesmo popup; denuncia e bloqueio ficam no aparelho, sem chamada de rede
        match?.bot?.let { b ->
            openPlayerActions(VIRTUAL_PREFIX + b.name, b.name, context, null)
            return
        }
        val id = onlineOpponentId ?: return
        openPlayerActions(id, opponentProfile?.username.orEmpty(), context, onlineMatchId)
    }

    fun closePlayerActions() {
        safetyTarget = null
        safetyResult = null
        safetyBusy = false
    }

    fun safetyGoTo(step: SafetyStep) {
        safetyStep = step
    }

    fun reportSelected(reason: ReportReason) {
        val target = safetyTarget ?: return
        if (safetyBusy) return
        safetyBusy = true
        if (target.userId.startsWith(VIRTUAL_PREFIX)) {
            uiScope?.launch {
                delay(Random.nextLong(500L, 1_200L))
                safetyResult = t(K.SAFETY_REPORT_SENT)
                safetyStep = SafetyStep.RESULT
                safetyBusy = false
            } ?: run { safetyBusy = false }
            return
        }
        uiScope?.launch {
            val r = authed { s -> cloud.reportPlayer(s, target.userId, reason.code, target.context.code, target.matchId) }
            val outcome = if (r is CloudResult.Ok) parseReportResult(r.value) else ReportOutcome.ERROR
            safetyResult = t(
                when (outcome) {
                    ReportOutcome.OK -> K.SAFETY_REPORT_SENT
                    ReportOutcome.ALREADY -> K.SAFETY_REPORT_ALREADY
                    ReportOutcome.LIMIT -> K.SAFETY_REPORT_LIMIT
                    else -> K.SAFETY_ERROR
                }
            )
            safetyStep = SafetyStep.RESULT
            safetyBusy = false
        } ?: run { safetyBusy = false }
    }

    fun blockSelected() {
        val target = safetyTarget ?: return
        if (safetyBusy) return
        safetyBusy = true
        if (target.userId.startsWith(VIRTUAL_PREFIX)) {
            uiScope?.launch {
                delay(Random.nextLong(400L, 900L))
                blockedPersonas = blockedPersonas + target.userId.removePrefix(VIRTUAL_PREFIX)
                safetyResult = t(K.SAFETY_BLOCKED_DONE)
                safetyStep = SafetyStep.RESULT
                safetyBusy = false
            } ?: run { safetyBusy = false }
            return
        }
        uiScope?.launch {
            val r = authed { s -> cloud.blockPlayer(s, target.userId) }
            val outcome = if (r is CloudResult.Ok) parseBlockResult(r.value) else BlockOutcome.ERROR
            if (outcome == BlockOutcome.OK) {
                loadBlocks()
                refreshFriendships()
                // o convite ou a oferta dele que estava na tela some junto
                if (pendingInvite?.hostId == target.userId) pendingInvite = null
                if (quickOffer?.hostId == target.userId) quickOffer = null
            }
            safetyResult = t(if (outcome == BlockOutcome.OK) K.SAFETY_BLOCKED_DONE else K.SAFETY_ERROR)
            safetyStep = SafetyStep.RESULT
            safetyBusy = false
        } ?: run { safetyBusy = false }
    }

    fun unblockPlayer(userId: String) {
        if (userId.startsWith(VIRTUAL_PREFIX)) {
            blockedPersonas = blockedPersonas - userId.removePrefix(VIRTUAL_PREFIX)
            return
        }
        uiScope?.launch {
            authed { s -> cloud.unblockPlayer(s, userId) }
            loadBlocks()
        }
    }

    fun unblockSelected() {
        val target = safetyTarget ?: return
        unblockPlayer(target.userId)
        safetyResult = t(K.SAFETY_UNBLOCKED_DONE)
        safetyStep = SafetyStep.RESULT
    }

    /**
     * Troca o nome de guerra (#58). Com conta, o servidor decide (filtro de nomes e nome já em uso) e só
     * então o aparelho grava; convidado só passa pelo [NameFilter]. Devolve o erro para a tela, ou nulo se deu certo.
     */
    suspend fun renameAccount(value: String): String? {
        val wanted = value.trim()
        when (NameFilter.validate(wanted)) {
            NameFilter.Check.INVALID -> return t(K.NAME_INVALID)
            NameFilter.Check.OFFENSIVE -> return t(K.NAME_OFFENSIVE)
            NameFilter.Check.OK -> Unit
        }
        if (profile.signedIn) {
            val r = authed { s -> cloud.setUsername(s, wanted) }
            if (r !is CloudResult.Ok) return t(K.NAME_ERROR)
            when (parseUsernameResult(r.value)) {
                UsernameOutcome.OK -> Unit
                UsernameOutcome.INVALID -> return t(K.NAME_INVALID)
                UsernameOutcome.OFFENSIVE -> return t(K.NAME_OFFENSIVE)
                UsernameOutcome.TAKEN -> return t(K.NAME_TAKEN)
                UsernameOutcome.ERROR -> return t(K.NAME_ERROR)
            }
        }
        profile.rename(wanted)
        return null
    }

    /** O servidor trocou o nome desta conta à força e ela ainda não viu o aviso (popup "Seu nome foi trocado"). */
    var nameResetNotice by mutableStateOf(false)
        private set

    /**
     * Antes de sincronizar a carreira: se o nome foi trocado no servidor, traz o nome novo (senão o upsert do
     * aparelho levaria o nome velho de volta) e liga o aviso.
     */
    private suspend fun applyNameReset() {
        if (!profile.signedIn) return
        val hit = (authed { s -> cloud.myNameReset(s) } as? CloudResult.Ok)?.value ?: return
        if (!hit) return
        (authed { s -> cloud.loadProfile(s) } as? CloudResult.Ok)?.value?.username?.takeIf { it.isNotBlank() }
            ?.let { profile.rename(it) }
        nameResetNotice = true
    }

    fun ackNameReset() {
        nameResetNotice = false
        uiScope?.launch { authed { s -> cloud.nameResetAck(s) } }
    }

    /** Presença de cada amigo; com o jogo aberto há até [ONLINE_SECS] conta como no jogo. */
    var friendPresence by mutableStateOf<Map<String, FriendPresence>>(emptyMap())
        private set

    private fun friendInGame(id: String): Boolean = friendPresence[id]?.seenSecs?.let { it in 0..ONLINE_SECS } == true

    /** Logado e com o jogo aberto, fora de partida — online na lista. */
    fun friendOnline(id: String): Boolean = friendInGame(id) && friendPresence[id]?.inMatch != true

    /** Online e aceitando convites (não desligou nos Ajustes) — só para esse dá para convidar. */
    fun friendInvitable(id: String): Boolean = friendOnline(id) && friendPresence[id]?.acceptsInvites != false

    /** Logado e jogando agora: não recebe convite até a partida acabar. */
    fun friendInMatch(id: String): Boolean = friendInGame(id) && friendPresence[id]?.inMatch == true

    suspend fun refreshFriendPresence() {
        val session = profile.currentSession() ?: return
        (cloud.friendPresence(session) as? CloudResult.Ok)?.value?.let { friendPresence = it }
    }

    /** Bate o ponto de presença: online, em partida ou fora do jogo (ver supabase/presence.sql). */
    suspend fun touchPresence(state: String) {
        val session = profile.currentSession() ?: return
        cloud.touchPresence(session, state, profile.acceptInvites, profile.friendOnlinePush)
    }

    /** Servidor libera ranqueada entre amigos (teste fechado) — chave friend_ranked_enabled. */
    var friendRankedAllowed by mutableStateOf(false)
        private set

    /** Escolha Casual/Ranqueada do convite de amigo, na etapa "Escolha o modo". */
    var friendRanked by mutableStateOf(false)

    // ---------------- convite de amigo mirado (banner fora da tela Online) ----------------

    /** Convite pendente de algum amigo, se houver — vira o banner "fulano te convidou". */
    var pendingInvite by mutableStateOf<OnlineMatch?>(null)
        private set

    /**
     * Checa se algum amigo mandou convite mirado — só quando o comandante não está
     * em partida nenhuma e não há convite já mostrado na tela, senão trocaríamos o
     * banner debaixo do dedo de quem está lendo o de agora.
     */
    suspend fun pollPendingInvite() {
        // desligado nos Ajustes: nenhum balão de convite em tela nenhuma
        if (!profile.signedIn || !profile.acceptInvites || match != null || pendingInvite != null) return
        val session = profile.currentSession() ?: return
        val found = (cloud.findPendingInvite(session) as? CloudResult.Ok)?.value ?: return
        if (isBlocked(found.hostId)) return  // o servidor já esconde; isto cobre a lista ainda não relida (#58)
        pendingInvite = found
    }

    /** Aceita o convite do banner: entra direto na sala, sem precisar do código. */
    fun acceptInvite() {
        val invite = pendingInvite ?: return
        val session = profile.currentSession() ?: return
        // sem milha o convite continua na tela: dá pra comprar no popup e aceitar
        if (!hasMileOrPrompt()) return
        pendingInvite = null
        onlineLink.close()
        onlineCode = null
        onlineLink.acceptInvite(
            session = session,
            matchId = invite.id,
            onState = { s, side -> onMain { onOnlineState(s, side) } },
            onLine = { line -> onMain { onLine(line) } }
        )
    }

    /** Recusa sem entrar — o anfitrião para de esperar em vez de ficar preso na sala. */
    /** Último token de push salvo e a conta de então — evita regravar a cada volta ao app. */
    private var pushRegistered: String? = null
    private var pushRegisteredFor: String? = null

    /**
     * Registra o push deste aparelho (Android; no iPhone o token é nulo e nada acontece).
     * Sem conta o aparelho recebe os avisos gerais (versão nova, novidades); entrando,
     * passa a receber também convites e amizade.
     */
    suspend fun registerPush() {
        val token = PushMessaging.token() ?: return
        val account = if (profile.signedIn) profile.accountId else ""
        if (token == pushRegistered && account == pushRegisteredFor) return
        val r = if (profile.signedIn) {
            authed { session -> cloud.registerPushToken(session, token, PushMessaging.platform) }
        } else {
            cloud.registerPushToken(null, token, PushMessaging.platform)
        }
        if (r is CloudResult.Ok) {
            pushRegistered = token
            pushRegisteredFor = account
        }
    }

    /**
     * Relata ao servidor se este aparelho é dos testes automáticos do Google (#23),
     * uma vez por conta e versão. Falha de rede não marca nada como enviado: tenta de
     * novo na próxima abertura. No iPhone vai sempre falso (base de comparação).
     */
    suspend fun reportDeviceCheck() {
        if (!profile.signedIn) return
        val key = deviceCheckKey(profile.accountId, appVersionName)
        if (profile.deviceCheckSent == key) return
        val r = authed { session ->
            cloud.reportDeviceCheck(session, isTestLabDevice(), appVersionName, platformName)
        }
        if (r is CloudResult.Ok) profile.deviceCheckSent = key
    }

    /**
     * Exclui a conta de vez (App Store 5.1.1): apaga tudo no servidor e zera a carreira
     * guardada no aparelho. Devolve falso se o servidor não confirmou — aí nada muda.
     */
    suspend fun deleteAccount(): DeleteAccountResult {
        // conta com identidade Apple: a Apple pede autenticação de novo para dar um código que
        // revoga o token. Cancelar cancela a exclusão; falha técnica ou revogação que não deu
        // certo NÃO trava (a exclusão de conta é obrigação da App Store, 5.1.1)
        if (appleAuth.supported) {
            val providers = (authed { session -> cloud.authProviders(session) } as? CloudResult.Ok)?.value.orEmpty()
            if (shouldRevokeApple(providers)) {
                when (val a = appleAuth.signIn()) {
                    is AppleAuthResult.Cancelled -> return DeleteAccountResult.APPLE_CANCELLED
                    is AppleAuthResult.Ok -> a.authorizationCode?.takeIf { it.isNotBlank() }?.let { code ->
                        authed { session -> cloud.revokeApple(session, code) }
                    }
                    is AppleAuthResult.Fail -> Unit
                }
            }
        }
        val r = authed { session -> cloud.deleteAccount(session) }
        if (r !is CloudResult.Ok) return DeleteAccountResult.FAILED
        pushRegistered = null
        pushRegisteredFor = null
        profile.signOut()
        profile.reset(keepWallet = false)
        clearAccountState()
        return DeleteAccountResult.DONE
    }

    /** Causa do último aviso de "Sair da conta" (#73): a tela escolhe o texto por ela. */
    var signOutReason by mutableStateOf(SignOutReason.OFFLINE)
        private set

    /**
     * Sai da conta e devolve o aparelho a convidado (#64): para de receber os avisos dela, apaga a carreira e o
     * estado da conta do aparelho e só então vale a sessão de convidado. Antes sobe o que ainda não está na
     * nuvem; se não der (sem rede, prêmio na fila) e [force] for falso, devolve [SignOutResult.UNSAVED] sem
     * apagar nada, para o jogador tentar de novo ou confirmar "Sair mesmo assim".
     */
    suspend fun signOut(force: Boolean = false): SignOutResult {
        val session = profile.currentSession() ?: return SignOutResult.DONE  // sem conta não há o que limpar
        val flush = flushOnlineAwards()
        val snap = profile.snapshot()
        val synced = snap == lastPushed
        val careerSaved = synced || pushCareer(snap, lastPushed?.username)
        val queue = awardQueue
        val awardsUnsent = OnlineAwardQueue.blocksSignOut(queue, flush.statuses, nowMillis())
        if (SignOutRules.decide(careerSaved, awardsUnsent, force) == SignOutDecision.WARN) {
            val careerFail = lastPushError
            signOutReason = SignOutRules.reason(careerSaved, careerFail?.network == true, flush.networkFail)
            // motivo real do aviso (#73): sai no logcat para o QA colar na issue; sem e-mail, token nem id
            println(
                "NB-SIGNOUT career_saved=$careerSaved synced=$synced push_err=${careerFail?.code ?: careerFail?.message?.take(60)} " +
                    "push_net=${careerFail?.network} queue=${queue.size} wallet_open=${flush.walletOpen} " +
                    "award_status=${queue.map { flush.statuses[it.matchId] ?: "sem_resposta" }} award_net=${flush.networkFail} " +
                    "reason=$signOutReason"
            )
            return SignOutResult.UNSAVED
        }
        val token = pushRegistered
        pushRegisteredFor = null
        if (token != null) uiScope?.launch { cloud.unregisterPushToken(session, token) }
        // a sessão cai ANTES de a carreira zerar: o autoSync confere signedIn depois do debounce e não sobe o
        // convidado vazio para a conta que acabou de sair
        profile.signOut()
        profile.resetToGuest()
        clearAccountState()
        sessionExpiredNotice = null
        return SignOutResult.DONE
    }

    /** Zera o que o [AppState] guarda da conta (amigos, passe, milhas, diário, fila de prêmios...): sair e excluir usam. */
    private fun clearAccountState() {
        async.reset()
        lastPushed = null
        awardQueue = emptyList()
        pushRegistered = null
        friendships = emptyList()
        friendResults = emptyList()
        friendPresence = emptyMap()
        friendAvatars = emptyMap()
        badges = emptyList()
        blockedPlayers = emptyList()
        pendingInvite = null
        quickOffer = null
        referralCode = null
        referralInvites = emptyList()
        referralPopup = null
        seasonPass = null
        miles = null
        milesPopup = false
        daily = null
        dailyPopupOpen = false
        weekly = null
        adsStatus = null
        adPhases = emptyMap()
        adNotices = emptyMap()
        adWinsDone = emptySet()
        dobroesStatus = null
        myRank = null
        menuSeasonPosition = null
        seasonTrophies = emptyList()
        viewedFriendProfile = null
        hasPassword = null
        loginProviders = emptyList()
        appleOffer = null
        nameResetNotice = false
        welcomeGiftPaid = null
    }

    fun declineInvite() {
        val invite = pendingInvite ?: return
        pendingInvite = null
        val session = profile.currentSession() ?: return
        val scope = uiScope ?: return
        scope.launch { cloud.declineOnlineInvite(session, invite.id) }
    }

    // ---------------- partida rápida aceita de qualquer tela (balão) ----------------

    /** Sala de partida rápida alheia em exibição no balão, se houver. */
    var quickOffer by mutableStateOf<OnlineMatch?>(null)
        private set

    /** Aviso curto depois de um "Aceitar" que chegou tarde — some sozinho. */
    var quickOfferNotice by mutableStateOf<String?>(null)
        private set

    /** Salas dispensadas com "Agora não" (ou já tentadas) — só nesta sessão do app. */
    private val ignoredOffers = mutableSetOf<String>()

    /** Versão dispensada com "Depois" (#46) — aqui para o balão saber se o popup está na tela. Só na sessão. */
    var dismissedUpdateVersion by mutableStateOf<String?>(null)

    /**
     * Algum outro popup ocupando a tela agora — o balão nunca disputa espaço com
     * eles (mesmas condições que cada popup usa para se mostrar).
     */
    private val otherPopupShowing: Boolean
        get() = blockingPopupShowing || dailyPopupShowing || firstMatchHookOpen

    /** Os popups que sempre têm a vez — o Diário de bordo espera eles saírem. */
    private val blockingPopupShowing: Boolean
        get() {
            if (pendingInvite != null) return true
            if (updatePopupPending) return true
            if (seasonPopupShowing || seasonEnd != null || rankedLockedPrompt) return true
            if (feedbackReward != null) return true
            if (guidedOffer || welcomeGiftPaid != null || welcomeGuestNotice) return true
            if (referralPopup != null) return true
            if (launchNoticeShowing) return true
            return feedbackPopupNeeded && !updateAvailable && !seasonPopupShowing
        }

    /** Que tipos de sala o comandante aceita agora — ranqueada só com a temporada aceita. */
    private fun quickOfferTypes(): Pair<Boolean, Boolean> {
        val kind = profile.quickOfferKind
        val casual = kind == QuickOfferKind.CASUAL || kind == QuickOfferKind.BOTH
        val ranked = (kind == QuickOfferKind.RANKED || kind == QuickOfferKind.BOTH) &&
            currentSeason != null && !seasonPopupNeeded
        return casual to ranked
    }

    /**
     * Roda junto com o polling de convite (a cada 4s). Só procura com a opção ligada
     * nos Ajustes, app em primeiro plano, fora de qualquer partida, sem estar
     * procurando/hospedando/entrando numa sala e sem outro popup na tela. Com o
     * balão já aberto, só confere se a sala continua esperando — se alguém entrou
     * ou o anfitrião desistiu, o balão some sozinho.
     */
    suspend fun pollQuickOffer() {
        val blocked = !profile.signedIn || !profile.quickOfferEnabled || !AppForeground.active ||
            match != null || otherPopupShowing ||
            onlineLinkState == LinkState.SEARCHING || onlineLinkState == LinkState.HOSTING ||
            onlineLinkState == LinkState.CONNECTING
        if (blocked) {
            quickOffer = null
            return
        }
        val session = profile.currentSession() ?: return
        val shown = quickOffer
        if (shown != null) {
            // a sala fica reservada para este comandante por 60s no servidor: sem resposta
            // em 50s o balão fecha sozinho e a vez passa para outro disponível
            if (nowMillis() - quickOfferShownAt > 50_000) {
                dismissQuickOffer()
                return
            }
            val fresh = (cloud.getOnlineMatch(session, shown.id) as? CloudResult.Ok)?.value
            if (fresh == null || fresh.status != "waiting" || fresh.guestId != null) quickOffer = null
            return
        }
        val (casual, ranked) = quickOfferTypes()
        if (!casual && !ranked) return
        val found = (cloud.findQuickOffer(session, casual, ranked, ignoredOffers.toSet()) as? CloudResult.Ok)?.value ?: return
        if (isBlocked(found.hostId)) return  // #58
        // o estado pode ter mudado durante a chamada (entrou numa partida, abriu popup)
        if (match == null && !otherPopupShowing && quickOffer == null) {
            quickOffer = found
            quickOfferShownAt = nowMillis()
        }
    }

    private var quickOfferShownAt = 0L

    /**
     * Aceita a sala do balão: assume o modo dela (Clássico ou Tático, venha de onde
     * vier) e entra pelo mesmo caminho do convidado da partida rápida. Se outra
     * pessoa entrou primeiro, mostra "Essa partida já começou" e segue a vida.
     */
    fun acceptQuickOffer() {
        val room = quickOffer ?: return
        val session = profile.currentSession() ?: return
        if (!hasMileOrPrompt()) return
        quickOffer = null
        ignoredOffers += room.id
        mode = GameMode.entries.firstOrNull { it.name == room.mode } ?: GameMode.CLASSIC
        onlineLink.close()
        onlineCode = null
        onlineInvitedFriend = false
        onlineLink.joinQuickOffer(
            session = session,
            room = room,
            onState = { s, side -> onMain { onOnlineState(s, side) } },
            onTaken = { onMain { quickOfferNotice = t(K.QUICK_OFFER_TAKEN) } },
            onLine = { line -> onMain { onLine(line) } }
        )
    }

    /** "Agora não" (ou prazo vencido): a sala vai para o próximo disponível e não volta aqui. */
    fun dismissQuickOffer() {
        val room = quickOffer ?: return
        ignoredOffers += room.id
        quickOffer = null
        val session = profile.currentSession() ?: return
        uiScope?.launch { cloud.declineQuickOffer(session, room.id) }
    }

    fun clearQuickOfferNotice() {
        quickOfferNotice = null
    }

    // ---------------- ranqueada e temporadas ----------------

    /** Casual (padrão) ou ranqueada — só afeta partida rápida; convite de amigo é sempre casual. */
    var rankedMode by mutableStateOf(false)

    var currentSeason by mutableStateOf<SeasonInfo?>(null)
        private set

    // ---------------- passe de temporada ----------------

    /** Passe da temporada corrente, vindo do servidor (ver `supabase/season.sql`). */
    var seasonPass by mutableStateOf<SeasonPassStatus?>(null)
        private set

    /**
     * Verdadeiro enquanto o comandante não aderiu à temporada corrente — sem adesão
     * (Passe Gratuito ou Passe de Temporada) não há ranqueada.
     */
    val seasonPopupNeeded: Boolean
        get() = profile.signedIn && seasonPass?.joined == false

    val canPlayRanked: Boolean get() = seasonPass?.joined == true

    /** "Agora não" no convite da temporada nova: some até o app ser aberto de novo. */
    var seasonPopupDismissed by mutableStateOf(false)

    /** Banner aberto pelo chip "Temporada de…" do menu (para ver o passe ou fazer upgrade). */
    var seasonPassOpen by mutableStateOf(false)

    /** Aviso de que a ranqueada exige adesão — aparece ao tocar em Ranqueada sem passe. */
    var rankedLockedPrompt by mutableStateOf(false)

    val seasonPopupShowing: Boolean
        get() = profile.signedIn && seasonPass != null &&
            (seasonPassOpen || (seasonPopupNeeded && !seasonPopupDismissed))

    var seasonBusy by mutableStateOf(false)
        private set

    /**
     * Resultado do último toque em "Entrar" do passe (#118): sem saldo, sem rede, falha ou sucesso. Vira um popup
     * por cima de tudo ([br.com.navalbattle.ui.SeasonResultPopup]), nunca uma linha no fim do cartão rolável.
     */
    var seasonResult by mutableStateOf<SeasonResult?>(null)
        private set

    /** Qual passe o último toque pedia (para "Tentar de novo" repetir o mesmo). */
    private var seasonLastPremium = true

    /** Fechamento da temporada que acabou (posição e prêmio) — vira o popup de fim de temporada. */
    var seasonEnd by mutableStateOf<SeasonEnd?>(null)
        private set

    suspend fun loadSeason() {
        if (!profile.signedIn) return
        val session = profile.currentSession() ?: return
        currentSeason = (cloud.currentSeason(session) as? CloudResult.Ok)?.value
        loadSeasonPass()
    }

    suspend fun loadSeasonPass() {
        if (!profile.signedIn) {
            seasonPass = null
            return
        }
        (authed { session -> cloud.seasonPassStatus(session) } as? CloudResult.Ok)?.value?.let { seasonPass = it }
    }

    /**
     * Adere à temporada (Passe Gratuito ou de Temporada) ou faz upgrade para o de Temporada.
     * O passe pago é cobrado no servidor (carteira, #34): ele debita o preço, credita os dobrões
     * extras, põe a camuflagem da estação nos itens e soma as milhas bônus. Sem saldo ou sem rede
     * nada muda; o aparelho só mostra o que o servidor devolve.
     * Todo toque termina em [seasonResult] (#118): nenhum retorno mudo. Sem o passe carregado, busca de novo
     * antes de desistir.
     */
    suspend fun joinSeason(premium: Boolean) {
        if (seasonBusy) return
        seasonLastPremium = premium
        seasonResult = null
        seasonBusy = true
        var pass = seasonPass
        if (pass == null) {
            loadSeason()
            pass = seasonPass
        }
        val price = seasonJoinPrice(premium, pass?.joined == true, pass?.entryPrice ?: 0, pass?.upgradePrice ?: 0)
        val blocked = seasonJoinPrecheck(price, profile.credits, pass != null)
        if (blocked != null || pass == null) {
            seasonBusy = false
            seasonResult = blocked ?: SeasonResult.Offline
            return
        }
        // o passe pago mexe em dobrões: a carteira precisa estar aberta (senão o servidor não cobraria)
        val walletOk = !premium || ensureWallet()
        if (!walletOk) {
            seasonBusy = false
            seasonResult = seasonJoinOutcome(walletOk = false, joinedTier = null)
            return
        }
        val r = authed { session -> cloud.joinSeason(session, if (premium) "premium" else "free") }
        seasonBusy = false
        val joined = (r as? CloudResult.Ok)?.value
        if (joined == null) {
            refreshBalance()
            seasonResult = seasonJoinOutcome(walletOk = true, joinedTier = null)
            return
        }
        // saldo e a pintura da estação vêm do servidor (ele cobrou, creditou e entregou)
        if (premium) refreshBalance()
        miles = miles?.copy(miles = joined.miles)
        seasonPass = pass.copy(tier = joined.tier)
        seasonResult = seasonJoinOutcome(walletOk = true, joinedTier = joined.tier)
        seasonPopupDismissed = true
    }

    /** "Tentar de novo" do popup de resultado: repete o mesmo toque. */
    suspend fun retrySeasonJoin() {
        seasonResult = null
        joinSeason(seasonLastPremium)
    }

    fun dismissSeasonResult() {
        seasonResult = null
    }

    /**
     * "Abrir a loja de Dobrões" do popup de dobrões insuficientes: fecha o passe e leva à aba Dobrões. No iPhone
     * a aba só existe com a venda aberta; sem ela o popup nem oferece o atalho (ver SeasonResultPopup).
     */
    fun openDoubloonStoreFromSeason() {
        seasonResult = null
        seasonPassOpen = false
        seasonPopupDismissed = true
        openStore(3, FunnelAction.STORE_VIEWED_POPUP)
    }

    fun closeSeasonPopup() {
        seasonPassOpen = false
        seasonPopupDismissed = true
    }

    /** Ranqueada sem adesão: em vez de travar calado, explica e oferece o passe. */
    fun openSeasonFromRanked() {
        rankedLockedPrompt = false
        seasonResult = null
        seasonPassOpen = true
        // passe ainda não carregado (rede lenta, login recente): busca agora — o banner
        // abre assim que ele chegar, em vez de o botão não fazer nada
        if (seasonPass == null) uiScope?.launch { loadSeason() }
    }

    /** Resgata (uma vez) o resultado da temporada que acabou e credita os dobrões do prêmio. */
    suspend fun checkSeasonEnd() {
        if (!profile.signedIn || seasonEnd != null) return
        if (!ensureWallet()) return  // sem carteira o servidor não credita: tenta de novo na próxima vez
        val end = (authed { session -> cloud.claimSeasonEnd(session) } as? CloudResult.Ok)?.value ?: return
        refreshBalance()
        seasonEnd = end
        loadMiles()
    }

    fun ackSeasonEnd() {
        seasonEnd = null
    }

    /** Lembrete de avaliação na loja — a cada tantas partidas, ver [Profile.feedbackNextPromptAt]. */
    val feedbackPopupNeeded: Boolean
        get() = !profile.feedbackOptedOut && profile.matches >= profile.feedbackNextPromptAt

    /** Se a partida em andamento é ranqueada — soma pontos quando terminar. */
    var onlineMatchRanked by mutableStateOf(false)
        private set

    /** Id da sala e do adversário da partida online atual, fotografados ao conectar. */
    private var onlineMatchId: String? = null
    var onlineOpponentId: String? = null
        private set

    /** Retrato e patente do adversário da sala online atual — carregado ao conectar. */
    var opponentProfile by mutableStateOf<OpponentProfile?>(null)
        private set

    private suspend fun loadOpponentProfile(opponentId: String) {
        val session = profile.currentSession() ?: return
        opponentProfile = (cloud.opponentProfile(session, opponentId) as? CloudResult.Ok)?.value
    }

    private var rankedResultSent = false

    /** Andamento do relato ranqueado, para o bloco de ranking da tela de resultado. */
    enum class RankedReport { IDLE, PENDING, DONE, FAILED }

    var rankedReport by mutableStateOf(RankedReport.IDLE)
        private set

    /** O que o servidor devolveu ao fechar a partida ranqueada — nulo até lá. */
    var rankedOutcome by mutableStateOf<RankedOutcome?>(null)
        private set

    /** Posição e pontos da temporada ANTES da partida, lidos ao conectar. */
    var rankBefore by mutableStateOf<MyRank?>(null)
        private set

    private suspend fun loadRankBefore() {
        rankBefore = (authed { session -> cloud.myRank(session, season = true) } as? CloudResult.Ok)?.value
    }

    /**
     * Fecha o resultado ranqueado uma única vez por partida (a flag evita reenvio).
     * [accuracy] e [shipsLeft] (a própria frota, não a do adversário) pesam no bônus
     * do vencedor — mas quem decide o vencedor é o servidor, pelo primeiro relato
     * da sala (ver `record_ranked_result` em `supabase/online.sql`). Abandono
     * (desistir ou estourar os 60s em segundo plano) relata derrota com acerto 0.
     */
    suspend fun reportRankedResult(victory: Boolean, accuracy: Int, shipsLeft: Int) {
        if (rankedResultSent || !onlineMatchRanked) return
        val matchId = onlineMatchId ?: return
        if (profile.currentSession() == null) return
        rankedResultSent = true
        rankedReport = RankedReport.PENDING
        // uma partida ranqueada, turno a turno, facilmente passa da 1h de vida do
        // token — sem o `authed`, o envio falhava calado com o token vencido e o
        // placar nunca chegava a subir (nem a cair) pra ninguém
        val r = authed { session -> cloud.recordRankedResult(session, matchId, victory, accuracy, shipsLeft) }
        val outcome = (r as? CloudResult.Ok)?.value
        rankedOutcome = outcome
        rankedReport = if (outcome != null) RankedReport.DONE else RankedReport.FAILED
        // Play Games (#48): espelho do placar da temporada; vitória é a que o servidor decidiu
        // (pontos-base de Elo positivos), não o que este aparelho achava
        if (outcome != null && outcome.accepted) {
            if (outcome.basePoints > 0) GameServices.send(achievementsFor(AchievementEvent.RankedWin))
            if (GameServices.supported) GameServices.submitRanked(leaderboardScore(outcome.seasonPoints))
        }
        loadMyRank(leaderboardSeasonMode)
    }

    /** "Ver ranking" do resultado: sai da sala como o "Voltar ao deque" e abre a temporada. */
    fun openLeaderboardFromResult() {
        quitToMenu()
        leaderboardSeasonMode = true
        screen = Screen.LEADERBOARD
    }

    /**
     * Recompensa (XP, medalhas, créditos) de uma partida online — só se ainda couber
     * no limite diário contra este adversário (ver [Profile.claimOnlineReward]).
     */
    fun claimOnlineReward(): Boolean {
        val opponent = onlineOpponentId ?: return false
        return profile.claimOnlineReward(opponent, nowMillis() / MILLIS_PER_DAY)
    }

    // ---------------- milhas náuticas ----------------

    /** Saldo e regras das milhas, vindos do servidor (ver `supabase/economy.sql`). Nulo sem conta. */
    var miles by mutableStateOf<MilesStatus?>(null)
        private set

    /** Popup de milhas aberto: pelo selo do topo do menu ou por falta de milha ao entrar online. */
    var milesPopup by mutableStateOf(false)

    /** Milhas ganhas na última vitória online — a tela de resultado mostra. */
    var milesGained by mutableStateOf<Int?>(null)
        private set

    var milesNotice by mutableStateOf<String?>(null)
        private set

    // ---------------- Diário de bordo (check-in e desafio do dia) ----------------

    /** Trilha de check-in e desafio de hoje, vindos do servidor (ver `supabase/daily.sql`). */
    var daily by mutableStateOf<DailyStatus?>(null)
        private set

    /** Balão aberto pelo chip do menu. */
    var dailyPopupOpen by mutableStateOf(false)

    /** Fechado nesta entrada do app — volta a aparecer na próxima vez que ele abrir. */
    private var dailyAutoDismissed by mutableStateOf(false)

    var dailyBusy by mutableStateOf(false)
        private set
    var dailyNotice by mutableStateOf<String?>(null)
        private set

    val dailyProgress: Int
        get() = daily?.let { profile.dailyProgress(it.today, it.mission) } ?: 0

    val dailyChallengeDone: Boolean
        get() = daily?.let { dailyProgress >= it.missionTarget } ?: false

    /** Desafio da semana (#47), vindo do servidor junto com o diário; null se o servidor não o oferece. */
    var weekly by mutableStateOf<WeeklyStatus?>(null)
        private set

    var weeklyBusy by mutableStateOf(false)
        private set

    /** Meta da semana batida e prêmio ainda não resgatado. */
    val weeklyReady: Boolean
        get() = weekly?.let { weeklyCanClaim(it.progress, it.target, it.claimed) } ?: false

    /** Tem prêmio esperando: check-in de hoje ou desafio cumprido e não resgatado. */
    val dailyPending: Boolean
        get() {
            val d = daily ?: return false
            return !d.checkedIn || (!d.challengeClaimed && dailyChallengeDone) || weeklyReady
        }

    /**
     * O balão aparece sozinho toda vez que o comandante entra no app com prêmio
     * esperando (só no menu e sem outro popup na frente), ou quando ele toca no chip.
     */
    val dailyPopupShowing: Boolean
        get() = profile.signedIn && daily != null && match == null &&
            (dailyPopupOpen || (dailyPending && !dailyAutoDismissed && screen == Screen.MENU && !blockingPopupShowing))

    suspend fun loadDaily() {
        if (!profile.signedIn) {
            daily = null
            weekly = null
            DailyReminder.cancel()
            return
        }
        (authed { session -> cloud.dailyStatus(session) } as? CloudResult.Ok)?.value?.let {
            daily = it
            noteOpened(it)
        }
        loadWeekly()
        scheduleReminder()
    }

    /** Lê o desafio da semana (o servidor conta o progresso); falha de rede mantém o que já estava na tela. */
    private suspend fun loadWeekly() {
        val r = authed { session -> cloud.weeklyStatus(session) } as? CloudResult.Ok ?: return
        weekly = r.value
    }

    /** Resgata o prêmio da semana: o servidor confere, paga e devolve o saldo (o aparelho nunca credita). */
    suspend fun claimWeekly() {
        val w = weekly ?: return
        if (weeklyBusy || dailyBusy || !weeklyCanClaim(w.progress, w.target, w.claimed)) return
        weeklyBusy = true
        dailyNotice = null
        if (!ensureWallet()) {
            weeklyBusy = false
            dailyNotice = t(K.DAILY_FAILED)
            return
        }
        val claim = (authed { session -> cloud.claimWeekly(session) } as? CloudResult.Ok)?.value
        weeklyBusy = false
        when (weeklyOutcome(claim)) {
            WeeklyOutcome.PAID -> {
                claim?.let { profile.setServerBalance(it.balance) }
                loadMiles()
                weekly = w.copy(claimed = true, progress = w.target)
                dailyNotice = claim?.let { t(K.WEEKLY_GOT, it.doubloons, it.miles) }
            }
            WeeklyOutcome.DONE_BEFORE -> weekly = w.copy(claimed = true)
            WeeklyOutcome.NOT_DONE -> loadWeekly()
            WeeklyOutcome.NOT_ELIGIBLE -> weekly = null
            WeeklyOutcome.NO_WALLET, WeeklyOutcome.OFFLINE -> dailyNotice = t(K.DAILY_FAILED)
        }
    }

    /**
     * Aviso de retorno (#42): grava o dia de hoje como "último dia aberto" e, se o aviso de retorno
     * agendado já passou sem o jogador abrir o app, guarda que ele saiu (no máximo 1 a cada 7 dias).
     */
    private fun noteOpened(d: DailyStatus) {
        val today = epochDayOf(d.today) ?: return
        val pending = profile.pendingReturnDay
        if (pending != 0 && ReturnReminder.noticeSettled(pending, today)) {
            profile.markReturnNotice(pending)
            profile.setPendingReturnDay(0)
        }
        profile.markOpenDay(today)
    }

    /** App voltou ao primeiro plano: o balão pode aparecer de novo. */
    fun onAppEntered() {
        dailyAutoDismissed = false
    }

    // ---------------- Play Games (#48) ----------------

    /** Liga o Play Games se estiver configurado (senão nada acontece); recupera a carreira ao autenticar. */
    fun startGameServices() {
        GameServices.start {
            GameServices.send(
                backfill(AchievementCareer(profile.wins, profile.sunk, profile.rank, daily?.streak ?: 0))
            )
        }
    }

    /** Conquistas do fim de uma partida que valeu carreira; [rankUp] vem do [Award]. */
    fun reportMatchAchievements(victory: Boolean, online: Boolean, shipsLost: Int, shipsSunk: Int, rankUp: Rank?) {
        if (!GameServices.supported) return
        GameServices.send(achievementsFor(AchievementEvent.MatchEnd(victory, online, shipsLost, shipsSunk)))
        rankUp?.let { GameServices.send(achievementsFor(AchievementEvent.RankUp(it))) }
    }

    suspend fun dailyCheckin() {
        if (dailyBusy || daily?.checkedIn != false) return
        dailyBusy = true
        dailyNotice = null
        if (!ensureWallet()) {
            dailyBusy = false
            dailyNotice = t(K.DAILY_FAILED)
            return
        }
        val r = authed { session -> cloud.dailyCheckin(session) }
        dailyBusy = false
        val done = (r as? CloudResult.Ok)?.value
        if (done == null) {
            dailyNotice = t(K.DAILY_FAILED)
            return
        }
        refreshBalance()  // o servidor creditou
        daily = daily?.copy(checkedIn = true, streak = done.streak, returnReady = false)
        GameServices.send(achievementsFor(AchievementEvent.CheckIn(if (done.weekCompleted) maxOf(done.streak, 7) else done.streak)))
        val checkinNotice = when {
            done.weekCompleted -> t(K.DAILY_WEEK_DONE, done.doubloons)
            done.doubloons > 0 -> t(K.DAILY_GOT, done.doubloons)
            else -> null
        }
        // prêmio de retorno (#42): o servidor já creditou os dobrões e as milhas
        val returnNotice = when {
            done.returnDoubloons > 0 -> t(K.DAILY_RETURN_GOT, done.returnDoubloons, done.returnMiles)
            done.returnMiles > 0 -> t(K.DAILY_RETURN_GOT_MILES, done.returnMiles)
            else -> null
        }
        if (returnNotice != null) {
            daily?.let { epochDayOf(it.today) }?.let { profile.markReturnBonus(it) }
            loadMiles()
        }
        dailyNotice = listOfNotNull(checkinNotice, returnNotice).joinToString("\n").ifEmpty { null }
        // momento em que o comandante está engajado: pede a notificação aqui, não na abertura
        if (profile.reminderOn) DailyReminder.requestPermission()
        scheduleReminder()
        // o "dobrar check-in" (#29) só existe depois do check-in de hoje
        loadAds()
    }

    suspend fun claimDailyChallenge() {
        val d = daily ?: return
        if (dailyBusy || !d.checkedIn || d.challengeClaimed || !dailyChallengeDone) return
        dailyBusy = true
        dailyNotice = null
        if (!ensureWallet()) {
            dailyBusy = false
            dailyNotice = t(K.DAILY_FAILED)
            return
        }
        val r = authed { session -> cloud.claimDailyChallenge(session, d.mission, dailyProgress) }
        dailyBusy = false
        val pay = (r as? CloudResult.Ok)?.value
        if (pay == null) {
            dailyNotice = t(K.DAILY_FAILED)
            return
        }
        refreshBalance()  // o servidor creditou
        daily = d.copy(challengeClaimed = true)
        if (pay > 0) dailyNotice = t(K.DAILY_GOT, pay)
        loadAds()
    }

    fun closeDailyPopup() {
        dailyPopupOpen = false
        dailyAutoDismissed = true
        dailyNotice = null
    }

    /** Fim de partida: soma ao desafio do dia (com a data de hoje fresca do servidor). */
    suspend fun recordDailyMatch(m: Match) {
        loadDaily()
        val d = daily ?: return
        val wasDone = dailyChallengeDone
        val me = m.mySide
        profile.recordDailyMatch(
            day = d.today,
            won = m.winner == me,
            sunk = m.sunkBy(me),
            abilities = m.abilitiesUsedBy(me),
            accuracy = m.accuracyOf(me)
        )
        // acabou de cumprir: o balão volta a aparecer no menu com o "Resgatar"
        if (!wasDone && dailyChallengeDone && !d.challengeClaimed) dailyAutoDismissed = false
    }

    fun setReminder(on: Boolean) {
        profile.setReminder(on)
        if (on) DailyReminder.requestPermission()
        scheduleReminder()
    }

    private fun scheduleReminder() {
        val d = daily
        if (!profile.reminderOn || !profile.signedIn || d == null) {
            if (!profile.reminderOn || !profile.signedIn) DailyReminder.cancel()
            return
        }
        val today = epochDayOf(d.today) ?: return
        val plan = ReturnReminder.plan(
            today = today,
            lastOpenDay = profile.lastOpenDay.takeIf { it > 0 },
            lastReturnNoticeDay = profile.lastReturnNoticeDay.takeIf { it > 0 },
            lastReturnBonusDay = profile.lastReturnBonusDay.takeIf { it > 0 },
            reminderOn = profile.reminderOn,
            signedIn = profile.signedIn,
            checkedInToday = d.checkedIn
        )
        val returnSlot = plan.firstOrNull { it.kind == ReminderKind.RETURN || it.kind == ReminderKind.RETURN_NO_PRIZE }
        profile.setPendingReturnDay(returnSlot?.let { today + it.dayOffset } ?: 0)
        val title = t(K.REMINDER_TITLE)
        DailyReminder.schedule(
            plan,
            ReminderTexts(
                daily = ReminderMessage(title, t(K.REMINDER_BODY, d.checkinReward)),
                away = ReminderMessage(title, t(K.REMINDER_AWAY_BODY)),
                returnPrize = ReminderMessage(t(K.REMINDER_RETURN_TITLE), t(K.REMINDER_RETURN_BODY)),
                returnNoPrize = ReminderMessage(t(K.REMINDER_RETURN_TITLE), t(K.REMINDER_RETURN_NO_PRIZE_BODY))
            )
        )
    }

    suspend fun loadMiles() {
        if (profile.currentSession() == null) {
            miles = null
            return
        }
        (authed { session -> cloud.milesStatus(session) } as? CloudResult.Ok)?.value?.let { miles = it }
    }

    /**
     * Toda partida online custa 1 milha. Sem milha, abre o popup (com a compra) em vez
     * de entrar. Sem saldo carregado ainda (rede lenta), deixa passar — o servidor
     * cobra na entrada de qualquer jeito.
     */
    private fun hasMileOrPrompt(): Boolean {
        val m = miles ?: return true
        if (m.miles >= 1) return true
        milesNotice = null
        milesPopup = true
        return false
    }

    private fun spendMileFor(matchId: String?) {
        val id = matchId ?: return
        uiScope?.launch {
            (authed { session -> cloud.spendMile(session, id) } as? CloudResult.Ok)?.value?.let { left ->
                miles = miles?.copy(miles = left)
            }
        }
    }

    /** Milhas da vitória online — chamado pela tela de resultado depois do relato ranqueado. */
    suspend fun awardWinMiles(forId: String? = null) {
        val id = forId ?: onlineMatchId ?: return
        val before = miles?.miles
        val r = authed { session -> cloud.awardWinMiles(session, id) }
        val after = (r as? CloudResult.Ok)?.value ?: return
        miles = miles?.copy(miles = after)
        milesGained = before?.let { (after - it).coerceAtLeast(0) }
    }

    /** Compra um pacote de milhas com dobrões: o servidor debita (sem saldo ou rede, nada muda). */
    suspend fun buyMilesPack() {
        val m = miles ?: return
        if (profile.credits < m.packPrice) {
            milesNotice = t(K.MILES_NO_DOUBLOONS, m.packPrice - profile.credits)
            return
        }
        if (m.miles + m.packSize > m.cap) {
            milesNotice = t(K.MILES_CAP_REACHED, m.cap)
            return
        }
        if (!ensureWallet()) {
            milesNotice = t(K.WALLET_OFFLINE)
            return
        }
        val r = authed { session -> cloud.buyMiles(session, 1) }
        val after = (r as? CloudResult.Ok)?.value
        refreshBalance()
        if (after == null) {
            milesNotice = t(K.MILES_BUY_FAILED)
        } else {
            miles = m.copy(miles = after)
            milesNotice = t(K.MILES_BOUGHT, m.packSize)
        }
    }

    // ---------------- anúncio premiado opcional (#29) ----------------

    private val rewardedAds = RewardedAds()
    private val ageSignals = AgeSignals()
    private val agePrefs = Prefs()

    /**
     * Faixa etária para o anúncio (#49, ECA Digital). Vale 24 h no Prefs (só a faixa e a hora,
     * nunca idade nem installId); vencida, pergunta à Play. Roda no primeiro toque num anúncio,
     * porque o pedido de acesso pode abrir o aviso da Play. A idade não sai do aparelho.
     */
    private suspend fun ensureAgeBand(): AgeBand {
        val checkedAt = agePrefs.getString(AGE_CHECKED_KEY, "").toLongOrNull() ?: 0L
        val now = nowMillis()
        if (!AgeRules.checkDue(checkedAt, now)) return AgeRules.parse(agePrefs.getString(AGE_BAND_KEY, ""))
        val reading = ageSignals.read()
        // falha (erro, tempo esgotado): vale UNKNOWN só neste anúncio e pergunta de novo no próximo
        if (AgeRules.shouldCache(reading)) {
            agePrefs.putBatch(PrefsBatch().apply {
                putString(AGE_BAND_KEY, reading.band.name)
                putString(AGE_CHECKED_KEY, now.toString())
            })
        }
        return reading.band
    }

    /** Só a leitura guardada, sem abrir o aviso da Play (Ajustes → Privacidade dos anúncios). */
    private fun cachedAgeBand(): AgeBand = AgeRules.parse(agePrefs.getString(AGE_BAND_KEY, ""))

    /** O que cada lugar ainda pode hoje (servidor). Nulo: sem conta, iPhone ou servidor fora. */
    var adsStatus by mutableStateOf<AdsStatus?>(null)
        private set

    private var adPhases by mutableStateOf<Map<AdPlace, AdPhase>>(emptyMap())
    private var adNotices by mutableStateOf<Map<AdPlace, String>>(emptyMap())

    /** Vitórias já dobradas (ou com o prêmio a caminho) nesta sessão: o botão some daquela tela. */
    private var adWinsDone by mutableStateOf<Set<String>>(emptySet())

    fun adPhase(place: AdPlace): AdPhase = adPhases[place] ?: AdPhase.IDLE

    fun adNotice(place: AdPlace): String? = adNotices[place]

    fun clearAdNotice(place: AdPlace) {
        adNotices = adNotices - place
    }

    /** Aparelho do Test Lab da Play (robo do pre-lancamento): nunca mostra anuncio (#40). */
    private val testLabDevice: Boolean by lazy { isTestLabDevice() }

    /** O servidor libera este lugar agora (ou o fluxo dele já está andando). */
    fun adAvailable(place: AdPlace): Boolean {
        if (adPhase(place) != AdPhase.IDLE) return true
        val s = adsStatus ?: return false
        if (!AdRules.offerAds(rewardedAds.supported, s.enabled, testLabDevice)) return false
        return when (place) {
            AdPlace.WIN -> s.winCan
            AdPlace.CHECKIN -> s.checkinCan
            AdPlace.CHALLENGE -> s.challengeCan
            AdPlace.MILE -> s.mileCan
        }
    }

    /** Saldo zero e o limite de anúncio de milha de hoje já acabou: o aviso aparece no lugar do botão. */
    val adMileLimit: Boolean
        get() = AdRules.offerAds(rewardedAds.supported, adsStatus?.enabled == true, testLabDevice) &&
            adsStatus?.mileLimit == true &&
            adPhase(AdPlace.MILE) == AdPhase.IDLE

    /** Referência desta vitória para o "dobrar dobrões": sala no online, id do aparelho contra a IA. */
    fun adWinRef(m: Match): String =
        AdRules.winRef(if (m.opponent == Opponent.ONLINE) onlineMatchId else null, m.localId)

    /** Botão de dobrar a vitória: regra do app ([AdRules.winEligible]) e o servidor liberando. */
    fun adWinShows(m: Match, credits: Int, ref: String): Boolean =
        ref !in adWinsDone && adAvailable(AdPlace.WIN) && AdRules.winEligible(
            opponent = m.opponent,
            victory = m.winner == m.mySide,
            credits = credits,
            wonWithoutCombat = m.wonWithoutCombat(m.mySide),
            wonByAbsence = m.wonByAbsence,
            forfeitedBySelf = m.forfeitedBySelf
        )

    /** Dobrões que a vitória pede: os dela, até o teto que o servidor informou hoje. */
    fun adWinAmount(credits: Int): Int = AdRules.winAmount(credits, adsStatus?.winCap ?: 0)

    /** Só lê o servidor (RPC). O SDK de anúncio não é tocado aqui: só no toque do botão. */
    suspend fun loadAds() {
        if (!rewardedAds.supported || profile.currentSession() == null) {
            adsStatus = null
            return
        }
        adsStatus = (authed { s -> cloud.adsStatus(s, platformName) } as? CloudResult.Ok)?.value
    }

    /**
     * Toque num botão de anúncio. Vale no servidor, anúncio (UMP antes, se a região pedir),
     * espera da confirmação do Google (até ~20 s) e crédito pelo caminho de sempre. Roda no
     * escopo do app: sair da tela não corta o fluxo nem prende o "Continuar".
     */
    fun watchAd(place: AdPlace, ref: String? = null, amount: Int? = null) {
        if (adPhase(place) != AdPhase.IDLE || testLabDevice) return
        val scope = uiScope ?: return
        adPhases = adPhases + (place to AdPhase.LOADING)
        adNotices = adNotices - place
        scope.launch {
            try {
                runAd(place, ref, amount)
            } finally {
                adPhases = adPhases - place
            }
            loadAds()
        }
    }

    private suspend fun runAd(place: AdPlace, ref: String?, amount: Int?) {
        val session = profile.currentSession() ?: return
        val start = (authed { s -> cloud.adRewardStart(s, place.code, ref, amount) } as? CloudResult.Ok)?.value
        val vale = start?.vale
        if (start == null || start.status != "ok" || vale == null) {
            if (start?.status == "already" && ref != null) adWinsDone = adWinsDone + ref
            adNotices = adNotices + (place to t(start?.let { AdRules.startNotice(it.status) } ?: K.AD_UNAVAILABLE))
            return
        }
        val unit = AdRules.unitFor(place, rewardedAds.buildUsesTestAds, adsStatus?.testAds ?: true, rewardedAds.runsOnEmulator)
        val audience = AgeRules.audience(ensureAgeBand())
        val outcome = rewardedAds.show(unit, session.userId, vale, audience)
        // #95: conta ao servidor o que o aparelho viu (só medição; falha não muda o fluxo)
        authed { s -> cloud.adRewardReport(s, vale, AdRules.reportCode(outcome)) }
        var confirmed: AdValeStatus? = null
        if (outcome == AdShowOutcome.EARNED) {
            // assistiu até o fim: a vitória não volta a oferecer, mesmo se a confirmação atrasar
            if (ref != null) adWinsDone = adWinsDone + ref
            adPhases = adPhases + (place to AdPhase.CONFIRMING)
            confirmed = waitAdConfirmation(vale)
        }
        val serverStatus = confirmed?.status
        val k = AdRules.notice(outcome, serverStatus)
        val text = when {
            k != null -> t(k)
            place == AdPlace.MILE -> t(K.AD_MILE_DONE)
            // o que o servidor creditou de fato (o teto do dia pode ter cortado na aplicação)
            else -> t(K.DOUBLOON_BOUGHT, confirmed?.amount ?: start.amount)
        }
        adNotices = adNotices + (place to text)
        if (serverStatus == "applied") {
            if (place == AdPlace.MILE) loadMiles() else recoverPending()
        }
    }

    /** Consulta o vale até o Google confirmar (applied) ou o prazo passar. */
    private suspend fun waitAdConfirmation(vale: String): AdValeStatus {
        var last = AdValeStatus("pending", 0)
        repeat(AD_CONFIRM_TRIES) {
            val st = (authed { s -> cloud.adRewardStatus(s, vale) } as? CloudResult.Ok)?.value
            if (st != null) last = st
            if (last.status == "applied" || last.status == "expired" || last.status == "unknown") return last
            delay(AD_CONFIRM_STEP_MS)
        }
        return last
    }

    var adPrivacyNotice by mutableStateOf<String?>(null)
        private set

    /** Ajustes: "Privacidade dos anúncios" só aparece com anúncio ligado no servidor. */
    val adPrivacyShows: Boolean
        get() = AdRules.offerAds(rewardedAds.supported, adsStatus?.enabled == true, testLabDevice)

    fun openAdPrivacy() {
        val scope = uiScope ?: return
        adPrivacyNotice = null
        scope.launch {
            if (!rewardedAds.openPrivacyOptions(AgeRules.audience(cachedAgeBand()))) adPrivacyNotice = t(K.AD_PRIVACY_NONE)
        }
    }

    // ---------------- loja de dobrões (Google Play, #15) ----------------

    private val billing = StoreBilling()
    private val dobroesPrefs = Prefs()
    private var recovering = false

    // ---------------- carteira de dobrões no servidor (#34) ----------------

    /**
     * Quem chega com a carteira abrindo espera a abertura terminar (antes devolvia falso na hora e o login, o
     * flush de prêmios e o presente de boas-vindas desistiam, #72/#73). Não reentrante: nada dentro de
     * [ensureWallet] pode chamar [ensureWallet].
     */
    private val walletMutex = Mutex()

    /** Compra da loja em andamento (o botão fica ocupado até o servidor responder). */
    var storeBusy by mutableStateOf(false)
        private set

    /**
     * Garante a carteira aberta no servidor para a conta atual (uma vez por conta). Leva o saldo do
     * aparelho em [local] e os tokens que ele já somou: o servidor fica com o MAIOR saldo (até 200.000)
     * e não soma de novo o que já foi somado. Falso sem conta ou sem rede: nada que mexa em dobrões
     * roda até abrir (o app novo nunca grava saldo local de conta).
     */
    suspend fun ensureWallet(local: Int? = null): Boolean {
        if (profile.walletOpen) return true
        if (!profile.signedIn) return false
        return walletMutex.withLock {
            if (profile.walletOpen) return@withLock true  // outra chamada abriu enquanto esta esperava
            if (!profile.signedIn) return@withLock false
            val plan = Wallet.openPlan(local ?: profile.credits, deliveredTokens())
            val state = (authed { s -> cloud.dobroesOpen(s, plan.local, plan.delivered) } as? CloudResult.Ok)?.value
                ?: return@withLock false
            profile.markWalletOpen(profile.accountId)
            profile.setServerBalance(state.balance)
            profile.adoptServerItems(state.owned, state.fleets)
            true
        }
    }

    /** Pede ao servidor o saldo e os itens e grava no aparelho (único jeito de o saldo mudar). */
    suspend fun refreshBalance() {
        if (!profile.walletOpen) return
        val state = (authed { s -> cloud.dobroesBalance(s) } as? CloudResult.Ok)?.value ?: return
        if (!state.wallet) return
        profile.setServerBalance(state.balance)
        profile.adoptServerItems(state.owned, state.fleets)
    }

    /**
     * Compra na loja (pintura, casco ou cartucho) pelo servidor: ele debita e entrega o item. Sem
     * débito otimista. Devolve ok | owned | insufficient | not_found | offline. Convidado (sem conta)
     * paga da carteira local, só cosméticos.
     */
    suspend fun buyStoreItem(kind: String, id: String, price: Int): String {
        if (storeBusy) return "busy"
        storeBusy = true
        try {
            if (!profile.signedIn) {
                val ok = when (kind) {
                    "paint" -> profile.guestBuy(id, price)
                    "fleet" -> profile.guestBuyFleet(id, price)
                    else -> Ability.entries.firstOrNull { it.code == id }?.let { profile.guestBuyAbilityCharge(it, price) } ?: false
                }
                return if (ok) "ok" else "insufficient"
            }
            if (!ensureWallet()) return "offline"
            // cartucho: id de idempotência do aparelho, guardado até o servidor responder (resposta perdida não cobra 2×)
            val request = if (kind == "charge") {
                ChargeRequest.pick(dobroesPrefs.getString(CHARGE_REQUEST_KEY, ""), id, newRequestId())
                    .also { dobroesPrefs.putString(CHARGE_REQUEST_KEY, ChargeRequest.encode(id, it)) }
            } else null
            val r = (authed { s -> cloud.dobroesBuy(s, kind, id, request) } as? CloudResult.Ok)?.value ?: return "offline"
            if (r.status == "no_wallet") return "offline"
            if (request != null && ChargeRequest.finished(r.status)) dobroesPrefs.putString(CHARGE_REQUEST_KEY, "")
            profile.setServerBalance(r.balance)
            profile.adoptServerItems(r.owned, r.fleets)
            if (r.status == "ok" && kind == "charge") {
                Ability.entries.firstOrNull { it.code == id }?.let { profile.addCharge(it) }
            }
            return r.status
        } finally {
            storeBusy = false
        }
    }

    /** Nova tela de resultado: zera o estado da recompensa de dobrões da partida anterior. */
    fun resetOnlineAward() {
        onlineAward = OnlineAwardUi.NONE
        onlineAwardAmount = 0
    }

    private fun newRequestId(): String =
        buildString { repeat(32) { append("0123456789abcdef"[kotlin.random.Random.Default.nextInt(16)]) } }

    /** Estado da recompensa de dobrões da partida online no resultado. */
    var onlineAward by mutableStateOf(OnlineAwardUi.NONE)
        private set
    var onlineAwardAmount by mutableStateOf(0)
        private set

    private var awardQueue: List<PendingAward>
        get() = OnlineAwardQueue.decode(dobroesPrefs.getString(AWARDS_KEY, ""))
        set(value) = dobroesPrefs.putString(AWARDS_KEY, OnlineAwardQueue.encode(value))

    /**
     * Pede ao servidor a recompensa de dobrões da partida online atual. Guarda na fila antes de
     * enviar: se o app fechar ou a rede cair, a próxima abertura reenvia (o servidor paga uma vez
     * por sala). Contra a IA não existe isso: são zero dobrões.
     */
    suspend fun awardOnlineDobroes(shots: Int, hits: Int, sunk: Int, turns: Int, victory: Boolean, forId: String? = null) {
        val id = forId ?: onlineMatchId ?: return
        if (!profile.signedIn) return
        onlineAward = OnlineAwardUi.CHECKING
        onlineAwardAmount = 0
        awardQueue = OnlineAwardQueue.add(awardQueue, PendingAward(id, shots, hits, sunk, turns, victory, at = nowMillis()))
        flushOnlineAwards(current = id)
        if (onlineAward == OnlineAwardUi.CHECKING) onlineAward = OnlineAwardUi.RETRY
    }

    /** Reenvia as recompensas online que o servidor ainda não confirmou (abertura do app). */
    suspend fun flushOnlineAwards(current: String? = null): AwardFlushReport {
        if (awardQueue.isEmpty()) return AwardFlushReport(profile.walletOpen, emptyMap(), false)
        if (!ensureWallet()) return AwardFlushReport(false, emptyMap(), false)
        val statuses = mutableMapOf<String, String>()  // o que o servidor RESPONDEU e ficou na fila
        var networkFail = false
        for (a in awardQueue) {
            val res = authed { s ->
                cloud.awardOnlineMatch(s, a.matchId, a.shots, a.hits, a.sunk, a.turns, a.victory)
            }
            if (res !is CloudResult.Ok) {
                if (res is CloudResult.Fail && res.network) networkFail = true
                continue
            }
            val r = res.value
            if (!OnlineAwardQueue.settled(r.status) || r.status == "no_wallet") {
                statuses[a.matchId] = r.status
                continue
            }
            awardQueue = OnlineAwardQueue.remove(awardQueue, a.matchId)
            if (a.matchId == current) {
                onlineAwardAmount = r.amount
                onlineAward = when (r.status) {
                    "limit" -> OnlineAwardUi.LIMIT
                    "capped" -> OnlineAwardUi.CAPPED
                    else -> OnlineAwardUi.PAID
                }
            }
            if (r.amount > 0) refreshBalance()
            // convite de amigo nunca e liquidado por partida contra o adversario virtual (decisao do John, #112)
            if (a.matchId != botSession?.id) settleReferral(a.matchId)
        }
        return AwardFlushReport(true, statuses, networkFail)
    }

    var dobroesStatus by mutableStateOf<DobroesStoreStatus?>(null)
        private set

    /** A situação da aba Dobrões não chegou (rede ou servidor): mostra "tentar de novo" em vez de carregar para sempre (#62). */
    var dobroesLoadFailed by mutableStateOf(false)
        private set

    var dobroesProducts by mutableStateOf<List<StoreProduct>>(emptyList())
        private set

    var dobroesNotice by mutableStateOf<String?>(null)
        private set

    var dobroesBusy by mutableStateOf(false)
        private set

    /** Prêmio Beta de hoje (#28): nulo enquanto a situação da conta ainda não chegou. Escondido no iPhone (#118). */
    val premioView: PremioState?
        get() {
            val s = dobroesStatus ?: return null
            return premioState(s.tester, s.premioEnabled, s.premioClaimed, platformName)
        }

    /**
     * Vitrine paga visível. Android: com a Play, venda real ou vitrine beta (#28). iPhone (#65): só com a
     * ponte StoreKit pronta e `real_billing_ios_enabled` ligada; a flag manda também para testador.
     */
    val vitrineAberta: Boolean
        get() {
            val s = dobroesStatus ?: return false
            if (platformName == "ios") return vitrineIosVisivel(billing.available, s.realIosEnabled)
            return vitrineVisivel(billing.available, s.realEnabled, s.vitrineBeta)
        }

    /** iPhone: a aba Dobrões só existe com a venda aberta (#65). Nunca no Android (lá a aba é sempre dele). */
    val iosSaleOpen: Boolean
        get() = platformName == "ios" && vitrineIosVisivel(billing.available, dobroesStatus?.realIosEnabled ?: false)

    /** Ao abrir a loja no iPhone: pergunta ao servidor se a venda está ligada, para a aba aparecer ou não. */
    suspend fun refreshIosSaleGate() {
        if (platformName != "ios" || !billing.available || profile.currentSession() == null) return
        refreshDobroesStatus()
    }

    /**
     * Abrir a aba: situação da conta (Prêmio) e, com a Play, preços dos pacotes e compras que
     * ficaram para trás. No iPhone a aba só mostra o Prêmio (#30).
     */
    suspend fun loadDobroesStore() {
        dobroesLoadFailed = false
        if (profile.currentSession() == null) {
            dobroesStatus = null
            return
        }
        if (billing.available) dobroesProducts = billing.products()
        refreshDobroesStatus()
        recoverPending()
    }

    private suspend fun refreshDobroesStatus() {
        when (val r = authed { session -> cloud.dobroesStoreStatus(session) }) {
            is CloudResult.Ok -> { dobroesStatus = r.value; dobroesLoadFailed = false }
            else -> dobroesLoadFailed = true
        }
    }

    /**
     * Compra pela folha da Play. A Play confirma; o servidor confere e credita, e o saldo
     * só entra por [recoverPending] (uma vez por token).
     */
    suspend fun buyDobroesPack(pack: DoubloonPack) {
        if (dobroesBusy) return
        val session = profile.currentSession() ?: run {
            dobroesNotice = t(K.DOUBLOON_BUY_FAILED)
            return
        }
        dobroesBusy = true
        dobroesNotice = null
        try {
            when (val outcome = billing.buy(pack.code, session.userId)) {
                is BuyOutcome.Purchased -> when (val v = authed { s ->
                    // iPhone: só finaliza a transação com o crédito confirmado pelo servidor (#65)
                    verifyThenSettle(outcome.token, { cloud.dobroesVerify(s, outcome.productId, outcome.token, "vitrine") }, { billing.settle(it) })
                }) {
                    // o saldo entra em recoverPending (aviso "dobrões entraram")
                    is CloudResult.Ok -> dobroesNotice = avisoCompra(v.value.status)?.let { avisoTexto(it) }
                    is CloudResult.Fail -> dobroesNotice = t(K.DOUBLOON_BUY_FAILED)
                }
                BuyOutcome.Cancelled -> Unit
                BuyOutcome.Pending -> dobroesNotice = t(if (platformName == "ios") K.DOUBLOON_PENDING_IOS else K.DOUBLOON_PENDING)
                is BuyOutcome.Failed -> dobroesNotice = t(K.DOUBLOON_BUY_FAILED)
            }
        } finally {
            dobroesBusy = false
        }
        recoverPending()
        refreshDobroesStatus()
    }

    /** Toque num pacote para o qual a loja não devolveu preço (#118): avisa em vez de ficar mudo. */
    fun notifyPackUnavailable() {
        dobroesNotice = t(K.DOUBLOON_UNAVAILABLE)
    }

    /**
     * Prêmio Beta (#28): pede o resgate ao servidor, sem abrir a folha da Play. O saldo entra por
     * [recoverPending], uma vez por token.
     */
    suspend fun claimPremio() {
        if (dobroesBusy || profile.currentSession() == null) return
        dobroesBusy = true
        dobroesNotice = null
        try {
            dobroesNotice = when (val r = authed { s -> cloud.dobroesClaimPremio(s) }) {
                is CloudResult.Ok -> avisoPremio(r.value)?.let { avisoTexto(it) }
                is CloudResult.Fail -> t(K.DOUBLOON_BUY_FAILED)
            }
        } finally {
            dobroesBusy = false
        }
        recoverPending()
        refreshDobroesStatus()
    }

    /**
     * Atualiza o saldo com o que o servidor creditou (compra, Prêmio, anúncio) e avisa "+N" uma vez
     * por token (#34: o aparelho não soma mais nada, só mostra). Antes repete a conferência das
     * compras que a Play já confirmou (queda de rede, app fechado no meio). Roda ao abrir a aba, ao
     * voltar para o app e ao abrir o jogo com conta.
     */
    suspend fun recoverPending() {
        if (recovering || profile.currentSession() == null) return
        recovering = true
        try {
            // só a loja (Play ou App Store) tem recibos para repetir; o Prêmio (token premio:) chega direto por
            // dobroes_pending (#30). No iPhone são as transações sem finalizar (#65), só com a venda aberta.
            if (billing.available && (platformName != "ios" || iosSaleOpen)) billing.purchasedTokens().forEach { p ->
                authed { s ->
                    verifyThenSettle(p.token, { cloud.dobroesVerify(s, p.productId, p.token, "vitrine") }, { billing.settle(it) })
                }
            }
            // sem carteira aberta o servidor não creditou: a abertura soma o que está pendente (sem duplicar)
            if (!ensureWallet()) return
            val pending = (authed { s -> cloud.dobroesPending(s) } as? CloudResult.Ok)?.value ?: return
            val plan = PendingCredits.plan(
                pending.map { PendingCredit(it.purchaseToken, it.doubloons) },
                deliveredTokens()
            )
            // o conjunto de avisados fica guardado: se a confirmação se perder, o aviso não repete
            dobroesPrefs.putString(DELIVERED_KEY, plan.delivered.joinToString(","))
            refreshBalance()
            if (plan.total > 0) dobroesNotice = t(K.DOUBLOON_BOUGHT, plan.total)
            plan.toAck.forEach { token -> authed { s -> cloud.dobroesAck(s, token) } }
        } finally {
            recovering = false
        }
    }

    private fun deliveredTokens(): Set<String> =
        dobroesPrefs.getString(DELIVERED_KEY, "").split(',').filter { it.isNotBlank() }.toSet()

    // ---------------- placar ----------------

    var leaderboardSeasonMode by mutableStateOf(true)
    var leaderboardEntries by mutableStateOf<List<LeaderboardEntry>>(emptyList())
        private set
    var myRank by mutableStateOf<MyRank?>(null)
        private set
    var seasonTrophies by mutableStateOf<List<SeasonTrophy>>(emptyList())
        private set

    suspend fun loadLeaderboard(season: Boolean) {
        val session = profile.currentSession() ?: return
        val r = if (season) cloud.leaderboardSeason(session) else cloud.leaderboardOverall(session)
        leaderboardEntries = (r as? CloudResult.Ok)?.value.orEmpty()
        loadMyRank(season)
    }

    /** Ranking de troféus da última temporada fechada — ouro, prata e bronze. */
    suspend fun loadSeasonTrophies() {
        val session = profile.currentSession() ?: return
        seasonTrophies = (cloud.seasonTrophies(session) as? CloudResult.Ok)?.value.orEmpty()
    }

    /** Posição na temporada para o cartão do dia do deque (nula sem partida na temporada). */
    var menuSeasonPosition by mutableStateOf<Long?>(null)
        private set

    /** Pedidos de amizade esperando resposta — selo do atalho Amigos no deque. */
    val incomingFriendRequests: Int
        get() = friendships.count { it.status == "pending" && it.addresseeId == profile.accountId }

    /** O que o deque mostra além do perfil: posição na temporada e pedidos de amizade. */
    suspend fun loadMenuExtras() {
        if (!profile.signedIn) {
            menuSeasonPosition = null
            return
        }
        refreshFriendships()
        if (seasonPass?.joined == true) {
            menuSeasonPosition = (authed { session -> cloud.myRank(session, season = true) } as? CloudResult.Ok)
                ?.value?.position?.takeIf { it > 0 }
        }
    }

    private suspend fun loadMyRank(season: Boolean) {
        val session = profile.currentSession() ?: return
        myRank = (cloud.myRank(session, season) as? CloudResult.Ok)?.value
    }

    // ---------------- feedback e badges ----------------

    var feedbackSending by mutableStateOf(false)
    var feedbackSent by mutableStateOf(false)
    /** Mensagem do último envio que falhou (limite de pendentes ou rede) — nula quando deu certo. */
    var feedbackError by mutableStateOf<String?>(null)

    /** Para onde o "Voltar" da tela de feedback leva — Ajustes ou Perfil, quem abriu. */
    var feedbackReturn by mutableStateOf(Screen.SETTINGS)

    /**
     * Para onde voltar depois de entrar na conta, quando o perfil foi aberto só para
     * isso (cartão Online do menu sem login). Nulo = perfil aberto normalmente.
     */
    var loginReturn by mutableStateOf<Screen?>(null)

    /** Abre o perfil já na seção de conta; ao entrar, volta para [from]. */
    fun openLogin(from: Screen) {
        loginReturn = from
        screen = Screen.PROFILE
    }

    fun openFeedback(from: Screen) {
        feedbackReturn = from
        feedbackSent = false
        feedbackError = null
        screen = Screen.FEEDBACK
    }

    /** Manda um bug ou sugestão — precisa de conta, senão não tem pra quem devolver a recompensa. */
    suspend fun submitFeedback(kind: String, message: String) {
        if (profile.currentSession() == null) return
        feedbackSending = true
        feedbackError = null
        val result = authed { s ->
            cloud.submitFeedback(s, kind, message, appVersionLabel, platformName, I18n.lang.code)
        }
        feedbackSending = false
        feedbackSent = result is CloudResult.Ok
        if (result is CloudResult.Fail) {
            feedbackError = t(if ("feedback_limit" in result.message) K.FEEDBACK_FORM_LIMIT else K.FEEDBACK_FORM_ERROR)
        }
    }

    /** Feedback avaliado (aprovado ou recusado) em exibição no popup, já reivindicado e aplicado. */
    var feedbackReward by mutableStateOf<FeedbackUpdate?>(null)
        private set

    private val feedbackQueue = ArrayDeque<FeedbackUpdate>()

    /**
     * Checa se algum feedback foi avaliado — mesmo padrão de polling de [loadSeason],
     * sem push de verdade; roda na abertura e ao voltar do segundo plano. Todos os
     * avaliados entram numa fila e aparecem um popup por vez.
     */
    suspend fun checkFeedbackRewards() {
        if (feedbackReward != null || feedbackQueue.isNotEmpty()) return
        val session = profile.currentSession() ?: return
        // com carteira o servidor credita a recompensa no resgate; sem ela não resgata (tenta depois)
        if (!ensureWallet()) return
        val updates = (cloud.pendingFeedbackUpdates(session) as? CloudResult.Ok)?.value.orEmpty()
        feedbackQueue.addAll(updates)
        showNextFeedbackReward()
    }

    /**
     * Reivindica no servidor PRIMEIRO e só aplica a recompensa que voltou de lá — se o
     * app morrer no meio, ou outro aparelho já tiver reivindicado, nada é dado duas vezes.
     */
    private suspend fun showNextFeedbackReward() {
        while (feedbackQueue.isNotEmpty()) {
            val next = feedbackQueue.removeFirst()
            val claimed = (authed { s -> cloud.claimFeedback(s, next.id) } as? CloudResult.Ok)?.value ?: continue
            if (claimed.status == "approved") {
                if (claimed.rewardCredits > 0) refreshBalance()
                Ability.entries.firstOrNull { it.code == claimed.rewardAbilityCode }?.let { ability ->
                    repeat(claimed.rewardCharges.coerceAtLeast(1)) { profile.grantAbilityCharge(ability) }
                }
            }
            feedbackReward = claimed
            return
        }
    }

    /** Fecha o popup atual e mostra o próximo da fila, se houver. */
    fun ackFeedbackReward() {
        val shown = feedbackReward ?: return
        feedbackReward = null
        // um feedback aprovado pode ter acabado de render o badge de Colaborador
        uiScope?.launch {
            if (shown.status == "approved") loadBadges()
            showNextFeedbackReward()
        }
    }

    // ---------------- aviso de lançamento (#36) ----------------

    private val launchPrefs = Prefs()

    /** Variação do aviso de lançamento pendente de "Entendi"; nulo = nada a mostrar. */
    var launchNotice by mutableStateOf<LaunchVariant?>(null)
        private set

    /** Só no deque, nunca em partida, por cima de convite ou do popup de atualização. */
    val launchNoticeShowing: Boolean
        get() = launchNotice != null && screen == Screen.MENU && match == null &&
            pendingInvite == null && !updatePopupPending

    /**
     * Pergunta ao servidor se o aviso vale para esta conta (interruptor, plataforma, já visto).
     * O aviso é só do Android: no iPhone nem pergunta. Falha de rede = nada aparece.
     */
    suspend fun checkLaunchNotice() {
        if (platformName == "ios" || launchNotice != null) return
        val session = profile.currentSession()
        val signedIn = session != null
        val status = (
            if (signedIn) authed { s -> cloud.launchNoticeStatus(s, platformName) }
            else cloud.launchNoticeStatus(null, platformName)
            ) as? CloudResult.Ok
        val localSeen = launchPrefs.getInt(launchNoticeKey(session?.userId), 0) == 1
        when (val decision = launchNoticeDecision(status?.value, signedIn, localSeen)) {
            LaunchNoticeDecision.Hide -> Unit
            LaunchNoticeDecision.AckOnly -> authed { s -> cloud.launchNoticeAck(s) }
            is LaunchNoticeDecision.Show -> launchNotice = decision.variant
        }
    }

    /** "Entendi": some na hora, grava a marca local e avisa o servidor (se falhar, o AckOnly reenvia). */
    fun ackLaunchNotice() {
        if (launchNotice == null) return
        launchNotice = null
        val session = profile.currentSession()
        launchPrefs.putInt(launchNoticeKey(session?.userId), 1)
        if (session != null) uiScope?.launch { authed { s -> cloud.launchNoticeAck(s) } }
    }

    var badges by mutableStateOf<List<EarnedBadge>>(emptyList())
        private set

    suspend fun loadBadges() {
        val session = profile.currentSession() ?: run { badges = emptyList(); return }
        val rows = (cloud.myBadges(session) as? CloudResult.Ok)?.value ?: return
        badges = rows.mapNotNull { row -> Badge.of(row.code)?.let { EarnedBadge(it, row.earnedAt) } }
    }

    // ---------------- perfil de amigo ----------------

    var viewedFriendProfile by mutableStateOf<FriendProfile?>(null)
        private set
    var friendProfileLoading by mutableStateOf(false)
        private set

    suspend fun loadFriendProfile(friendId: String) {
        val session = profile.currentSession() ?: return
        friendProfileLoading = true
        viewedFriendProfile = (cloud.friendProfile(session, friendId) as? CloudResult.Ok)?.value
        friendProfileLoading = false
    }

    fun closeFriendProfile() {
        viewedFriendProfile = null
    }

    // ---------------- ações compartilhadas entre LAN e online ----------------

    private fun sendToOpponent(line: String) {
        when (match?.opponent) {
            Opponent.LAN -> link.send(line)
            Opponent.ONLINE -> onlineLink.send(line)
            else -> Unit
        }
    }

    /** Uma linha chegou do outro aparelho — mesmo protocolo para LAN e online. */
    private fun onLine(line: String) {
        lastOpponentLineAt = nowMillis()
        walkoverLineSeen = true
        if (practiceSwitchSide != null) {
            // durante o aviso a partida ainda é a da IA: guarda e repete depois da troca
            practiceLines += line
            return
        }
        val m = match ?: return
        // partida contra o adversario virtual nao tem ligacao: linha atrasada da sala fechada e ignorada (#119)
        if (!BotRules.acceptsNetworkLine(m.bot != null)) return
        val parts = Protocol.parts(line)
        when (parts.firstOrNull()) {
            Protocol.HELLO -> {
                // nome ofensivo vindo de app antigo ou cliente alterado nunca chega à tela (#58)
                parts.getOrNull(1)?.let { m.setName(m.mySide.other(), displayOther(it, t(K.COMMANDER))) }
                // rede local: quem entra joga no modo de quem abriu a partida (no online
                // isso já vem da sala). Só troca antes de qualquer frota ir a bordo
                val hostMode = parts.getOrNull(2)?.let { code -> GameMode.entries.firstOrNull { it.name == code } }
                if (hostMode != null && hostMode != m.mode && m.opponent == Opponent.LAN &&
                    m.mySide == Side.ENEMY && m.phase == Phase.PLACEMENT && m.fleetsReady == 0
                ) {
                    val hostName = parts.getOrNull(1)?.let { displayOther(it, t(K.COMMANDER)) }
                    mode = hostMode
                    startLanMatch(Side.ENEMY)
                    hostName?.let { match?.setName(Side.PLAYER, it) }
                }
            }

            Protocol.FLEET -> parts.getOrNull(1)
                ?.let { m.applyRemoteFleet(FleetCodec.decode(it)) }

            Protocol.ABILITY -> parts.getOrNull(1)
                ?.let { code -> Ability.entries.firstOrNull { it.code == code } }
                ?.let {
                    // habilidade fora da vez: os aparelhos discordam de quem joga (#67)
                    if (outOfTurnOnline(m)) return
                    m.selectAbility(it, ignoreCooldown = parts.getOrNull(2) == "1", fromRemote = true)
                }

            Protocol.ACT -> {
                val x = parts.getOrNull(1)?.toIntOrNull() ?: return
                val y = parts.getOrNull(2)?.toIntOrNull() ?: return
                // tiro fora da vez nunca é aplicado como se fosse do outro lado (#67); online
                // pede o log da sala para os dois aparelhos voltarem a concordar
                if (outOfTurnOnline(m)) return
                m.act(Coord(x, y), by = m.mySide.other())
            }

            // só provocação conhecida: texto livre de cliente alterado é ignorado (#58)
            Protocol.TAUNT -> parts.getOrNull(1)?.takeIf { isKnownTaunt(it) }?.let { m.sendTaunt(m.mySide.other(), it) }

            Protocol.REMATCH -> {
                rematchRequestedByOpponent = true
                maybeStartRematch()
            }

            // revanche online: o anfitrião abriu a sala nova — entra nela pelo id
            Protocol.ROOM -> {
                val roomId = parts.getOrNull(1) ?: return
                if (m.opponent != Opponent.ONLINE || !rematchRequestedByMe) return
                val session = profile.currentSession() ?: return
                rematchRequestedByMe = false
                rematchRequestedByOpponent = false
                onlineLink.acceptInvite(
                    session, roomId,
                    onState = { s, side -> onMain { onOnlineState(s, side) } },
                    onLine = { line -> onMain { onLine(line) } }
                )
            }

            Protocol.QUIT -> {
                val walkover = Protocol.isWalkover(parts)
                m.abandon(m.mySide, walkover = walkover)
                // vitória por ausência já gravada pelo servidor (#85): confere a milha devolvida
                if (walkover) syncWalkoverRefund()
                opponentQuit = true
                if (m.opponent == Opponent.LAN) closeLink() else closeOnline()
                // só a tela de batalha leva sozinha ao relatório: quem ainda estava
                // posicionando a frota ficava preso numa partida que já tinha acabado
                if (screen == Screen.PLACEMENT || screen == Screen.HANDOFF) screen = Screen.RESULT
            }

            Protocol.PAUSE -> startOpponentPauseWatch()
            Protocol.RESUME -> stopOpponentPauseWatch()

            Protocol.DROP -> if (m.opponent == Opponent.ONLINE) {
                if (Protocol.isWalkover(parts)) {
                    // este aparelho não entrou a tempo (#85): o adversário venceu por ausência
                    m.lostByAbsence()
                    closeOnline()
                    if (screen == Screen.PLACEMENT || screen == Screen.HANDOFF) screen = Screen.RESULT
                } else {
                    m.lostByDisconnect()
                    closeOnline()
                }
            }
        }
    }

    // ---------------- conexão instável (online) ----------------

    /**
     * Jogada do adversário que chegou fora da vez dele, numa partida online em batalha:
     * pede a ressincronização pelo log da sala e devolve true (a jogada não é aplicada).
     * Rede local não tem log, então só deixa o [Match.act] ignorar.
     */
    private fun outOfTurnOnline(m: Match): Boolean {
        if (m.opponent != Opponent.ONLINE || m.phase != Phase.BATTLE) return false
        if (m.turnOwner == m.mySide.other()) return false
        onlineLink.requestResync()
        return true
    }

    /** Instante da última linha do adversário (qualquer tipo) — o vigia só dispara com ele calado. */
    private var lastOpponentLineAt = 0L
    private var lastResyncAt: Long? = null
    private var resyncWatchJob: Job? = null

    /**
     * Vigia dos dois em AGUARDE (#67): a cada segundo confere se, em batalha, este aparelho
     * está sem a vez e sem notícia do adversário há tempo demais ([shouldResync]) e pede a
     * ressincronização pelo log. Para sozinho quando a partida online acaba.
     */
    private fun startResyncWatch() {
        resyncWatchJob?.cancel()
        lastOpponentLineAt = nowMillis()
        lastResyncAt = null
        resyncWatchJob = uiScope?.launch {
            var waitingSince: Long? = null
            while (true) {
                delay(1000)
                val m = match
                if (m == null || m.opponent != Opponent.ONLINE || m.phase == Phase.RESULT) break
                if (m.phase != Phase.BATTLE || m.turnOwner == m.mySide) {
                    waitingSince = null
                    continue
                }
                val now = nowMillis()
                if (waitingSince == null) waitingSince = now
                if (shouldResync(
                        now, waitingSince, lastOpponentLineAt, onlineLink.selfOffline,
                        opponentPaused || selfPausedAtMillis != null, opponentDropSecondsLeft, lastResyncAt
                    )
                ) {
                    lastResyncAt = now
                    onlineLink.requestResync()
                }
            }
        }
    }

    /**
     * Chegou o log inteiro da sala: reconstrói a partida por ele e troca a atual. Se uma
     * jogada nossa saiu depois de o log ser baixado, ela não está nele — descarta e pede de
     * novo, em vez de apagar o próprio tiro.
     */
    private fun onResyncLog(log: List<OnlineMessage>, stamp: Int) {
        val m = match ?: return
        if (m.opponent != Opponent.ONLINE || m.phase != Phase.BATTLE) return
        if (onlineLink.sentCount != stamp) {
            onlineLink.requestResync()
            return
        }
        val selfId = onlineLink.selfId ?: return
        val lines = log.map { ReplayLine(it.id, if (it.senderId == selfId) m.mySide else m.mySide.other(), it.body) }
        val rebuilt = replayNetworkMatch(m.mode, m.mySide, m.nameOne, m.nameTwo, lines, localId = m.localId) ?: return
        if (sameBattleState(m, rebuilt)) return
        match = rebuilt
    }

    /** Este aparelho perdeu o servidor no meio da partida online — a tela avisa. */
    val onlineSelfOffline: Boolean
        get() = match?.opponent == Opponent.ONLINE && match?.phase == Phase.BATTLE && onlineLink.selfOffline

    /**
     * Segundos até a vitória por queda do adversário — nulo enquanto ele estiver
     * aparecendo (ou já avisou que pausou, que tem contagem própria). Os primeiros
     * [DROP_GRACE_SECONDS] sem sinal não contam: uma oscilação curta não assusta ninguém.
     */
    val opponentDropSecondsLeft: Int?
        get() {
            val m = match ?: return null
            if (m.opponent != Opponent.ONLINE || m.phase != Phase.BATTLE || opponentPaused) return null
            val away = onlineLink.opponentAwaySeconds ?: return null
            if (away < DROP_GRACE_SECONDS) return null
            return (DROP_GRACE_SECONDS + DROP_TIMEOUT_SECONDS - away).coerceAtLeast(0)
        }

    /** O prazo acabou com o adversário fora: vitória, e o aviso fica na sala para ele. */
    fun claimDropVictory() {
        val m = match ?: return
        if (m.opponent != Opponent.ONLINE || m.phase != Phase.BATTLE) return
        if (opponentDropSecondsLeft != 0) return
        onlineLink.send(Protocol.DROP)
        onlineLink.finish("abandoned")
        m.abandon(m.mySide)
        closeOnline()
    }

    // ---------------- vitória por ausência no posicionamento (#85) ----------------

    /** Segundos até a vitória por ausência; nulo sem contagem (ver [WalkoverRules.secondsLeft]). */
    var walkoverSecondsLeft by mutableStateOf<Int?>(null)
        private set

    /** O servidor devolveu a milha gasta nesta partida a quem ficou. */
    var walkoverMileRefunded by mutableStateOf(false)
        private set

    private var walkoverJob: Job? = null
    private var walkoverJoinedAt = 0L
    private var walkoverLineSeen = false
    private var walkoverLastAttempt: Long? = null

    /**
     * Vigia do posicionamento online: a cada segundo calcula a contagem ([WalkoverRules]) e, ao zerar,
     * pede a vitória ao servidor, que confere os 60 s sem sinal desde a entrada. Para sozinho quando a
     * partida sai do posicionamento (a batalha tem a pausa e a queda de conexão).
     */
    private fun startWalkoverWatch() {
        walkoverJob?.cancel()
        walkoverJoinedAt = nowMillis()
        walkoverLineSeen = false
        walkoverLastAttempt = null
        walkoverSecondsLeft = null
        walkoverMileRefunded = false
        walkoverJob = uiScope?.launch {
            while (true) {
                delay(1000)
                val m = match
                if (m == null || m.opponent != Opponent.ONLINE || m.phase != Phase.PLACEMENT) {
                    walkoverSecondsLeft = null
                    break
                }
                val now = nowMillis()
                val since = ((now - walkoverJoinedAt) / 1000L).toInt()
                val left = WalkoverRules.secondsLeft(
                    placement = true,
                    sinceJoinSeconds = since,
                    opponentAwaySeconds = onlineLink.opponentAwaySeconds,
                    opponentLineSeen = walkoverLineSeen,
                    selfOffline = onlineLink.selfOffline
                )
                walkoverSecondsLeft = left
                if (WalkoverRules.shouldClaim(left, now, walkoverLastAttempt)) {
                    walkoverLastAttempt = now
                    claimWalkover()
                }
            }
        }
    }

    /**
     * A contagem zerou: pede a vitória ao servidor. Só ele decide (60 s sem sinal do adversário desde a
     * entrada); se ele disser que o adversário apareceu, a partida segue e a contagem tenta de novo
     * depois do intervalo. Resolvido a favor deste aparelho: vitória por ausência. O relato ranqueado
     * sai da tela de resultado, como em toda partida, e o servidor já devolve os pontos gravados.
     */
    private suspend fun claimWalkover() {
        val m = match ?: return
        val id = onlineMatchId ?: return
        val me = profile.currentSession()?.userId ?: return
        val out = (authed { session -> cloud.resolveWalkover(session, id) } as? CloudResult.Ok)?.value ?: return
        if (!out.settled) return
        val current = match ?: return
        if (current !== m || current.phase != Phase.PLACEMENT) return
        if (out.winnerId == me) {
            walkoverMileRefunded = out.milesRefunded
            current.abandon(current.mySide, walkover = true)
            opponentQuit = true
            closeOnline()
            screen = Screen.RESULT
            loadMiles()
        } else {
            current.lostByAbsence()
            closeOnline()
            screen = Screen.RESULT
        }
    }

    /** Depois de o servidor gravar o WO sozinho (QUIT|WO): lê a milha devolvida e atualiza o saldo. */
    private fun syncWalkoverRefund() {
        val id = onlineMatchId ?: return
        uiScope?.launch {
            val out = (authed { session -> cloud.resolveWalkover(session, id) } as? CloudResult.Ok)?.value
            if (out?.settled == true) {
                walkoverMileRefunded = out.milesRefunded
                loadMiles()
            }
        }
    }

    // ---------------- pausa em segundo plano (online) ----------------

    /** Instante em que ESTE aparelho foi para segundo plano — nulo enquanto ativo. */
    private var selfPausedAtMillis: Long? = null
    private var opponentPausedAtMillis: Long? = null
    private var opponentPauseJob: Job? = null

    /** Se o adversário avisou que pausou — a tela de batalha mostra a contagem. */
    var opponentPaused by mutableStateOf(false)
        private set
    var opponentPauseSecondsLeft by mutableStateOf(PAUSE_TIMEOUT_SECONDS)
        private set

    /**
     * Chamado sempre que o app inteiro entra ou sai de primeiro plano (ver
     * `AppForeground` e o `LaunchedEffect` em [App]). Só importa durante o combate
     * de uma partida online — cada lado mede os 60s pelo próprio relógio ([nowMillis]),
     * então não precisa confiar em nenhuma mensagem do outro para decidir a própria
     * desistência, só para avisar a interface do adversário.
     */
    fun onForegroundChanged(active: Boolean) {
        val m = match ?: return
        if (m.opponent != Opponent.ONLINE || m.phase != Phase.BATTLE) return
        if (!active) {
            if (selfPausedAtMillis != null) return
            selfPausedAtMillis = nowMillis()
            onlineLink.send(Protocol.PAUSE)
        } else {
            val pausedAt = selfPausedAtMillis ?: return
            selfPausedAtMillis = null
            if (nowMillis() - pausedAt >= PAUSE_TIMEOUT_MS) {
                m.forfeitByTimeout()
            } else {
                onlineLink.send(Protocol.RESUME)
            }
        }
    }

    private fun startOpponentPauseWatch() {
        opponentPausedAtMillis = nowMillis()
        opponentPaused = true
        opponentPauseSecondsLeft = PAUSE_TIMEOUT_SECONDS
        opponentPauseJob?.cancel()
        opponentPauseJob = uiScope?.launch {
            while (opponentPauseSecondsLeft > 0) {
                delay(1000)
                opponentPauseSecondsLeft--
            }
            if (opponentPaused) match?.abandon(match!!.mySide)
            opponentPaused = false
        }
    }

    private fun stopOpponentPauseWatch() {
        opponentPauseJob?.cancel()
        opponentPauseJob = null
        opponentPaused = false
    }

    /** Dispara e conta ao adversário — os dois aparelhos resolvem o mesmo tiro. */
    fun fireShared(coord: Coord) {
        val m = match ?: return
        if (m.opponent.isNetwork()) {
            // só sai pela rede a jogada válida agora (#67): fora da vez ou em casa já atirada
            // o outro aparelho aplicaria algo que este não aplicou
            if (!m.canAct(m.mySide, coord)) return
            sendToOpponent(Protocol.act(coord.x, coord.y))
            m.act(coord, by = m.mySide)
        } else {
            m.act(coord)
        }
    }

    fun useAbilityShared(ability: Ability, ignoreCooldown: Boolean = false) {
        val m = match ?: return
        if (m.opponent.isNetwork()) {
            if (!m.abilityAvailable(ability, ignoreCooldown)) return
            sendToOpponent(Protocol.ability(ability.code, ignoreCooldown))
        }
        m.selectAbility(ability, ignoreCooldown)
    }

    /** Manda a própria frota assim que ela é confirmada. */
    fun sendFleet() {
        val m = match ?: return
        if (!m.opponent.isNetwork()) return
        sendToOpponent(Protocol.fleet(FleetCodec.encode(m.board(m.mySide).ships)))
    }

    /** Emoji ou grito de guerra: decoração pura, não passa pela lógica da partida. */
    fun sendTaunt(code: String) {
        val m = match ?: return
        if (m.bot != null) {
            // adversario virtual (#112): o jogador "fala" como na online (so a lista fechada) e o adversario responde
            // de vez em quando, depois de um tempo humano, tambem so com emote ou frase pronta
            m.sendTaunt(m.mySide, code)
            BotRules.replyTo(code)?.let { reply ->
                uiScope?.launch {
                    delay(Random.nextLong(1_500L, 4_001L))
                    if (match === m && m.phase == Phase.BATTLE) m.sendTaunt(m.mySide.other(), reply)
                }
            }
            return
        }
        if (!m.opponent.isNetwork()) return
        sendToOpponent(Protocol.taunt(code))
        m.sendTaunt(m.mySide, code)
    }

    /**
     * Pede revanche na mesma ligação: os dois lados precisam pedir para a partida
     * recomeçar, senão um dos dois ficaria esperando sem saber que o outro já saiu
     * da tela de resultado.
     */
    fun requestRematch() {
        val m = match ?: return
        if (m.bot != null) {
            // adversario virtual (#112): o botao e o "aguardando" sao iguais aos da revanche humana; passados uns
            // segundos o adversario "saiu da sala" (mesma tela de quando um humano sai), sem nova partida no servidor
            if (rematchRequestedByMe || opponentQuit) return
            // revanche e uma partida nova: custa 1 milha como a humana (sem milha, o mesmo popup)
            if (!hasMileOrPrompt()) return
            rematchRequestedByMe = true
            uiScope?.launch {
                delay(BotRules.rematchWaitMillis())
                if (match !== m || !rematchRequestedByMe) return@launch
                rematchRequestedByMe = false
                // ~30% das vezes ele topa (nova partida, mesmas cotas do servidor); senao "saiu da sala"
                if (BotRules.rematchAccepted() && startBotRematch(m)) return@launch
                if (match === m) opponentQuit = true
            }
            return
        }
        val connected = when (m.opponent) {
            Opponent.LAN -> linkState == LinkState.CONNECTED
            Opponent.ONLINE -> onlineLinkState == LinkState.CONNECTED
            else -> false
        }
        if (!connected) return
        // revanche online é uma partida nova: custa 1 milha como qualquer outra
        if (m.opponent == Opponent.ONLINE && !hasMileOrPrompt()) return
        rematchRequestedByMe = true
        sendToOpponent(Protocol.REMATCH)
        maybeStartRematch()
    }

    /** Revanche aceita pelo adversario virtual: `bot_rematch_start` (mesma modalidade, cotas e milha). Falso = nao abriu. */
    private suspend fun startBotRematch(old: Match): Boolean {
        val bot = old.bot ?: return false
        val prev = botSession ?: return false
        val start = (authed { s -> cloud.botRematchStart(s, prev.id, bot.name, appVersionName) } as? CloudResult.Ok)?.value
        val id = start?.id
        if (start != null && BotRules.startAccepted(start.outcome) && id != null && match !== old) {
            // o jogador saiu durante a chamada: a partida nao abre e a linha aberta no servidor fecha
            authed { s -> cloud.botMatchReport(s, id, false) }
            return false
        }
        if (match !== old || start == null || !BotRules.startAccepted(start.outcome) || id == null) return false
        opponentQuit = false
        rankedResultSent = false
        rankedOutcome = null
        rankedReport = RankedReport.IDLE
        rankBefore = null
        botReported = false
        botSession = BotSession(id, start.ranked, bot.name)
        match = BotReplay.newBotMatch(old.mode, bot.name, start.level)
        val look = BotPersonas.look(bot.name, BotLevel.of(start.level), profile.xp, start.rating, exact = true)
        botOpponentProfile = OpponentProfile(bot.name, "", look.avatarId, look.xp, look.rating, BotPersonas.countryOf(bot.name))
        botOpponentRanked = start.ranked
        if (start.ranked) uiScope?.launch { loadRankBefore() }
        uiScope?.launch { loadMiles() }
        screen = Screen.PLACEMENT
        return true
    }

    private fun maybeStartRematch() {
        if (!rematchRequestedByMe || !rematchRequestedByOpponent) return
        val old = match ?: return
        when (old.opponent) {
            Opponent.LAN -> {
                rematchRequestedByMe = false
                rematchRequestedByOpponent = false
                startLanMatch(old.mySide)
            }
            // online: a revanche vai para uma sala nova. Quem abriu a sala antiga cria a
            // nova e manda o id ([Protocol.ROOM]); o outro lado segue "aguardando" até
            // a linha chegar e entra por ela — os dois começam pelo caminho normal de
            // partida online (milha cobrada, ranqueada valendo de novo)
            Opponent.ONLINE -> {
                if (old.mySide != Side.PLAYER) return
                rematchRequestedByMe = false
                rematchRequestedByOpponent = false
                // a espera da sala nova não mostra código: o da sala antiga confundia
                onlineCode = null
                onlineLink.openRematchRoom(
                    mode.name,
                    onState = { s, side -> onMain { onOnlineState(s, side) } },
                    onLine = { line -> onMain { onLine(line) } }
                )
            }
            else -> Unit
        }
    }

    // ---------------- conta e sincronização ----------------

    /** Cria a conta e já sobe a carreira que existir neste aparelho. */
    suspend fun createAccount(email: String, password: String, username: String): Pair<Boolean, String> =
        // nome ofensivo ou fora de 3 a 18 caracteres nem chega ao servidor (#58)
        if (NameFilter.validate(username) != NameFilter.Check.OK) {
            false to t(if (NameFilter.validate(username) == NameFilter.Check.OFFENSIVE) K.NAME_OFFENSIVE else K.NAME_INVALID)
        } else when (val r = cloud.signUp(email, password, username)) {
            is CloudResult.Ok -> {
                val local = profile.credits
                profile.rememberSession(r.value)
                profile.rename(username)
                cloud.saveProfile(r.value, profile.snapshot())
                ensureWallet(local)
                claimPendingWelcome()
                recordLoginOk()
                true to t(K.AUTH_CREATED)
            }

            is CloudResult.Fail -> false to r.message
        }

    /**
     * Entra na conta. Se a nuvem tiver carreira mais avançada, ela vence; se a deste
     * aparelho estiver na frente, é ela que sobe. Nunca se perde o maior progresso.
     */
    suspend fun signIn(email: String, password: String): Pair<Boolean, String> =
        when (val r = cloud.signIn(email, password)) {
            is CloudResult.Ok -> {
                val local = profile.credits  // carteira do convidado: vai para a conta uma vez
                profile.rememberSession(r.value)
                sessionExpiredNotice = null
                applyNameReset()
                val merged = mergeWithCloud() ?: t(K.AUTH_CONNECTED_NO_SYNC)
                ensureWallet(local)
                claimPendingWelcome()
                recordLoginOk()
                true to merged
            }

            is CloudResult.Fail -> false to r.message
        }

    private val googleAuth = GoogleAuth()

    /**
     * Entra com a conta Google: pede a credencial ao sistema e troca o token de
     * identidade por uma sessão no Supabase. Mesmo gatilho de fusão de carreira do
     * login por e-mail — se o comandante já tinha conta pelo e-mail do Google, cai
     * na mesma carreira (ver `supabase/schema.sql`, `on_auth_user_created`).
     */
    suspend fun signInWithGoogle(): Pair<Boolean, String> = when (val g = googleAuth.signIn()) {
        is GoogleAuthResult.Cancelled -> false to ""
        is GoogleAuthResult.Fail -> false to g.message
        is GoogleAuthResult.Ok -> when (val r = cloud.signInWithGoogle(g.idToken)) {
            is CloudResult.Ok -> true to afterIdTokenLogin(r.value)
            is CloudResult.Fail -> false to r.message
        }
    }

    /** Pós-login por token de identidade (Google e Apple): guarda a sessão, funde a carreira e abre a carteira. */
    private suspend fun afterIdTokenLogin(session: Session): String {
        val local = profile.credits  // carteira do convidado: vai para a conta uma vez
        profile.rememberSession(session)
        sessionExpiredNotice = null
        applyNameReset()  // nome trocado à força no servidor volta para cá antes de a carreira subir (#58)
        val merged = mergeWithCloud() ?: t(K.AUTH_CONNECTED_NO_SYNC)
        ensureWallet(local)
        claimPendingWelcome()
        recordLoginOk()
        return merged
    }

    val appleAuth = AppleAuth()

    /**
     * Entra com a Apple (App Store 4.8). O token não traz nome, então a sessão segue com o nome que já
     * está na nuvem (`handle_new_user` o deixa único; "Comandante" repetido quebraria o `unique` de
     * `profiles.username` e a sincronização). O nome da Apple (só na 1ª autorização) é aplicado DEPOIS da
     * fusão e só em convidado sem nome e carreira nova na nuvem (ver [appleInitialName]).
     */
    suspend fun signInWithApple(): Pair<Boolean, String> = when (val a = appleAuth.signIn()) {
        is AppleAuthResult.Cancelled -> false to ""
        is AppleAuthResult.Fail -> false to a.message
        is AppleAuthResult.Ok -> if (offerExistingAccount(a.firstAuthorization, profile.signedIn)) {
            // 1ª autorização: pergunta se já joga com o Google ANTES de trocar o token por sessão,
            // para não criar uma conta vazia que ficaria órfã (#63). O popup chama as funções abaixo.
            appleOffer = a
            false to ""
        } else {
            finishAppleSignIn(a)
        }
    }

    /** Autorização da Apple à espera da resposta do popup "Já joga com Google?" (#63). Nulo = sem pergunta. */
    var appleOffer by mutableStateOf<AppleAuthResult.Ok?>(null)
        private set

    /** Fechou o popup sem escolher: nada acontece, a Apple pode ser pedida de novo. */
    fun dismissAppleOffer() {
        appleOffer = null
    }

    /** "Não, criar conta nova": segue o login da Apple de sempre com a autorização guardada. */
    suspend fun appleOfferNew(): Pair<Boolean, String> {
        val a = appleOffer ?: return false to ""
        appleOffer = null
        return finishAppleSignIn(a)
    }

    /**
     * "Sim": entra com o Google (fusão do convidado como hoje) e vincula a Apple a essa conta com o MESMO
     * token (vale 10 min). Se o vínculo falhar, o login do Google fica e a mensagem diz como vincular depois.
     */
    suspend fun appleOfferExisting(): Pair<Boolean, String> {
        val a = appleOffer ?: return false to ""
        appleOffer = null
        val google = signInWithGoogle()
        if (!google.first) return google  // cancelou ou falhou: nada foi vinculado
        val link = linkLogin("apple", a.idToken, a.rawNonce)
        loadLoginProviders()
        return true to google.second + "\n" + (link ?: t(K.LINK_DONE))
    }

    private suspend fun finishAppleSignIn(a: AppleAuthResult.Ok): Pair<Boolean, String> =
        when (val r = cloud.signInWithApple(a.idToken, a.rawNonce)) {
            is CloudResult.Ok -> {
                val localName = profile.name  // antes do rememberSession, que preenche nome em branco
                val cloudProfile = (cloud.loadProfile(r.value) as? CloudResult.Ok)?.value
                // sem o perfil da nuvem não dá para garantir um nome único: não guarda a sessão
                val cloudName = cloudProfile?.username?.takeIf { it.isNotBlank() }
                    ?: return false to t(K.AUTH_APPLE_FAIL)
                val session = r.value.copy(username = cloudName)
                val merged = afterIdTokenLogin(session)
                val initial = appleInitialName(
                    a.givenName, session.email, cloudProfile?.username,
                    cloudProfile?.xp ?: -1, cloudProfile?.matches ?: -1, localName
                )
                if (initial != null) applyAppleName(session, a.givenName.orEmpty(), cloudName)
                true to merged
            }
            is CloudResult.Fail -> false to r.message
        }

    /** Logins da conta aberta (`app_metadata.providers`), para a linha e os botões de vincular do Perfil (#63). */
    var loginProviders by mutableStateOf<List<String>>(emptyList())
        private set

    suspend fun loadLoginProviders() {
        if (!profile.signedIn) { loginProviders = emptyList(); return }
        (authed { session -> cloud.authProviders(session) } as? CloudResult.Ok)?.value?.let { loginProviders = it }
    }

    /**
     * Vincula o login à conta aberta. Devolve nulo se deu certo, ou o texto da falha (pelo `error_code`
     * do Auth). A sessão só é trocada se o servidor devolver uma da MESMA conta (ver [CloudApi.linkIdentity]).
     */
    private suspend fun linkLogin(provider: String, idToken: String, nonce: String?): String? =
        when (val r = authed { session -> cloud.linkIdentity(session, provider, idToken, nonce) }) {
            is CloudResult.Ok -> {
                if (r.value.userId == profile.currentSession()?.userId) profile.rememberSession(r.value)
                null
            }
            is CloudResult.Fail -> t(linkFailureText(r.code))
        }

    /** "Vincular Apple ID" (Perfil, iPhone): pede um token novo da Apple e vincula à conta aberta. */
    suspend fun linkApple(): Pair<Boolean, String> = when (val a = appleAuth.signIn()) {
        is AppleAuthResult.Cancelled -> false to ""
        is AppleAuthResult.Fail -> false to a.message
        is AppleAuthResult.Ok -> finishLink(linkLogin("apple", a.idToken, a.rawNonce))
    }

    /** "Vincular Google" (Perfil, iPhone): idem com o Google. */
    suspend fun linkGoogle(): Pair<Boolean, String> = when (val g = googleAuth.signIn()) {
        is GoogleAuthResult.Cancelled -> false to ""
        is GoogleAuthResult.Fail -> false to g.message
        is GoogleAuthResult.Ok -> finishLink(linkLogin("google", g.idToken, null))
    }

    private suspend fun finishLink(error: String?): Pair<Boolean, String> {
        loadLoginProviders()
        return if (error == null) true to t(K.LINK_DONE) else false to error
    }

    /**
     * Nome da Apple depois da fusão: o mesmo fallback do sync ([saveProfileWithNameFallback]) com o nome puro,
     * `nome-xxxx` e por fim o nome da nuvem. O perfil local só muda quando o servidor aceita; falha de rede
     * não gasta o `givenName` (a Apple só o manda uma vez) nem renomeia. Nome ofensivo fica de fora (#58).
     */
    private suspend fun applyAppleName(session: Session, given: String, cloudName: String) {
        val wanted = given.trim().take(18)
        if (wanted.isEmpty() || NameFilter.isOffensive(wanted)) return
        val outcome = saveProfileWithNameFallback(profile.snapshot().copy(username = wanted), session.userId, cloudName) { a ->
            authed { s -> cloud.saveProfile(s, a) }
        }
        if (outcome is NameSaveOutcome.Saved) {
            profile.rename(outcome.profile.username)
            lastPushed = outcome.profile
        }
    }

    /** Último retrato já gravado na nuvem — evita regravar a mesma carreira. */
    private var lastPushed: CloudProfile? = null

    /**
     * Sincronização automática: fica olhando a carreira inteira (patente, créditos,
     * estatísticas, cosméticos, retrato e idioma) e grava na nuvem pouco depois de
     * cada mudança. Não existe mais botão de sincronizar — o `collectLatest` com
     * `delay` faz o papel de debounce, então uma rajada de mudanças (comprar e
     * equipar em seguida, por exemplo) vira uma gravação só.
     */
    suspend fun autoSync() {
        snapshotFlow { profile.snapshot() }
            .distinctUntilChanged()
            .collectLatest { snap ->
                delay(SYNC_DEBOUNCE_MS)
                if (!profile.signedIn || snap == lastPushed) return@collectLatest
                pushCareer(snap, lastPushed?.username)
            }
    }

    /**
     * Sobe a carreira e, se o servidor recusar o nome por já ser de outra conta (`profiles.username` é único,
     * #59), tenta `nome-xxxx` e por fim o nome da nuvem, gravando o aceito no perfil local. Sem isso o
     * upsert falhava para sempre com o mesmo nome. Só avança o [lastPushed] quando o servidor aceitou.
     */
    private suspend fun pushCareer(snap: CloudProfile, cloudName: String?): Boolean {
        lastPushError = null
        val userId = profile.currentSession()?.userId ?: return false
        val outcome = saveProfileWithNameFallback(snap, userId, cloudName) { attempt ->
            authed { session -> cloud.saveProfile(session, attempt) }.also { if (it is CloudResult.Fail) lastPushError = it }
        }
        if (outcome !is NameSaveOutcome.Saved) return false
        lastPushError = null
        if (outcome.profile.username != snap.username) profile.rename(outcome.profile.username)
        lastPushed = outcome.profile
        return true
    }

    /** Última falha do [pushCareer] (nulo quando subiu ou não chegou a pedir): alimenta o motivo e o log do "Sair" (#73). */
    private var lastPushError: CloudResult.Fail? = null

    /**
     * Na abertura do app, com conta conectada: renova a sessão e traz o que estiver
     * na nuvem. É o que garante token válido antes da primeira sincronização do dia.
     */
    suspend fun resumeSession() {
        if (!profile.signedIn) return
        renew()
        // o saldo do aparelho antes da fusão (adotar a nuvem o sobrescreve): é o que a abertura leva
        val local = profile.credits
        applyNameReset()
        mergeWithCloud()
        ensureWallet(local)
        claimPendingWelcome()
        flushOnlineAwards()
        recoverPending()
    }

    /**
     * Roda [block] com a sessão atual e, se ela tiver vencido, renova o token com o
     * refresh guardado e repete uma vez. O comandante não vê nada disso.
     */
    private suspend fun <T> authed(block: suspend (Session) -> CloudResult<T>): CloudResult<T> {
        val session = profile.currentSession()
            ?: return CloudResult.Fail(t(K.AUTH_SIGN_IN_TO_SYNC))
        val first = block(session)
        if (first !is CloudResult.Fail || !first.expired) return first

        return when (val r = renewResult()) {
            is CloudResult.Ok -> block(r.value)
            is CloudResult.Fail -> {
                // refresh recusado leva ao login uma vez só; falha de rede não é sessão morta
                if (!r.network && sessionExpiryGate.report(session.refreshToken)) onSessionExpired(background = true)
                CloudResult.Fail(t(K.AUTH_EXPIRED))
            }
        }
    }

    /** Troca o refresh token guardado por uma sessão nova. */
    private suspend fun renew(): Session? = (renewResult() as? CloudResult.Ok)?.value

    /** Como [renew], mas com a falha: o `network` separa "sem rede" de refresh recusado (#160). */
    private suspend fun renewResult(): CloudResult<Session> {
        val current = profile.currentSession() ?: return CloudResult.Fail(t(K.AUTH_SIGN_IN_TO_SYNC))
        val r = cloud.refresh(current.refreshToken)
        if (r is CloudResult.Ok) {
            profile.rememberSession(r.value)
            sessionExpiredNotice = null
        }
        // refresh recusado: a conta continua no aparelho, só a sessão caiu
        return r
    }

    /**
     * Troca a senha de quem já está logado. Reautentica com a senha atual antes —
     * é o que impede alguém que ache o celular destravado de trocar a senha sem
     * saber a de verdade — e só então chama a troca com o token confirmado.
     */
    suspend fun changePassword(currentPassword: String, newPassword: String): Pair<Boolean, String> {
        val email = profile.accountEmail
        if (email.isBlank()) return false to t(K.AUTH_SIGN_IN_TO_SYNC)

        return when (val reauth = cloud.signIn(email, currentPassword)) {
            is CloudResult.Fail -> false to reauth.message
            is CloudResult.Ok -> {
                profile.rememberSession(reauth.value)
                when (val r = cloud.updatePassword(reauth.value, newPassword)) {
                    is CloudResult.Ok -> true to t(K.AUTH_PASSWORD_CHANGED)
                    is CloudResult.Fail -> false to r.message
                }
            }
        }
    }

    /**
     * Se a conta logada tem senha (#9). Nulo = não sabemos (sem rede, erro, ou ainda
     * não carregou) e conta como "tem senha", que é o comportamento de antes.
     * Carregado ao abrir o Perfil com [loadHasPassword]; zera ao sair da conta.
     */
    var hasPassword by mutableStateOf<Boolean?>(null)

    suspend fun loadHasPassword() {
        if (!profile.signedIn) { hasPassword = null; return }
        hasPassword = (authed { session -> cloud.accountHasPassword(session) } as? CloudResult.Ok)?.value
    }

    /**
     * Cria a primeira senha de uma conta que entrou só com o Google. Não pede senha
     * atual (não existe): a sessão Google aberta é a prova de identidade, e o
     * "Secure password change" do Auth está desligado, então não exige login recente.
     */
    suspend fun createPassword(newPassword: String): Pair<Boolean, String> =
        when (val r = authed { session -> cloud.updatePassword(session, newPassword) }) {
            is CloudResult.Ok -> {
                hasPassword = true
                true to t(K.AUTH_PASSWORD_CREATED)
            }
            is CloudResult.Fail -> false to r.message
        }

    /** "Esqueci minha senha": manda o link de recuperação para o e-mail informado. */
    suspend fun forgotPassword(email: String): Pair<Boolean, String> =
        when (val r = cloud.sendPasswordReset(email)) {
            is CloudResult.Ok -> true to t(K.AUTH_RESET_SENT)
            is CloudResult.Fail -> false to r.message
        }

    /** Devolve a mensagem da fusão, ou nulo quando nem isso foi possível. */
    private suspend fun mergeWithCloud(): String? {
        // conta que pediu a carreira: se o jogador sair (ou trocar de conta) enquanto a resposta não chega, ela é
        // descartada em vez de repor a carreira antiga no convidado (#64)
        val requestedFor = profile.accountId
        return when (val remote = authed { session -> cloud.loadProfile(session) }) {
            is CloudResult.Ok -> {
                if (profile.accountId != requestedFor) return null
                val cloudProfile = remote.value
                if (cloudProfile != null && cloudProfile.xp > profile.xp) {
                    profile.adopt(cloudProfile)
                    lastPushed = cloudProfile.copy(credits = 0)  // o snapshot não leva dobrões
                    t(K.AUTH_RESTORED)
                } else {
                    // só diz "enviada" se o servidor aceitou (#59); nome repetido cai no fallback
                    if (pushCareer(profile.snapshot(), cloudProfile?.username)) t(K.AUTH_UPLOADED) else null
                }
            }

            is CloudResult.Fail -> null
        }
    }

    private companion object {
        /** Espera depois da última mudança antes de gravar — junta rajadas numa só. */
        const val SYNC_DEBOUNCE_MS = 1500L
        const val PAUSE_TIMEOUT_SECONDS = 60
        const val DROP_GRACE_SECONDS = 10
        const val DROP_TIMEOUT_SECONDS = 60
        const val PAUSE_TIMEOUT_MS = PAUSE_TIMEOUT_SECONDS * 1000L
        const val MILLIS_PER_DAY = 86_400_000L
    }
}

@Composable
fun App() {
    val profile = remember { Profile(Prefs()) }
    val cloud = remember { CloudApi() }
    val state = remember { AppState(profile, cloud) }
    // idioma escolhido pelo comandante, aplicado antes de a primeira tela desenhar
    remember(profile.langCode) { I18n.lang = Lang.of(profile.langCode); profile.langCode }
    val scope = rememberCoroutineScope()
    state.uiScope = scope
    val music = remember { MusicPlayer() }
    // playlist do deque: uma faixa por abertura do app, em rodízio — fixada uma vez
    // por sessão (remember), pra não trocar de música sozinha a cada recomposição
    val theme = remember { THEME_PLAYLIST[profile.rollThemeTrack(THEME_PLAYLIST.size)] }

    // a trilha acompanha a tela: tema no deque, faixa de combate na batalha (com o mar
    // por baixo), e a variante intensa quando algum lado fica com um navio só. Com
    // "Música na batalha" = Tema do menu (#170), o tema continua, mais baixo (ver musicFor)
    val inBattle = state.screen == Screen.BATTLE
    val lastStand = inBattle && state.match?.lastStand == true
    val battleTheme = profile.battleMusicIsTheme
    LaunchedEffect(state.screen, state.musicOn, AppForeground.active, lastStand, battleTheme) {
        profile.setMusic(state.musicOn)
        if (!state.musicOn || !AppForeground.active) {
            music.stop()
        } else {
            val cue = musicFor(inBattle, lastStand, battleTheme, theme)
            music.play(cue.track, cue.quiet)
            music.ambient(inBattle)
        }
    }
    DisposableEffect(Unit) { onDispose { music.release() } }

    // com conta conectada, a abertura já renova a sessão e busca o que há na nuvem
    LaunchedEffect(Unit) { state.resumeSession() }
    // Play Games (#48): inerte sem app_id e IDs; nunca abre tela de login própria
    LaunchedEffect(Unit) { state.startGameServices() }

    // daí em diante a carreira sobe sozinha a cada mudança — não existe botão de
    // sincronizar, o comandante nunca precisa lembrar de gravar nada
    LaunchedEffect(Unit) { state.autoSync() }

    // partida online em segundo plano: avisa o adversário e mede os 60s de prazo
    // (ver AppState.onForegroundChanged) — nas outras variantes de partida, o
    // próprio sistema já suspende as corrotinas de turno enquanto o app não está
    // em primeiro plano, então não precisa de aviso nenhum
    LaunchedEffect(AppForeground.active) { state.onForegroundChanged(AppForeground.active) }
    // voltou para o app: confere compras que ficaram pendentes (queda de rede, app fechado)
    LaunchedEffect(AppForeground.active) { if (AppForeground.active) state.recoverPending() }

    // avisa se já existe uma versão mais nova publicada, sem precisar de servidor de push —
    // também ao voltar do segundo plano, senão quem deixa o app aberto nunca via o aviso
    LaunchedEffect(AppForeground.active) {
        if (AppForeground.active) state.checkForUpdate()
    }

    // temporada ranqueada corrente — vem do servidor pra não depender do relógio
    // do aparelho; se for diferente da última aceita, o popup de nova temporada aparece
    // também ao entrar na conta: quem fazia login com o app já aberto ficava sem o passe
    // (e sem ranqueada) até reabrir — no iPhone, para sempre (ver MainViewController)
    LaunchedEffect(state.profile.signedIn) { state.loadSeason() }

    // badges e feedback avaliado: mesmo padrão sem push de verdade — checa na
    // abertura e toda vez que o app volta do segundo plano. O popup de recompensa
    // aparece por conta própria via FeedbackRewardPopup, olhando state.feedbackReward
    LaunchedEffect(AppForeground.active, state.profile.signedIn) {
        if (AppForeground.active) {
            state.loadBadges()
            state.checkFeedbackRewards()
            // voltar do segundo plano também resgata o presente de boas-vindas que ficou pendente (#72)
            state.claimPendingWelcome()
            state.checkLaunchNotice()
            // a temporada pode virar com o app aberto: relê o passe e o fechamento
            state.loadSeason()
            state.checkSeasonEnd()
            // Diário de bordo: toda entrada no app pode mostrar o balão de novo
            state.onAppEntered()
            // pedido de amizade que chegou com o app minimizado: acende o selo de Amigos
            state.refreshFriendships()
        }
    }

    // partida por turnos (#140): liberação e lista ao abrir, ao voltar do segundo plano e ao entrar na conta
    LaunchedEffect(AppForeground.active, state.profile.signedIn) {
        if (AppForeground.active) state.async.refreshAccess()
    }

    // link de desafio aberto de fora (#140): espera a abertura e nunca tira o jogador de uma partida
    val deepLinkCode by DeepLinkInbox.code.collectAsState()
    LaunchedEffect(deepLinkCode, state.screen, state.match == null) {
        val code = deepLinkCode ?: return@LaunchedEffect
        if (state.screen == Screen.SPLASH || state.screen == Screen.WELCOME || state.match != null) return@LaunchedEffect
        DeepLinkInbox.consume()
        state.async.openCode(code)
    }

    // push que chega com o jogo aberto (o sistema não mostra): relê as amizades para o
    // selo do deque e a tela de Amigos refletirem pedido recebido/aceito na hora
    LaunchedEffect(Unit) {
        PushInbox.events.collect { kind ->
            if (kind.startsWith("friend")) state.refreshFriendships()
            // partida por turnos (#140): relê a lista (selo "sua vez") e a batalha aberta
            if (kind in asyncPushKinds) {
                state.async.refreshList()
                state.async.view?.let { if (state.screen == Screen.ASYNC_BATTLE) state.async.refreshMatch(it.matchId) }
            }
        }
    }

    // push tocado (#19): leva à tela do aviso ("amigo online" -> Amigos). Espera a
    // abertura terminar e nunca tira o jogador de uma partida em andamento
    val openedPush by PushInbox.opened.collectAsState()
    LaunchedEffect(openedPush, state.screen) {
        val kind = openedPush ?: return@LaunchedEffect
        if (state.screen == Screen.SPLASH) return@LaunchedEffect
        PushInbox.consumeOpened()
        state.logFunnel(FunnelAction.pushOpened(kind))
        val target = screenForPushKind(kind) ?: return@LaunchedEffect
        if (state.match == null && state.profile.signedIn) {
            if (target == Screen.ASYNC_LIST) {
                if (asyncPushOpensList(state.screen)) state.async.openList() else state.async.refreshList()
            } else {
                state.screen = target
                state.refreshFriendships()
            }
        }
    }

    // notificações (push e lembrete): pede a permissão uma vez, ao chegar no menu — o
    // sistema só mostra o pedido enquanto a pessoa não respondeu
    LaunchedEffect(state.screen == Screen.MENU) {
        if (state.screen == Screen.MENU) DailyReminder.requestPermission()
    }

    // presença para a lista de amigos: com o jogo aberto bate o ponto a cada minuto
    // ("em partida" durante a partida — aí não recebe convite); ao fechar ou minimizar
    // avisa na hora que saiu, em vez de esperar o ponto vencer
    val inMatch = state.match != null
    LaunchedEffect(AppForeground.active, state.profile.signedIn, inMatch, state.profile.acceptInvites, state.profile.friendOnlinePush) {
        if (!state.profile.signedIn) return@LaunchedEffect
        if (!AppForeground.active) {
            state.touchPresence("away")
            return@LaunchedEffect
        }
        while (true) {
            state.touchPresence(if (inMatch) "in_match" else "online")
            delay(60_000)
        }
    }

    // milhas náuticas: recarga do dia vem do servidor — relê ao abrir, ao voltar do
    // segundo plano, ao entrar/sair da conta e ao voltar ao deque depois de partida
    LaunchedEffect(AppForeground.active, state.profile.signedIn, state.screen == Screen.MENU) {
        if (AppForeground.active) {
            state.loadMiles()
            state.loadDaily()
            if (state.screen == Screen.MENU) state.loadReferralStatus()
            state.registerPush()
            state.reportDeviceCheck()
        }
    }

    // convite de amigo mirado: com o app aberto e fora de partida, checa de tempos em
    // tempos se alguém convidou — é o que alimenta o banner em qualquer tela do jogo
    // — no mesmo laço, o balão de partida rápida para quem marcou nos Ajustes que
    // está disponível (ver AppState.pollQuickOffer, que tem as próprias travas)
    LaunchedEffect(Unit) {
        while (true) {
            state.pollPendingInvite()
            state.pollQuickOffer()
            delay(4000)
        }
    }

    NavalTheme {
        val focusManager = LocalFocusManager.current
        Box(
            Modifier.fillMaxSize().background(Naval.bg)
                // no iOS o teclado não tem botão de recolher (diferente do "voltar" do
                // Android) — sem isso ele fica preso na tela pra sempre, escondendo até
                // o botão de fechar por baixo dele
                .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
        ) {
            // "Voltar" do Android: antes fechava o app de qualquer tela. Agora volta para
            // onde o botão Voltar da tela levaria; dentro da partida não faz nada, para um
            // gesto sem querer não derrubar a batalha. No menu e na abertura segue saindo.
            val backTarget: Screen? = when (state.screen) {
                Screen.SHIPYARD, Screen.STORE, Screen.PROFILE, Screen.SETTINGS, Screen.LAN,
                Screen.ONLINE, Screen.FRIENDS, Screen.LEADERBOARD -> Screen.MENU
                Screen.RELEASE_NOTES -> Screen.SETTINGS
                Screen.FEEDBACK -> state.feedbackReturn
                else -> asyncBackTarget(state.screen)
            }
            val inMatch = state.screen in setOf(
                Screen.NAMES, Screen.PLACEMENT, Screen.HANDOFF, Screen.BATTLE, Screen.RESULT
            )
            val asyncPlacing = state.screen == Screen.ASYNC_PLACEMENT
            SystemBackHandler(enabled = state.modePick != null || backTarget != null || inMatch || asyncPlacing) {
                when {
                    state.modePick != null -> state.modePick = null
                    asyncPlacing -> state.async.cancelPlacement()
                    backTarget != null -> state.screen = backTarget
                }
            }
            ScreenFrame(state) {
                when (state.screen) {
                    Screen.SPLASH -> SplashScreen(state)
                    Screen.WELCOME -> WelcomeScreen(state)
                    Screen.MENU -> MenuScreen(state)
                    Screen.SHIPYARD -> ShipyardScreen(state)
                    Screen.STORE -> StoreScreen(state)
                    Screen.PROFILE -> ProfileScreen(state)
                    Screen.SETTINGS -> SettingsScreen(state)
                    Screen.RELEASE_NOTES -> ReleaseNotesScreen(state)
                    Screen.LAN -> LanScreen(state)
                    Screen.ONLINE -> OnlineScreen(state)
                    Screen.NAMES -> state.match?.let { NamesScreen(state, it) }
                    Screen.PLACEMENT -> state.match?.let { PlacementScreen(state, it) }
                    Screen.HANDOFF -> state.match?.let { HandoffScreen(state, it) }
                    Screen.BATTLE -> state.match?.let { BattleScreen(state, it) }
                    Screen.RESULT -> state.match?.let { ResultScreen(state, it) }
                    Screen.FRIENDS -> FriendsScreen(state)
                    Screen.LEADERBOARD -> LeaderboardScreen(state)
                    Screen.FEEDBACK -> FeedbackFormScreen(state)
                    Screen.ASYNC_LIST -> AsyncListScreen(state)
                    Screen.ASYNC_PLACEMENT -> state.async.placement?.let { AsyncPlacementScreen(state, it) }
                    Screen.ASYNC_INVITE -> AsyncInviteScreen(state)
                    Screen.ASYNC_BATTLE -> AsyncBattleScreen(state)
                }
            }
            OnlineWaitingDialog(state)
            state.pendingInvite?.let { invite -> InviteBanner(state, invite) }
            // o polling já trava o balão nas situações proibidas; a checagem aqui
            // cobre o intervalo de até 4s entre uma rodada e outra
            state.quickOffer?.let { offer ->
                if (state.match == null && state.pendingInvite == null) QuickOfferBanner(state, offer)
            }
            state.quickOfferNotice?.let { notice -> QuickOfferNotice(state, notice) }
            if (state.screen == Screen.PLACEMENT || state.practiceSwitchSide != null) OpponentFoundPopup(state)
            UpdatePopup(state)
            if (state.match == null) SeasonEndPopup(state)
            if (state.match == null) SeasonPopup(state)
            RankedLockedPrompt(state)
            ModePickerSheet(state)
            DailyPopup(state)
            GuidedOfferPopup(state)
            WelcomeGiftPopup(state)
            ReferralPopup(state)
            FeedbackPopup(state)
            if (state.match == null) FeedbackRewardPopup(state)
            // aviso de lançamento: por cima da temporada; o convite dela aparece embaixo ao tocar "Entendi"
            LaunchNoticePopup(state)
            // por último: abre por cima do convite quando falta milha para aceitar
            MilesPopup(state)
            // resultado do passe (sem saldo, sem rede, falha, sucesso): por cima de tudo, fora da coluna rolável (#118)
            SeasonResultPopup(state)
            // denunciar e bloquear (#58) abre por cima de qualquer tela; o aviso de nome trocado, por cima de tudo
            PlayerSafetyHost(state)
            NameResetPopup(state)
            // desafio por link (#140): por cima de tudo, só fora de partida
            if (state.match == null) AsyncChallengePopup(state)
        }
    }
}
