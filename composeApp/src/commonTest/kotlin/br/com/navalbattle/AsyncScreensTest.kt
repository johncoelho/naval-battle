package br.com.navalbattle

import br.com.navalbattle.game.AsyncEndReason
import br.com.navalbattle.game.AsyncReply
import br.com.navalbattle.game.AsyncStatus
import br.com.navalbattle.i18n.K
import br.com.navalbattle.ui.asyncOutcomeKey
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** #140 entrega 2: Voltar do sistema, texto do fim da partida e aviso de cada resposta recusada. */
class AsyncScreensTest {
    @Test
    fun voltarDaPartidaPorTurnos() {
        assertEquals(Screen.ONLINE, asyncBackTarget(Screen.ASYNC_LIST))
        assertEquals(Screen.ASYNC_LIST, asyncBackTarget(Screen.ASYNC_BATTLE))
        assertEquals(Screen.ASYNC_LIST, asyncBackTarget(Screen.ASYNC_INVITE))
        // o posicionamento desiste pelo próprio caminho (cancelPlacement), não por aqui
        assertNull(asyncBackTarget(Screen.ASYNC_PLACEMENT))
        assertNull(asyncBackTarget(Screen.MENU))
    }

    @Test
    fun fimDaPartidaDoMeuPontoDeVista() {
        assertNull(asyncOutcomeKey(AsyncStatus.ACTIVE, null, null, false))
        assertNull(asyncOutcomeKey(AsyncStatus.OPEN, null, null, false))
        assertEquals(K.ASYNC_WON_SUNK, asyncOutcomeKey(AsyncStatus.FINISHED, AsyncEndReason.SUNK_ALL, true, false))
        assertEquals(K.ASYNC_LOST_SUNK, asyncOutcomeKey(AsyncStatus.FINISHED, AsyncEndReason.SUNK_ALL, false, false))
        assertEquals(K.ASYNC_WON_RESIGN, asyncOutcomeKey(AsyncStatus.FINISHED, AsyncEndReason.RESIGN, true, false))
        assertEquals(K.ASYNC_LOST_RESIGN, asyncOutcomeKey(AsyncStatus.FINISHED, AsyncEndReason.RESIGN, false, false))
        // expirar não tem vencedor: só diz de quem era o prazo
        assertEquals(K.ASYNC_TIMEOUT_ME, asyncOutcomeKey(AsyncStatus.EXPIRED, AsyncEndReason.TIMEOUT, null, true))
        assertEquals(K.ASYNC_TIMEOUT_THEM, asyncOutcomeKey(AsyncStatus.EXPIRED, AsyncEndReason.TIMEOUT, null, false))
        assertEquals(K.ASYNC_INVITE_EXPIRED, asyncOutcomeKey(AsyncStatus.EXPIRED, AsyncEndReason.INVITE_EXPIRED, null, false))
        assertEquals(K.ASYNC_CANCELLED, asyncOutcomeKey(AsyncStatus.CANCELLED, AsyncEndReason.CANCELLED, null, false))
    }

    @Test
    fun cadaRecusaTemAviso() {
        assertEquals(AsyncNotice.DISABLED, AsyncNotice.of(AsyncReply.DISABLED))
        assertEquals(AsyncNotice.UPDATE_REQUIRED, AsyncNotice.of(AsyncReply.UPDATE_REQUIRED))
        assertEquals(AsyncNotice.TAKEN, AsyncNotice.of(AsyncReply.TAKEN))
        assertEquals(AsyncNotice.RATE_LIMITED, AsyncNotice.of(AsyncReply.RATE_LIMITED))
        assertEquals(AsyncNotice.BLOCKED, AsyncNotice.of(AsyncReply.BLOCKED))
        assertEquals(AsyncNotice.INVALID_FLEET, AsyncNotice.of(AsyncReply.INVALID_MODE))
        // status que esta versão não conhece ou sem resposta: "sem ligação", nunca tela vazia
        assertEquals(AsyncNotice.OFFLINE, AsyncNotice.of(AsyncReply.OFFLINE))
    }
}
