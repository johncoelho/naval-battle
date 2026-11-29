package br.com.navalbattle.game

import br.com.navalbattle.asyncPushKinds
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Paridade da partida por turnos (#140): o servidor (`supabase/async.sql`) e o app ([AsyncRules], [AsyncStatus],
 * [AsyncEndReason], [ShipClass]) precisam ter os mesmos tamanhos de navio, alfabeto e tamanho do código, estados,
 * motivos e prazo. Só na JVM: o simulador não lê o repositório.
 */
class AsyncParityTest {
    private fun asyncSql(): String {
        var dir: File? = File("").absoluteFile
        while (dir != null) {
            val f = File(dir, "supabase/async.sql")
            if (f.exists()) return f.readText()
            dir = dir.parentFile
        }
        error("supabase/async.sql não encontrado a partir de ${File("").absolutePath}")
    }

    @Test
    fun tamanhosDosNaviosIguais() {
        val sql = asyncSql()
        val i = sql.indexOf("function public.async_ship_size")
        val j = sql.indexOf("end;", i)
        assertTrue(i >= 0 && j > i, "async_ship_size não encontrada")
        val sizes = Regex("when '([A-Z]+)' then (\\d+)").findAll(sql.substring(i, j))
            .associate { it.groupValues[1] to it.groupValues[2].toInt() }
        assertEquals(ShipClass.fleet.associate { it.name to it.size }, sizes)
        assertTrue(sql.contains("n_cells = ${AsyncRules.FLEET_CELLS} and n_distinct = ${AsyncRules.FLEET_CELLS}"))
        assertTrue(sql.contains("n_hit >= ${AsyncRules.FLEET_CELLS}"))
        val regex = Regex("\\^\\(([A-Z|]+)\\),\\[0-9]").find(sql)?.groupValues?.get(1)
        assertEquals(ShipClass.fleet.map { it.name }.toSet(), regex?.split("|")?.toSet(), "classes aceitas por async_fleet_valid")
    }

    @Test
    fun codigoIgual() {
        val sql = asyncSql()
        assertTrue(sql.contains("alphabet constant text := '${AsyncRules.CODE_ALPHABET}'"), "alfabeto do async_create")
        val bytes = Regex("foreach i in array array\\[([0-9, ]+)] loop").find(sql)?.groupValues?.get(1)
            ?.split(",")?.map { it.trim().toInt() }
        assertEquals(AsyncRules.CODE_LENGTH, bytes?.size, "tamanho gerado")
        assertEquals(bytes?.size, bytes?.toSet()?.size, "byte repetido")
        assertTrue(bytes.orEmpty().none { it == 6 }, "byte 6 do uuid v4 é a versão (fixo)")
        assertTrue(sql.contains("{${AsyncRules.CODE_LENGTH}}$')"), "tamanho do check da tabela")
        assertTrue(AsyncRules.CODE_ALPHABET.all { Regex("[A-HJ-NP-Z2-9]").matches(it.toString()) })
        assertEquals(32, Regex("[A-HJ-NP-Z2-9]").let { r -> (('A'..'Z') + ('0'..'9')).count { r.matches(it.toString()) } })
    }

    @Test
    fun estadosMotivosEPrazoIguais() {
        val sql = asyncSql()
        val status = Regex("check \\(status in \\(([^)]*)\\)\\)").find(sql)?.groupValues?.get(1)
        assertEquals(AsyncStatus.entries.map { it.raw }.toSet(), Regex("'([a-z_]+)'").findAll(status ?: "").map { it.groupValues[1] }.toSet())
        val reasons = Regex("check \\(end_reason in \\(([^)]*)\\)\\)").find(sql)?.groupValues?.get(1)
        assertEquals(AsyncEndReason.entries.map { it.raw }.toSet(), Regex("'([a-z_]+)'").findAll(reasons ?: "").map { it.groupValues[1] }.toSet())
        assertTrue(sql.contains("('async_turn_hours', '${AsyncRules.TURN_HOURS}')"))
        assertTrue(sql.contains("('async_enabled', 'false')"), "a flag nasce desligada")
        assertTrue(sql.contains("check (mode in ('CLASSIC'))"))
        assertEquals(setOf(GameMode.CLASSIC), AsyncRules.modes)
    }

    @Test
    fun respostasDoServidorConhecidasPeloApp() {
        val sql = asyncSql()
        val known = AsyncReply.entries.map { it.raw }.toSet()
        // todo status devolvido pelas RPCs ("return query select 'x'::text") tem um AsyncReply
        val sent = Regex("return query select '([a-z_]+)'::text").findAll(sql).map { it.groupValues[1] }.toSet() +
            Regex("then '([a-z_]+)' else '([a-z_]+)' end").findAll(sql).flatMap { it.groupValues.drop(1) }.toSet()
        assertTrue(sent.isNotEmpty())
        assertEquals(emptySet(), sent - known, "status do SQL sem AsyncReply")
    }

    @Test
    fun avisosDoServidorConhecidosPeloApp() {
        val sql = asyncSql()
        // o kind de cada "perform public.async_notify(..., 'async_x', ...)" abre a lista no app (screenForPushKind)
        val kinds = sql.split("perform public.async_notify(").drop(1)
            .mapNotNull { Regex("'(async_[a-z]+)'").find(it.substringBefore(";"))?.groupValues?.get(1) }
            .toSet()
        assertEquals(asyncPushKinds, kinds, "kinds de push do SQL x asyncPushKinds")
        assertTrue(sql.contains("('async_push_gap_minutes', '30')"), "teto de 1 aviso a cada 30 min")
    }
}
