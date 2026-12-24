package br.meusbuds.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import br.meusbuds.config.Acao
import br.meusbuds.fone
import br.meusbuds.nucleo.NoBotao
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Rolavel
import br.meusbuds.pecas.Secao
import br.meusbuds.visual.Estilo
import br.meusbuds.visual.Idioma
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr
import kotlinx.coroutines.launch

class EscolheBotao : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Idioma.le(this)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val resposta = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(Activity.RESULT_CANCELED, resposta)
        val dono = AppWidgetManager.getInstance(this).getAppWidgetInfo(id)?.provider
        if (dono != ComponentName(this, RecebeWidgetBotao::class.java)) return finish()
        setContent {
            Estilo {
                var atual by remember { mutableStateOf<NoBotao?>(null) }
                LaunchedEffect(Unit) {
                    val qual = GlanceAppWidgetManager(this@EscolheBotao).getGlanceIdBy(id)
                    atual = escolhaGuardada(getAppWidgetState(this@EscolheBotao, PreferencesGlanceStateDefinition, qual))
                }
                Escolhas(fone.preferencias.config.value.perfis.map { it.nome }, atual) { escolha ->
                    lifecycleScope.launch {
                        guardaNoBotao(this@EscolheBotao, id, escolha)
                        setResult(Activity.RESULT_OK, resposta)
                        finish()
                        if (intent.getBooleanExtra(DO_APP, false)) vaiParaATelaInicial()
                    }
                }
            }
        }
    }

    companion object {
        private const val DO_APP = "do_app"

        fun doApp(ctx: Context, id: Int): Intent =
            Intent(ctx, EscolheBotao::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).putExtra(DO_APP, true)
    }
}

@Composable
private fun Escolhas(perfis: List<String>, atual: NoBotao?, escolhe: (NoBotao) -> Unit) = Box(Modifier.fillMaxSize().background(LocalCores.current.fundo)) {
    Rolavel {
        Box(Modifier.statusBarsPadding(), Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 640.dp).padding(horizontal = 20.dp)) {
                Text(tr("O que o botão faz"), Modifier.padding(top = 24.dp), style = Letra.titulo)
                if (perfis.isNotEmpty()) Secao(tr("Perfis de configurações")) {
                    perfis.forEach { Opcao(it, NoBotao.DePerfil(it), atual, escolhe) }
                }
                Secao(tr("Ação")) {
                    (Acao.entries - Acao.Nada).forEach { Opcao(it.texto, NoBotao.DeAcao(it.name), atual, escolhe) }
                }
                Spacer(Modifier.height(32.dp))
            }
        }
    }
}

@Composable
private fun Opcao(texto: String, escolha: NoBotao, atual: NoBotao?, escolhe: (NoBotao) -> Unit) {
    val c = LocalCores.current
    CompositionLocalProvider(LocalContentColor provides if (escolha == atual) c.cor else c.tinta) {
        Linha(texto, modifier = Modifier.selectable(escolha == atual, role = Role.RadioButton) { escolhe(escolha) }) {}
    }
}
