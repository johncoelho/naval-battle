package br.com.navalbattle.game

/**
 * Partida por turnos com amigo via link (#140). Quem decide é o servidor (`supabase/async.sql`): ele guarda
 * as duas frotas, resolve cada tiro e passa a vez. Aqui ficam só as regras puras que o app precisa para
 * mostrar a partida e conversar com o servidor: a forma do código e do link, de quem é a vez, o prazo
 * restante e a tradução das respostas. A entrega 1 não tem tela; as telas usam isto na entrega 2.
 *
 * A regra do tiro é a mesma do [Match.act] (acertou joga de novo, errou passa a vez): `AsyncRulesTest`
 * roda a mesma sequência de tiros pelo [Match] e por [AsyncRules] e o ensaio `supabase/tests/async_ensaio.sql`
 * espera o mesmo resultado; `AsyncParityTest` (JVM) confere tamanhos, alfabeto e prazos contra o SQL.
 */

/** Estado da partida no servidor (`async_matches.status`). */
enum class AsyncStatus(val raw: String) {
    OPEN("open"),
    ACTIVE("active"),
    FINISHED("finished"),
    EXPIRED("expired"),
    CANCELLED("cancelled");

    val isOver: Boolean get() = this == FINISHED || this == EXPIRED || this == CANCELLED

    companion object {
        fun parse(raw: String?): AsyncStatus? = entries.firstOrNull { it.raw == raw }
    }
}

/** Por que a partida acabou (`async_matches.end_reason`). */
enum class AsyncEndReason(val raw: String) {
    SUNK_ALL("sunk_all"),
    RESIGN("resign"),
    TIMEOUT("timeout"),
    INVITE_EXPIRED("invite_expired"),
    CANCELLED("cancelled");

    companion object {
        fun parse(raw: String?): AsyncEndReason? = entries.firstOrNull { it.raw == raw }
    }
}

/** Resposta das RPCs `async_*` (campo `status`); `AsyncParityTest` confere que cobre todas as do SQL. */
enum class AsyncReply(val raw: String) {
    OK("ok"),
    DISABLED("disabled"),
    UPDATE_REQUIRED("update_required"),
    SUSPENDED("suspended"),
    INVALID_MODE("invalid_mode"),
    INVALID_FLEET("invalid_fleet"),
    LIMIT("limit"),
    NOT_FOUND("not_found"),
    TAKEN("taken"),
    EXPIRED("expired"),
    SELF("self"),
    JOINED("joined"),
    BLOCKED("blocked"),
    RATE_LIMITED("rate_limited"),
    NOT_YOUR_TURN("not_your_turn"),
    BAD_SEQ("bad_seq"),
    INVALID_CELL("invalid_cell"),
    ALREADY_FIRED("already_fired"),
    FINISHED("finished"),
    NOT_ACTIVE("not_active"),
    NOT_OPEN("not_open"),
    NOT_FINISHED("not_finished"),

    /** Sem resposta (rede caiu) ou status que esta versão do app não conhece. */
    OFFLINE("");

    companion object {
        fun parse(raw: String?): AsyncReply =
            if (raw.isNullOrEmpty()) OFFLINE else entries.firstOrNull { it.raw == raw } ?: OFFLINE
    }
}

/** Um tiro vindo de `async_state` (`shots`): [mine] = fui eu que atirei. */
data class AsyncShot(
    val seq: Int,
    val mine: Boolean,
    val coord: Coord,
    val result: ShotResult,
    val sunkShip: ShipClass? = null,
    val sunkCells: List<Coord> = emptyList()
)

object AsyncRules {
    /** Código do link: 8 símbolos (o do convite de amigo tem 6, para não confundir) do alfabeto sem 0/O/1/I. */
    internal const val CODE_LENGTH = 8
    internal const val CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"

    /** Prazo de cada jogada, em horas (`async_turn_hours`, decisão do John de 22/11). Só para mostrar. */
    internal const val TURN_HOURS = 72

    /** Casas de uma frota completa (5 + 4 + 3 + 3 + 2). */
    internal val FLEET_CELLS: Int = ShipClass.fleet.sumOf { it.size }

