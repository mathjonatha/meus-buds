package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SomDaEscutaTeste {
    @Test
    fun nuncaEstouraNemInverte() {
        for (i in 0..400) {
            val x = i / 20f
            assertTrue(protege(x) < 1f)
            assertEquals(-protege(x), protege(-x), 0f)
        }
        assertEquals(.5f, protege(.5f), 0f)
        assertTrue(protege(.9f) > protege(.8f))
    }

    @Test
    fun comecaCaladoEAceitaOsExtremos() {
        val b = shortArrayOf(Short.MIN_VALUE, Short.MAX_VALUE, 1000)
        trataEscuta(b, 3, 3f, 1f)
        assertTrue(b[0] < -30000 && b[1] > 30000 && b[2] in 2990..3010)
        trataEscuta(b, 3, 3f, 0f)
        assertTrue(b.all { it.toInt() == 0 })
    }
}
