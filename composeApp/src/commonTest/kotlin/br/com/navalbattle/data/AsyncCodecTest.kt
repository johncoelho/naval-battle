package br.com.navalbattle.data

import br.com.navalbattle.game.AsyncEndReason
import br.com.navalbattle.game.AsyncReply
import br.com.navalbattle.game.AsyncStatus
import br.com.navalbattle.game.Coord
import br.com.navalbattle.game.ShipClass
import br.com.navalbattle.game.ShotResult
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** #140 entrega 2: leitura das linhas das RPCs `async_*` (formato da REST do Supabase). */
class AsyncCodecTest {
    @Test
    fun dataDoPostgresViraMilissegundos() {
        assertEquals(0L, AsyncCodec.parseIsoMillis("1970-01-01T00:00:00+00:00"))
        // 2026-11-28 15:04:05.123 UTC
        val utc = AsyncCodec.parseIsoMillis("2026-11-28T15:04:05.123456+00:00")
        assertEquals(1_795_878_245_123L, utc)
        assertEquals(utc, AsyncCodec.parseIsoMillis("2026-11-28T15:04:05.123Z"))
        assertEquals(utc, AsyncCodec.parseIsoMillis("2026-11-28T12:04:05.123-03:00"))
        assertEquals(utc!! - 123, AsyncCodec.parseIsoMillis("2026-11-28 15:04:05+00"))
        // ano bissexto
        assertEquals(951_782_400_000L, AsyncCodec.parseIsoMillis("2000-02-29T00:00:00Z"))
        assertNull(AsyncCodec.parseIsoMillis("ontem"))
        assertNull(AsyncCodec.parseIsoMillis("2026-13-01T00:00:00Z"))
    }

    @Test
    fun liberacaoSoComAsDuasCondicoes() {
        assertTrue(AsyncCodec.access(listOf(mapOf("enabled" to true, "version_ok" to true))).visible)
        assertFalse(AsyncCodec.access(listOf(mapOf("enabled" to false, "version_ok" to true))).visible)
        assertFalse(AsyncCodec.access(listOf(mapOf("enabled" to true, "version_ok" to false))).visible)
        assertFalse(AsyncCodec.access(emptyList()).visible)
    }

    @Test
    fun criarEntrarEPrevia() {
        val c = AsyncCodec.create(listOf(mapOf("status" to "ok", "match_id" to "m1", "code" to "K7P2QX9M")))
        assertEquals(AsyncReply.OK, c.status)
        assertEquals("K7P2QX9M", c.code)
        assertEquals(AsyncReply.LIMIT, AsyncCodec.create(listOf(mapOf("status" to "limit", "match_id" to null))).status)
        assertEquals(AsyncReply.OFFLINE, AsyncCodec.create(emptyList()).status)
        val p = AsyncCodec.preview(listOf(mapOf("status" to "ok", "host_name" to "Ana", "mode" to "CLASSIC", "match_id" to null)))
        assertEquals("Ana", p.hostName)
        assertNull(p.matchId)
        assertEquals(AsyncReply.JOINED, AsyncCodec.preview(listOf(mapOf("status" to "joined", "match_id" to "m1"))).status)
        assertEquals("m1", AsyncCodec.join(listOf(mapOf("status" to "ok", "match_id" to "m1"))).matchId)
    }

    @Test
    fun tiroComNavioAfundado() {
        val f = AsyncCodec.fire(
            listOf(
                mapOf(
                    "status" to "ok", "result" to "sunk", "sunk_ship" to "DESTROYER", "sunk_cells" to "0,8;1,8",
                    "seq" to 7, "my_turn" to true, "turn_deadline" to "2026-12-01T00:00:00+00:00",
                    "match_status" to "active", "i_won" to null
                )
            )
        )
        assertEquals(ShotResult.SUNK, f.result)
        assertEquals(ShipClass.DESTROYER, f.sunkShip)
        assertEquals(listOf(Coord(0, 8), Coord(1, 8)), f.sunkCells)
        assertEquals(7, f.seq)
        assertTrue(f.myTurn)
        assertEquals(AsyncStatus.ACTIVE, f.matchStatus)
        assertNull(f.iWon)
    }

