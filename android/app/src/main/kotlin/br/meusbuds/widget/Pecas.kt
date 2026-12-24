package br.meusbuds.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import br.meusbuds.JanelaPrincipal
import br.meusbuds.config.Acao
import br.meusbuds.nucleo.Lado
import br.meusbuds.nucleo.Conexao
import br.meusbuds.nucleo.cabemOsQuatroModos
import br.meusbuds.telas.Pagina
import br.meusbuds.visual.MODOS
import br.meusbuds.visual.nome
import br.meusbuds.visual.porcento
import br.meusbuds.visual.tr

val ACOES_DOS_MODOS = listOf(Acao.Desligado, Acao.Anc, Acao.Ambiente, Acao.Adaptativo)

fun letra(cor: Color, tamanho: Int, forte: Boolean = false, meio: Boolean = false) =
    TextStyle(ColorProvider(cor), tamanho.sp, if (forte) FontWeight.Medium else FontWeight.Normal, textAlign = if (meio) TextAlign.Center else TextAlign.Start)

fun abreApp(ctx: Context, pagina: Pagina? = null): Action {
    if (pagina == null) return actionStartActivity<JanelaPrincipal>()
    return actionStartActivity(
        Intent(ctx, JanelaPrincipal::class.java).putExtra(JanelaPrincipal.PAGINA, pagina.name).setData(Uri.parse("meusbudswidget:pagina/${pagina.name}")),
    )
}

fun toca(ctx: Context, a: Acao) = actionStartService(PedidoDoWidget.acao(ctx, a), isForegroundService = true)

fun tocaPerfil(ctx: Context, nome: String) = actionStartService(PedidoDoWidget.perfil(ctx, nome), isForegroundService = true)

fun Vista.status() = if (r.conexao == Conexao.Chamando) tr("Conectando…") else tr("Desconectado")

fun Vista.nomeDoModo() = MODOS.nome(r.modo)

@Composable
fun Moldura(v: Vista, lados: Dp, pontas: Dp, abre: Action = abreApp(v.ctx), conteudo: @Composable ColumnScope.() -> Unit) = Column(
    GlanceModifier.fillMaxSize().appWidgetBackground().background(v.c.fundo).cornerRadius(android.R.dimen.system_app_widget_background_radius)
        .padding(horizontal = lados, vertical = pontas).clickable(abre),
    Alignment.CenterVertically, Alignment.CenterHorizontally, conteudo,
)

@Composable
fun Ficha(v: Vista, modifier: GlanceModifier, cheio: Boolean, descricao: String, acao: Action?, conteudo: @Composable ColumnScope.() -> Unit) {
    val base = modifier.cornerRadius(12.dp).background(if (cheio) v.c.cor else v.c.toque).semantics { contentDescription = descricao }
    Box(if (acao == null) base else base.clickable(acao), Alignment.Center) {
        Column(GlanceModifier.padding(horizontal = 4.dp), Alignment.CenterVertically, Alignment.CenterHorizontally, conteudo)
    }
}

@Composable
fun Desenho(icone: Int, cor: Color, tamanho: Dp = 22.dp, descricao: String? = null) =
    Image(ImageProvider(icone), descricao, GlanceModifier.size(tamanho), colorFilter = ColorFilter.tint(ColorProvider(cor)))

@Composable
fun BarrasDoModo(v: Vista, modo: Int, cor: Color, tamanho: Dp) =
    Image(ImageProvider(DesenhoDasBarras.faz(modo, cor, tamanho.value, v.ctx.resources.displayMetrics.density)), null, GlanceModifier.size(tamanho))

@Composable
fun Conectar(v: Vista, modifier: GlanceModifier, letras: Int = 14) {
    val chamando = v.r.conexao == Conexao.Chamando
    val texto = if (chamando) tr("Conectando…") else tr("Conectar")
    Ficha(v, modifier, !chamando, texto, if (chamando) null else toca(v.ctx, Acao.Trazer)) {
        Text(texto, style = letra(if (chamando) v.c.apagado else v.c.sobreCor, letras, !chamando, true), maxLines = 1)
    }
}