    /** Modos aceitos na 1ª versão (decisão do John de 25/11: só o Clássico). */
    val modes: Set<GameMode> = setOf(GameMode.CLASSIC)

    /** Maiúsculas, sem espaço nem hífen: o que foi digitado ou colado vira o formato do servidor. */
    fun normalizeCode(text: String): String = text.filter { !it.isWhitespace() && it != '-' }.uppercase()

    fun isValidCode(text: String): Boolean {
        val c = normalizeCode(text)
        return c.length == CODE_LENGTH && c.all { it in CODE_ALPHABET }
    }

    /** Regra do [Match.act]: acerto e afundamento mantêm a vez; só o erro passa. */
    fun keepsTurn(result: ShotResult): Boolean = result == ShotResult.HIT || result == ShotResult.SUNK

    /** De quem é a vez depois do tiro de [shooter] com [result] contra [opponent]. */
    fun <T> nextTurn(shooter: T, opponent: T, result: ShotResult): T =
        if (keepsTurn(result)) shooter else opponent

    /**
     * Frota completa e posicionada pela mesma regra do [Board.canPlace]: os 5 navios, um de cada classe, dentro
     * do tabuleiro e sem sobrepor. O servidor confere de novo (`async_fleet_valid`); isto evita a ida à rede.
     */
    fun isFleetValid(ships: List<Ship>): Boolean {
        if (ships.size != ShipClass.fleet.size) return false
        if (ships.map { it.type }.toSet() != ShipClass.fleet.toSet()) return false
        val board = Board()
        return ships.all { board.place(it) }
    }

    /** Frota no formato que as RPCs recebem: o do [FleetCodec], unido por `;`. */
    fun encodeFleet(ships: List<Ship>): String = FleetCodec.encode(ships).joinToString(";")

    /**
     * Resolve um tiro como o servidor (`async_fire`): água, acerto, ou afundou quando a casa completa o navio.
     * [fired] são as casas que o atirador já tinha atirado nesta frota. Casa repetida = [ShotResult.ALREADY_FIRED].
     */
    fun resolveShot(fleet: List<Ship>, fired: Set<Coord>, target: Coord): ShotOutcome {
        if (target in fired) return ShotOutcome(target, ShotResult.ALREADY_FIRED)
        val ship = fleet.firstOrNull { target in it.cells } ?: return ShotOutcome(target, ShotResult.MISS)
        val sunk = ship.cells.all { it == target || it in fired }
        return ShotOutcome(target, if (sunk) ShotResult.SUNK else ShotResult.HIT, ship.type)
    }

    /** Todas as casas da frota já foram atingidas: quem atirou venceu (`sunk_all`). */
    fun allSunk(fleet: List<Ship>, fired: Set<Coord>): Boolean =
        fleet.isNotEmpty() && fleet.all { ship -> ship.cells.all { it in fired } }

    /**
     * Tempo que falta da jogada, em milissegundos, pelo relógio do servidor ([serverNowMillis] vem junto da
     * resposta): o relógio do aparelho pode estar errado. Nunca negativo; sem prazo, nulo.
     */
    fun remainingMillis(deadlineMillis: Long?, serverNowMillis: Long): Long? =
        deadlineMillis?.let { (it - serverNowMillis).coerceAtLeast(0L) }

    /** Horas e minutos que faltam, arredondando para cima (falta 1 min, mostra 1 min, nunca "0"). */
    fun remainingHoursMinutes(remainingMillis: Long): Pair<Int, Int> {
        val minutes = ((remainingMillis + 59_999L) / 60_000L).toInt()
        return Pair(minutes / 60, minutes % 60)
    }

    /** Minha vez: só em partida ativa e com a vez marcada para mim. */
    fun isMyTurn(status: AsyncStatus?, myTurnFlag: Boolean): Boolean = status == AsyncStatus.ACTIVE && myTurnFlag

    /** Resultado do servidor (`miss`/`hit`/`sunk`) no enum do jogo; desconhecido = nulo. */
    fun parseResult(raw: String?): ShotResult? = when (raw) {
        "miss" -> ShotResult.MISS
        "hit" -> ShotResult.HIT
        "sunk" -> ShotResult.SUNK
        else -> null
    }

