package br.meusbuds.nucleo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AvisoDoEstojoTeste {
    private fun estado(bateria: Int?, esquerdo: Lugar = Lugar.NoEstojo, carregando: Boolean = false) = Estado(
        esquerdo = Lado(80, esquerdo), direito = Lado(80, Lugar.NoOuvido), estojo = Lado(bateria, carregando = carregando), sincronizado = true,
    )

    @Test
    fun avisaUmaVezSo() {
        val a = AvisoDoEstojo()
        assertFalse(a.passo(estado(16), 15))
        assertTrue(a.passo(estado(15), 15))
        assertFalse(a.passo(estado(14), 15))
        assertFalse("subir pouco não rearma", a.passo(estado(20), 15))
        assertFalse(a.passo(estado(15), 15))
    }

    @Test
    fun naoRepeteAoReconectar() {
        val a = AvisoDoEstojo()
        assertTrue(a.passo(estado(10), 15))
        assertFalse(a.passo(estado(10).desconectado(), 15))
        assertFalse(a.passo(estado(10, Lugar.EstojoFechado), 15))
    }

    @Test
    fun naoAvisaSemLeituraConfiavel() {
        val a = AvisoDoEstojo()
        assertFalse("os dois fora do estojo", a.passo(estado(10, Lugar.Fora), 15))
        assertFalse("sem sincronia", a.passo(estado(10).copy(sincronizado = false), 15))
        assertFalse("sem leitura", a.passo(estado(null), 15))
        assertFalse(a.passo(estado(0), 15))
        assertFalse("carregando", a.passo(estado(10, carregando = true), 15))
        assertTrue(a.passo(estado(10), 15))
    }

    @Test
    fun rearmaDepoisDeCarregar() {
        val a = AvisoDoEstojo()
        assertTrue(a.passo(estado(10), 15))
        assertFalse(a.passo(estado(11, carregando = true), 15))
        assertTrue(a.passo(estado(12), 15))
        assertFalse(a.passo(estado(21, Lugar.Fora), 15))
        assertTrue(a.passo(estado(15), 15))
    }
}
