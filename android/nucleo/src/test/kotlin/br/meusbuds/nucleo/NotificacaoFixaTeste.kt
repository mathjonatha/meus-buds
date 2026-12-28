package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class NotificacaoFixaTeste {
    private val casos = listOf(true, false).flatMap { a -> listOf(true, false).flatMap { s -> listOf(null, 0L, PRAZO_DO_SISTEMA).map { Triple(a, s, it) } } }

    private fun sempre(escolha: NotificacaoFixa, esperado: Frente) =
        casos.forEach { (associado, seguro, ha) -> assertEquals("$associado $seguro $ha", esperado, escolha.frente(associado, seguro, ha)) }

    @Test
    fun soMudaANotificacaoComOQueElaMostra() {
        val m = Multiponto(true, true, false, false)
        val e = Estado(esquerdo = Lado(80), multiponto = m, sincronizado = true)
        val iguais = listOf(
            e.copy(ajustes = e.ajustes.copy(eq = 7, eqBandas = List(9) { 4 }, sirene = !e.ajustes.sirene)),
            e.copy(info = Informacoes(temperaturaE = 31.0)), e.copy(multiponto = m.copy(tocando = true)),
        )
        iguais.forEach { assertEquals(e.naNotificacao(), it.naNotificacao()) }
        val outros = listOf(e.copy(esquerdo = Lado(79)), e.copy(ajustes = e.ajustes.copy(modo = 2)), e.copy(multiponto = m.copy(aqui = false)), e.copy(outro = Aparelho.Computador))
        outros.forEach { assertNotEquals(e.naNotificacao(), it.naNotificacao()) }
    }

    @Test
    fun completaEDiscretaNaoDependemDoSistema() {
        sempre(NotificacaoFixa.Completa, Frente.Completa)
        sempre(NotificacaoFixa.Discreta, Frente.Discreta)
    }

    @Test
    fun semAssociacaoFicaDiscreta() {
        listOf(null, 0L, PRAZO_DO_SISTEMA).forEach { assertEquals(Frente.Discreta, NotificacaoFixa.Nenhuma.frente(false, false, it)) }
    }

    @Test
    fun comOSistemaSegurandoNaoFicaNada() {
        listOf(null, 0L, PRAZO_DO_SISTEMA, 60_000L).forEach { assertEquals(Frente.Solta, NotificacaoFixa.Nenhuma.frente(true, true, it)) }
    }

    @Test
    fun semFoneNaoHaOQueProteger() = assertEquals(Frente.Solta, NotificacaoFixa.Nenhuma.frente(true, false, null))

    @Test
    fun esperaOSistemaPorDezSegundos() {
        assertEquals(Frente.Espera, NotificacaoFixa.Nenhuma.frente(true, false, 0))
        assertEquals(Frente.Espera, NotificacaoFixa.Nenhuma.frente(true, false, PRAZO_DO_SISTEMA - 1))
        assertEquals(Frente.Discreta, NotificacaoFixa.Nenhuma.frente(true, false, PRAZO_DO_SISTEMA))
    }
}
