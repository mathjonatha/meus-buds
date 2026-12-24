package br.meusbuds.widget

import android.content.res.ColorStateList
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceModifier
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.layout.Alignment
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.text.Text
import br.meusbuds.R
import br.meusbuds.config.Acao
import br.meusbuds.config.CorDoFone
import br.meusbuds.fone
import br.meusbuds.nucleo.FormatoCompleto
import br.meusbuds.nucleo.Medida
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.nucleo.cabemNomesDosFones
import br.meusbuds.nucleo.cabemNomesDosModos
import br.meusbuds.nucleo.formatoCompleto
import br.meusbuds.nucleo.medidas
import br.meusbuds.telas.Pagina
import br.meusbuds.tresd.corReal
import br.meusbuds.visual.EQ
import br.meusbuds.visual.nome
import br.meusbuds.visual.tr

private const val COM_RESPIRO = 130

class WidgetFone : WidgetDoFone(TipoDeWidget.Completo, Medida(250, 110)) {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        (medidas(TipoDeWidget.Completo) + listOf(Medida(250, COM_RESPIRO), Medida(300, COM_RESPIRO))).map { DpSize(it.largura.dp, it.altura.dp) }.toSet(),
    )

    @Composable
    override fun Desenha(v: Vista) = when (formatoCompleto(v.medida)) {
        FormatoCompleto.Baterias -> SoBaterias(v)
        FormatoCompleto.Modos -> ComModos(v)
        FormatoCompleto.Inteiro -> Inteiro(v)
    }
}

class RecebeWidget : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetFone()
}

@Composable
private fun SoBaterias(v: Vista) = Moldura(v, 8.dp, 4.dp) {
    val nomes = cabemNomesDosFones(v.medida)
    Baterias(v, GlanceModifier.fillMaxWidth(), nomes, if (nomes) 20 else 15)
    if (!v.r.vivo) Text(v.status(), style = letra(v.c.apagado, 11), maxLines = 1)
}

@Composable
private fun ComModos(v: Vista) = Moldura(v, 12.dp, 8.dp) {
    val nomes = cabemNomesDosFones(v.medida)
    Baterias(v, GlanceModifier.fillMaxWidth(), nomes, if (nomes) 20 else 15)
    Spacer(GlanceModifier.height(if (v.medida.altura >= COM_RESPIRO) 10.dp else 4.dp))
    Modos(v, cabemNomesDosModos(v.medida))
}

@Composable
private fun Inteiro(v: Vista) = Moldura(v, 12.dp, 8.dp) {
    val largo = cabemNomesDosModos(v.medida)
    val (l, a) = if (largo) 98 to 82 else 72 to 62
    Row(GlanceModifier.fillMaxWidth().height(82.dp), verticalAlignment = Alignment.CenterVertically) {
        AndroidRemoteViews(fonesComOndas(v), GlanceModifier.width(l.dp).height(a.dp))
        Spacer(GlanceModifier.width(6.dp))
        Baterias(v, GlanceModifier.defaultWeight(), false, if (largo) 16 else 14)
    }
    Spacer(GlanceModifier.height(6.dp))
    Modos(v, largo)
    Spacer(GlanceModifier.height(6.dp))
    Row(GlanceModifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
        PerfilEmUso(v)
        if (v.r.vivo) {
            Spacer(GlanceModifier.width(4.dp))
            Equalizador(v)
            Spacer(GlanceModifier.width(4.dp))
            Trazer(v, largo)
        }
    }
}

