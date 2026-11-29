package br.com.navalbattle

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * #19: o toque no push "amigo online" abre a tela de Amigos; os outros só abrem o jogo.
 * #140: os avisos da partida por turnos abrem a lista de partidas por turnos.
 */
class PushKindTest {
    @Test
    fun amigoOnlineAbreAmigos() {
        assertEquals(Screen.FRIENDS, screenForPushKind("friend_online"))
    }

    @Test
    fun partidaPorTurnosAbreALista() {
        listOf("async_joined", "async_turn", "async_finished", "async_expired", "async_reminder").forEach {
            assertEquals(Screen.ASYNC_LIST, screenForPushKind(it), it)
        }
        assertNull(screenForPushKind("async_outro"))
    }

    @Test
    fun pushDePartidaPorTurnosNaoTiraDoPosicionamentoNemDaBatalha() {
        assertFalse(asyncPushOpensList(Screen.ASYNC_PLACEMENT))
        assertFalse(asyncPushOpensList(Screen.ASYNC_BATTLE))
        assertTrue(asyncPushOpensList(Screen.MENU))
        assertTrue(asyncPushOpensList(Screen.ASYNC_INVITE))
        assertTrue(asyncPushOpensList(Screen.ASYNC_LIST))
    }

    @Test
    fun outrosAvisosSoAbremOJogo() {
        assertNull(screenForPushKind("match_invite"))
        assertNull(screenForPushKind("friend_request"))
        assertNull(screenForPushKind("daily_invite"))
        assertNull(screenForPushKind("announcement"))
        assertNull(screenForPushKind(""))
    }
}
