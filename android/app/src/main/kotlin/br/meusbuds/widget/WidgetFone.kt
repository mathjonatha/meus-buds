package br.meusbuds.widget

import android.content.Context
import android.content.res.Configuration.UI_MODE_NIGHT_MASK
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import br.meusbuds.JanelaPrincipal
import br.meusbuds.config.Acao
import br.meusbuds.config.Tema
import br.meusbuds.fone
import br.meusbuds.fone.Fone
import br.meusbuds.fone.Situacao
import br.meusbuds.nucleo.Lado
import br.meusbuds.servico.ServicoFone
import br.meusbuds.visual.Cores
import br.meusbuds.visual.coresDe
import br.meusbuds.visual.porcento
import br.meusbuds.visual.tr

class WidgetFone : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val config by context.fone.preferencias.config.collectAsState()
            val escuro = when (config.tema) {
                Tema.Escuro -> true
                Tema.Claro -> false
                Tema.Sistema -> context.resources.configuration.uiMode and UI_MODE_NIGHT_MASK == UI_MODE_NIGHT_YES
            }
            Conteudo(context, context.fone, coresDe(context, config.destaque, escuro), config.alertaBateria)
        }
    }
}

class RecebeWidget : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetFone()
}

private fun letra(cor: Color, tamanho: Int, forte: Boolean = false) =
    TextStyle(ColorProvider(cor), tamanho.sp, if (forte) FontWeight.Medium else FontWeight.Normal)

@Composable
private fun Conteudo(ctx: Context, fone: Fone, c: Cores, limite: Int) {
    val e by fone.estado.collectAsState()
    val s by fone.situacao.collectAsState()
    val ligado = s == Situacao.Conectado
    Column(
        GlanceModifier.fillMaxSize().background(c.fundo).cornerRadius(24.dp).padding(16.dp).clickable(actionStartActivity<JanelaPrincipal>()),
        Alignment.CenterVertically,
    ) {
        Row(GlanceModifier.fillMaxWidth()) {
            Nivel(ctx, tr("Esquerdo"), e.esquerdo, c, limite)
            Nivel(ctx, tr("Estojo"), e.estojo, c, limite)
            Nivel(ctx, tr("Direito"), e.direito, c, limite)
        }
        Spacer(GlanceModifier.height(12.dp))
        Row(GlanceModifier.fillMaxWidth()) {
            if (!ligado) return@Row Modo(ctx, tr("Trazer para cá"), Acao.Trazer, true, c)
            Modo(ctx, "ANC", Acao.Anc, e.ajustes.modo == 1, c)
            Spacer(GlanceModifier.width(8.dp))
            Modo(ctx, tr("Ambiente"), Acao.Ambiente, e.ajustes.modo == 2, c)
        }
    }
}

@Composable
private fun RowScope.Nivel(ctx: Context, nome: String, l: Lado, c: Cores, limite: Int) = Row(
    GlanceModifier.defaultWeight().semantics { contentDescription = "$nome: ${porcento(l.bateria)}" }, Alignment.Start, Alignment.CenterVertically,
) {
    val baixa = l.bateria?.let { it <= limite && !l.carregando } == true
    val carga = DesenhoDaCarga.faz(l.bateria, baixa, c, ctx.resources.displayMetrics.density)
    Image(ImageProvider(carga), null, GlanceModifier.width(DesenhoDaCarga.LARGURA.dp).height(DesenhoDaCarga.ALTURA.dp))
    Spacer(GlanceModifier.width(8.dp))
    Column {
        Text(porcento(l.bateria), style = letra(if (baixa) c.alerta else c.tinta, 20))
        Text(if (l.carregando) tr("Carregando") else nome, style = letra(c.apagado, 12), maxLines = 1)
    }
}

@Composable
private fun RowScope.Modo(ctx: Context, texto: String, a: Acao, ligado: Boolean, c: Cores) = Box(
    GlanceModifier.defaultWeight().height(40.dp).cornerRadius(12.dp).background(if (ligado) c.cor else c.toque)
        .clickable(actionStartService(ServicoFone.pedido(ctx, a), isForegroundService = true)),
    Alignment.Center,
) { Text(texto, style = letra(if (ligado) c.sobreCor else c.tinta, 14, ligado)) }
