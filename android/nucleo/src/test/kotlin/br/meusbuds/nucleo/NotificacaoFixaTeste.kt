package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificacaoFixaTeste {
    private val casos = listOf(true, false).flatMap { a -> listOf(true, false).flatMap { s -> listOf(null, 0L, PRAZO_DO_SISTEMA).map { Triple(a, s, it) } } }

    private fun sempre(escolha: NotificacaoFixa, esperado: Frente) =
        casos.forEach { (associado, seguro, ha) -> assertEquals("$associado $seguro $ha", esperado, escolha.frente(associado, seguro, ha)) }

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
