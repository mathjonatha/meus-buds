package br.meusbuds.servico

import android.content.Context
import android.os.SystemClock
import br.meusbuds.JanelaPrincipal
import br.meusbuds.fone.Fone
import br.meusbuds.nucleo.Camada
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.Item
import br.meusbuds.nucleo.Letreiro
import br.meusbuds.poeEDevolve
import br.meusbuds.popup.JanelaLetreiro
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class AvisoDeModo(private val ctx: Context, private val fone: Fone) {
    private val letreiro = Letreiro()

    fun observa(escopo: CoroutineScope) = escopo.launch { fone.estado.collect(::passou) }

    private fun passou(e: Estado) {
        val modo = e.ajustes.modo.takeIf { e.sincronizado }
        val antes = letreiro.passo(modo, e.esquerdo.lugar to e.direito.lugar, SystemClock.elapsedRealtime()) ?: return
        if (e.ajustes.modo == 0 && ctx.poeEDevolve.pilha.value.dona(Item.Modo) == Camada.Economia) return
        if (fone.preferencias.config.value.avisoDeModo && !JanelaPrincipal.naTela) JanelaLetreiro.mostra(ctx, antes, e.ajustes)
    }
}
