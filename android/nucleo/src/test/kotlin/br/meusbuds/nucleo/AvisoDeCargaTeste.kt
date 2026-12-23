package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AvisoDeCargaTeste {
    private val osDois = Carregados(esquerdo = true, direito = true)

    private fun estado(e: Int?, d: Int?, lugarE: Lugar = Lugar.NoEstojo, lugarD: Lugar = Lugar.NoEstojo) =
        Estado(esquerdo = Lado(e, lugarE), direito = Lado(d, lugarD), sincronizado = true)

    @Test
    fun umFoneSo() {
        val a = AvisoDeCarga()
        assertNull(a.passo(estado(90, 50, lugarD = Lugar.NoOuvido)))
        assertEquals(Carregados(esquerdo = true, direito = false), a.passo(estado(100, 50, lugarD = Lugar.NoOuvido)))
        assertNull(a.passo(estado(100, 49, lugarD = Lugar.NoOuvido)))
    }

    @Test
    fun comOsDoisAvisaSoNoUltimo() {
        val a = AvisoDeCarga()
        assertNull(a.passo(estado(90, 95)))
        assertNull(a.passo(estado(100, 98)))
        assertEquals(osDois, a.passo(estado(100, 100)))
        assertNull(a.passo(estado(100, 100)))
    }

    @Test
    fun jaCheioAoAbrirNaoAvisa() {
        val a = AvisoDeCarga()
        assertNull(a.passo(estado(100, 100)))
        assertNull(a.passo(estado(100, 100, Lugar.EstojoFechado, Lugar.EstojoFechado)))
    }

    @Test
    fun quemSaiuAntesDeEncherNaoAvisa() {
        val a = AvisoDeCarga()
        assertNull(a.passo(estado(90, 80, lugarD = Lugar.Fora)))
        assertNull(a.passo(estado(92, 80, Lugar.NoOuvido, Lugar.Fora)))
        assertNull(a.passo(estado(100, 80, lugarD = Lugar.Fora)))
    }

    @Test
    fun oscilarNaoRepete() {
        val a = AvisoDeCarga()
        assertNull(a.passo(estado(99, 100)))
        assertEquals(osDois, a.passo(estado(100, 100)))
        assertNull(a.passo(estado(99, 100)))
        assertNull(a.passo(estado(100, 100)))
        assertNull(a.passo(estado(94, 100)))
        assertEquals("rearmou abaixo de 95", osDois, a.passo(estado(100, 100)))
    }

    @Test
    fun oOutroQueJaAvisouNaoRepete() {
        val a = AvisoDeCarga()
        assertNull(a.passo(estado(90, 90)))
        assertEquals(osDois, a.passo(estado(100, 100)))
        assertNull(a.passo(estado(80, 100)))
        assertNull(a.passo(estado(81, 100, lugarE = Lugar.NoOuvido)))
    }
}
