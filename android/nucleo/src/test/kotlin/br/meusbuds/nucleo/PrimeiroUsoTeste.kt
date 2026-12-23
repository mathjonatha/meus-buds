package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrimeiroUsoTeste {
    private val nada = Liberado()
    private val tudo = Liberado(
        bluetooth = true, avisos = true, cartao = true, lugarNoUso = true, lugarSempre = true, semRestricao = true, microfone = true, instalar = true,
    )
    private val inteiro = roteiro(nada)

    @Test fun `sem nada liberado aparecem todos os passos em ordem`() =
        assertEquals(listOf(Etapa.Comeco, Etapa.Bluetooth, Etapa.Avisos, Etapa.Cartao, Etapa.Lugar, Etapa.Sempre, Etapa.Fim), inteiro)

    @Test fun `o que ja esta permitido ou nao existe e pulado`() {
        assertEquals(listOf(Etapa.Comeco, Etapa.Fim), roteiro(tudo))
        assertFalse(Etapa.Avisos in roteiro(nada.copy(avisos = null)))
        assertEquals(listOf(Etapa.Comeco, Etapa.Lugar, Etapa.Fim), roteiro(tudo.copy(lugarSempre = false)))
        assertEquals(listOf(Etapa.Comeco, Etapa.Sempre, Etapa.Fim), roteiro(tudo.copy(inicioAutomatico = true)))
        assertFalse(Etapa.Microfone in inteiro || Etapa.Instalar in inteiro)
    }

    @Test fun `avanca e volta pulando o que foi permitido no caminho`() {
        val l = nada.copy(avisos = true)
        assertEquals(Etapa.Cartao, inteiro.depois(Etapa.Bluetooth, l))
        assertEquals(Etapa.Bluetooth, inteiro.antes(Etapa.Cartao, l))
        assertEquals(Etapa.Comeco, inteiro.antes(Etapa.Cartao, l.copy(bluetooth = true)))
        assertNull(inteiro.antes(Etapa.Comeco, l))
        assertEquals(Etapa.Fim, inteiro.depois(Etapa.Sempre, l))
        assertEquals(Etapa.Fim, inteiro.depois(Etapa.Cartao, tudo))
    }

    @Test fun `continua do passo em que parou`() {
        assertEquals(Etapa.Comeco, inteiro.retoma(null, nada))
        assertEquals(Etapa.Cartao, inteiro.retoma(Etapa.Cartao, nada))
        assertEquals(Etapa.Lugar, inteiro.retoma(Etapa.Cartao, nada.copy(cartao = true)))
        assertEquals(Etapa.Fim, inteiro.retoma(Etapa.Fim, tudo))
        assertEquals(Etapa.Comeco, inteiro.retoma(Etapa.Microfone, nada))
    }

    @Test fun `no fim lista so o que ficou para depois`() {
        assertEquals(listOf(Etapa.Avisos, Etapa.Lugar), inteiro.adiados(tudo.copy(avisos = false, lugarSempre = false)))
        assertEquals(emptyList<Etapa>(), inteiro.adiados(tudo.copy(inicioAutomatico = true)))
    }

    @Test fun `cada funcao so pergunta quando a permissao dela falta`() {
        listOf(Etapa.Bluetooth, Etapa.Avisos, Etapa.Cartao, Etapa.Lugar, Etapa.Sempre, Etapa.Microfone, Etapa.Instalar).forEach {
            assertTrue(it.name, nada.falta(it))
            assertFalse(it.name, tudo.falta(it))
        }
        assertTrue(tudo.copy(lugarSempre = false).falta(Etapa.Lugar))
        assertFalse(nada.copy(avisos = null).falta(Etapa.Avisos))
    }

    @Test fun `avanca sozinho ao permitir, menos no lugar com a chave desligada e no inicio automatico`() {
        assertTrue(segueSozinho(Etapa.Bluetooth, tudo, false))
        assertFalse(segueSozinho(Etapa.Bluetooth, nada, false))
        assertFalse(segueSozinho(Etapa.Lugar, tudo, false))
        assertTrue(segueSozinho(Etapa.Lugar, tudo, true))
        assertFalse(segueSozinho(Etapa.Sempre, tudo.copy(inicioAutomatico = true), false))
        assertFalse(segueSozinho(Etapa.Comeco, tudo, true))
        assertFalse(segueSozinho(Etapa.Fim, tudo, true))
    }

    @Test fun `negada de vez so quando o sistema nao pergunta mais`() {
        assertFalse("primeira recusa", negadaDeVez(explicava = false, explica = true, jaNegou = true, saiuDaTela = false, demora = 3000))
        assertTrue("segunda recusa", negadaDeVez(explicava = true, explica = false, jaNegou = true, saiuDaTela = false, demora = 3000))
        assertFalse("fechou o primeiro pedido", negadaDeVez(explicava = false, explica = false, jaNegou = false, saiuDaTela = false, demora = 3000))
        assertTrue("ja era de vez", negadaDeVez(explicava = false, explica = false, jaNegou = true, saiuDaTela = false, demora = 3000))
        assertTrue("voltou sem perguntar", negadaDeVez(explicava = false, explica = false, jaNegou = false, saiuDaTela = false, demora = 50))
        assertFalse("abriu uma tela do sistema", negadaDeVez(explicava = true, explica = false, jaNegou = true, saiuDaTela = true, demora = 3000))
    }

    @Test fun `apresentacao so em instalacao nova`() {
        assertTrue(instalacaoNova(nuncaAtualizado = true, bluetooth = false))
        assertFalse(instalacaoNova(nuncaAtualizado = false, bluetooth = false))
        assertFalse(instalacaoNova(nuncaAtualizado = true, bluetooth = true))
        assertFalse(instalacaoNova(nuncaAtualizado = false, bluetooth = true))
    }
}
