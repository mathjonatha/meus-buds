package br.meusbuds

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import br.meusbuds.fone.Fone
import br.meusbuds.servico.PoeEDevolve
import br.meusbuds.visual.Idioma
import br.meusbuds.widget.Widgets

class MeusBuds : Application() {
    val fone by lazy { Fone(this) }
    val poeEDevolve by lazy { PoeEDevolve(this, fone) }
    val widgets by lazy { Widgets(this) }

    override fun onCreate() {
        super.onCreate()
        Idioma.le(this)
        widgets.observa()
    }

    override fun onConfigurationChanged(nova: Configuration) {
        super.onConfigurationChanged(nova)
        Idioma.le(this)
        widgets.confereTema()
    }
}

val Context.fone get() = (applicationContext as MeusBuds).fone
val Context.poeEDevolve get() = (applicationContext as MeusBuds).poeEDevolve
val Context.widgets get() = (applicationContext as MeusBuds).widgets