@Composable
fun Nivel(v: Vista, nome: String, l: Lado, modifier: GlanceModifier, comNome: Boolean, numero: Int) {
    val vivo = v.r.vivo
    val baixa = vivo && l.bateria?.let { it <= v.limite && !l.carregando } == true
    val tons = if (vivo) v.c else v.c.copy(cor = v.c.apagado)
    val dito = listOfNotNull("$nome: ${porcento(l.bateria)}", tr("Carregando").takeIf { l.carregando }, v.status().takeIf { !vivo }).joinToString()
    Row(modifier.semantics { contentDescription = dito }, Alignment.CenterHorizontally, Alignment.CenterVertically) {
        val carga = DesenhoDaCarga.faz(l.bateria, baixa, tons, v.ctx.resources.displayMetrics.density)
        val (largura, altura) = if (comNome) DesenhoDaCarga.LARGURA to DesenhoDaCarga.ALTURA else 11 to 33
        Image(ImageProvider(carga), null, GlanceModifier.width(largura.dp).height(altura.dp))
        Spacer(GlanceModifier.width(if (comNome) 6.dp else 2.dp))
        Column {
            Text(porcento(l.bateria), style = letra(if (!vivo) v.c.apagado else if (baixa) v.c.alerta else v.c.tinta, numero), maxLines = 1)
            if (comNome) Text(if (l.carregando) tr("Carregando") else nome, style = letra(v.c.apagado, 12), maxLines = 1)
        }
    }
}

@Composable
fun Baterias(v: Vista, modifier: GlanceModifier, comNome: Boolean, numero: Int) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    Nivel(v, tr("Esquerdo"), v.r.esquerdo, GlanceModifier.defaultWeight(), comNome, numero)
    Nivel(v, tr("Estojo"), v.r.estojo, GlanceModifier.defaultWeight(), comNome, numero)
    Nivel(v, tr("Direito"), v.r.direito, GlanceModifier.defaultWeight(), comNome, numero)
}

@Composable
fun Modos(v: Vista, comNomes: Boolean) = Row(GlanceModifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
    if (!v.r.vivo) {
        Text(v.status(), GlanceModifier.defaultWeight(), letra(v.c.apagado, 14), 1)
        Conectar(v, GlanceModifier.defaultWeight().height(48.dp))
    } else if (!cabemOsQuatroModos(v.medida)) {
        Alterna(v)
    } else {
        ACOES_DOS_MODOS.forEachIndexed { m, a ->
            if (m > 0) Spacer(GlanceModifier.width(4.dp))
            Modo(v, m, a, comNomes)
        }
    }
}

@Composable
private fun RowScope.Alterna(v: Vista) {
    val aceso = v.r.modo != 0
    val tom = if (aceso) v.c.sobreCor else v.c.tinta
    val dito = "${tr("Modo de ruído")}: ${v.nomeDoModo()}. ${Acao.Ruido.texto}"
    Ficha(v, GlanceModifier.defaultWeight().height(48.dp), aceso, dito, toca(v.ctx, Acao.Ruido)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BarrasDoModo(v, v.r.modo, tom, 24.dp)
            Spacer(GlanceModifier.width(8.dp))
            Text(v.nomeDoModo(), style = letra(tom, 14, aceso), maxLines = 1)
        }
    }
}

@Composable
private fun RowScope.Modo(v: Vista, m: Int, a: Acao, comNome: Boolean) {
    val aceso = v.r.modo == m
    val tom = if (aceso) v.c.sobreCor else v.c.tinta
    val dito = listOfNotNull(MODOS.nome(m), tr("Em uso").takeIf { aceso }).joinToString()
    Ficha(v, GlanceModifier.defaultWeight().height(48.dp), aceso, dito, toca(v.ctx, a)) {
        BarrasDoModo(v, m, tom, if (comNome) 18.dp else 24.dp)
        if (comNome) Text(MODOS.nome(m), style = letra(tom, 11, aceso, true), maxLines = 1)
    }
}
