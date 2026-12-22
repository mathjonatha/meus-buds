package br.meusbuds

import br.meusbuds.tresd.Arranjo
import br.meusbuds.tresd.Pose
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArranjoTeste {
    private val fechado = Pose(e = false, d = false, estojo = true, aberto = false)

    @Test fun `o fone so sai com a tampa aberta`() {
        val a = Arranjo().apply { arruma(fechado, jaNoLugar = true); passo(.016f, 0f) }
        a.arruma(Pose(e = true, d = true, estojo = true, aberto = true))
        var saiuEm = 0f
        for (i in 1..300) {
            a.passo(.016f, i * .016f)
            if (saiuEm == 0f && a.esquerdo.tamanho > .63f) saiuEm = -a.tampa / 104
        }
        assertTrue("tampa em $saiuEm", saiuEm > .6f)
        assertEquals(-104f, a.tampa, .5f)
    }

    @Test fun `a cena para quando tudo chegou`() {
        val a = Arranjo().apply { arruma(fechado, jaNoLugar = true); gira() }
        assertTrue(a.passo(.016f, 0f))
        repeat(600) { a.passo(.016f, it * .016f) }
        assertFalse(a.passo(.016f, 10f))
    }

    @Test fun `de lado aparece um fone so`() {
        val a = Arranjo().apply { deLado = true; arruma(Pose(e = true, d = true, estojo = false, aberto = false), jaNoLugar = true); passo(.016f, 0f) }
        assertTrue(a.esquerdo.visivel)
        assertFalse(a.direito.visivel)
        assertFalse(a.estojo.visivel)
    }
}
