package br.meusbuds.teste

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.meusbuds.config.CorDoFone
import br.meusbuds.config.Destaque
import br.meusbuds.config.Tema
import br.meusbuds.fone
import br.meusbuds.fone.Demonstracao
import br.meusbuds.lugar.LugaresSalvos
import br.meusbuds.lugar.VigiaDoLugar
import br.meusbuds.nucleo.Campos
import br.meusbuds.nucleo.Onde
import br.meusbuds.popup.Cartao
import br.meusbuds.popup.JanelaCartao
import br.meusbuds.popup.JanelaLetreiro
import br.meusbuds.permissao.PrimeiroUso
import kotlinx.coroutines.flow.MutableStateFlow

class TesteDeTela : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val fone = ctx.fone
        i.getStringExtra("passo")?.let { PrimeiroUso.amostra(ctx, it) }
        i.getStringExtra("demonstracao")?.let { fone.demonstra(it == "sim") }
        i.getStringExtra("cena")?.let { n -> Demonstracao.Cena.entries.firstOrNull { it.name == n }?.let(fone::encena) }
        i.getStringExtra("cartao")?.let { n -> Cartao.entries.firstOrNull { it.name == n }?.let { JanelaCartao.mostra(ctx, it) } }
        i.getStringExtra("letreiro")?.toIntOrNull()?.let { m ->
            val a = fone.estado.value.ajustes
            JanelaLetreiro.mostra(ctx, a.modo, a.copy(modo = m))
        }
        i.getStringExtra("discreta")?.let { Demonstracao.discreta = it == "sim" }
        i.getStringExtra("tema")?.let { v -> fone.preferencias.muda { copy(tema = Tema.valueOf(v)) } }
        i.getStringExtra("destaque")?.let { v -> fone.preferencias.muda { copy(destaque = Destaque.valueOf(v)) } }
        i.getStringExtra("fone")?.let { v -> fone.preferencias.muda { copy(corDoFone = CorDoFone.valueOf(v)) } }
        if (i.hasExtra("widget")) fotografaWidget(ctx, i)
        if (i.hasExtra("modo")) fone.ajusta(Campos.modo, i.getIntExtra("modo", 0))
        i.getStringExtra("onde")?.let(::finge)
    }

    @Suppress("UNCHECKED_CAST")
    private fun finge(nome: String) {
        val onde = when (nome) {
            "fora" -> Onde.Fora
            "naosei" -> Onde.NaoSei
            else -> Onde.Em(LugaresSalvos.atual.value.firstOrNull { it.nome.equals(nome, true) }?.id ?: return)
        }
        val campo = VigiaDoLugar.javaClass.getDeclaredField("_onde").apply { isAccessible = true }
        (campo.get(null) as MutableStateFlow<Onde>).value = onde
    }
}
