package br.meusbuds.tresd

import android.content.Context
import android.view.TextureView
import br.meusbuds.JanelaPrincipal
import kotlin.concurrent.thread

object Palcos {
    private var livre: Palco? = null

    fun adianta(ctx: Context) {
        val app = ctx.applicationContext
        thread(name = "palco") {
            Estudio.adianta()
            Modelo.adianta(app)
        }
    }

    fun pega(ctx: Context, tela: TextureView, arranjo: Arranjo, afasta: Double): Palco {
        val p = livre ?: Palco(ctx)
        livre = null
        p.mostra(tela, arranjo, afasta)
        return p
    }

    fun devolve(p: Palco) {
        p.guarda()
        if (livre == null && JanelaPrincipal.naTela) livre = p else p.fecha()
    }

    fun solta() {
        livre?.fecha()
        livre = null
    }
}
