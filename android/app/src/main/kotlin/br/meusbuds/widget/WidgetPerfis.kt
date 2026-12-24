package br.meusbuds.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.Text
import br.meusbuds.config.Acao
import br.meusbuds.nucleo.FormatoPerfis
import br.meusbuds.nucleo.Medida
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.nucleo.formatoPerfis
import br.meusbuds.telas.Pagina
import br.meusbuds.visual.tr

class WidgetPerfis : WidgetDoFone(TipoDeWidget.Perfis, Medida(180, 110)) {
    @Composable
    override fun Desenha(v: Vista) = if (formatoPerfis(v.medida) == FormatoPerfis.Lista) Lista(v) else Proximo(v)

    @Composable
    override fun Amostra(v: Vista) = Moldura(v, 8.dp, 8.dp) { Column(GlanceModifier.fillMaxSize()) { v.r.perfis.take(2).forEach { Item(v, it) } } }
}

class RecebeWidgetPerfis : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetPerfis()
}

@Composable
private fun Lista(v: Vista) = Moldura(v, 8.dp, 8.dp, abreApp(v.ctx, Pagina.Perfis)) {
    if (v.r.perfis.isEmpty()) {
        Text(tr("Nenhum perfil. Crie um para mudar vários ajustes de uma vez."), style = letra(v.c.apagado, 13, meio = true))
    } else {
        LazyColumn(GlanceModifier.fillMaxSize()) {
            items(v.r.perfis) { nome -> Item(v, nome) }
        }
    }
}

@Composable
private fun Item(v: Vista, nome: String) = Box(GlanceModifier.fillMaxWidth().padding(bottom = 4.dp)) {
    val usando = nome == v.r.emUso
    val dito = "$nome. ${if (usando) tr("Em uso") + ". " + tr("Parar de usar") else tr("Usar agora")}"
    Ficha(v, GlanceModifier.fillMaxWidth().height(48.dp), usando, dito, tocaPerfil(v.ctx, nome)) {
        Text(nome, style = letra(if (usando) v.c.sobreCor else v.c.tinta, 14, usando, true), maxLines = 1)
    }
}

@Composable
private fun Proximo(v: Vista) = Moldura(v, 4.dp, 4.dp, abreApp(v.ctx, Pagina.Perfis)) {
    val vazio = v.r.perfis.isEmpty()
    val usando = v.r.emUso
    val nome = if (vazio) tr("Perfis") else usando ?: tr("Nenhum")
    val dito = if (vazio) tr("Perfis de configurações") else "${tr("Perfil")}: $nome. ${tr("Próximo perfil")}"
    val acao = if (vazio) abreApp(v.ctx, Pagina.Perfis) else toca(v.ctx, Acao.ProximoPerfil)
    val tom = if (usando != null) v.c.sobreCor else v.c.tinta
    Ficha(v, GlanceModifier.fillMaxSize(), usando != null, dito, acao) {
        Text(nome, style = letra(tom, 13, usando != null, true), maxLines = 2)
        if (!vazio && v.medida.largura >= 110) Text(tr("Próximo perfil"), style = letra(if (usando != null) tom else v.c.apagado, 10, meio = true), maxLines = 1)
    }
}
