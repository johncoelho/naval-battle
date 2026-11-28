package br.com.navalbattle.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Regras puras da partida por turnos (#140). A paridade com o [Match] usa as mesmas frotas e a mesma
 * sequência de tiros do ensaio `supabase/tests/async_ensaio.sql` (itens t1 a t5 e "fim_17_tiros").
 * No [Match] quem entra (B) é o lado PLAYER, que abre a batalha; quem criou (A) é o ENEMY.
 */
class AsyncRulesTest {

    /** FA do ensaio: os 5 navios na horizontal a partir da coluna 0, linhas 0, 2, 4, 6 e 8 (quem cria). */
    private val fleetA: List<Ship> = ShipClass.fleet.mapIndexed { i, type -> Ship(type, Coord(0, i * 2), Orientation.HORIZONTAL) }

    /** FB do ensaio: os 5 navios na vertical a partir da linha 0, colunas 0, 2, 4, 6 e 8 (quem entra). */
    private val fleetB: List<Ship> = ShipClass.fleet.mapIndexed { i, type -> Ship(type, Coord(i * 2, 0), Orientation.VERTICAL) }

    private fun matchAB(): Match {
        val m = Match(GameMode.CLASSIC, Opponent.LOCAL)
        m.playerBoard.clear()
        fleetB.forEach { m.playerBoard.place(it) }
        m.confirmPlacement()
        m.enemyBoard.clear()
        fleetA.forEach { m.enemyBoard.place(it) }
        m.confirmPlacement()
        assertEquals(Phase.BATTLE, m.phase)
        return m
    }

    @Test
    fun frotasDoEnsaioNoFormatoDoServidor() {
        assertEquals("CARRIER,0,0,H;BATTLESHIP,0,2,H;CRUISER,0,4,H;SUBMARINE,0,6,H;DESTROYER,0,8,H", AsyncRules.encodeFleet(fleetA))
        assertEquals("CARRIER,0,0,V;BATTLESHIP,2,0,V;CRUISER,4,0,V;SUBMARINE,6,0,V;DESTROYER,8,0,V", AsyncRules.encodeFleet(fleetB))
        assertEquals(fleetA, FleetCodec.decode(AsyncRules.encodeFleet(fleetA)))
        assertEquals(17, AsyncRules.FLEET_CELLS)
    }

    @Test
    fun mesmaSequenciaDoEnsaioDaOMesmoResultadoNoMatch() {
        // (quem atira, casa) — t1 a t5 do ensaio: B erra; A acerta, acerta, afunda o destróier e erra
        val shots = listOf(
            Side.PLAYER to Coord(9, 9),
            Side.ENEMY to Coord(0, 0),
            Side.ENEMY to Coord(8, 0),
            Side.ENEMY to Coord(8, 1),
            Side.ENEMY to Coord(9, 9)
        )
        val expected = listOf(ShotResult.MISS, ShotResult.HIT, ShotResult.HIT, ShotResult.SUNK, ShotResult.MISS)
        val m = matchAB()
        val fired = mutableMapOf(Side.PLAYER to mutableSetOf<Coord>(), Side.ENEMY to mutableSetOf())
        var turn = Side.PLAYER
        assertEquals(turn, m.turnOwner, "quem entra atira primeiro")
        shots.forEachIndexed { i, (shooter, coord) ->
            assertEquals(turn, shooter, "tiro ${i + 1} fora da vez")
            val target = if (shooter == Side.PLAYER) fleetA else fleetB
            val async = AsyncRules.resolveShot(target, fired.getValue(shooter), coord)
            val real = m.act(coord, by = shooter)
            assertEquals(expected[i], async.result, "servidor, tiro ${i + 1}")
            assertEquals(real?.result, async.result, "Match x AsyncRules, tiro ${i + 1}")
            if (async.result == ShotResult.SUNK) assertEquals(real?.ship, async.ship)
            fired.getValue(shooter) += coord
            turn = AsyncRules.nextTurn(shooter, shooter.other(), async.result)
            assertEquals(m.turnOwner, turn, "vez depois do tiro ${i + 1}")
        }
        assertEquals(Side.PLAYER, turn, "o erro de A devolve a vez a B (vez_de_b_seq5)")
        assertEquals(ShipClass.DESTROYER, AsyncRules.resolveShot(fleetB, setOf(Coord(8, 0)), Coord(8, 1)).ship)
        assertEquals(listOf(Coord(8, 0), Coord(8, 1)), fleetB.first { it.type == ShipClass.DESTROYER }.cells, "sunk_cells 8,0;8,1")
    }

    @Test
    fun casaRepetidaNaoContaNemPassaAVez() {
        val out = AsyncRules.resolveShot(fleetB, setOf(Coord(8, 1)), Coord(8, 1))
        assertEquals(ShotResult.ALREADY_FIRED, out.result)
        val m = matchAB()
        m.act(Coord(0, 0), by = Side.PLAYER)
        assertNull(m.act(Coord(0, 0), by = Side.PLAYER))
        assertEquals(Side.PLAYER, m.turnOwner)
    }

    @Test
    fun partidaInteiraAte17AcertosIgualAoMatch() {
        // fim_17_tiros do ensaio: B atira nas 17 casas de FA (ordem do navio, x, y), acerta tudo e vence sem soltar a vez
        val cells = fleetA.sortedBy { it.type.name }.flatMap { it.cells }
        val m = matchAB()
        val fired = mutableSetOf<Coord>()
        cells.forEachIndexed { i, c ->
            val async = AsyncRules.resolveShot(fleetA, fired, c)
            val real = m.act(c, by = Side.PLAYER)
            assertEquals(real?.result, async.result, "tiro ${i + 1}")
            assertTrue(AsyncRules.keepsTurn(async.result))
            fired += c
        }
        assertEquals(17, cells.size)
        assertEquals(ShotResult.SUNK, AsyncRules.resolveShot(fleetA, fired - cells.last(), cells.last()).result)
        assertTrue(AsyncRules.allSunk(fleetA, fired))
        assertEquals(Phase.RESULT, m.phase)
        assertEquals(Side.PLAYER, m.winner)
        assertFalse(AsyncRules.allSunk(fleetA, fired - cells.first()))
    }

    @Test
    fun frotaValidaPelaRegraDoBoard() {
        assertTrue(AsyncRules.isFleetValid(fleetA))
        assertTrue(AsyncRules.isFleetValid(fleetB))
        // borda: porta-aviões 5..9 na linha 9 e encouraçado na coluna 9 (frota_borda_ok do ensaio)
        assertTrue(AsyncRules.isFleetValid(FleetCodec.decode("CARRIER,5,9,H;BATTLESHIP,9,0,V;CRUISER,0,4,H;SUBMARINE,0,6,H;DESTROYER,0,8,H")))
        assertFalse(AsyncRules.isFleetValid(FleetCodec.decode("CARRIER,0,0,H;BATTLESHIP,0,0,V;CRUISER,0,4,H;SUBMARINE,0,6,H;DESTROYER,0,8,H")), "sobreposta")
        assertFalse(AsyncRules.isFleetValid(FleetCodec.decode("CARRIER,6,0,H;BATTLESHIP,0,2,H;CRUISER,0,4,H;SUBMARINE,0,6,H;DESTROYER,0,8,H")), "fora")
        assertFalse(AsyncRules.isFleetValid(fleetA.dropLast(1)), "4 navios")
        assertFalse(AsyncRules.isFleetValid(FleetCodec.decode("CARRIER,0,0,H;BATTLESHIP,0,2,H;CRUISER,0,4,H;CRUISER,0,6,H;DESTROYER,0,8,H")), "repetido")
    }

    @Test
    fun codigoDe8DoAlfabetoSemConfusao() {
        assertTrue(AsyncRules.isValidCode("K7P2QX9M"))
        assertTrue(AsyncRules.isValidCode("k7p2 - qx9m"))
        assertEquals("K7P2QX9M", AsyncRules.normalizeCode(" k7p2-qx9m "))
        assertFalse(AsyncRules.isValidCode("K7P2QX9"), "7 símbolos")
        assertFalse(AsyncRules.isValidCode("K7P2QX9MM"), "9 símbolos")
        assertFalse(AsyncRules.isValidCode("K7P2QX0M"), "zero")
        assertFalse(AsyncRules.isValidCode("K7P2QXOM"), "letra O")
        assertFalse(AsyncRules.isValidCode("K7P2QX1M"), "um")
        assertFalse(AsyncRules.isValidCode("K7P2QXIM"), "letra I")
        assertEquals(32, AsyncRules.CODE_ALPHABET.toSet().size)
    }

    @Test
    fun linkAceitaSoOsDoisFormatosDoJogo() {
        assertEquals("K7P2QX9M", AsyncLink.parse("https://johncoelho.github.io/naval-battle/j/?c=K7P2QX9M"))
        assertEquals("K7P2QX9M", AsyncLink.parse("https://johncoelho.github.io/naval-battle/j?c=k7p2qx9m"))
        assertEquals("K7P2QX9M", AsyncLink.parse("https://johncoelho.github.io/naval-battle/j/index.html?c=K7P2QX9M"))
        assertEquals("K7P2QX9M", AsyncLink.parse("https://johncoelho.github.io/naval-battle/j/?utm=wa&c=K7P2QX9M#x"))
        assertEquals("K7P2QX9M", AsyncLink.parse("navalbattle://j?c=K7P2QX9M"))
        assertEquals("K7P2QX9M", AsyncLink.parse("navalbattle://j/?c=K7P2QX9M"))
        assertNull(AsyncLink.parse("http://johncoelho.github.io/naval-battle/j/?c=K7P2QX9M"), "sem https")
        assertNull(AsyncLink.parse("https://evil.example/naval-battle/j/?c=K7P2QX9M"), "outro domínio")
        assertNull(AsyncLink.parse("https://johncoelho.github.io.evil.example/naval-battle/j/?c=K7P2QX9M"), "domínio parecido")
        assertNull(AsyncLink.parse("https://johncoelho.github.io/naval-battle/j/outra?c=K7P2QX9M"), "outro caminho")
        assertNull(AsyncLink.parse("https://johncoelho.github.io/naval-battle/?c=K7P2QX9M"), "sem /j/")
        assertNull(AsyncLink.parse("https://johncoelho.github.io/naval-battle/j/?c=ABC123"), "código do convite de amigo")
        assertNull(AsyncLink.parse("navalbattle://outra?c=K7P2QX9M"))
        assertNull(AsyncLink.parse(""))
        assertNull(AsyncLink.parse(null))
        assertEquals("https://johncoelho.github.io/naval-battle/j/?c=K7P2QX9M", AsyncLink.build("k7p2-qx9m"))
        assertEquals("K7P2QX9M", AsyncLink.parse(AsyncLink.build("K7P2QX9M")))
        assertEquals("K7P2QX9M", AsyncLink.parse(AsyncLink.buildScheme("K7P2QX9M")))
    }

    @Test
    fun prazoPeloRelogioDoServidor() {
        val now = 1_000_000_000L
        assertEquals(3_600_000L, AsyncRules.remainingMillis(now + 3_600_000L, now))
        assertEquals(0L, AsyncRules.remainingMillis(now - 5L, now), "vencido não fica negativo")
        assertNull(AsyncRules.remainingMillis(null, now))
        assertEquals(Pair(72, 0), AsyncRules.remainingHoursMinutes(AsyncRules.TURN_HOURS * 3_600_000L))
        assertEquals(Pair(0, 1), AsyncRules.remainingHoursMinutes(1L), "falta 1 ms, mostra 1 min")
        assertEquals(Pair(0, 0), AsyncRules.remainingHoursMinutes(0L))
        assertEquals(Pair(1, 30), AsyncRules.remainingHoursMinutes(90 * 60_000L))
    }

    @Test
    fun vezEStatus() {
        assertTrue(AsyncRules.isMyTurn(AsyncStatus.ACTIVE, true))
        assertFalse(AsyncRules.isMyTurn(AsyncStatus.ACTIVE, false))
        assertFalse(AsyncRules.isMyTurn(AsyncStatus.EXPIRED, true), "vencida nunca é a minha vez")
        assertFalse(AsyncRules.isMyTurn(null, true))
        assertEquals(AsyncStatus.EXPIRED, AsyncStatus.parse("expired"))
        assertNull(AsyncStatus.parse("waiting"))
        assertTrue(AsyncStatus.CANCELLED.isOver)
        assertFalse(AsyncStatus.OPEN.isOver)
        assertEquals(AsyncEndReason.INVITE_EXPIRED, AsyncEndReason.parse("invite_expired"))
        assertEquals(AsyncReply.RATE_LIMITED, AsyncReply.parse("rate_limited"))
        assertEquals(AsyncReply.OFFLINE, AsyncReply.parse(null))
        assertEquals(AsyncReply.OFFLINE, AsyncReply.parse("algo_novo"), "status que este app não conhece")
        assertEquals(2, AsyncRules.nextSeq(1))
    }

    @Test
    fun marcasDosMeusTirosComoNoBoard() {
        assertEquals(ShotResult.SUNK, AsyncRules.parseResult("sunk"))
        assertNull(AsyncRules.parseResult("x"))
        assertEquals(listOf(Coord(8, 0), Coord(8, 1)), AsyncRules.parseCells("8,0;8,1"))
        assertEquals(emptyList(), AsyncRules.parseCells("8,0;10,1"))
        assertEquals(emptyList(), AsyncRules.parseCells(null))
        val shots = listOf(
            AsyncShot(4, true, Coord(8, 1), ShotResult.SUNK, ShipClass.DESTROYER, listOf(Coord(8, 0), Coord(8, 1))),
            AsyncShot(2, true, Coord(0, 0), ShotResult.HIT),
            AsyncShot(3, true, Coord(8, 0), ShotResult.HIT),
            AsyncShot(5, true, Coord(9, 9), ShotResult.MISS)
        )
        // o mesmo tabuleiro que o Board marca para quem atirou essas casas em FB
        val board = Board()
        fleetB.forEach { board.place(it) }
        shots.sortedBy { it.seq }.forEach { board.fireAt(it.coord) }
        assertEquals(board.marks.toMap(), AsyncRules.marksOf(shots))
    }
}
