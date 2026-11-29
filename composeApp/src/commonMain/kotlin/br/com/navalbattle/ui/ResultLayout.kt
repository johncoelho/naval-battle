package br.com.navalbattle.ui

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
