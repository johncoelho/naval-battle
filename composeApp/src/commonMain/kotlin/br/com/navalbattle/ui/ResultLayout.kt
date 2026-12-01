package br.com.navalbattle.ui

import br.com.navalbattle.game.BOARD_SIZE
import br.com.navalbattle.game.Side

/** Blocos da coluna rolável do relatório de fim de partida (#103). */
enum class ResultSection { HEADLINE, COMPARISON, CHART, LOCAL_STATS, REPLAY, RANKING, MILES, SOLO_STATS, CAREER }

/**
 * A ordem dos blocos da rolagem. Online, o Comparativo vem logo depois da manchete,
 * antes do mapa: com o anúncio no rodapé a janela encolhe e o que ficava no fim saía
 * da tela (#103). Não depende do anúncio. [replay] só vale online (partida contra o bot).
 */
fun resultSections(local: Boolean, online: Boolean, replay: Boolean = false): List<ResultSection> = when {
    local -> listOf(ResultSection.HEADLINE, ResultSection.CHART, ResultSection.LOCAL_STATS)
    online -> buildList {
        // o replay da mira do adversario virtual (#139) fica logo abaixo da carta, a vista, sem rolar ate o fim
        add(ResultSection.HEADLINE); add(ResultSection.COMPARISON); add(ResultSection.CHART)
        if (replay) add(ResultSection.REPLAY)
        add(ResultSection.RANKING); add(ResultSection.MILES); add(ResultSection.CAREER)
    }
    else -> listOf(ResultSection.HEADLINE, ResultSection.SOLO_STATS, ResultSection.CAREER)
}

/** Menor célula legível da carta lado a lado (#188). Abaixo disso, os tabuleiros empilham. */
const val CHART_MIN_CELL_DP = 16f

/** Vão entre os dois tabuleiros da carta lado a lado (#188). */
const val CHART_GAP_DP = 12f

/**
 * A carta da batalha (#188) põe os dois tabuleiros lado a lado se, dividindo a largura
 * disponível com o vão, cada célula fica com pelo menos [CHART_MIN_CELL_DP]; senão empilha.
 * [availableWidthDp] é a largura da seção (BoxWithConstraints), nunca a da tela.
 */
fun chartSideBySide(availableWidthDp: Float): Boolean =
    (availableWidthDp - CHART_GAP_DP) / 2f / BOARD_SIZE >= CHART_MIN_CELL_DP

/** Ordem das frotas na carta: a de quem está no aparelho primeiro (em cima/à esquerda), depois a do adversário. */
fun chartSides(mySide: Side): List<Side> = listOf(mySide, mySide.other())
