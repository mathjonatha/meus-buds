package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistroTeste {
    private fun registro(t: String) = Quadro(1, t.split(" ").map { it.toInt(16) }.toIntArray())

    private val celularEComputador = registro(
        "45 02 05 4C 0B 00 81 02 02 42 4D 00 01 1E 00 FF FF FF FF 03 0B 02 02 41 00 15 00 00 00 00 00 00 00 00 42 4D 00 04 00 00 00 00 00 00 00 " +
            "FF FF FF FF 14 EF 01 02 41 00 15 00 00 00 00 00 00 00 00 00 00 00 02 00 00 00 00 00 00 00 00 5A 4F 2A 6B",
    )
    private val soOCelular = registro(
        "45 02 05 4C 0B 00 88 02 02 42 4D 00 01 1E 00 FF FF FF FF 03 0B 02 02 41 00 15 00 00 00 00 00 00 00 00 42 4D 00 03 00 00 00 00 00 00 00 " +
            "00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 01 B7 B9 29 6B",
    )

    @Test
    fun le_os_dois() {
        assertEquals(listOf(Ligado(2, 0x4D42), Ligado(1, 0)), celularEComputador.ligados())
        assertEquals(listOf(Ligado(2, 0x4D42)), soOCelular.ligados())
        assertTrue(Quadro(1, intArrayOf(1, 2)).ligados().isEmpty())
    }

    @Test
    fun diz_qual_e_o_outro() {
        assertEquals(Aparelho.Computador, outroAparelho(celularEComputador.ligados()))
        assertEquals(Aparelho.Celular, outroAparelho(listOf(Ligado(2, 1), Ligado(2, 1))))
        assertNull(outroAparelho(soOCelular.ligados()))
    }

    @Test
    fun segue_a_conta_de_outro_celular() {
        val meu = Ligado(2, 0x4D42)
        assertEquals(0x1234, contaParaSeguir(listOf(meu, Ligado(2, 0x1234)), 0x4D42, 0x4D42))
        assertNull(contaParaSeguir(listOf(meu, Ligado(1, 0)), 0x4D42, 0x4D42))
        assertNull(contaParaSeguir(listOf(meu, Ligado(2, 0)), 0x4D42, 0x4D42))
        assertNull(contaParaSeguir(listOf(meu, Ligado(2, 0x1234)), 0x1234, 0x4D42))
        assertNull(contaParaSeguir(listOf(Ligado(2, 0x1234)), 0x4D42, 0x4D42))
    }
}
