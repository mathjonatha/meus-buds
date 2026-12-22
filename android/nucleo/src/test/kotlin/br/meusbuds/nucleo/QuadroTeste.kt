package br.meusbuds.nucleo

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class QuadroTeste {
    @Test
    fun leEmPedacos() {
        val l = Leitor(Canal.Ajustes)
        assertEquals(1, bytes(STATUS).toList().chunked(5).sumOf { l.alimenta(it.toByteArray()).size })
    }

    @Test
    fun ressincronizaDepoisDeLixo() {
        val ruim = Comando.Modo(0).quadro().also { it[it.size - 3] = (it[it.size - 3].toInt() xor 0xFF).toByte() }
        val fluxo = byteArrayOf(0, 0x11, 0xFD.toByte()) + ruim + Comando.Modo(1).quadro()
        assertArrayEquals(intArrayOf(1), Leitor(Canal.Ajustes).alimenta(fluxo).last().dados)
    }

    @Test
    fun quadrosDaTrocaIguaisAosCapturados() {
        val q = Comando.TrocaAutomatica(0xAABB).quadro()
        assertArrayEquals(bytes("FC 0E 00 01 43 04 03 07 00 00 0B 02 01 AA BB"), q.copyOf(15))
        assertEquals(1, Leitor(Canal.Troca).alimenta(q).size)
        assertArrayEquals(bytes("FC 05 10 01 71 02 1A 2C CC"), Comando.TrazAudio.quadro())
        assertArrayEquals(bytes("FC 06 00 01 44 00 02 9B 97 CC"), Comando.LerTroca.quadro())
    }
}
