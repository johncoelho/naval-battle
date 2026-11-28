package br.com.navalbattle

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.navalbattle.data.AsyncAccess
import br.com.navalbattle.data.AsyncCodec
import br.com.navalbattle.data.AsyncListItem
import br.com.navalbattle.data.AsyncMatchView
import br.com.navalbattle.data.CloudApi
import br.com.navalbattle.data.CloudResult
import br.com.navalbattle.data.Session
import br.com.navalbattle.data.appVersionName
import br.com.navalbattle.data.shareText
import br.com.navalbattle.game.AsyncLink
import br.com.navalbattle.game.AsyncReply
import br.com.navalbattle.game.AsyncRules
import br.com.navalbattle.game.AsyncStatus
import br.com.navalbattle.game.Board
import br.com.navalbattle.game.Coord
import br.com.navalbattle.game.GameMode
import br.com.navalbattle.game.Match
import br.com.navalbattle.game.Opponent
import br.com.navalbattle.game.Profile
import br.com.navalbattle.game.Ship
import br.com.navalbattle.i18n.K
import br.com.navalbattle.i18n.t
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Chamada à nuvem com a sessão renovada quando vence (o `authed` do [AppState]). */
interface AuthedCaller {
    suspend fun <T> authed(block: suspend (Session) -> CloudResult<T>): CloudResult<T>
}

/** Aviso de uma resposta recusada das RPCs, já com o texto da tela. */
enum class AsyncNotice(val key: K) {
    DISABLED(K.ASYNC_ERR_DISABLED),
    UPDATE_REQUIRED(K.ASYNC_ERR_UPDATE),
    SIGN_IN(K.ASYNC_ERR_SIGN_IN),
    NOT_FOUND(K.ASYNC_ERR_NOT_FOUND),
    TAKEN(K.ASYNC_ERR_TAKEN),
    EXPIRED(K.ASYNC_ERR_EXPIRED),
    SELF(K.ASYNC_ERR_SELF),
    BLOCKED(K.ASYNC_ERR_BLOCKED),
    RATE_LIMITED(K.ASYNC_ERR_RATE),
    LIMIT(K.ASYNC_ERR_LIMIT),
    SUSPENDED(K.ASYNC_ERR_SUSPENDED),
    INVALID_FLEET(K.ASYNC_ERR_FLEET),
    OFFLINE(K.ASYNC_ERR_OFFLINE);

    companion object {
        /** Resposta das RPCs que não é "ok" vira o aviso; o que não tem texto próprio cai em "sem ligação". */
        fun of(reply: AsyncReply): AsyncNotice = when (reply) {
            AsyncReply.DISABLED -> DISABLED
            AsyncReply.UPDATE_REQUIRED -> UPDATE_REQUIRED
            AsyncReply.NOT_FOUND -> NOT_FOUND
            AsyncReply.TAKEN, AsyncReply.JOINED -> TAKEN
            AsyncReply.EXPIRED -> EXPIRED
            AsyncReply.SELF -> SELF
            AsyncReply.BLOCKED -> BLOCKED
            AsyncReply.RATE_LIMITED -> RATE_LIMITED
            AsyncReply.LIMIT -> LIMIT
            AsyncReply.SUSPENDED -> SUSPENDED
            AsyncReply.INVALID_FLEET, AsyncReply.INVALID_MODE -> INVALID_FLEET
            else -> OFFLINE
        }
    }
}

/** O popup do desafio aberto por link ou código: carregando, pronto para aceitar, ou um aviso. */
data class AsyncChallenge(val code: String, val hostName: String? = null, val notice: AsyncNotice? = null) {
    val loading: Boolean get() = hostName == null && notice == null
}

/**
 * Partida por turnos com amigo (#140, entrega 2): estado das telas e conversa com as RPCs `async_*`.
 * O servidor decide tudo (vez, tiro, prazo, fim); aqui só se mostra e se manda o tiro. Nada disto mexe no
 * [Match] de tempo real: o posicionamento usa um [Match] só como prancheta e a batalha usa dois [Board]
 * montados a partir de `async_state`.
 *
 * Tudo atrás de `async_enabled` + `async_min_version` ([access]): sem a liberação o jogador não vê botão,
 * lista nem selo; um link aberto mostra "indisponível".
 */
