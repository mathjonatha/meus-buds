package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PausaPorTempoTeste {
    private val minuto = 60_000L

    private fun contando(minutos: Int, t: Long = 0) = PausaPorTempo().apply { escolhe(minutos, t) }

    @Test
    fun pausaUmaVezNaHora() {
        val p = contando(15, 1000)
        assertFalse("antes da hora", p.confere(1000 + 15 * minuto - 1))
        assertEquals(15, p.minutos)
        assertTrue(p.confere(1000 + 15 * minuto))
        assertEquals(0, p.minutos)
        assertNull(p.fim)
        assertFalse("uma vez só", p.confere(1000 + 15 * minuto + 1))
    }

    @Test
    fun atrasoGrandeCancelaSemPausar() {
        assertTrue("um minuto ainda vale", contando(15).confere(16 * minuto))
        val p = contando(15)
        assertFalse("o aparelho dormiu", p.confere(16 * minuto + 1))
        assertEquals(0, p.minutos)
        assertNull(p.fim)
    }

    @Test
    fun trocarOTempoRecomeca() {
        val p = contando(15)
        p.escolhe(30, 10 * minuto)
        assertFalse("o tempo antigo não vale", p.confere(15 * minuto))
        assertTrue(p.confere(40 * minuto))
    }

    @Test
    fun desligarCancela() {
        val p = contando(15)
        p.escolhe(0, minuto)
        assertNull(p.fim)
        assertFalse(p.confere(15 * minuto))
    }
}
