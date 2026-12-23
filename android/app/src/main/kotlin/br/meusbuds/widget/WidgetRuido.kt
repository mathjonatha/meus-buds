package br.meusbuds.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.text.Text
import br.meusbuds.config.Acao
import br.meusbuds.nucleo.Conexao
import br.meusbuds.nucleo.FormatoRuido
import br.meusbuds.nucleo.Medida
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.nucleo.cabemNomesDosModos
import br.meusbuds.nucleo.formatoRuido
import br.meusbuds.visual.tr

class WidgetRuido : WidgetDoFone(TipoDeWidget.Ruido, Medida(110, 40)) {
    @Composable
    override fun Desenha(v: Vista) {
        val formato = formatoRuido(v.medida)
        if (formato == FormatoRuido.Quatro) return Moldura(v, 8.dp, 4.dp) { Modos(v, cabemNomesDosModos(v.medida)) }
        Um(v, formato == FormatoRuido.IconeENome)
    }
}

class RecebeWidgetRuido : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetRuido()
}

@Composable
private fun Um(v: Vista, aoLado: Boolean) = Moldura(v, 4.dp, 4.dp) {
    val vivo = v.r.vivo
    val chamando = v.r.conexao == Conexao.Chamando
    val texto = if (vivo) v.nomeDoModo() else if (chamando) tr("Conectando…") else tr("Conectar")
    val tom = if (vivo && v.r.modo != 0) v.c.cor else v.c.apagado
    val dito = if (vivo) "${tr("Modo de ruído")}: $texto. ${Acao.Ruido.texto}" else "$texto. ${v.status()}"
    val acao = if (vivo) toca(v.ctx, Acao.Ruido) else if (chamando) null else toca(v.ctx, Acao.Trazer)
    Ficha(v, GlanceModifier.fillMaxSize(), false, dito, acao) {
        if (aoLado) Row(verticalAlignment = Alignment.CenterVertically) {
            BarrasDoModo(v, v.r.modo, tom, 26.dp)
            Spacer(GlanceModifier.width(8.dp))
            Text(texto, style = letra(v.c.tinta, 14), maxLines = 1)
        } else {
            BarrasDoModo(v, v.r.modo, tom, 26.dp)
            if (v.medida.altura >= 40) {
                Spacer(GlanceModifier.height(2.dp))
                Text(texto, style = letra(v.c.tinta, 10, meio = true), maxLines = 1)
            }
        }
    }
}
