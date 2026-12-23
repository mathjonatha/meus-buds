package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OndeEstouTeste {
    private val minuto = 60_000L
    private val metro = 1 / 111_194.93
    private val casa = LugarSalvo(1, "Casa", 0.0, 0.0)
    private val trabalho = LugarSalvo(2, "Trabalho", 1000 * metro, 0.0)
    private val lugares = listOf(casa, trabalho)
    private val emCasa = Onde.Em(1)
    private val noTrabalho = Onde.Em(2)

    private var hora = 0L
    private val estou = OndeEstou()

    private fun a(metros: Int, margem: Float = 20f, depois: Long = minuto, onde: List<LugarSalvo> = lugares): Onde {
        hora += depois
        return estou.chegou(Posicao(metros * metro, 0.0, margem, hora), onde)
    }

    @Test
    fun aPrimeiraLeituraValeSozinha() {
        assertEquals(Onde.NaoSei, estou.resposta)
        assertTrue(estou.duvida)
        assertEquals(emCasa, a(10))
        assertFalse(estou.duvida)
    }

    @Test
    fun entraSoDentroDoRaio() {
        assertEquals(Onde.Fora, a(151))
        a(149)
        assertEquals(emCasa, a(149))
    }

    @Test
    fun mudarPedeDuasLeiturasComUmMinutoEntreElas() {
        a(0)
        assertEquals(emCasa, a(1000))
        assertTrue(estou.duvida)
        assertEquals("cedo demais", emCasa, a(1000, depois = minuto - 1))
        assertEquals(noTrabalho, a(1000, depois = 1))
        assertFalse(estou.duvida)
    }

    @Test
    fun umaLeituraDeAcordoDesfazAMudanca() {
        a(0)
        a(1000)
        assertEquals(emCasa, a(0))
        assertFalse(estou.duvida)
        assertEquals("começa de novo", emCasa, a(1000))
        assertEquals(noTrabalho, a(1000))
    }

    @Test
    fun aMudancaPrecisaSerSeguida() {
        a(0)
        a(1000)
        assertEquals(emCasa, a(500))
        assertEquals("a resposta esperada trocou", emCasa, a(1000))
        assertEquals(noTrabalho, a(1000))
    }

    @Test
    fun saiSoComFolga() {
        a(0)
        repeat(3) { assertEquals(emCasa, a(199)) }
        assertFalse(estou.duvida)
        a(201)
        assertEquals(Onde.Fora, a(201))
    }

    @Test
    fun naBordaNaoOscila() {
        a(140)
        listOf(160, 140, 190, 155, 145).forEach { assertEquals(emCasa, a(it)) }
    }

    @Test
    fun margemMaiorQueORaioNaoMudaNada() {
        assertEquals("ainda não sei", Onde.NaoSei, a(0, 151f))
        assertEquals(emCasa, a(0, 150f))
        a(1000, 151f)
        assertEquals(emCasa, a(1000, 151f))
        assertFalse(estou.duvida)
    }

    @Test
    fun outroLugarPedeMargemDeDuzentosMetros() {
        a(0)
        a(600, 201f)
        assertEquals(emCasa, a(600, 201f))
        a(600, 200f)
        assertEquals("a imprecisa no meio não atrapalha", emCasa, a(600, 900f))
        assertEquals(Onde.Fora, a(600, 200f))
    }

    @Test
    fun leituraRepetidaOuAtrasadaNaoConta() {
        a(0)
        a(1000)
        assertEquals(emCasa, a(1000, depois = 0))
        assertEquals(emCasa, a(1000, depois = -5 * minuto))
    }

    @Test
    fun entreDoisSobrepostosFicaODeCentroMaisPerto() {
        val vizinho = LugarSalvo(3, "Academia", 200 * metro, 0.0)
        val dois = listOf(casa, vizinho)
        assertEquals(Onde.Em(3), a(120, onde = dois))
        a(80, onde = dois)
        assertEquals(emCasa, a(80, onde = dois))
    }

    @Test
    fun semLugaresEhSempreOutroLugar() {
        assertEquals(Onde.Fora, a(0, onde = emptyList()))
    }

    @Test
    fun mudarOsLugaresValeNaLeituraSeguinte() {
        assertEquals(Onde.Fora, a(500))
        val novo = lugares + LugarSalvo(3, "Academia", 500 * metro, 0.0)
        estou.mudaram(novo)
        assertEquals(Onde.NaoSei, estou.resposta)
        assertEquals(Onde.Em(3), a(500, onde = novo))
    }

    @Test
    fun apagarOLugarAtualEsquece() {
        a(0)
        estou.mudaram(lugares)
        assertEquals("segue onde estava", emCasa, estou.resposta)
        estou.mudaram(lugares.sem(1))
        assertEquals(Onde.NaoSei, estou.resposta)
    }

    @Test
    fun atravessaOMeridiano180() {
        val ilha = LugarSalvo(4, "Ilha", 0.0, 179.9999)
        val perto = Posicao(0.0, -179.9999, 10f, 0)
        assertEquals(22.2, ilha.distancia(perto), .5)
        assertEquals(Onde.Em(4), estou.chegou(perto, listOf(ilha)))
    }
}
