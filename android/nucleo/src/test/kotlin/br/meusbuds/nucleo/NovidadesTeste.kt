package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DaquiTeste {
    private fun som(aqui: Boolean, tocando: Boolean) = Estado(
        sincronizado = true, esquerdo = Lado(lugar = Lugar.NoOuvido), multiponto = Multiponto(true, aqui, tocando, false),
    )

    @Test
    fun so_quando_o_som_chega_de_verdade() {
        val d = Daqui()
        assertFalse(d.passo(som(true, false), 0))
        assertFalse(d.passo(som(true, false), 9000))
        assertFalse(d.passo(som(true, true), 10_000))
        assertTrue(d.passo(som(true, true), 11_500))
        assertFalse(d.passo(som(true, true), 20_000))
        d.passo(som(false, true), 30_000)
        d.passo(som(true, true), 31_000)
        d.passo(som(false, true), 32_000)
        assertFalse(d.passo(som(true, true), 33_000))
        assertTrue(d.passo(som(true, true), 35_000))
    }

    @Test
    fun com_um_fone_so_o_anc_espera_o_segundo() {
        val um = som(true, true)
        val dois = um.copy(direito = Lado(lugar = Lugar.NoOuvido))
        assertFalse(um.aceitaModo(1))
        assertTrue(um.aceitaModo(2) && dois.aceitaModo(1))
        val d = Daqui()
        d.passo(um, 0)
        assertTrue(d.passo(um, 2000))
        assertFalse(d.passo(um, 3000))
        assertTrue(d.passo(dois, 4000))
        assertFalse(d.passo(dois, 5000))
    }

    @Test
    fun fora_do_ouvido_espera() {
        val d = Daqui()
        val fora = som(true, true).copy(esquerdo = Lado(lugar = Lugar.Fora))
        d.passo(fora, 0)
        assertFalse(d.passo(fora, 9000))
    }
}

class CurvaPorLinkTeste {
    private val bandas = listOf(-10, -3, 0, 2, 4, 4, 2, 0, 10)

    @Test
    fun vai_e_volta() {
        val link = CurvaPorLink.faz("Graves & café", bandas)
        assertEquals("https://mathjonatha.github.io/meus-buds/#curva=ahkmoomku&nome=Graves%20%26%20caf%C3%A9", link)
        assertEquals(CurvaDeFora("Graves & café", bandas), CurvaPorLink.le(link))
        assertEquals(CurvaDeFora("Graves & café", bandas), CurvaPorLink.le("Olha essa: $link legal"))
        assertEquals(CurvaDeFora("", bandas), CurvaPorLink.le("meusbuds:curva=ahkmoomku"))
    }

    @Test
    fun recusa_o_que_nao_e_curva() {
        listOf(null, "", "https://exemplo.com", "curva=abc", "curva=zzzzzzzzz", "curva=ahkmoomkuu").forEach { assertNull(it, CurvaPorLink.le(it)) }
        assertEquals(24, CurvaPorLink.le("curva=kkkkkkkkk&nome=" + "x".repeat(90))!!.nome.length)
    }
}

class VersoesTeste {
    private fun json(codigo: Int, sdk: Int = 31) =
        """{"version":"0.1.5","platforms":{},"nova":1,"android":{"versao":"0.1.5","codigo":$codigo,"sdk_minimo":$sdk,"url":"https://github.com/a","tamanho":9,"sha256":"ab","outro":true}}"""

    @Test
    fun le_e_compara() {
        val v = leVersao(json(105))!!
        assertTrue(v.serve(104, 34))
        assertFalse(v.serve(105, 34))
        assertFalse(v.serve(106, 34))
        assertFalse(leVersao(json(105, 40))!!.serve(104, 34))
        assertNull(leVersao("""{"version":"0.1.5"}"""))
    }

    @Test
    fun so_baixa_do_github() {
        assertTrue(casaConfiavel("https", "github.com"))
        assertFalse(casaConfiavel("http", "github.com"))
        assertFalse(casaConfiavel("https", "github.com.exemplo.com"))
    }
}
