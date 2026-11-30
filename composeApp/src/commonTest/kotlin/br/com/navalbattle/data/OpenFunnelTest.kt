package br.com.navalbattle.data

import br.com.navalbattle.game.Opponent
import br.com.navalbattle.game.ProfileKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Contadores anonimos da abertura (#186): uma vez por instalacao, sem envio na instalacao antiga nem no Test Lab. */
class OpenFunnelTest {
    private val today = 20_787L  // 2026-11-30

    private fun empty() = OpenSlot.entries.associateWith { 0 }.toMutableMap()

    /** Simula o aparelho: grava o que a regra manda. */
    private fun MutableMap<OpenSlot, Int>.happen(e: OpenEvent) {
        OpenFunnel.record(getValue(e.slot), e)?.let { this[e.slot] = it }
    }

    @Test
    fun catalogoIgualAoDoServidor() {
        // o catalogo semeado em supabase/funnel_open.sql
        assertEquals(
            mapOf(
                "first_open" to listOf("app"),
                "welcome_guest" to listOf("welcome"),
                "welcome_login" to listOf("welcome"),
                "login_ok" to listOf("welcome", "guest"),
                "guest_first_match_done" to listOf("ai", "local", "lan")
            ),
            OpenEvent.entries.groupBy({ it.event }, { it.origin })
        )
        val pattern = Regex("^[a-z_]{1,32}$")
        OpenEvent.entries.forEach { assertTrue(pattern.matches(it.event) && pattern.matches(it.origin)) }
        // nenhum par colide com os eventos da #137 (que exigem sessao)
        val antigos = FunnelAction.entries.map { it.event }.toSet()
        assertTrue(OpenEvent.entries.none { it.event in antigos })
    }

    @Test
    fun instalacaoNovaMarcaFirstOpenUmaVez() {
        val s = empty()
        OpenFunnel.onOpen(s.getValue(OpenSlot.FIRST), legacy = false).forEach { (k, v) -> s[k] = v }
        assertEquals(listOf(OpenEvent.FIRST_OPEN), OpenFunnel.toSend(s))
        // enviou; a 2a abertura nao marca de novo
        s[OpenSlot.FIRST] = OpenFunnel.sent(OpenEvent.FIRST_OPEN, today, interno = false)
        assertTrue(OpenFunnel.onOpen(s.getValue(OpenSlot.FIRST), legacy = false).isEmpty())
        assertTrue(OpenFunnel.toSend(s).isEmpty())
    }

    @Test
    fun upgradeNaoEnviaNada() {
        assertTrue(OpenFunnel.isLegacy(signedIn = true, welcomeDone = false, careerMatches = 0))
        assertTrue(OpenFunnel.isLegacy(signedIn = false, welcomeDone = true, careerMatches = 0))
        assertTrue(OpenFunnel.isLegacy(signedIn = false, welcomeDone = false, careerMatches = 3))
        assertFalse(OpenFunnel.isLegacy(signedIn = false, welcomeDone = false, careerMatches = 0))

        val s = empty()
        OpenFunnel.onOpen(0, legacy = true).forEach { (k, v) -> s[k] = v }
        OpenEvent.entries.forEach { s.happen(it) }
        assertTrue(OpenFunnel.toSend(s).isEmpty())
        assertTrue(OpenFunnel.backlog(s, today).isEmpty())
    }

    @Test
    fun soAPrimeiraEscolhaDaBoasVindasConta() {
        val s = empty()
        s.happen(OpenEvent.WELCOME_LOGIN)
        s.happen(OpenEvent.WELCOME_GUEST)
        s.happen(OpenEvent.WELCOME_LOGIN)
        assertEquals(listOf(OpenEvent.WELCOME_LOGIN), OpenFunnel.toSend(s))
    }

    @Test
    fun pendenteSemRedeSaiDepoisNaOrdem() {
        val s = empty()
        s.happen(OpenEvent.FIRST_OPEN)
        s.happen(OpenEvent.LOGIN_OK_GUEST)
        s.happen(OpenEvent.WELCOME_GUEST)
        s.happen(OpenEvent.GUEST_MATCH_LAN)
        // nada foi aceito: tudo continua pendente, e o login_ok vai por ultimo (o historico ja inclui os outros)
        assertEquals(
            listOf(OpenEvent.FIRST_OPEN, OpenEvent.WELCOME_GUEST, OpenEvent.GUEST_MATCH_LAN, OpenEvent.LOGIN_OK_GUEST),
            OpenFunnel.toSend(s)
        )
        // enviado como interno: encerra sem historico
        s[OpenSlot.FIRST] = OpenFunnel.sent(OpenEvent.FIRST_OPEN, today, interno = true)
        assertNull(OpenFunnel.sentOf(s.getValue(OpenSlot.FIRST)))
        assertEquals(3, OpenFunnel.toSend(s).size)
    }

    @Test
    fun estadoIdaEVolta() {
        OpenEvent.entries.forEach { e ->
            assertEquals(e, OpenFunnel.pendingOf(OpenFunnel.pending(e)))
            assertEquals(e to today, OpenFunnel.sentOf(OpenFunnel.sent(e, today, interno = false)))
            assertNull(OpenFunnel.pendingOf(OpenFunnel.sent(e, today, interno = false)))
        }
        assertNull(OpenFunnel.pendingOf(0))
        assertNull(OpenFunnel.sentOf(0))
        assertNull(OpenFunnel.sentOf(1))
    }

    @Test
    fun formatoDoBacklog() {
        val s = empty()
        s[OpenSlot.FIRST] = OpenFunnel.sent(OpenEvent.FIRST_OPEN, today - 2, interno = false)
        s[OpenSlot.WELCOME] = OpenFunnel.sent(OpenEvent.WELCOME_GUEST, today - 31, interno = false)  // velho demais
        s[OpenSlot.GUEST_MATCH] = OpenFunnel.sent(OpenEvent.GUEST_MATCH_AI, today, interno = false)
        s[OpenSlot.LOGIN] = OpenFunnel.pending(OpenEvent.LOGIN_OK_GUEST)
        assertEquals(
            listOf("first_open/app@2026-11-28", "guest_first_match_done/ai@2026-11-30"),
            OpenFunnel.backlog(s, today)
        )
        val formato = Regex("^[a-z_]{1,32}/[a-z_]{1,32}@\\d{4}-\\d{2}-\\d{2}$")
        assertTrue(OpenFunnel.backlog(s, today).all { formato.matches(it) })
        assertTrue(OpenFunnel.backlog(s, today).size <= 5)
    }

    @Test
    fun dataCivil() {
        assertEquals("1970-01-01", OpenFunnel.isoDate(0))
        assertEquals("2026-11-30", OpenFunnel.isoDate(today))
        assertEquals("2024-02-29", OpenFunnel.isoDate(19_782))
        assertEquals("2000-03-01", OpenFunnel.isoDate(11_017))
    }

    @Test
    fun origemDoLoginEDaPartida() {
        assertEquals(OpenEvent.LOGIN_OK_GUEST, OpenFunnel.loginEvent(guestChosen = true))
        assertEquals(OpenEvent.LOGIN_OK_WELCOME, OpenFunnel.loginEvent(guestChosen = false))
        assertEquals(OpenEvent.GUEST_MATCH_AI, OpenFunnel.guestMatch(Opponent.AI))
        assertEquals(OpenEvent.GUEST_MATCH_LOCAL, OpenFunnel.guestMatch(Opponent.LOCAL))
        assertEquals(OpenEvent.GUEST_MATCH_LAN, OpenFunnel.guestMatch(Opponent.LAN))
        assertNull(OpenFunnel.guestMatch(Opponent.ONLINE))
    }

    @Test
    fun testLabNaoEnvia() {
        assertFalse(OpenFunnel.enabled(testLab = true))
        assertTrue(OpenFunnel.enabled(testLab = false))
    }

    @Test
    fun marcasFicamAoSairDaConta() {
        OpenSlot.entries.forEach { assertTrue(it.key in ProfileKeys.KEEP_INTS) }
        assertTrue(ProfileKeys.FUNNEL_DEVICE_INTERNAL in ProfileKeys.KEEP_INTS)
    }
}
