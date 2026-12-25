package br.meusbuds.nucleo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JaAvisadosTeste {
    private var guardado = emptySet<String>()
    private fun nasce() = JaAvisados(guardado) { guardado = it }

    @Test fun `fechar o app com o fone ligado nao avisa de novo`() {
        assertTrue(nasce().primeiraVez(JaAvisado.Conexao))
        repeat(3) { assertFalse(nasce().primeiraVez(JaAvisado.Conexao)) }
    }

    @Test fun `conexao de verdade avisa de novo mesmo depois de fechar`() {
        val antes = nasce()
        antes.primeiraVez(JaAvisado.Conexao)
        antes.primeiraVez(JaAvisado.Bateria)
        antes.primeiraVez(JaAvisado.Estojo)
        nasce().outraConexao()
        val depois = nasce()
        assertTrue(depois.primeiraVez(JaAvisado.Conexao) && depois.primeiraVez(JaAvisado.Bateria))
        assertFalse("o estojo não carregou", depois.primeiraVez(JaAvisado.Estojo))
    }

    @Test fun `estojo fraco avisa uma vez ate carregar`() {
        val fraco = Estado(Lado(lugar = Lugar.NoEstojo), Lado(lugar = Lugar.NoEstojo), estojo = Lado(bateria = 10), sincronizado = true)
        assertTrue(AvisoDoEstojo(nasce()).passo(fraco, 15))
        assertFalse(AvisoDoEstojo(nasce()).passo(fraco, 15))
        AvisoDoEstojo(nasce()).passo(fraco.copy(estojo = Lado(bateria = 60)), 15)
        assertTrue(AvisoDoEstojo(nasce()).passo(fraco, 15))
    }

    @Test fun `nome antigo guardado nao atrapalha`() = assertTrue(JaAvisados(setOf("Outro")).primeiraVez(JaAvisado.Conexao))
}