    @Test
    fun estadoDaPartidaComTiros() {
        val v = AsyncCodec.state(
            listOf(
                mapOf(
                    "status" to "ok", "match_id" to "m1", "match_status" to "active", "end_reason" to null,
                    "mode" to "CLASSIC", "i_am_host" to false, "opponent_name" to "Ana", "my_turn" to true,
                    "turn_deadline" to "2026-12-01T00:00:00+00:00", "shot_seq" to 2L, "i_won" to null,
                    "i_timed_out" to false, "code" to "K7P2QX9M",
                    "my_fleet" to "CARRIER,0,0,V;BATTLESHIP,2,0,V;CRUISER,4,0,V;SUBMARINE,6,0,V;DESTROYER,8,0,V",
                    "shots" to listOf(
                        mapOf("seq" to 1, "mine" to true, "x" to 9, "y" to 9, "result" to "miss", "ship" to null, "cells" to null),
                        // número com vírgula (o JSON do iPhone pode trazer Double): vira Int
                        mapOf("seq" to 2.0, "mine" to false, "x" to 0, "y" to 0, "result" to "hit", "ship" to null, "cells" to null),
                        // tiro estragado é descartado, não derruba a tela
                        mapOf("seq" to 3, "mine" to false, "x" to 12, "y" to 0, "result" to "hit")
                    ),
                    "server_now" to "2026-11-28T00:00:00+00:00"
                )
            )
        )!!
        assertEquals("m1", v.matchId)
        assertEquals(AsyncStatus.ACTIVE, v.status)
        assertFalse(v.iAmHost)
        assertEquals(5, v.myFleet.size)
        assertEquals(2, v.shots.size)
        assertTrue(v.shots[0].mine)
        assertEquals(ShotResult.HIT, v.shots[1].result)
        assertEquals(2, v.shotSeq)
        assertEquals(3L * 86_400_000L, v.deadlineMillis!! - v.serverNowMillis)
        assertNull(AsyncCodec.state(listOf(mapOf("status" to "not_found"))))
        assertNull(AsyncCodec.state(emptyList()))
    }

    @Test
    fun listaEFimDaPartida() {
        val rows = AsyncCodec.list(
            listOf(
                mapOf("match_id" to "a", "match_status" to "expired", "end_reason" to "timeout", "i_am_host" to true,
                    "opponent_name" to "Bia", "my_turn" to false, "i_timed_out" to true, "server_now" to "2026-11-28T00:00:00Z"),
                mapOf("match_id" to "b", "match_status" to "open", "i_am_host" to true, "code" to "ABCDEFGH"),
                mapOf("match_id" to "c", "match_status" to "estranho")
            )
        )
        assertEquals(2, rows.size)
        assertEquals(AsyncEndReason.TIMEOUT, rows[0].endReason)
        assertTrue(rows[0].iTimedOut)
        assertNull(rows[1].opponentName)
        assertEquals(AsyncReply.OK, AsyncCodec.status(listOf(mapOf("status" to "ok"))))
        assertEquals(AsyncReply.NOT_ACTIVE, AsyncCodec.status(listOf(mapOf("status" to "not_active"))))
    }

    @Test
    fun frotaReveladaSoComOk() {
        val fleet = "CARRIER,0,0,H;BATTLESHIP,0,2,H;CRUISER,0,4,H;SUBMARINE,0,6,H;DESTROYER,0,8,H"
        assertEquals(5, AsyncCodec.reveal(listOf(mapOf("status" to "ok", "opponent_fleet" to fleet))).size)
        assertTrue(AsyncCodec.reveal(listOf(mapOf("status" to "not_finished", "opponent_fleet" to null))).isEmpty())
    }

    @Test
    fun linkDeForaNaoEntraNaCaixa() {
        DeepLinkInbox.consume()
        assertFalse(DeepLinkInbox.offer("https://example.com/j/?c=K7P2QX9M"))
        assertNull(DeepLinkInbox.code.value)
        assertTrue(DeepLinkInbox.offer("https://johncoelho.github.io/naval-battle/j/?c=k7p2qx9m"))
        assertEquals("K7P2QX9M", DeepLinkInbox.code.value)
        DeepLinkInbox.consume()
        assertTrue(DeepLinkInbox.offer("navalbattle://j?c=K7P2QX9M"))
        assertEquals("K7P2QX9M", DeepLinkInbox.code.value)
        DeepLinkInbox.consume()
        assertNull(DeepLinkInbox.code.value)
    }
}
