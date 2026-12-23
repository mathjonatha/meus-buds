package br.meusbuds.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceModifier
import androidx.glance.LocalGlanceId
import androidx.glance.action.Action
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.currentState
import androidx.glance.layout.fillMaxSize
import androidx.glance.text.Text
import br.meusbuds.Atalho
import br.meusbuds.R
import br.meusbuds.config.Acao
import br.meusbuds.fone
import br.meusbuds.nucleo.Conexao
import br.meusbuds.nucleo.Medida
import br.meusbuds.nucleo.NoBotao
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.nucleo.Toque
import br.meusbuds.nucleo.toque
import br.meusbuds.visual.tr

private val ESCOLHA = stringPreferencesKey("escolha")

suspend fun guardaNoBotao(ctx: Context, id: Int, escolha: NoBotao) {
    val qual = GlanceAppWidgetManager(ctx).getGlanceIdBy(id)
    updateAppWidgetState(ctx, qual) { it[ESCOLHA] = escolha.escrito() }
    WidgetBotao().update(ctx, qual)
}

suspend fun renomeiaNosBotoes(ctx: Context, antes: String, depois: String) {
    val central = GlanceAppWidgetManager(ctx)
    AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, RecebeWidgetBotao::class.java)).forEach { id ->
        runCatching {
            val qual = central.getGlanceIdBy(id)
            updateAppWidgetState(ctx, qual) { if (it[ESCOLHA] == NoBotao.DePerfil(antes).escrito()) it[ESCOLHA] = NoBotao.DePerfil(depois).escrito() }
            WidgetBotao().update(ctx, qual)
        }.onFailure { ctx.fone.diario.escreve("um botão não acompanhou o perfil: ${it.message}") }
    }
}

fun escolhaGuardada(p: Preferences) = NoBotao.le(p[ESCOLHA])

fun comoEscolha(n: NoBotao) = preferencesOf(ESCOLHA to n.escrito())

class WidgetBotao : WidgetDoFone(TipoDeWidget.Botao, Medida(40, 40)) {
    @Composable
    override fun Desenha(v: Vista) {
        val escolha = escolhaGuardada(currentState())
        val acao = (escolha as? NoBotao.DeAcao)?.let { e -> Acao.entries.firstOrNull { it.name == e.nome } }
        val perfil = (escolha as? NoBotao.DePerfil)?.nome?.takeIf { it in v.r.perfis }
        Moldura(v, 4.dp, 4.dp) {
            when {
                acao != null -> DaAcao(v, acao)
                perfil != null -> DoPerfil(v, perfil)
                else -> SemEscolha(v)
            }
        }
    }

    @Composable
    override fun Amostra(v: Vista) = Moldura(v, 4.dp, 4.dp) { DaAcao(v, Acao.Anc) }
}

class RecebeWidgetBotao : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetBotao()
}

@Composable
private fun SemEscolha(v: Vista) {
    val id = GlanceAppWidgetManager(v.ctx).getAppWidgetId(LocalGlanceId.current)
    val tela = Intent(v.ctx, EscolheBotao::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).setData(Uri.parse("meusbudswidget:botao/$id"))
    Face(v, tr("Escolher"), false, actionStartActivity(tela)) { Desenho(R.drawable.ic_ajustes, it) }
}

@Composable
private fun DaAcao(v: Vista, a: Acao) {
    val quando = toque(v.r.conexao, a.pedeFones)
    val modo = when (a) {
        Acao.Desligado -> 0
        Acao.Anc -> 1
        Acao.Ambiente -> 2
        Acao.Adaptativo -> 3
        Acao.Ruido -> v.r.modo
        else -> null
    }
    val ligado = quando == Toque.Faz && when (a) {
        Acao.Desligado, Acao.Anc, Acao.Ambiente, Acao.Adaptativo -> v.r.vivo && v.r.modo == modo
        Acao.Conversa -> v.r.conversa
        Acao.Trazer -> v.r.somFora
        else -> false
    }
    val texto = when (quando) {
        Toque.Faz -> a.texto
        Toque.Espera -> tr("Conectando…")
        Toque.Conecta -> tr("Conectar")
    }
    val dito = listOfNotNull(a.texto, texto.takeIf { it != a.texto }, tr("Em uso").takeIf { ligado }).joinToString()
    Face(v, texto, ligado, acaoDoBotao(v, a, quando), dito) { tom ->
        if (modo != null) BarrasDoModo(v, modo, tom, 22.dp) else Desenho(icone(a), tom)
    }
}

private fun acaoDoBotao(v: Vista, a: Acao, quando: Toque): Action? = when {
    quando == Toque.Espera -> null
    quando == Toque.Conecta -> toca(v.ctx, Acao.Trazer)
    a == Acao.Assistente -> actionStartActivity(Intent(v.ctx, Atalho::class.java).setData(Uri.fromParts("meusbudswidget", a.name, null)))
    else -> toca(v.ctx, a)
}

private fun icone(a: Acao) = when (a) {
    Acao.Conversa -> R.drawable.ic_conversa
    Acao.Equalizador -> R.drawable.ic_equalizador
    Acao.Microfone -> R.drawable.ic_microfone
    Acao.Tocar -> R.drawable.ic_tocar
    Acao.Proxima -> R.drawable.ic_proxima
    Acao.Anterior -> R.drawable.ic_anterior
    Acao.Trazer -> R.drawable.ic_troca
    Acao.Assistente -> R.drawable.ic_assistente
    else -> R.drawable.ic_perfil
}

@Composable
private fun DoPerfil(v: Vista, nome: String) {
    val usando = v.r.emUso == nome
    val dito = "${tr("Perfil")}: $nome. ${if (usando) tr("Parar de usar") else tr("Usar agora")}"
    val conectando = v.r.conexao == Conexao.Chamando
    Face(v, nome, usando, if (conectando) null else tocaPerfil(v.ctx, nome), dito) { Desenho(R.drawable.ic_perfil, it) }
}

@Composable
private fun Face(v: Vista, texto: String, ligado: Boolean, acao: Action?, dito: String = texto, desenho: @Composable (Color) -> Unit) {
    val tom = if (ligado) v.c.sobreCor else v.c.tinta
    Ficha(v, GlanceModifier.fillMaxSize(), ligado, dito, acao) {
        desenho(tom)
        Text(texto, style = letra(tom, 10, ligado, true), maxLines = 2)
    }
}
