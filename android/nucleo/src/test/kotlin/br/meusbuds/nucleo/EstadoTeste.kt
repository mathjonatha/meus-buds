package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EstadoTeste {
    private fun Estado.ack(d: String) = recebe(Quadro(0x42, ints(d))).first

    @Test
    fun leStatusReal() {
        val e = estado()
        assertEquals(27 to 100, e.esquerdo.bateria to e.direito.bateria)
        assertEquals(Lugar.Fora to Lugar.NoOuvido, e.esquerdo.lugar to e.direito.lugar)
        assertNull("sem fone no estojo não há leitura", e.estojo.bateria)
        val a = e.ajustes
        assertEquals(listOf(0, 4, 4, 16), listOf(a.modo, a.volumeAmbiente, a.nivelAnc, a.balanco))
        assertEquals(listOf(2, 2, 9, 9, 1, 1), listOf(a.acaoE, a.acaoD, a.cicloE, a.cicloD, a.ambE, a.ambD))
        assertTrue(a.toqueUm && a.toqueDeslizar && a.toqueSegurarChamada)
        assertEquals(1, a.nivelAdaptativo)
        assertEquals(0x0168, e.cor)
    }

    @Test
    fun multipontoReal() {
        val casos = mapOf(
            "FD 0B 10 76 01 01 00 00 01 01 00 00 65 4F DD" to Multiponto(false, true, true, false),
            "FD 0B 90 76 01 01 01 00 02 01 00 00 19 91 DD" to Multiponto(true, true, false, true),
            "FD 0B 90 76 01 01 01 01 01 02 00 00 C4 F9 DD" to Multiponto(true, false, true, false),
        )
        casos.forEach { (h, m) -> assertEquals(m, Estado().recebe(um(Canal.Ajustes, h)).first.multiponto) }
    }

    @Test
    fun estojoSoAtualizaComFoneDentro() {
        fun s(lugar: Int, estojo: Int) = Quadro(0x60, intArrayOf(4, 80, 70, 1, 1, lugar, estojo, 0x11))
        val e = Estado().recebe(s(0x33, 64)).first
        assertEquals(64, e.estojo.bateria)
        assertTrue(e.esquerdo.carregando && e.estojo.carregando && !e.direito.carregando)
        assertEquals(64, e.recebe(s(0x11, 1)).first.estojo.bateria)
    }

    @Test
    fun respostasReaisDoFone() {
        val e = estado()
        assertEquals(14, e.ack("8F0E").ajustes.balanco)
        e.ack("9001010100010101010101").ajustes.run { assertTrue(!toqueTres && toqueUm && toqueDois && toqueSegurar && toqueDeslizar) }
        assertFalse(e.ack("9001010101010101000101").ajustes.toqueDeslizar)
        val (extra, n) = e.recebe(Quadro(0x96, intArrayOf(1)))
        assertTrue(extra.ajustes.ambExtra && n == Novidade.Confirmado(0x96))
        assertTrue(e.recebe(Quadro(0x9C, intArrayOf(1, 1))).first.ajustes.bixby)
        e.ack("82000102000000").ajustes.run { assertEquals(Triple(false, 1, 2), Triple(ambLigado, ambE, ambD)) }
        assertFalse(e.ack("7C0000").ajustes.espacial)
        assertFalse(e.ack("AF01").ajustes.conexaoContinua)
    }

    @Test
    fun leBandasDoEqualizador() {
        val p = intArrayOf(7, 9) + IntArray(54) { 3 } + intArrayOf(0xF6, 0, 1, 2, 3, 4, 5, 6, 10)
        val (e, n) = Estado().recebe(Quadro(0x69, p))
        assertEquals(Novidade.BandasEq, n)
        assertEquals(listOf(-10, 0, 1, 2, 3, 4, 5, 6, 10), e.ajustes.eqBandas)
    }

    @Test
    fun mensagensCurtasNaoCausamErro() {
        var e = estado()
        for (id in 0..255) for (n in 0 until 80) e = e.recebe(Quadro(id, IntArray(n) { 0xFF })).first
    }
}
