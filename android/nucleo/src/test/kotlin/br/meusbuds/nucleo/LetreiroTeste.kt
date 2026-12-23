package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LetreiroTeste {
    private val noOuvido = Lugar.NoOuvido to Lugar.NoOuvido

    @Test
    fun soAvisaQuandoAlguemTroca() {
        val l = Letreiro()
        assertNull("acabou de conectar", l.passo(3, noOuvido, 0))
        assertEquals(3, l.passo(1, noOuvido, 5000))
        assertNull("nada mudou", l.passo(1, noOuvido, 6000))
        assertNull("tirou do ouvido", l.passo(0, Lugar.Fora to Lugar.NoOuvido, 7000))
        assertNull("colocou de volta", l.passo(1, noOuvido, 9000))
        assertNull("desconectou", l.passo(null, noOuvido, 20_000))
        assertNull("conectou de novo", l.passo(2, noOuvido, 30_000))
        assertEquals(2, l.passo(3, noOuvido, 40_000))
    }

    @Test
    fun cadaModoTemUmDesenho() {
        for (a in 0..3) for (b in 0 until a) assertNotEquals(alturas(a), alturas(b))
        mistura(alturas(1), alturas(2), 1f).zip(alturas(2)).forEach { (a, b) -> assertEquals(b, a, 1e-4f) }
        assertEquals(alturas(1), mistura(alturas(1), alturas(2), 0f))
    }
}
