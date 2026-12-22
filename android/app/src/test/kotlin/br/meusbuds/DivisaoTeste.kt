package br.meusbuds

import androidx.compose.ui.unit.dp
import br.meusbuds.pecas.divide
import br.meusbuds.visual.Largura
import org.junit.Assert.assertEquals
import org.junit.Test

class DivisaoTeste {
    @Test
    fun equilibra_as_colunas() {
        assertEquals(1, divide(listOf(400, 200, 200)))
        assertEquals(2, divide(listOf(200, 200, 390)))
        assertEquals(1, divide(listOf(300)))
        assertEquals(0, divide(emptyList()))
    }

    @Test
    fun celular_continua_estreito() {
        assertEquals(Largura.Estreita, Largura.de(393.dp))
        assertEquals(Largura.Media, Largura.de(800.dp))
        assertEquals(Largura.Dupla, Largura.de(1333.dp))
    }
}
