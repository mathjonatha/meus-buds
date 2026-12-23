package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PosturaTeste {
    private val minuto = 60_000L

    private fun Postura.segue(de: Long, ate: Long, graus: Double? = 30.0) = (de..ate step 1000).filter { confere(graus, 25, it) }

    @Test
    fun avisaSoDepoisDeTresMinutos() {
        val p = Postura()
        assertTrue("antes da hora", p.segue(0, 3 * minuto - 1000).isEmpty())
        assertFalse(p.confere(30.0, 25, 3 * minuto - 1))
        assertTrue(p.confere(30.0, 25, 3 * minuto))
    }

    @Test
    fun avisaDeNovoSoAposOutrosTresMinutos() {
        assertEquals(listOf(3 * minuto, 6 * minuto, 9 * minuto), Postura().segue(0, 10 * minuto))
    }

    @Test
    fun oLimiteJaConta() {
        assertEquals(listOf(3 * minuto), Postura().segue(0, 4 * minuto, 25.0))
        assertTrue(Postura().segue(0, 4 * minuto, 24.9).isEmpty())
    }

    @Test
    fun endireitarOuFicarSemLeituraRecomeca() {
        listOf(10.0, null).forEach { graus ->
            val p = Postura()
            p.segue(0, 2 * minuto)
            assertFalse(p.confere(graus, 25, 2 * minuto + 1000))
            assertEquals("com $graus", listOf(5 * minuto + 2000), p.segue(2 * minuto + 2000, 6 * minuto))
        }
    }

    @Test
    fun leituraParadaPorUmTempoRecomeca() {
        val curta = Postura()
        curta.segue(0, 2 * minuto)
        assertEquals(listOf(3 * minuto), curta.segue(2 * minuto + Postura.PAUSA_MAXIMA, 4 * minuto))
        val longa = Postura()
        longa.segue(0, 2 * minuto)
        val volta = 2 * minuto + Postura.PAUSA_MAXIMA + 1
        assertEquals(listOf(volta + 3 * minuto), longa.segue(volta, 6 * minuto))
    }

    @Test
    fun recomecarZeraAContagem() {
        val p = Postura()
        p.segue(0, 2 * minuto)
        p.recomeca()
        assertEquals(listOf(5 * minuto + 1000), p.segue(2 * minuto + 1000, 6 * minuto))
    }
}
