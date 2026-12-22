package br.meusbuds

import android.app.Activity
import android.os.Bundle
import br.meusbuds.config.Acao
import br.meusbuds.servico.ServicoFone

class Atalho : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val nome = intent.data?.schemeSpecificPart
        ServicoFone.liga(this, Acao.entries.firstOrNull { it.name == nome })
        finish()
    }
}
