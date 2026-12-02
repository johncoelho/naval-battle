package br.com.navalbattle.game

import br.com.navalbattle.i18n.I18n
import br.com.navalbattle.i18n.Lang
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/** Rótulo da frota no relatório (#189): "Sua frota" para o lado local contra a IA, "Frota de X" para apelido. */
class FleetLabelTest {

    private fun comIdioma(lang: Lang, bloco: () -> Unit) {
        val original = I18n.lang
        try {
            I18n.lang = lang
            bloco()
        } finally {
            I18n.lang = original
        }
    }

    private fun contraBot() =
        Match(GameMode.CLASSIC, Opponent.AI, random = Random(1), bot = BotProfile("MarujoLeo", BotLevel.EASY))

    @Test
    fun jogadorLocalContraBotNaoViraVoceDeVoce() {
        val m = contraBot()
        comIdioma(Lang.PT) { assertEquals("Sua frota", m.fleetLabel(Side.PLAYER)) }
        comIdioma(Lang.EN) { assertEquals("Your fleet", m.fleetLabel(Side.PLAYER)) }
        comIdioma(Lang.ES) { assertEquals("Tu flota", m.fleetLabel(Side.PLAYER)) }
    }

    @Test
    fun adversarioDoBotContinuaComApelido() {
        val m = contraBot()
        comIdioma(Lang.PT) { assertEquals("Frota de MarujoLeo", m.fleetLabel(Side.ENEMY)) }
        comIdioma(Lang.EN) { assertEquals("MarujoLeo's fleet", m.fleetLabel(Side.ENEMY)) }
        comIdioma(Lang.ES) { assertEquals("Flota de MarujoLeo", m.fleetLabel(Side.ENEMY)) }
    }

    @Test
    fun partidaComApelidoRealNaoMuda() {
        listOf(Opponent.LOCAL, Opponent.LAN, Opponent.ONLINE).forEach { op ->
            val m = Match(GameMode.CLASSIC, op, random = Random(2))
            m.setName(Side.PLAYER, "QA01")
            m.setName(Side.ENEMY, "QA02")
            comIdioma(Lang.PT) {
                assertEquals("Frota de QA01", m.fleetLabel(Side.PLAYER), "$op")
                assertEquals("Frota de QA02", m.fleetLabel(Side.ENEMY), "$op")
            }
            comIdioma(Lang.EN) { assertEquals("QA01's fleet", m.fleetLabel(Side.PLAYER), "$op") }
            comIdioma(Lang.ES) { assertEquals("Flota de QA02", m.fleetLabel(Side.ENEMY), "$op") }
        }
    }
}
