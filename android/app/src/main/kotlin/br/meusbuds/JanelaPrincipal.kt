package br.meusbuds

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import br.meusbuds.atualiza.Atualizador
import br.meusbuds.atualiza.Procura
import br.meusbuds.permissao.PrimeiroUso
import br.meusbuds.permissao.comecaComOsFones
import br.meusbuds.telas.PaginaPedida
import br.meusbuds.telas.Apresentacao
import br.meusbuds.telas.Casa
import br.meusbuds.telas.CurvaRecebida
import br.meusbuds.tresd.Palcos
import br.meusbuds.visual.Estilo
import br.meusbuds.visual.Idioma

class JanelaPrincipal : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Idioma.le(this)
        PrimeiroUso.le(this)
        Palcos.adianta(this)
        setContent { Estilo { Porta() } }
        if (savedInstanceState == null) {
            CurvaRecebida.abre(intent.dataString)
            PaginaPedida.abre(intent.getStringExtra(PAGINA))
        }
        Atualizador.aoAbrir(this)
        Procura.agenda(this)
        comecaComOsFones()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        CurvaRecebida.abre(intent.dataString)
        PaginaPedida.abre(intent.getStringExtra(PAGINA))
    }

    override fun onStart() {
        super.onStart()
        naTela = true
    }

    override fun onStop() {
        naTela = false
        Palcos.solta()
        super.onStop()
    }

    @Composable
    private fun Porta() {
        val casa = rememberSaveableStateHolder()
        if (PrimeiroUso.aberta != null) Apresentacao() else casa.SaveableStateProvider("casa") { Casa() }
    }

    companion object {
        const val PAGINA = "pagina"
        var naTela = false
            private set
    }
}
