package br.meusbuds.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.Text
import br.meusbuds.nucleo.FormatoBateria
import br.meusbuds.nucleo.Medida
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.nucleo.formatoBateria
import br.meusbuds.nucleo.menorCarga
import br.meusbuds.visual.porcento
import br.meusbuds.visual.tr

class WidgetBateria : WidgetDoFone(TipoDeWidget.Bateria, Medida(250, 40)) {
    @Composable
    override fun Desenha(v: Vista) {
        val formato = formatoBateria(v.medida)
        if (formato == FormatoBateria.Menor) return Menor(v)
        val nomes = formato == FormatoBateria.Nomes
        Moldura(v, 8.dp, 4.dp) {
            Baterias(v, GlanceModifier.fillMaxWidth(), nomes, if (nomes) 20 else 14)
            if (!v.r.vivo) Text(v.status(), style = letra(v.c.apagado, 11), maxLines = 1)
        }
    }
}

class RecebeWidgetBateria : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetBateria()
}

@Composable
private fun Menor(v: Vista) = Moldura(v, 4.dp, 4.dp) {
    val valor = menorCarga(v.r.esquerdo, v.r.direito)
    val baixa = v.r.vivo && valor != null && valor <= v.limite
    val tons = if (v.r.vivo) v.c else v.c.copy(cor = v.c.apagado)
    val dito = listOfNotNull("${tr("Bateria")}: ${porcento(valor)}", v.status().takeIf { !v.r.vivo }).joinToString()
    Row(GlanceModifier.semantics { contentDescription = dito }, verticalAlignment = Alignment.CenterVertically) {
        val carga = DesenhoDaCarga.faz(valor, baixa, tons, v.ctx.resources.displayMetrics.density)
        Image(ImageProvider(carga), null, GlanceModifier.width(11.dp).height(32.dp))
        Spacer(GlanceModifier.width(2.dp))
        Text(porcento(valor), style = letra(if (!v.r.vivo) v.c.apagado else if (baixa) v.c.alerta else v.c.tinta, 16), maxLines = 1)
    }
    if (!v.r.vivo) Text(v.status(), style = letra(v.c.apagado, 9, meio = true), maxLines = 1)
}
