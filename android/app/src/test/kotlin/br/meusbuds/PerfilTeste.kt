package br.meusbuds

import br.meusbuds.config.Config
import br.meusbuds.config.leveza
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NovidadesNasPreferenciasTeste {
    private fun le(t: String) = leveza.decodeFromString(Config.serializer(), t)

    @Test fun `quem ja usava ganha a troca automatica completa e pode desligar`() {
        val antiga = le("""{"trocaAutomatica":true}""")
        assertTrue(antiga.chamaAoTocar && antiga.atualizarSozinho)
        assertFalse(antiga.daquiLigado || antiga.reuniao)
        assertNull(antiga.daquiModo)
        assertFalse(antiga.copy(trocaAutomatica = false).chamaAoTocar)
        assertFalse(antiga.copy(chamarAoTocar = false).chamaAoTocar)
    }

    @Test fun `so escuta por perto quando algum recurso precisa`() {
        val c = Config()
        assertTrue(c.escutaPorPerto)
        assertFalse(c.copy(chamarAoTocar = false).escutaPorPerto)
        assertTrue(c.copy(chamarAoTocar = false, proximidade = true).escutaPorPerto)
    }

    @Test fun `ajustes daqui vao e voltam`() {
        val c = Config(daquiLigado = true, daquiModo = 2, daquiEq = 7)
        assertEquals(c, le(leveza.encodeToString(Config.serializer(), c)))
    }
}
