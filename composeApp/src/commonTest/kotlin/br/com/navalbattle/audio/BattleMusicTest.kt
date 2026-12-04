package br.com.navalbattle.audio

import br.com.navalbattle.game.ProfileKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** "Música na batalha" (#170): qual faixa toca e como a preferência fica no aparelho. */
class BattleMusicTest {
    private val theme = Music.THEME_2

    @Test
    fun foraDaBatalhaTocaOTemaNoVolumeNormal() {
        listOf(false, true).forEach { battleTheme ->
            assertEquals(MusicCue(theme), musicFor(inBattle = false, lastStand = false, battleTheme = battleTheme, theme = theme))
        }
    }

    @Test
    fun combateTocaATrilhaDaBatalhaComoAntes() {
        assertEquals(MusicCue(Music.BATTLE), musicFor(inBattle = true, lastStand = false, battleTheme = false, theme = theme))
    }

    @Test
    fun combateComUmNavioSoEntraAVarianteIntensa() {
        assertEquals(MusicCue(Music.BATTLE_INTENSE), musicFor(inBattle = true, lastStand = true, battleTheme = false, theme = theme))
    }

    @Test
    fun temaDoMenuContinuaAMesmaFaixaMaisBaixo() {
        val cue = musicFor(inBattle = true, lastStand = false, battleTheme = true, theme = theme)
        assertEquals(theme, cue.track)
        assertTrue(cue.quiet)
    }

    @Test
    fun temaDoMenuNaoTrocaParaAVarianteIntensa() {
        assertEquals(MusicCue(theme, quiet = true), musicFor(inBattle = true, lastStand = true, battleTheme = true, theme = theme))
    }

    @Test
    fun preferenciaPadraoECombate() {
        // chave nunca gravada: o Profile lê o padrão COMBAT
        assertEquals(0, BattleMusicPref.COMBAT)
        assertFalse(BattleMusicPref.isTheme(BattleMusicPref.COMBAT))
        // valor desconhecido também cai em Combate
        assertFalse(BattleMusicPref.isTheme(7))
    }

    @Test
    fun preferenciaGravadaVoltaIgualAoRelerOAparelho() {
        listOf(true, false).forEach { chosen ->
            assertEquals(chosen, BattleMusicPref.isTheme(BattleMusicPref.encode(chosen)))
        }
    }

    @Test
    fun preferenciaFicaNoAparelhoAoSairDaConta() {
        assertEquals("music_battle", ProfileKeys.K_MUSIC_BATTLE)
        assertTrue(ProfileKeys.K_MUSIC_BATTLE in ProfileKeys.KEEP_ON_SIGN_OUT)
        assertTrue(ProfileKeys.K_MUSIC_BATTLE in ProfileKeys.KEEP_INTS)
    }
}
