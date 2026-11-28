package br.com.navalbattle.data

import br.com.navalbattle.game.AsyncLink
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Link de desafio aberto de fora do jogo (#140): `https://johncoelho.github.io/naval-battle/j/?c=CODIGO8`
 * (App Link no Android, Universal Link no iPhone) ou `navalbattle://j?c=CODIGO8`. Mesmo padrão do
 * [PushInbox]: o sistema entrega o endereço (Android: `MainActivity`; iPhone: `iOSApp.swift`), aqui fica só o
 * código já conferido por [AsyncLink.parse], até o jogo sair da abertura e tratar ([consume]).
 * Endereço que não é do jogo é ignorado.
 */
object DeepLinkInbox {
    private val codeFlow = MutableStateFlow<String?>(null)
    val code: StateFlow<String?> = codeFlow

    /** Devolve se o endereço era um desafio válido. */
    fun offer(url: String?): Boolean {
        val c = AsyncLink.parse(url) ?: return false
        codeFlow.value = c
        return true
    }

    fun consume() {
        codeFlow.value = null
    }
}