class AsyncPlay(
    private val profile: Profile,
    private val cloud: CloudApi,
    private val caller: AuthedCaller,
    private val scope: () -> CoroutineScope?,
    private val navigate: (Screen) -> Unit
) {
    /** Liberação para esta conta e versão; nulo = ainda não sabe (ou sem conta): esconde tudo. */
    var access by mutableStateOf<AsyncAccess?>(null)
        private set

    val visible: Boolean get() = access?.visible == true

    var items by mutableStateOf<List<AsyncListItem>>(emptyList())
        private set
    var listLoading by mutableStateOf(false)
        private set
    var listFailed by mutableStateOf(false)
        private set

    /** Partidas com a minha vez: o selo do deque. */
    val myTurnCount: Int get() = if (visible) items.count { it.status == AsyncStatus.ACTIVE && it.myTurn } else 0

    /** Prancheta do posicionamento (criar ou aceitar). [joinCode] nulo = criando o desafio. */
    var placement by mutableStateOf<Match?>(null)
        private set
    var joinCode by mutableStateOf<String?>(null)
        private set
    var sending by mutableStateOf(false)
        private set

    /** Convite criado, para a tela "Convite pronto". */
    var inviteCode by mutableStateOf<String?>(null)
        private set
    var inviteMatchId by mutableStateOf<String?>(null)
        private set

    var challenge by mutableStateOf<AsyncChallenge?>(null)
        private set

    /** Aviso solto (tela da lista, posicionamento, batalha). */
    var notice by mutableStateOf<AsyncNotice?>(null)

    /** Batalha aberta. */
    var view by mutableStateOf<AsyncMatchView?>(null)
        private set
    var myBoard by mutableStateOf(Board())
        private set
    var enemyBoard by mutableStateOf(Board())
        private set
    var firing by mutableStateOf(false)
        private set

    /** Último tiro meu que acertou: a tela diz "atire de novo". */
    var lastHit by mutableStateOf(false)
        private set
    private var revealedFor: String? = null

    /** Código chegado por link antes de haver conta: segue guardado até o login. */
    private var pendingCode: String? = null

    // ------------------------------------------------------------------ liberação e lista

    suspend fun refreshAccess() {
        if (profile.currentSession() == null) {
            access = null
            items = emptyList()
            return
        }
        val r = caller.authed { s -> cloud.rpcRows(s, "async_status", mapOf("p_app_version" to appVersionName)) }
        // servidor sem a função (migração não aplicada) ou sem rede: esconde, nunca mostra pela metade
        access = (r as? CloudResult.Ok)?.value?.let(AsyncCodec::access)
        if (visible) refreshList() else items = emptyList()
        pendingCode?.let { code ->
            pendingCode = null
            openCode(code)
        }
    }

    suspend fun refreshList() {
        if (!visible) return
        listLoading = true
        val r = caller.authed { s -> cloud.rpcRows(s, "async_list", emptyMap()) }
        listLoading = false
        when (r) {
            is CloudResult.Ok -> {
                items = AsyncCodec.list(r.value)
                listFailed = false
            }
            is CloudResult.Fail -> listFailed = true
        }
    }

    fun openList() {
        notice = null
        navigate(Screen.ASYNC_LIST)
        launch { refreshList() }
    }

    // ------------------------------------------------------------------ criar e aceitar

    /** "Desafiar amigo por link": posiciona a frota antes de compartilhar (o amigo joga na hora). */
    fun startCreate() {
        notice = null
        joinCode = null
        placement = freshPlacement()
        navigate(Screen.ASYNC_PLACEMENT)
    }

    private fun freshPlacement(): Match =
        Match(GameMode.CLASSIC, Opponent.AI).also { it.randomizePlacingFleet() }

    fun cancelPlacement() {
        placement = null
        val code = joinCode
        joinCode = null
        navigate(if (code != null) Screen.MENU else Screen.ONLINE)
    }

    fun confirmFleet(ships: List<Ship>) {
        if (sending) return
        if (!AsyncRules.isFleetValid(ships)) {
            notice = AsyncNotice.INVALID_FLEET
            return
        }
        val fleet = AsyncRules.encodeFleet(ships)
        val code = joinCode
        sending = true
        launch {
            if (code == null) {
                val r = caller.authed { s ->
                    cloud.rpcRows(s, "async_create", mapOf("p_fleet" to fleet, "p_mode" to "CLASSIC", "p_app_version" to appVersionName))
                }
                sending = false
                val reply = (r as? CloudResult.Ok)?.value?.let(AsyncCodec::create)
                if (reply?.status == AsyncReply.OK && reply.code != null) {
                    placement = null
                    inviteCode = reply.code
                    inviteMatchId = reply.matchId
                    navigate(Screen.ASYNC_INVITE)
                    refreshList()
                } else {
                    notice = AsyncNotice.of(reply?.status ?: AsyncReply.OFFLINE)
                }
            } else {
                val r = caller.authed { s ->
                    cloud.rpcRows(s, "async_join", mapOf("p_code" to code, "p_fleet" to fleet, "p_app_version" to appVersionName))
                }
                sending = false
                val reply = (r as? CloudResult.Ok)?.value?.let(AsyncCodec::join)
                if (reply?.status == AsyncReply.OK && reply.matchId != null) {
                    placement = null
                    joinCode = null
                    openMatch(reply.matchId)
                } else {
                    notice = AsyncNotice.of(reply?.status ?: AsyncReply.OFFLINE)
                }
            }
        }
    }

    /** Texto do compartilhamento: o link do Pages, que abre o app ou leva à loja. */
    fun shareInvite() {
        val code = inviteCode ?: return
        shareText(t(K.ASYNC_SHARE_TEXT, AsyncLink.build(code)))
    }

    /**
     * Link aberto ou código digitado. Sem conta: guarda o código e pede o login (volta ao desafio depois).
     * Com conta: busca a prévia ("Fulano te desafiou"). Desafio meu ou em que já entrei abre a partida.
     */
    fun openCode(raw: String) {
        val code = AsyncRules.normalizeCode(raw)
        if (!AsyncRules.isValidCode(code)) {
            notice = AsyncNotice.NOT_FOUND
            return
        }
        if (profile.currentSession() == null) {
            pendingCode = code
            challenge = AsyncChallenge(code, notice = AsyncNotice.SIGN_IN)
            return
        }
        challenge = AsyncChallenge(code)
        launch {
            val r = caller.authed { s -> cloud.rpcRows(s, "async_preview", mapOf("p_code" to code)) }
            val reply = (r as? CloudResult.Ok)?.value?.let(AsyncCodec::preview)
            when (reply?.status) {
                AsyncReply.OK -> challenge = AsyncChallenge(code, hostName = reply.hostName ?: "?")
                AsyncReply.JOINED, AsyncReply.SELF -> {
                    challenge = null
                    val id = reply.matchId
                    if (id != null) openMatch(id) else openList()
                }
                else -> challenge = AsyncChallenge(code, notice = AsyncNotice.of(reply?.status ?: AsyncReply.OFFLINE))
            }
        }
    }

    /** "Aceitar": posiciona a frota; o [confirmFleet] entra no desafio. */
    fun acceptChallenge() {
        val c = challenge ?: return
        if (c.hostName == null) return
        challenge = null
        notice = null
        joinCode = c.code
        placement = freshPlacement()
        navigate(Screen.ASYNC_PLACEMENT)
    }

    fun closeChallenge() {
        if (challenge?.notice == AsyncNotice.SIGN_IN) pendingCode = null
        challenge = null
    }

    /** "Entrar" no aviso de conta: leva ao login; o código segue guardado. */
    fun signInForChallenge(openLogin: () -> Unit) {
        val c = challenge ?: return
        pendingCode = c.code
        challenge = null
        openLogin()
    }

    // ------------------------------------------------------------------ batalha

    fun openMatch(matchId: String) {
        notice = null
        lastHit = false
        if (view?.matchId != matchId) {
            view = null
            myBoard = Board()
            enemyBoard = Board()
            revealedFor = null
        }
        navigate(Screen.ASYNC_BATTLE)
        launch { refreshMatch(matchId) }
    }

    /** Relê a partida inteira (poucos tiros: mais simples e sempre certo) e remonta os dois mares. */
    suspend fun refreshMatch(matchId: String) {
        val r = caller.authed { s -> cloud.rpcRows(s, "async_state", mapOf("p_match" to matchId, "p_after_seq" to 0)) }
        val rows = (r as? CloudResult.Ok)?.value
        if (rows == null) {
            notice = AsyncNotice.OFFLINE
            return
        }
        val v = AsyncCodec.state(rows)
        if (v == null) {
            notice = AsyncNotice.NOT_FOUND
            return
        }
        // leitura boa: some o "sem ligação" de uma tentativa anterior
        if (notice == AsyncNotice.OFFLINE) notice = null
        applyView(v)
        if (v.status.isOver && v.status != AsyncStatus.CANCELLED && revealedFor != v.matchId && v.opponentName != null) {
            val rev = caller.authed { s -> cloud.rpcRows(s, "async_reveal", mapOf("p_match" to v.matchId)) }
            val fleet = (rev as? CloudResult.Ok)?.value?.let(AsyncCodec::reveal).orEmpty()
            if (fleet.isNotEmpty()) {
                revealedFor = v.matchId
                enemyBoard = buildEnemy(v, fleet)
            }
        }
    }

    private fun applyView(v: AsyncMatchView) {
        view = v
        myBoard = Board().also { b ->
            v.myFleet.forEach { b.place(it) }
            // os tiros do adversário no meu mar: a mesma regra do Board marca e esmaece o navio afundado
            v.shots.filter { !it.mine }.sortedBy { it.seq }.forEach { b.fireAt(it.coord) }
        }
        if (revealedFor != v.matchId) enemyBoard = buildEnemy(v, emptyList())
        val last = v.shots.maxByOrNull { it.seq }
        lastHit = v.myTurn && last != null && last.mine && AsyncRules.keepsTurn(last.result)
    }

    /** Mar do adversário: só as marcas dos meus tiros; com a frota revelada no fim, os navios também. */
    private fun buildEnemy(v: AsyncMatchView, revealed: List<Ship>): Board = Board().also { b ->
        if (revealed.isNotEmpty()) {
            revealed.forEach { b.place(it) }
            v.shots.filter { it.mine }.sortedBy { it.seq }.forEach { b.fireAt(it.coord) }
        } else {
            AsyncRules.marksOf(v.shots.filter { it.mine }).forEach { (c, m) -> b.marks[c] = m }
        }
    }

    fun fire(coord: Coord) {
        val v = view ?: return
        if (firing || !AsyncRules.isMyTurn(v.status, v.myTurn)) return
        if (enemyBoard.marks[coord] != null) return
        firing = true
        val seq = AsyncRules.nextSeq(v.shotSeq)
        launch {
            val r = caller.authed { s ->
                cloud.rpcRows(s, "async_fire", mapOf("p_match" to v.matchId, "p_x" to coord.x, "p_y" to coord.y, "p_seq" to seq))
            }
            val reply = (r as? CloudResult.Ok)?.value?.let(AsyncCodec::fire)
            notice = when (reply?.status) {
                null -> AsyncNotice.OFFLINE
                // tiro aceito, vez de outro, número fora de ordem ou partida que acabou: o estado relido mostra
                else -> null
            }
            refreshMatch(v.matchId)
            firing = false
            refreshList()
        }
    }

    fun resign() {
        val v = view ?: return
        launch {
            val r = caller.authed { s -> cloud.rpcRows(s, "async_resign", mapOf("p_match" to v.matchId)) }
            if (r !is CloudResult.Ok) notice = AsyncNotice.OFFLINE
            refreshMatch(v.matchId)
            refreshList()
        }
    }

    /** Cancela o convite que ninguém aceitou (só quem criou). */
    fun cancelInvite(matchId: String) {
        launch {
            val r = caller.authed { s -> cloud.rpcRows(s, "async_cancel", mapOf("p_match" to matchId)) }
            if (r !is CloudResult.Ok) notice = AsyncNotice.OFFLINE
            if (view?.matchId == matchId) refreshMatch(matchId)
            refreshList()
        }
    }

    fun closeMatch() {
        view = null
        navigate(Screen.ASYNC_LIST)
        launch { refreshList() }
    }

    /** Saiu da conta: nada de partida de outra pessoa na tela. */
    fun reset() {
        access = null
        items = emptyList()
        view = null
        placement = null
        challenge = null
        inviteCode = null
        inviteMatchId = null
        pendingCode = null
    }

    private fun launch(block: suspend () -> Unit) {
        scope()?.launch { block() }
    }
}
