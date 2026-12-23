package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetsTeste {
    @Test
    fun cadaTamanhoMostraMaisAoCrescer() {
        assertEquals(FormatoCompleto.Baterias, formatoCompleto(Medida(250, 56)))
        assertEquals(FormatoCompleto.Modos, formatoCompleto(Medida(180, 110)))
        assertEquals(FormatoCompleto.Modos, formatoCompleto(Medida(300, 110)))
        assertEquals(FormatoCompleto.Inteiro, formatoCompleto(Medida(250, 210)))
        assertEquals(listOf(FormatoBateria.Menor, FormatoBateria.Numeros, FormatoBateria.Nomes), medidas(TipoDeWidget.Bateria).map(::formatoBateria))
        assertEquals(listOf(FormatoRuido.Icone, FormatoRuido.IconeENome, FormatoRuido.Quatro), medidas(TipoDeWidget.Ruido).map(::formatoRuido))
        assertEquals(listOf(FormatoPerfis.Proximo, FormatoPerfis.Proximo, FormatoPerfis.Proximo, FormatoPerfis.Lista), medidas(TipoDeWidget.Perfis).map(::formatoPerfis))
    }

    @Test
    fun todoTamanhoDoCompletoTemSeuFormato() {
        assertEquals(FormatoCompleto.entries, medidas(TipoDeWidget.Completo).map(::formatoCompleto).distinct())
    }

    @Test
    fun estreitoNaoEspremeOsQuatroModos() {
        assertFalse(cabemOsQuatroModos(Medida(180, 110)))
        assertTrue(cabemOsQuatroModos(Medida(250, 110)))
        assertEquals(FormatoRuido.Quatro, formatoRuido(Medida(250, 40)))
    }

    @Test
    fun osBotoesDeMusicaCabemComToqueDe48() {
        medidas(TipoDeWidget.Musica).forEach {
            val botoes = botoesDeMusica(it, vivo = true)
            assertTrue("${it.largura} dp não cabem ${botoes.size}", botoes.size == 1 || botoes.size * 52 + 12 <= it.largura)
        }
        assertEquals(listOf(BotaoDeMusica.Tocar), botoesDeMusica(Medida(40, 40), true))
        assertEquals(BotaoDeMusica.entries, botoesDeMusica(Medida(272, 40), true))
        assertFalse(BotaoDeMusica.Equalizador in botoesDeMusica(Medida(272, 40), false))
        assertTrue(BotaoDeMusica.Trazer in botoesDeMusica(Medida(272, 40), false))
    }

    @Test
    fun semOsFonesAAcaoDelesViraConectar() {
        assertEquals(Toque.Faz, toque(Conexao.Viva, true))
        assertEquals(Toque.Conecta, toque(Conexao.Nenhuma, true))
        assertEquals(Toque.Espera, toque(Conexao.Chamando, true))
        assertEquals(Toque.Faz, toque(Conexao.Nenhuma, false))
    }

    @Test
    fun menorCargaDosFonesEmUso() {
        assertEquals(40, menorCarga(Lado(40, Lugar.NoOuvido), Lado(70, Lugar.NoOuvido)))
        assertEquals(70, menorCarga(Lado(40, Lugar.NoEstojo, true), Lado(70, Lugar.NoOuvido)))
        assertEquals(40, menorCarga(Lado(40, Lugar.NoEstojo, true), Lado(70, Lugar.NoEstojo, true)))
        assertEquals(55, menorCarga(Lado(null), Lado(55)))
        assertNull(menorCarga(Lado(), Lado()))
    }

    @Test
    fun aEscolhaDoBotaoSobreviveAoArquivo() {
        listOf(NoBotao.DeAcao("Anc"), NoBotao.DePerfil("Casa: à noite")).forEach { assertEquals(it, NoBotao.le(it.escrito())) }
        assertNull(NoBotao.le(null))
        assertNull(NoBotao.le("outra coisa"))
    }
}
