package br.com.navalbattle.i18n

import br.com.navalbattle.game.Ability
import br.com.navalbattle.game.Board
import br.com.navalbattle.game.Coord
import br.com.navalbattle.game.GameMode
import br.com.navalbattle.game.Match
import br.com.navalbattle.game.Opponent
import br.com.navalbattle.game.Orientation
import br.com.navalbattle.game.Ship
import br.com.navalbattle.game.ShipClass
import kotlin.test.Test
import kotlin.test.assertEquals

/** Issue #196: o aviso de sonar e de reconhecimento aéreo com 1 contato saía no plural ("1 embarcaciones"). */
class ScanTextTest {

    private fun emCadaIdioma(bloco: (Lang) -> Unit) {
        val original = I18n.lang
        try {
            Lang.entries.forEach { lang ->
                I18n.lang = lang
                bloco(lang)
            }
        } finally {
            I18n.lang = original
        }
    }

    /** Frota na horizontal a partir da coluna A, em linhas pares (0, 2, 4, 6, 8). */
    private fun Board.fleet() {
        clear()
        ShipClass.fleet.forEachIndexed { i, type -> place(Ship(type, Coord(0, i * 2), Orientation.HORIZONTAL)) }
    }

    private fun aviso(ability: Ability, alvo: Coord): String {
        val m = Match(GameMode.TACTICAL, Opponent.LOCAL)
        m.playerBoard.fleet()
        m.confirmPlacement()
        m.enemyBoard.fleet()
        m.confirmPlacement()
        m.selectAbility(ability)
        m.act(alvo)
        return m.callout!!.sub
    }

    // o setor centrado em (5, 1) pega só (4, 0), a ponta do porta-aviões; o centrado em (3, 5) pega (2, 4) e (2, 6)
    private val sonarComUm = Coord(5, 1)
    private val sonarComDois = Coord(3, 5)

    @Test
    fun sonarComUmContatoUsaSingularNosTresIdiomas() {
        val esperado = mapOf(
            Lang.PT to "1 embarcação no setor",
            Lang.EN to "1 vessel in the sector",
            Lang.ES to "1 embarcación en el sector"
        )
        emCadaIdioma { lang -> assertEquals(esperado[lang], aviso(Ability.SONAR_PING, sonarComUm), "$lang") }
    }

    @Test
    fun sonarComDoisContatosSegueNoPlural() {
        val esperado = mapOf(
            Lang.PT to "2 embarcações no setor",
            Lang.EN to "2 vessels in the sector",
            Lang.ES to "2 embarcaciones en el sector"
        )
        emCadaIdioma { lang -> assertEquals(esperado[lang], aviso(Ability.SONAR_PING, sonarComDois), "$lang") }
    }

    @Test
    fun reconhecimentoComUmContatoUsaSingularNosTresIdiomas() {
        val esperado = mapOf(
            Lang.PT to "1 embarcação identificada",
            Lang.EN to "1 vessel identified",
            Lang.ES to "1 embarcación identificada"
        )
        // a linha do porta-aviões com 4 das 5 casas já atingidas: o reconhecimento só acha a que sobrou
        emCadaIdioma { lang -> assertEquals(esperado[lang], avisoDeReconhecimento(jaAtingidas = 4), "$lang") }
    }

    @Test
    fun reconhecimentoComDoisContatosSegueNoPlural() {
        val esperado = mapOf(
            Lang.PT to "2 embarcações identificadas",
            Lang.EN to "2 vessels identified",
            Lang.ES to "2 embarcaciones identificadas"
        )
        emCadaIdioma { lang -> assertEquals(esperado[lang], avisoDeReconhecimento(jaAtingidas = 3), "$lang") }
    }

    private fun avisoDeReconhecimento(jaAtingidas: Int): String {
        val m = Match(GameMode.TACTICAL, Opponent.LOCAL)
        m.playerBoard.fleet()
        m.confirmPlacement()
        m.enemyBoard.fleet()
        m.confirmPlacement()
        repeat(jaAtingidas) { m.act(Coord(it, 0)) } // acerto mantém a vez
        m.selectAbility(Ability.AIR_RECON)
        m.act(Coord(9, 0))
        return m.callout!!.sub
    }
}
