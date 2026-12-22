package br.meusbuds

import br.meusbuds.pecas.deCinco
import br.meusbuds.tresd.Lente
import br.meusbuds.tresd.MarcaDoDedo
import br.meusbuds.tresd.Movimento
import br.meusbuds.tresd.Ponto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToquesTeste {
    private fun apertos(m: Movimento): Int {
        val d = MarcaDoDedo().apply { faz(m) }
        var vezes = 0
        var antes = 0f
        while (d.passo(.01f)) {
            if (antes < .5f && d.forca >= .5f) vezes++
            antes = d.forca
        }
        assertEquals(0f, d.forca, 0f)
        return vezes
    }

    @Test fun `cada toque aperta o numero certo de vezes`() {
        assertEquals(1, apertos(Movimento.Um))
        assertEquals(2, apertos(Movimento.Dois))
        assertEquals(3, apertos(Movimento.Tres))
        assertEquals(1, apertos(Movimento.Segura))
    }

    @Test fun `deslizar percorre a haste`() {
        val d = MarcaDoDedo().apply { faz(Movimento.Desliza) }
        val lugares = generateSequence { if (d.passo(.02f)) d.z else null }.toList()
        assertTrue(lugares.min() < .35f)
        assertTrue(lugares.max() > .8f)
    }

    @Test fun `niveis vao de um a cinco`() {
        assertEquals("1 de 5", deCinco(0, 0..4))
        assertEquals("5 de 5", deCinco(4, 0..4))
    }

    @Test fun `os fones cabem em telas estreitas e largas`() = listOf(.5, 1.0, 1.8, 3.0).forEach { proporcao ->
        val longe = Lente.distancia(false, proporcao)
        val (x, _, _) = Lente.projeta(Ponto(2.2f, 0f, 0f), longe, proporcao)
        assertTrue("$proporcao: $x", x < 1f)
    }
}
