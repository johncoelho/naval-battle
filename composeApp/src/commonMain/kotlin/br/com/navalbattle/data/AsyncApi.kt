package br.com.navalbattle.data

import br.com.navalbattle.game.AsyncEndReason
import br.com.navalbattle.game.AsyncReply
import br.com.navalbattle.game.AsyncRules
import br.com.navalbattle.game.AsyncShot
import br.com.navalbattle.game.AsyncStatus
import br.com.navalbattle.game.Coord
import br.com.navalbattle.game.FleetCodec
import br.com.navalbattle.game.Ship
import br.com.navalbattle.game.ShipClass
import br.com.navalbattle.game.ShotResult

/**
 * Partida por turnos com amigo (#140, entrega 2): o que as RPCs `async_*` de `supabase/async.sql` devolvem,
 * já no formato do jogo. A ida à rede é o [CloudApi.rpcRows] (igual nos dois aparelhos); daqui para frente
 * tudo é comum e testado (`AsyncCodecTest`).
 */

/** `async_status`: a partida por turnos está liberada para esta conta e esta versão do app? */
data class AsyncAccess(val enabled: Boolean, val versionOk: Boolean) {
    /** Só mostra botão, lista e convite quando as duas condições valem. */
    val visible: Boolean get() = enabled && versionOk
}

data class AsyncCreateReply(val status: AsyncReply, val matchId: String?, val code: String?)

data class AsyncPreviewReply(val status: AsyncReply, val hostName: String?, val matchId: String?)

data class AsyncJoinReply(val status: AsyncReply, val matchId: String?)

data class AsyncFireReply(
    val status: AsyncReply,
    val result: ShotResult?,
    val sunkShip: ShipClass?,
    val sunkCells: List<Coord>,
    val seq: Int?,
    val myTurn: Boolean,
    val matchStatus: AsyncStatus?,
    val iWon: Boolean?
)

/** Uma partida vista por quem joga (`async_state`): a minha frota e os tiros dos dois lados. */
data class AsyncMatchView(
    val matchId: String,
    val status: AsyncStatus,
    val endReason: AsyncEndReason?,
    val iAmHost: Boolean,
    val opponentName: String?,
    val myTurn: Boolean,
    val deadlineMillis: Long?,
    val shotSeq: Int,
    val iWon: Boolean?,
    val iTimedOut: Boolean,
    val code: String?,
    val myFleet: List<Ship>,
    val shots: List<AsyncShot>,
    val serverNowMillis: Long
)

/** Uma linha de "Minhas partidas por turnos" (`async_list`). */
data class AsyncListItem(
    val matchId: String,
    val status: AsyncStatus,
    val endReason: AsyncEndReason?,
    val iAmHost: Boolean,
    val opponentName: String?,
    val myTurn: Boolean,
    val deadlineMillis: Long?,
    val iWon: Boolean?,
    val iTimedOut: Boolean,
    val code: String?,
    val serverNowMillis: Long
)

/** Leitura das linhas das RPCs. Campo ausente ou de tipo errado cai no padrão, nunca lança. */
object AsyncCodec {
    fun access(rows: List<Map<String, Any?>>): AsyncAccess {
        val r = rows.firstOrNull().orEmpty()
        return AsyncAccess(r.bool("enabled") == true, r.bool("version_ok") == true)
    }

    fun create(rows: List<Map<String, Any?>>): AsyncCreateReply {
        val r = rows.firstOrNull().orEmpty()
        return AsyncCreateReply(AsyncReply.parse(r.str("status")), r.str("match_id"), r.str("code"))
    }

    fun preview(rows: List<Map<String, Any?>>): AsyncPreviewReply {
        val r = rows.firstOrNull().orEmpty()
        return AsyncPreviewReply(AsyncReply.parse(r.str("status")), r.str("host_name"), r.str("match_id"))
    }

    fun join(rows: List<Map<String, Any?>>): AsyncJoinReply {
        val r = rows.firstOrNull().orEmpty()
        return AsyncJoinReply(AsyncReply.parse(r.str("status")), r.str("match_id"))
    }

    fun fire(rows: List<Map<String, Any?>>): AsyncFireReply {
        val r = rows.firstOrNull().orEmpty()
        return AsyncFireReply(
            status = AsyncReply.parse(r.str("status")),
            result = AsyncRules.parseResult(r.str("result")),
            sunkShip = shipOf(r.str("sunk_ship")),
            sunkCells = AsyncRules.parseCells(r.str("sunk_cells")),
            seq = r.int("seq"),
            myTurn = r.bool("my_turn") == true,
            matchStatus = AsyncStatus.parse(r.str("match_status")),
            iWon = r.bool("i_won")
        )
    }

    /** Só o status de uma RPC de uma coluna (`async_resign`, `async_cancel`). */
    fun status(rows: List<Map<String, Any?>>): AsyncReply = AsyncReply.parse(rows.firstOrNull()?.str("status"))

    /** `async_reveal`: a frota do adversário depois do fim; vazia em qualquer outra resposta. */
    fun reveal(rows: List<Map<String, Any?>>): List<Ship> {
        val r = rows.firstOrNull().orEmpty()
        if (AsyncReply.parse(r.str("status")) != AsyncReply.OK) return emptyList()
        return FleetCodec.decode(r.str("opponent_fleet").orEmpty())
    }

