package br.com.navalbattle.audio

/**
 * Faixas da trilha. As três primeiras formam a playlist do deque de comando — a cada
 * abertura do app toca uma delas, em rodízio (ver [br.com.navalbattle.game.Profile.rollThemeTrack]);
 * a lista cresce aos poucos, conforme mais músicas forem entrando.
 */
enum class Music {
    /** Faixa original, em laço curto cortado em número inteiro de compassos. */
    THEME_1,

    /** Composições completas, geradas com IA — tocam a faixa inteira antes de repetir. */
    THEME_2,
    THEME_3,

    /**
     * Combate: tensão naval em ré menor, sintetizada (ver `tools/audio/synth-battle.js`),
     * mais contida para não brigar com os efeitos de tiro.
     */
    BATTLE,

    /**
     * Variante intensa do combate, quando algum lado fica com um navio só. Mesmo
     * andamento, tom e duração de [BATTLE] — a troca continua do mesmo ponto do compasso.
     */
    BATTLE_INTENSE
}

/** As duas faixas de combate, que trocam entre si sem voltar ao começo. */
internal fun Music.isBattle() = this == Music.BATTLE || this == Music.BATTLE_INTENSE

/** Faixas do deque de comando, na ordem do rodízio. */
val THEME_PLAYLIST = listOf(Music.THEME_1, Music.THEME_2, Music.THEME_3)

/** Faixa a tocar e se vai no volume contido do combate ([MusicPlayer.play]). */
data class MusicCue(val track: Music, val quiet: Boolean = false)

/**
 * Qual faixa toca (#170). Fora da batalha (deque, posicionamento) é sempre o [theme] da
 * sessão. Na batalha, com "Música na batalha" = Combate (padrão), toca [Music.BATTLE] e a
 * variante intensa quando algum lado fica com um navio só ([lastStand]); com "Tema do
 * menu" ([battleTheme]), a mesma faixa do deque continua, sem reiniciar e sem variante
 * intensa, no volume do combate para os tiros e alarmes ficarem à frente.
 */
fun musicFor(inBattle: Boolean, lastStand: Boolean, battleTheme: Boolean, theme: Music): MusicCue = when {
    !inBattle -> MusicCue(theme)
    battleTheme -> MusicCue(theme, quiet = true)
    lastStand -> MusicCue(Music.BATTLE_INTENSE)
    else -> MusicCue(Music.BATTLE)
}

/**
 * Preferência "Música na batalha" (#170) como gravada no aparelho: 0 = Combate (padrão,
 * também quando a chave nunca foi gravada), 1 = Tema do menu. Valor desconhecido vale Combate.
 */
internal object BattleMusicPref {
    const val COMBAT = 0
    const val THEME = 1

    fun isTheme(stored: Int): Boolean = stored == THEME

    fun encode(theme: Boolean): Int = if (theme) THEME else COMBAT
}

/**
 * Trilha de fundo em laço. Trocar de faixa faz a transição sozinho; [stop] silencia
 * sem soltar os recursos, para o comandante poder ligar de novo no menu.
 *
 * [ambient] liga a segunda camada — ondas, casco rangendo e um ping de sonar de vez em
 * quando — que toca por baixo da música no combate. [stop] desliga as duas.
 *
 * [play] com `quiet` toca a faixa no volume contido do combate (#170: tema do menu na
 * batalha). Pedir a faixa que já toca só ajusta o volume, sem recomeçar.
 */
expect class MusicPlayer() {
    fun play(track: Music, quiet: Boolean = false)
    fun ambient(on: Boolean)
    fun stop()
    fun release()
}
