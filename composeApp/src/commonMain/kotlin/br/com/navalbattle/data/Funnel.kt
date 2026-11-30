package br.com.navalbattle.data

import br.com.navalbattle.game.Opponent
import br.com.navalbattle.game.ProfileKeys
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Ações do funil que o jogo conta (#137, `supabase/funnel.sql`). Cada entrada é um par (evento, origem) do
 * catálogo fechado do servidor: o RPC `log_funnel_event` descarta o que não está lá. **Só contador diário**,
 * sem identificador de pessoa, hora ou texto livre; evento novo = entrada aqui + migração do catálogo
 * + linha no teste (`FunnelTest`) e, se mudar a natureza do dado, na política de privacidade.
 */
enum class FunnelAction(val event: String, val origin: String) {
    STORE_VIEWED_MENU("store_viewed", "menu"),
    STORE_VIEWED_HOOK("store_viewed", "hook"),
    STORE_VIEWED_POPUP("store_viewed", "popup"),
    STORE_VIEWED_OTHER("store_viewed", "outro"),

    INVITE_SHARED_REFERRAL_CARD("invite_shared", "referral_card"),
    INVITE_SHARED_HOOK("invite_shared", "hook"),
    INVITE_SHARED_SETTINGS_STORE("invite_shared", "settings_store"),

    FIRST_MATCH_BOT_WIN("first_match_end", "bot_win"),
    FIRST_MATCH_BOT_LOSS("first_match_end", "bot_loss"),
    FIRST_MATCH_BOT_ABANDON("first_match_end", "bot_abandon"),
    FIRST_MATCH_HUMAN_WIN("first_match_end", "human_win"),
    FIRST_MATCH_HUMAN_LOSS("first_match_end", "human_loss"),
    FIRST_MATCH_HUMAN_ABANDON("first_match_end", "human_abandon"),

    HOOK_SHOWN_WIN("hook_shown", "win"),
    HOOK_SHOWN_LOSS("hook_shown", "loss"),
    HOOK_REMATCH_WIN("hook_rematch", "win"),
    HOOK_REMATCH_LOSS("hook_rematch", "loss"),
    HOOK_INVITE_WIN("hook_invite", "win"),
    HOOK_INVITE_LOSS("hook_invite", "loss"),
    HOOK_CHALLENGE_WIN("hook_challenge", "win"),
    HOOK_CHALLENGE_LOSS("hook_challenge", "loss"),

    REVIEW_REQUESTED_WIN("review_requested", "win"),
    REVIEW_REQUESTED_RANKUP("review_requested", "rankup"),

    PUSH_OPENED_NEW_VERSION("push_opened", "new_version"),
    PUSH_OPENED_QUICK_MATCH_INVITE("push_opened", "quick_match_invite"),
    PUSH_OPENED_DAILY_INVITE("push_opened", "daily_invite"),
    PUSH_OPENED_FRIEND_ONLINE("push_opened", "friend_online"),
    PUSH_OPENED_MATCH_INVITE("push_opened", "match_invite"),
    PUSH_OPENED_OTHER("push_opened", "outro");

    companion object {
        /** Fim da 1ª partida: o resultado vira a origem (contra adversário virtual ou humano; ganhou, perdeu, saiu). */
        fun firstMatchEnd(vsBot: Boolean, won: Boolean, abandoned: Boolean): FunnelAction = when {
            vsBot && abandoned -> FIRST_MATCH_BOT_ABANDON
            vsBot && won -> FIRST_MATCH_BOT_WIN
            vsBot -> FIRST_MATCH_BOT_LOSS
            abandoned -> FIRST_MATCH_HUMAN_ABANDON
            won -> FIRST_MATCH_HUMAN_WIN
            else -> FIRST_MATCH_HUMAN_LOSS
        }

        /** Origem do `push_opened` pelo `kind` que o servidor manda no push; desconhecido = `outro`. */
        fun pushOpened(kind: String?): FunnelAction = when (kind) {
            "new_version" -> PUSH_OPENED_NEW_VERSION
            "quick_match_found", "quick_match_invite" -> PUSH_OPENED_QUICK_MATCH_INVITE
            "daily_invite" -> PUSH_OPENED_DAILY_INVITE
            "friend_online" -> PUSH_OPENED_FRIEND_ONLINE
            "match_invite" -> PUSH_OPENED_MATCH_INVITE
            else -> PUSH_OPENED_OTHER
        }
    }
}

object Funnel {
    /**
     * Conta uma ação sem esperar e sem relançar erro: instrumentação nunca derruba nem atrasa o jogo. Sem sessão
     * (convidado, aparelho offline) ou sem escopo, não faz nada e o evento é descartado. [send] é a chamada de rede
     * (no app, com renovação do token).
     */
    fun log(scope: CoroutineScope?, signedIn: Boolean, send: suspend () -> Unit) {
        if (scope == null || !signedIn) return
        scope.launch {
            try {
                send()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                // evento perdido; nada a fazer
            }
        }
    }
}

/**
 * Etapas da abertura que os contadores anônimos acompanham (#186, `supabase/funnel_open.sql`). Cada etapa guarda um
 * estado no aparelho ([key], em `ProfileKeys.KEEP_INTS`) e conta **uma vez por instalação**.
 */
enum class OpenSlot(val key: String) {
    FIRST(ProfileKeys.FUNNEL_OPEN_FIRST),
    WELCOME(ProfileKeys.FUNNEL_OPEN_WELCOME),
    GUEST_MATCH(ProfileKeys.FUNNEL_OPEN_GUEST_MATCH),
    LOGIN(ProfileKeys.FUNNEL_OPEN_LOGIN)
}

/**
 * Eventos anônimos da abertura e da tela de boas-vindas (#186). Pares (evento, origem) do catálogo do servidor; o
 * RPC `log_funnel_open` aceita só estes, com ou sem conta. Sem identificador de pessoa, aparelho, hora ou texto.
 * A ordem das entradas faz parte do estado gravado no aparelho ([OpenFunnel]): só acrescentar no fim.
 */
enum class OpenEvent(val slot: OpenSlot, val event: String, val origin: String) {
    FIRST_OPEN(OpenSlot.FIRST, "first_open", "app"),
    WELCOME_GUEST(OpenSlot.WELCOME, "welcome_guest", "welcome"),
    WELCOME_LOGIN(OpenSlot.WELCOME, "welcome_login", "welcome"),
    LOGIN_OK_WELCOME(OpenSlot.LOGIN, "login_ok", "welcome"),
    LOGIN_OK_GUEST(OpenSlot.LOGIN, "login_ok", "guest"),
    GUEST_MATCH_AI(OpenSlot.GUEST_MATCH, "guest_first_match_done", "ai"),
    GUEST_MATCH_LOCAL(OpenSlot.GUEST_MATCH, "guest_first_match_done", "local"),
    GUEST_MATCH_LAN(OpenSlot.GUEST_MATCH, "guest_first_match_done", "lan")
}

/**
 * Regra pura dos contadores da abertura (#186). Estado de cada [OpenSlot] num inteiro:
 * `0` nada aconteceu; `1` encerrado sem histórico (instalação antiga ou enviado como interno); negativo = pendente
 * (`-(evento + 1)`); `>= 32` = enviado como não interno no dia `valor / 32 - 1` (dia corrido de Brasília), evento
 * `valor % 32`. O dia enviado alimenta o `p_backlog` do `login_ok` para a conta de teste corrigir o que já contou.
 */
internal object OpenFunnel {
    private const val EMPTY = 0
    private const val CLOSED = 1
    private const val BASE = 32
    private const val BACKLOG_DAYS = 30
    private const val BACKLOG_ITEMS = 5

    /** Aparelho do Test Lab da Play nunca envia. */
    fun enabled(testLab: Boolean): Boolean = !testLab

    /** Instalação de antes da 0.49.5 (já logou, já escolheu convidado ou já jogou): nada é enviado. */
    fun isLegacy(signedIn: Boolean, welcomeDone: Boolean, careerMatches: Int): Boolean =
        signedIn || welcomeDone || careerMatches > 0

    /**
     * Abertura do app ([firstValue] = estado atual de [OpenSlot.FIRST]): o que gravar. Já aberto antes: nada.
     * Instalação antiga: todas as etapas encerradas. Instalação nova: `first_open` pendente.
     */
    fun onOpen(firstValue: Int, legacy: Boolean): Map<OpenSlot, Int> = when {
        firstValue != EMPTY -> emptyMap()
        legacy -> OpenSlot.entries.associateWith { CLOSED }
        else -> mapOf(OpenSlot.FIRST to pending(OpenEvent.FIRST_OPEN))
    }

    /** Novo valor da etapa ao acontecer [event]; nulo quando a etapa já tem estado (só a 1ª vez conta). */
    fun record(current: Int, event: OpenEvent): Int? = if (current == EMPTY) pending(event) else null

    fun pending(event: OpenEvent): Int = -(event.ordinal + 1)

    /** Valor depois do envio aceito pelo servidor; [interno] = o servidor contou como interno (sem histórico). */
    fun sent(event: OpenEvent, day: Long, interno: Boolean): Int =
        if (interno) CLOSED else ((day + 1) * BASE + event.ordinal).toInt()

    fun pendingOf(value: Int): OpenEvent? = if (value < 0) OpenEvent.entries.getOrNull(-value - 1) else null

    /** Evento e dia de um envio não interno; nulo em qualquer outro estado. */
    fun sentOf(value: Int): Pair<OpenEvent, Long>? {
        if (value < BASE) return null
        val event = OpenEvent.entries.getOrNull(value % BASE) ?: return null
        return event to (value / BASE - 1).toLong()
    }

    /** O que falta enviar, na ordem das etapas (o `login_ok` por último, para o histórico já incluir os outros). */
    fun toSend(values: Map<OpenSlot, Int>): List<OpenEvent> =
        OpenSlot.entries.mapNotNull { pendingOf(values[it] ?: EMPTY) }

    /** Origem do `login_ok`: quem já tinha escolhido jogar como convidado ou quem entrou pela boas-vindas. */
    fun loginEvent(guestChosen: Boolean): OpenEvent =
        if (guestChosen) OpenEvent.LOGIN_OK_GUEST else OpenEvent.LOGIN_OK_WELCOME

    /** 1ª partida do convidado; online não existe sem conta. */
    fun guestMatch(opponent: Opponent): OpenEvent? = when (opponent) {
        Opponent.AI -> OpenEvent.GUEST_MATCH_AI
        Opponent.LOCAL -> OpenEvent.GUEST_MATCH_LOCAL
        Opponent.LAN -> OpenEvent.GUEST_MATCH_LAN
        Opponent.ONLINE -> null
    }

    /**
     * `p_backlog` do `login_ok`: `evento/origem@AAAA-MM-DD` de cada etapa já enviada como não interna nos últimos 30
     * dias, no máximo 5. O servidor só usa quando a conta da sessão é de teste ou interna.
     */
    fun backlog(values: Map<OpenSlot, Int>, today: Long): List<String> =
        OpenSlot.entries.filter { it != OpenSlot.LOGIN }
            .mapNotNull { sentOf(values[it] ?: EMPTY) }
            .filter { (_, day) -> today - day in 0..BACKLOG_DAYS }
            .take(BACKLOG_ITEMS)
            .map { (e, day) -> "${e.event}/${e.origin}@${isoDate(day)}" }

    /** Dia corrido (desde 1970-01-01) em `AAAA-MM-DD`, sem biblioteca de data (algoritmo civil de H. Hinnant). */
    fun isoDate(epochDay: Long): String {
        val z = epochDay + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = if (mp < 10) mp + 3 else mp - 9
        val y = yoe + era * 400 + (if (m <= 2) 1 else 0)
        return "$y-${m.toString().padStart(2, '0')}-${d.toString().padStart(2, '0')}"
    }
}