@Composable
private fun RowScope.PerfilEmUso(v: Vista) {
    val usando = v.r.emUso
    val nome = usando ?: tr("Perfis")
    val dito = listOfNotNull(tr("Perfil").takeIf { usando != null }, nome, tr("Próximo perfil")).joinToString()
    val acao = if (v.r.perfis.isEmpty()) abreApp(v.ctx, Pagina.Perfis) else toca(v.ctx, Acao.ProximoPerfil)
    Ficha(v, GlanceModifier.defaultWeight().height(48.dp), usando != null, dito, acao) {
        Desenho(R.drawable.ic_perfil, if (usando != null) v.c.sobreCor else v.c.tinta, 16.dp)
        Text(nome, style = letra(if (usando != null) v.c.sobreCor else v.c.tinta, 11, usando != null, true), maxLines = 1)
    }
}

@Composable
private fun RowScope.Equalizador(v: Vista) {
    val nome = EQ.nome(v.r.eq)
    Ficha(v, GlanceModifier.defaultWeight().height(48.dp), false, "${tr("Próximo equalizador")}: $nome", toca(v.ctx, Acao.Equalizador)) {
        Desenho(R.drawable.ic_equalizador, v.c.tinta, 16.dp)
        Text(nome, style = letra(v.c.tinta, 11, meio = true), maxLines = 1)
    }
}

@Composable
private fun RowScope.Trazer(v: Vista, comNome: Boolean) {
    val tom = if (v.r.somFora) v.c.sobreCor else v.c.tinta
    val base = if (comNome) GlanceModifier.defaultWeight() else GlanceModifier.width(48.dp)
    Ficha(v, base.height(48.dp), v.r.somFora, tr("Trazer para cá"), toca(v.ctx, Acao.Trazer)) {
        Desenho(R.drawable.ic_troca, tom, if (comNome) 16.dp else 22.dp)
        if (comNome) Text(tr("Trazer para cá"), style = letra(tom, 11, v.r.somFora, true), maxLines = 1)
    }
}

private val ONDAS = listOf(R.id.ondas_0, R.id.ondas_1, R.id.ondas_2, R.id.ondas_3)
private val DESENHOS_DAS_ONDAS = listOf(R.drawable.ondas_0, R.drawable.ondas_1, R.drawable.ondas_2, R.drawable.ondas_3)

private fun fonesComOndas(v: Vista) = RemoteViews(v.ctx.packageName, R.layout.widget_fones).apply {
    val parado = Settings.Global.getFloat(v.ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    val modo = if (v.r.vivo) v.r.modo else 0
    val tom = ColorStateList.valueOf((if (modo == 0) v.c.apagado else v.c.cor).toArgb())
    ONDAS.forEachIndexed { m, id ->
        mostra(id, !parado && m == modo)
        setColorStateList(id, "setIndeterminateTintList", tom)
    }
    mostra(R.id.ondas_paradas, parado)
    if (parado) {
        setImageViewResource(R.id.ondas_paradas, DESENHOS_DAS_ONDAS[modo])
        setColorStateList(R.id.ondas_paradas, "setImageTintList", tom)
    }
    val cor = corReal(v.ctx.fone.preferencias.config.value.corDoFone, v.r.cor)
    val guardados = v.r.vivo && v.r.esquerdo.lugar.noEstojo && v.r.direito.lugar.noEstojo
    mostra(R.id.fone_preto, !parado && !guardados && cor == CorDoFone.Preto)
    mostra(R.id.fone_branco, !parado && !guardados && cor == CorDoFone.Branco)
    mostra(R.id.fone_pessego, !parado && !guardados && cor == CorDoFone.Pessego)
    mostra(R.id.parado, parado || guardados)
    setImageViewResource(
        R.id.parado,
        when (cor) {
            CorDoFone.Branco -> if (guardados) R.drawable.estojo_branco else R.drawable.volta_branco_00
            CorDoFone.Pessego -> if (guardados) R.drawable.estojo_pessego else R.drawable.volta_pessego_00
            else -> if (guardados) R.drawable.estojo_preto else R.drawable.volta_preto_00
        },
    )
}

private fun RemoteViews.mostra(id: Int, sim: Boolean) = setViewVisibility(id, if (sim) View.VISIBLE else View.GONE)
