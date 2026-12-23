package br.meusbuds.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import br.meusbuds.config.Acao
import br.meusbuds.fone
import br.meusbuds.nucleo.Quem
import br.meusbuds.poeEDevolve
import br.meusbuds.servico.ServicoFone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

val Acao.pedeFones
    get() = this in setOf(Acao.Ruido, Acao.Anc, Acao.Ambiente, Acao.Adaptativo, Acao.Desligado, Acao.Conversa, Acao.Equalizador)

object PedidoDoWidget {
    private const val ACAO = "widget_acao"
    private const val PERFIL = "widget_perfil"
    private const val PRAZO = 10_000L

    fun acao(ctx: Context, a: Acao) = pedido(ctx, "acao/${a.name}").putExtra(ACAO, a.name)

    fun perfil(ctx: Context, nome: String) = pedido(ctx, "perfil/${Uri.encode(nome)}").putExtra(PERFIL, nome)

    private fun pedido(ctx: Context, qual: String) = Intent(ctx, ServicoFone::class.java).setData(Uri.parse("meusbudswidget:$qual"))

    suspend fun atende(ctx: Context, i: Intent) {
        val acao = Acao.entries.firstOrNull { it.name == i.getStringExtra(ACAO) }
        val perfil = i.getStringExtra(PERFIL)
        if (acao == null && perfil == null) return
        val fone = ctx.fone
        val pede = acao == null || acao.pedeFones || acao == Acao.ProximoPerfil
        if (pede && !fone.estado.value.sincronizado && !fone.foraDaqui()) {
            withTimeoutOrNull(PRAZO) { fone.estado.first { it.sincronizado } }
        }
        if (acao != null) fone.age(acao)
        if (perfil == null) return
        val escolhido = fone.preferencias.config.value.perfis.firstOrNull { it.nome == perfil } ?: return
        val motor = ctx.poeEDevolve
        motor.usa(escolhido.takeUnless { motor.emUso.value == perfil }, Quem.Mao)
    }
}