    /** Casas do navio afundado (`sunk_cells` = "x,y;x,y"). Entrada ruim vira lista vazia. */
    fun parseCells(raw: String?): List<Coord> {
        if (raw.isNullOrBlank()) return emptyList()
        val out = mutableListOf<Coord>()
        for (part in raw.split(";")) {
            val xy = part.trim().split(",")
            if (xy.size != 2) return emptyList()
            val x = xy[0].toIntOrNull() ?: return emptyList()
            val y = xy[1].toIntOrNull() ?: return emptyList()
            val c = Coord(x, y)
            if (!c.isValid()) return emptyList()
            out += c
        }
        return out
    }

    /**
     * Marcas do tabuleiro do adversário a partir dos meus tiros (água, acerto, e o navio inteiro como
     * afundado quando ele vai a pique), na ordem dos tiros. Mesma convenção do [Board.fireAt].
     */
    fun marksOf(shots: List<AsyncShot>): Map<Coord, Mark> {
        val marks = mutableMapOf<Coord, Mark>()
        for (s in shots.sortedBy { it.seq }) {
            when (s.result) {
                ShotResult.MISS -> marks[s.coord] = Mark.MISS
                ShotResult.HIT -> marks[s.coord] = Mark.HIT
                ShotResult.SUNK -> {
                    marks[s.coord] = Mark.SUNK
                    s.sunkCells.forEach { marks[it] = Mark.SUNK }
                }
                ShotResult.ALREADY_FIRED -> Unit
            }
        }
        return marks
    }

    /** Próximo número de tiro a mandar no `async_fire` (`p_seq`). */
    fun nextSeq(shotSeq: Int): Int = shotSeq + 1
}

/**
 * Link do desafio: `https://johncoelho.github.io/naval-battle/j/?c=K7P2QX9M` (GitHub Pages, decisão do John de
 * 25/11) ou o esquema de reserva `navalbattle://j?c=K7P2QX9M`. Qualquer outro endereço é recusado.
 */
object AsyncLink {
    internal const val WEB_PREFIX = "https://johncoelho.github.io/naval-battle/j/"
    internal const val SCHEME_PREFIX = "navalbattle://j"

    fun build(code: String): String = "$WEB_PREFIX?c=${AsyncRules.normalizeCode(code)}"

    fun buildScheme(code: String): String = "$SCHEME_PREFIX?c=${AsyncRules.normalizeCode(code)}"

    /** Código do desafio no link, já normalizado; nulo se o link não for do jogo ou o código não tiver a forma. */
    fun parse(url: String?): String? {
        val u = url?.trim() ?: return null
        val rest = when {
            u.startsWith(WEB_PREFIX, ignoreCase = true) -> u.substring(WEB_PREFIX.length)
            // sem a barra final ("/j?c="): o GitHub Pages redireciona, mas o link colado pode vir assim
            u.startsWith(WEB_PREFIX.dropLast(1) + "?", ignoreCase = true) -> u.substring(WEB_PREFIX.length - 1)
            u.startsWith("$SCHEME_PREFIX/", ignoreCase = true) -> u.substring(SCHEME_PREFIX.length + 1)
            u.startsWith("$SCHEME_PREFIX?", ignoreCase = true) -> u.substring(SCHEME_PREFIX.length)
            else -> return null
        }
        // depois do caminho só pode vir a consulta (nada de /j/outra-coisa)
        val query = when {
            rest.startsWith("?") -> rest.substring(1)
            rest.startsWith("index.html?", ignoreCase = true) -> rest.substring("index.html?".length)
            else -> return null
        }.substringBefore('#')
        val code = query.split("&")
            .firstOrNull { it.startsWith("c=") }
            ?.substring(2)
            ?.let(::percentDecodeHyphen)
            ?: return null
        return if (AsyncRules.isValidCode(code)) AsyncRules.normalizeCode(code) else null
    }

    /** O código só tem letras e números; um "-" ou espaço digitado pode vir codificado. */
    private fun percentDecodeHyphen(s: String): String =
        s.replace("%2D", "-", ignoreCase = true).replace("%20", " ").replace("+", " ")
}
