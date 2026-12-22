package br.meusbuds

import androidx.datastore.core.CorruptionException
import br.meusbuds.config.Config
import br.meusbuds.config.ConfigEmArquivo
import br.meusbuds.config.Destaque
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayOutputStream

class PreferenciasTeste {
    private fun le(texto: String) = runBlocking { ConfigEmArquivo.readFrom(texto.byteInputStream()) }

    @Test fun `guarda e le de volta`() {
        val c = Config(destaque = Destaque.Gelo, alertaBateria = 25, eixoSim = listOf(1.0, 0.0, 0.0))
        val saida = ByteArrayOutputStream()
        runBlocking { ConfigEmArquivo.writeTo(c, saida) }
        assertEquals(c, le(saida.toString()))
    }

    @Test fun `aceita campos desconhecidos e valores que nao existem mais`() =
        assertEquals(Config(alertaBateria = 30), le("""{"alertaBateria":30,"destaque":"Antigo","novidade":1}"""))

    @Test fun `arquivo estragado e percebido`() {
        assertThrows(CorruptionException::class.java) { le("{estragado") }
    }
}
