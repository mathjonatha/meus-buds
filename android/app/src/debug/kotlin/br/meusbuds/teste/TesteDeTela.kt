package br.meusbuds.teste

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.meusbuds.config.CorDoFone
import br.meusbuds.config.Destaque
import br.meusbuds.config.Tema
import br.meusbuds.fone
import br.meusbuds.fone.Demonstracao
import br.meusbuds.nucleo.Campos
import br.meusbuds.popup.Cartao
import br.meusbuds.popup.JanelaCartao

class TesteDeTela : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val fone = ctx.fone
        i.getStringExtra("demonstracao")?.let { fone.demonstra(it == "sim") }
        i.getStringExtra("cena")?.let { n -> Demonstracao.Cena.entries.firstOrNull { it.name == n }?.let(fone::encena) }
        i.getStringExtra("cartao")?.let { n -> Cartao.entries.firstOrNull { it.name == n }?.let { JanelaCartao.mostra(ctx, it) } }
        i.getStringExtra("discreta")?.let { Demonstracao.discreta = it == "sim" }
        i.getStringExtra("tema")?.let { v -> fone.preferencias.muda { copy(tema = Tema.valueOf(v)) } }
        i.getStringExtra("destaque")?.let { v -> fone.preferencias.muda { copy(destaque = Destaque.valueOf(v)) } }
        i.getStringExtra("fone")?.let { v -> fone.preferencias.muda { copy(corDoFone = CorDoFone.valueOf(v)) } }
        if (i.hasExtra("widget")) fotografaWidget(ctx)
        if (i.hasExtra("modo")) fone.ajusta(Campos.modo, i.getIntExtra("modo", 0))
    }
}