    /** `async_state`: nulo quando a partida não existe ou não é minha (`not_found`). */
    fun state(rows: List<Map<String, Any?>>): AsyncMatchView? {
        val r = rows.firstOrNull() ?: return null
        if (AsyncReply.parse(r.str("status")) != AsyncReply.OK) return null
        val id = r.str("match_id") ?: return null
        val status = AsyncStatus.parse(r.str("match_status")) ?: return null
        val shots = (r["shots"] as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.let(::shotOf) }
        return AsyncMatchView(
            matchId = id,
            status = status,
            endReason = AsyncEndReason.parse(r.str("end_reason")),
            iAmHost = r.bool("i_am_host") == true,
            opponentName = r.str("opponent_name"),
            myTurn = r.bool("my_turn") == true,
            deadlineMillis = r.str("turn_deadline")?.let(::parseIsoMillis),
            shotSeq = r.int("shot_seq") ?: 0,
            iWon = r.bool("i_won"),
            iTimedOut = r.bool("i_timed_out") == true,
            code = r.str("code"),
            myFleet = FleetCodec.decode(r.str("my_fleet").orEmpty()),
            shots = shots,
            serverNowMillis = r.str("server_now")?.let(::parseIsoMillis) ?: nowMillis()
        )
    }

    fun list(rows: List<Map<String, Any?>>): List<AsyncListItem> = rows.mapNotNull { r ->
        val id = r.str("match_id") ?: return@mapNotNull null
        val status = AsyncStatus.parse(r.str("match_status")) ?: return@mapNotNull null
        AsyncListItem(
            matchId = id,
            status = status,
            endReason = AsyncEndReason.parse(r.str("end_reason")),
            iAmHost = r.bool("i_am_host") == true,
            opponentName = r.str("opponent_name"),
            myTurn = r.bool("my_turn") == true,
            deadlineMillis = r.str("turn_deadline")?.let(::parseIsoMillis),
            iWon = r.bool("i_won"),
            iTimedOut = r.bool("i_timed_out") == true,
            code = r.str("code"),
            serverNowMillis = r.str("server_now")?.let(::parseIsoMillis) ?: nowMillis()
        )
    }

    private fun shotOf(o: Map<*, *>): AsyncShot? {
        val seq = num(o["seq"]) ?: return null
        val x = num(o["x"]) ?: return null
        val y = num(o["y"]) ?: return null
        val result = AsyncRules.parseResult(o["result"] as? String) ?: return null
        val coord = Coord(x, y)
        if (!coord.isValid()) return null
        return AsyncShot(
            seq = seq,
            mine = o["mine"] as? Boolean ?: false,
            coord = coord,
            result = result,
            sunkShip = shipOf(o["ship"] as? String),
            sunkCells = AsyncRules.parseCells(o["cells"] as? String)
        )
    }

    private fun shipOf(raw: String?): ShipClass? = ShipClass.entries.firstOrNull { it.name == raw }

    private fun Map<String, Any?>.str(key: String): String? = (this[key] as? String)?.ifBlank { null }

    private fun Map<String, Any?>.bool(key: String): Boolean? = this[key] as? Boolean

    private fun Map<String, Any?>.int(key: String): Int? = num(this[key])

    // número antes de tudo: no iPhone o NSNumber do JSON chega como número do Kotlin (mesma leitura do intOr)
    private fun num(v: Any?): Int? = when (v) {
        is Number -> v.toInt()
        is String -> v.toIntOrNull()
        else -> null
    }

    /**
     * Data e hora do Postgres pela REST (`2026-11-28T15:04:05.123456+00:00`, também `Z` e sem fração) em
     * milissegundos desde 1970. Formato estranho = nulo (sem prazo na tela, nunca uma conta errada).
     */
    fun parseIsoMillis(raw: String): Long? {
        val m = ISO.matchEntire(raw.trim()) ?: return null
        val g = m.groupValues
        val year = g[1].toInt()
        val month = g[2].toInt()
        val day = g[3].toInt()
        val hour = g[4].toInt()
        val minute = g[5].toInt()
        val second = g[6].toInt()
        if (month !in 1..12 || day !in 1..31 || hour > 23 || minute > 59 || second > 60) return null
        val millis = g[7].takeIf { it.isNotEmpty() }?.padEnd(3, '0')?.take(3)?.toInt() ?: 0
        val offsetMinutes = when {
            g[8].isEmpty() || g[8] == "Z" || g[8] == "z" -> 0
            else -> {
                val sign = if (g[8][0] == '-') -1 else 1
                val digits = g[8].substring(1).replace(":", "")
                val oh = digits.take(2).toIntOrNull() ?: return null
                val om = digits.drop(2).take(2).toIntOrNull() ?: 0
                sign * (oh * 60 + om)
            }
        }
        val days = daysFromCivil(year, month, day)
        val seconds = days * 86_400L + hour * 3_600L + minute * 60L + second - offsetMinutes * 60L
        return seconds * 1000L + millis
    }

    private val ISO = Regex(
        """(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2}):(\d{2})(?:\.(\d{1,9}))?(Z|z|[+-]\d{2}(?::?\d{2})?)?"""
    )

    /** Dias desde 1970-01-01 no calendário gregoriano (algoritmo de Howard Hinnant). */
    private fun daysFromCivil(year: Int, month: Int, day: Int): Long {
        val y = (if (month <= 2) year - 1 else year).toLong()
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val mp = (month + 9) % 12
        val doy = (153 * mp + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146_097 + doe - 719_468
    }
}
