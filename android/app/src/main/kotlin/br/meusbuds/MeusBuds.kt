package br.meusbuds

import android.app.Application
import android.content.Context
import br.meusbuds.fone.Fone

class MeusBuds : Application() {
    val fone by lazy { Fone(this) }
}

val Context.fone get() = (applicationContext as MeusBuds).fone
