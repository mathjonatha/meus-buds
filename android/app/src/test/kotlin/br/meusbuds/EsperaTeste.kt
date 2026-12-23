package br.meusbuds

import br.meusbuds.servico.chegaA
import br.meusbuds.servico.respostaDe
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EsperaTeste {
    @Test fun `a resposta dada na hora do pedido nao se perde`() = runBlocking {
        val avisos = MutableSharedFlow<String>(extraBufferCapacity = 4)
        assertEquals("modo", avisos.respostaDe({ avisos.tryEmit("eq"); avisos.tryEmit("modo") }, { it == "modo" }, 1000))
    }

    @Test fun `a resposta que demora e esperada e a que nao vem vence o prazo`() = runBlocking {
        val avisos = MutableSharedFlow<String>(extraBufferCapacity = 4)
        assertEquals("modo", avisos.respostaDe({ launch { avisos.emit("modo") } }, { it == "modo" }, 1000))
        assertNull(avisos.respostaDe({ avisos.tryEmit("eq") }, { it == "modo" }, 100))
    }

    @Test fun `espera o valor aparecer na configuracao`() = runBlocking {
        val config = MutableStateFlow(1)
        launch { config.value = 2 }
        assertTrue(config.chegaA({ it == 2 }, 1000))
        assertFalse(config.chegaA({ it == 3 }, 100))
    }
}
