package br.meusbuds.telas

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.glance.appwidget.GlanceAppWidgetManager
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Secao
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr
import br.meusbuds.widget.EscolheBotao
import br.meusbuds.widget.frase
import br.meusbuds.widget.nome
import br.meusbuds.widget.receptor
import kotlinx.coroutines.launch

private suspend fun adiciona(ctx: Context, t: TipoDeWidget) {
    val depois = if (t != TipoDeWidget.Botao) null else
        PendingIntent.getActivity(ctx, 0, Intent(ctx, EscolheBotao::class.java), PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    runCatching { GlanceAppWidgetManager(ctx).requestPinGlanceAppWidget(t.receptor, successCallback = depois) }
}

@Composable
fun SecaoDosWidgets() {
    val ctx = LocalContext.current
    val escopo = rememberCoroutineScope()
    val aceita = remember { AppWidgetManager.getInstance(ctx).isRequestPinAppWidgetSupported }
    Secao(tr("Widgets")) {
        Text(tr("Também dá para adicionar pela tela inicial: toque e segure um espaço vazio e abra Widgets"), color = LocalCores.current.apagado, style = Letra.nota)
        TipoDeWidget.entries.forEach { t ->
            Linha(t.nome, t.frase) {
                if (aceita) Botao(tr("Adicionar")) { escopo.launch { adiciona(ctx, t) } }
            }
        }
    }
}
