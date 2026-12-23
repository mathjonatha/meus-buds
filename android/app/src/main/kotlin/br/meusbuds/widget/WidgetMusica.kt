package br.meusbuds.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import br.meusbuds.R
import br.meusbuds.config.Acao
import br.meusbuds.nucleo.BotaoDeMusica
import br.meusbuds.nucleo.Conexao
import br.meusbuds.nucleo.Medida
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.nucleo.botoesDeMusica
import br.meusbuds.visual.EQ
import br.meusbuds.visual.nome
import br.meusbuds.visual.tr

class WidgetMusica : WidgetDoFone(TipoDeWidget.Musica, Medida(272, 40)) {
    @Composable
    override fun Desenha(v: Vista) = Moldura(v, 6.dp, 4.dp) {
        Row(GlanceModifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
            botoesDeMusica(v.medida, v.r.vivo).forEachIndexed { i, b ->
                if (i > 0) Spacer(GlanceModifier.width(4.dp))
                Tecla(v, b)
            }
        }
    }
}

class RecebeWidgetMusica : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetMusica()
}

@Composable
private fun RowScope.Tecla(v: Vista, b: BotaoDeMusica) {
    val (icone, acao) = when (b) {
        BotaoDeMusica.Anterior -> R.drawable.ic_anterior to Acao.Anterior
        BotaoDeMusica.Tocar -> R.drawable.ic_tocar to Acao.Tocar
        BotaoDeMusica.Proxima -> R.drawable.ic_proxima to Acao.Proxima
        BotaoDeMusica.Trazer -> R.drawable.ic_troca to Acao.Trazer
        BotaoDeMusica.Equalizador -> R.drawable.ic_equalizador to Acao.Equalizador
    }
    val trazer = b == BotaoDeMusica.Trazer
    val chamando = trazer && v.r.conexao == Conexao.Chamando
    val cheio = trazer && v.r.somFora
    val dito = when {
        chamando -> tr("Conectando…")
        trazer && !v.r.vivo -> tr("Conectar")
        trazer -> tr("Trazer para cá")
        b == BotaoDeMusica.Equalizador -> "${acao.texto}: ${EQ.nome(v.r.eq)}"
        else -> acao.texto
    }
    Ficha(v, GlanceModifier.defaultWeight().height(48.dp), cheio, dito, if (chamando) null else toca(v.ctx, acao)) {
        Desenho(icone, if (cheio) v.c.sobreCor else if (chamando) v.c.apagado else v.c.tinta)
    }
}
