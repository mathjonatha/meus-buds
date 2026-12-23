package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LugaresTeste {
    private val minuto = 60_000L

    private fun lida(margem: Float, hora: Long = 0) = Posicao(-10.0, -20.0, margem, hora)

    @Test
    fun aPrimeiraLeituraEntra() {
        assertTrue(lida(15f).substitui(null))
        assertTrue("imprecisa é melhor que nada", lida(1500f).substitui(null))
    }

    @Test
    fun margemAcimaDeDoisQuilometrosNaoEntra() {
        assertTrue(lida(2000f).substitui(null))
        assertFalse(lida(2001f).substitui(null))
        assertFalse(lida(2001f, 60 * minuto).substitui(lida(10f)))
    }

    @Test
    fun aMaisRecenteSubstitui() {
        assertTrue(lida(150f, minuto).substitui(lida(10f)))
        assertFalse("chegou atrasada", lida(5f).substitui(lida(150f, minuto)))
        assertFalse("a mesma hora não troca", lida(5f, minuto).substitui(lida(150f, minuto)))
    }

    @Test
    fun imprecisaNaoApagaUmaBoaDeAgoraPouco() {
        val boa = lida(20f)
        assertFalse(lida(201f, 5 * minuto - 1).substitui(boa))
        assertTrue("até 200 m vale", lida(200f, minuto).substitui(boa))
        assertTrue("a guardada ficou velha", lida(201f, 5 * minuto).substitui(boa))
        assertTrue("a guardada é pior", lida(300f, minuto).substitui(lida(900f)))
        assertTrue("margem igual, fica a nova", lida(300f, minuto).substitui(lida(300f)))
    }

    private val casa = LugarSalvo(1, "Casa", -10.0, -20.0)

    @Test
    fun oNomeEhLimpoEOTamanhoCabeNosPassos() {
        assertEquals("Casa", casa.copy(nome = "  Ca\nsa  ").confere()?.nome)
        assertEquals(24, casa.copy(nome = "a".repeat(40)).confere()?.nome?.length)
        assertNull(casa.copy(nome = "   ").confere())
        assertEquals(listOf(100, 150, 200, 500), listOf(10, 160, 180, 900).map { casa.copy(raio = it).confere()?.raio })
    }

    @Test
    fun oNomeNaoRepeteEEditarTrocaNoLugar() {
        val um = emptyList<LugarSalvo>().com(casa)
        assertEquals("repetido", um, um.com(casa.copy(id = 2, nome = " CASA ")))
        assertEquals("sem nome", um, um.com(casa.copy(id = 2, nome = "")))
        val dois = um.com(casa.copy(id = 2, nome = "Trabalho"))
        assertEquals(listOf("Lar" to 300, "Trabalho" to 150), dois.com(casa.copy(nome = "Lar", raio = 300)).map { it.nome to it.raio })
        assertEquals(listOf(2L), dois.sem(1).map { it.id })
    }

    @Test
    fun cabemSoVinteLugares() {
        val cheio = (1L..20L).fold(emptyList<LugarSalvo>()) { l, i -> l.com(casa.copy(id = i, nome = "Lugar $i")) }
        assertEquals(20, cheio.size)
        assertEquals(cheio, cheio.com(casa.copy(id = 21, nome = "Mais um")))
        assertEquals("editar ainda vale", "Outro", cheio.com(casa.copy(id = 3, nome = "Outro"))[2].nome)
    }

    @Test
    fun dizEmQualLugarAPosicaoEsta() {
        val lugares = listOf(casa)
        assertEquals(casa, lugares.onde(lida(150f)))
        assertNull("imprecisa demais", lugares.onde(lida(151f)))
        assertNull("longe", lugares.onde(lida(10f).copy(latitude = -10.01)))
        assertTrue(lida(200f).serveDeLugar)
        assertFalse(lida(201f).serveDeLugar)
    }

    @Test
    fun ateCemMetrosBastaNaHora() {
        assertTrue(lida(100f).basta)
        assertFalse(lida(101f).basta)
    }

    @Test
    fun entreAsQueChegaramFicaAMaisPrecisa() {
        val larga = lida(900f)
        val justa = lida(150f)
        assertEquals(larga, null.ouMelhor(larga))
        assertEquals(justa, larga.ouMelhor(justa))
        assertEquals(justa, justa.ouMelhor(larga))
    }

    @Test
    fun semRespostaValeAUltimaMaisRecenteAteDezMinutos() {
        val agora = 60 * minuto
        val velha = lida(10f, agora - 10 * minuto)
        val nova = lida(800f, agora - minuto)
        assertEquals(nova, listOf(velha, nova).ultimaQueServe(agora))
        assertEquals(velha, listOf(velha).ultimaQueServe(agora))
        assertNull(listOf(velha).ultimaQueServe(agora + 1))
        assertNull("quem grava o lugar pede uma mais nova", listOf(velha).ultimaQueServe(agora, 2 * minuto))
    }
}
