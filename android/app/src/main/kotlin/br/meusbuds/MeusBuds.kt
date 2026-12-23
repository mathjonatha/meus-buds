package br.meusbuds

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import br.meusbuds.fone.Fone
import br.meusbuds.visual.Idioma

class MeusBuds : Application() {
    val fone by lazy { Fone(this) }

    override fun onCreate() {
        super.onCreate()
        Idioma.le(this)
    }

    override fun onConfigurationChanged(nova: Configuration) {
        super.onConfigurationChanged(nova)
        Idioma.le(this)
    }
}

val Context.fone get() = (applicationContext as MeusBuds).fone
