package br.meusbuds.servico

import android.content.Context
import br.meusbuds.fone.Fone
import br.meusbuds.lugar.LigacoesSalvas
import br.meusbuds.lugar.LugaresSalvos
import br.meusbuds.lugar.VigiaDoLugar
import br.meusbuds.nucleo.Ligacoes
import br.meusbuds.poeEDevolve
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

object PerfilPorLugar {
    fun observa(ctx: Context, fone: Fone, doServico: CoroutineScope) {
        val app = ctx.applicationContext
        LigacoesSalvas.confere(app)
        val perfis = fone.preferencias.config.map { c -> c.perfis.map { it.nome } }
        val validas = combine(LigacoesSalvas.atual, perfis, LugaresSalvos.atual) { l, p, s -> l.validas(p, s) }.distinctUntilChanged()
        VigiaDoLugar.observa(app, fone, validas.map { it != Ligacoes() }, doServico)
        doServico.launch { combine(VigiaDoLugar.onde, validas) { onde, _ -> onde }.collect { app.poeEDevolve.porLugar(it) } }
    }
}
