package br.meusbuds

import br.meusbuds.pecas.Ondas
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OndasTeste {
    private fun forca(modo: Int, d: Float) = Ondas.forca(modo, d, .5f, 0f, 1f)

    @Test fun `desligado passa igual em toda parte`() = listOf(0f, .5f, 1f).forEach { assertEquals(.66f, forca(0, it), 1e-6f) }

    @Test fun `anc cala perto dos fones e deixa a borda agitada`() {
        assertTrue(forca(1, .05f) < .05f)
        assertTrue(forca(1, 1f) > .9f)
    }

    @Test fun `ambiente cresce ao chegar`() {
        assertTrue(forca(2, .05f) > forca(2, .5f))
        assertTrue(forca(2, .5f) > forca(2, 1f))
    }

    @Test fun `adaptativo deixa passar so uma faixa`() {
        assertTrue(Ondas.forca(3, .05f, .5f, 0f, 1f) > 1f)
        assertTrue(Ondas.forca(3, .05f, 0f, 0f, 1f) < .2f)
    }

    @Test fun `cor acompanha o modo`() {
        assertEquals(0f, Ondas.cor(0, .5f, 0f, 1f), 0f)
        assertEquals(1f, Ondas.cor(2, .5f, 0f, 1f), 0f)
    }

    @Test fun `uma linha usada de novo nao guarda nada do modo anterior`() {
        val l = Ondas.Linha()
        for (modo in listOf(1, 3, 2, 0, 3, 1)) for (d in listOf(.05f, .4f, .9f)) {
            assertEquals(Ondas.forca(modo, d, .3f, 7.5f, .6f), l.prepara(modo, .3f, 7.5f, .6f).forca(d), 0f)
        }
    }
}
