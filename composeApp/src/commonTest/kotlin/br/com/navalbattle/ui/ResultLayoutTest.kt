package br.com.navalbattle.ui

import br.com.navalbattle.game.Side

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ResultLayoutTest {
    @Test
    fun onlineTrazOComparativoLogoAposAManchete() {
        val s = resultSections(local = false, online = true)
        assertEquals(ResultSection.HEADLINE, s[0])
        assertEquals(1, s.indexOf(ResultSection.COMPARISON))
        assertTrue(s.indexOf(ResultSection.COMPARISON) < s.indexOf(ResultSection.CHART))
    }

    @Test
    fun localTemMapaAntesDasEstatisticasESemComparativo() {
        val s = resultSections(local = true, online = false)
        assertTrue(s.indexOf(ResultSection.CHART) < s.indexOf(ResultSection.LOCAL_STATS))
        assertFalse(ResultSection.COMPARISON in s)
    }

    @Test
    fun soloNaoTemMapaNemComparativo() {
        val s = resultSections(local = false, online = false)
        assertFalse(ResultSection.CHART in s)
        assertFalse(ResultSection.COMPARISON in s)
    }

    @Test
    fun replayFicaLogoAbaixoDaCartaSoQuandoPedido() {
        val com = resultSections(local = false, online = true, replay = true)
        assertEquals(com.indexOf(ResultSection.CHART) + 1, com.indexOf(ResultSection.REPLAY))
        assertFalse(ResultSection.REPLAY in resultSections(local = false, online = true))
        assertFalse(ResultSection.REPLAY in resultSections(local = true, online = false, replay = true))
        assertFalse(ResultSection.REPLAY in resultSections(local = false, online = false, replay = true))
    }

    @Test
    fun cartaLadoALadoSoComCelulaLegivel() {
        // coluna = tela - 40 dp; fronteira em 332 dp de coluna (célula de 16 dp, vão de 12)
        assertFalse(chartSideBySide(320f), "360 dp de tela empilha")
        assertTrue(chartSideBySide(332f), "fronteira exata fica lado a lado")
        assertFalse(chartSideBySide(331.9f))
        assertTrue(chartSideBySide(353f))
        assertTrue(chartSideBySide(371f))
        assertTrue(chartSideBySide(560f))
    }

    @Test
    fun cartaComecaPelaFrotaDeQuemEstaNoAparelho() {
        assertEquals(listOf(Side.PLAYER, Side.ENEMY), chartSides(Side.PLAYER))
        // o convidado online joga do lado ENEMY do modelo e vê a própria frota primeiro
        assertEquals(listOf(Side.ENEMY, Side.PLAYER), chartSides(Side.ENEMY))
    }
}
