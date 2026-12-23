package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class RetratoTeste {
    private val estado = Estado(
        esquerdo = Lado(80, Lugar.NoOuvido), direito = Lado(75, Lugar.NoOuvido), estojo = Lado(60), cor = 0x0167,
        ajustes = Ajustes(modo = 2, eq = 3), sincronizado = true,
    )

    @Test
    fun aLeituraSoMudaComOQueAparece() {
        val l = Leitura().com(estado, 10)
        assertEquals(Leitura(80, 75, 60, 2, 0x0167, 10), l)
        assertSame(l, l.com(estado.copy(mudoE = true), 20))
        assertEquals(20, l.com(estado.copy(ajustes = estado.ajustes.copy(modo = 1)), 20).hora)
    }

    @Test
    fun oQueSumiuContinuaNaLeitura() {
        val l = Leitura().com(estado, 10).com(estado.copy(esquerdo = Lado(), estojo = Lado()), 20)
        assertEquals(80, l.esquerdo)
        assertEquals(60, l.estojo)
    }

    @Test
    fun aLeituraSobreviveAoArquivo() {
        val l = Leitura().com(estado, 10)
        assertEquals(l, Leitura.le(l.escrita()))
        assertEquals(Leitura(), Leitura.le("estragado"))
    }

    @Test
    fun semOsFonesValeAUltimaLeitura() {
        val l = Leitura().com(estado, 10)
        val r = Retrato.de(Conexao.Nenhuma, estado.desconectado(), l, emptyList(), null, "")
        assertEquals(listOf(80, 75, 60), listOf(r.esquerdo, r.direito, r.estojo).map { it.bateria })
        assertEquals(2, r.modo)
        assertEquals(0x0167, r.cor)
        assertFalse(r.vivo)
    }

    @Test
    fun perfilEmUsoQueNaoExisteMaisNaoAparece() {
        assertNull(Retrato.de(Conexao.Viva, estado, Leitura(), listOf("Casa"), "Rua", "").emUso)
        assertEquals("Casa", Retrato.de(Conexao.Viva, estado, Leitura(), listOf("Casa"), "Casa", "").emUso)
    }

    @Test
    fun atualizaSoOsTiposQueMostramAMudanca() {
        val r = Retrato.de(Conexao.Viva, estado, Leitura(), listOf("Casa"), null, "claro")
        assertEquals(TipoDeWidget.entries, mudaram(null, r))
        assertTrue(mudaram(r, r.copy()).isEmpty())
        assertEquals(listOf(TipoDeWidget.Completo, TipoDeWidget.Bateria), mudaram(r, r.copy(esquerdo = Lado(79, Lugar.NoOuvido))))
        assertEquals(listOf(TipoDeWidget.Completo, TipoDeWidget.Ruido, TipoDeWidget.Botao), mudaram(r, r.copy(modo = 1)))
        assertEquals(listOf(TipoDeWidget.Completo, TipoDeWidget.Perfis, TipoDeWidget.Botao), mudaram(r, r.copy(emUso = "Casa")))
        assertEquals(listOf(TipoDeWidget.Completo, TipoDeWidget.Musica, TipoDeWidget.Botao), mudaram(r, r.copy(somFora = true)))
        assertEquals(TipoDeWidget.entries, mudaram(r, r.copy(aparencia = "escuro")))
        assertEquals(TipoDeWidget.entries, mudaram(r, r.copy(conexao = Conexao.Nenhuma)))
    }
}
