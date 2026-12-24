package br.meusbuds.widget

import android.content.Context
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.PreviewSizeMode
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import androidx.glance.state.GlanceStateDefinition
import br.meusbuds.fone
import br.meusbuds.nucleo.Medida
import br.meusbuds.nucleo.Retrato
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.nucleo.medidas
import br.meusbuds.visual.Cores
import br.meusbuds.visual.coresDe
import br.meusbuds.widgets
import kotlin.math.roundToInt

class Vista(val ctx: Context, val r: Retrato, val c: Cores, val limite: Int, val medida: Medida)

private fun Medida.emDp() = DpSize(largura.dp, altura.dp)

abstract class WidgetDoFone(tipo: TipoDeWidget, amostra: Medida) : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(medidas(tipo).map { it.emDp() }.toSet())
    override val previewSizeMode: PreviewSizeMode = SizeMode.Responsive(setOf(amostra.emDp()))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val r by context.widgets.retrato.collectAsState()
            Mostra(context, r) { Desenha(it) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val r = context.widgets.exemplo()
        provideContent { Mostra(context, r) { Amostra(it) } }
    }

    suspend fun previa(context: Context, medida: Medida): RemoteViews {
        val r = context.widgets.exemplo()
        val copia = object : GlanceAppWidget() {
            override val sizeMode: SizeMode = SizeMode.Exact
            override val stateDefinition: GlanceStateDefinition<*>? = null
            override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { Mostra(context, r) { Amostra(it) } }
        }
        return copia.compose(context, size = medida.emDp())
    }

    @Composable
    private fun Mostra(ctx: Context, r: Retrato, desenho: @Composable (Vista) -> Unit) {
        val config by ctx.fone.preferencias.config.collectAsState()
        val tamanho = LocalSize.current
        val cores = coresDe(ctx, config.destaque, ctx.widgets.escuro())
        desenho(Vista(ctx, r, cores, config.alertaBateria, Medida(tamanho.width.value.roundToInt(), tamanho.height.value.roundToInt())))
    }

    @Composable
    protected abstract fun Desenha(v: Vista)

    @Composable
    protected open fun Amostra(v: Vista) = Desenha(v)
}
