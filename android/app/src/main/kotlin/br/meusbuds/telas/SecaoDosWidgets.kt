package br.meusbuds.telas

import android.appwidget.AppWidgetManager
import android.content.Context
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.LocalNaLinha
import br.meusbuds.visual.Forma
import br.meusbuds.visual.Idioma
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr
import br.meusbuds.widget.EscolheBotao
import br.meusbuds.widget.desenho
import br.meusbuds.widget.frase
import br.meusbuds.widget.naTelaInicial
import br.meusbuds.widget.nome
import br.meusbuds.widget.receptor
import br.meusbuds.widget.vaiParaATelaInicial
import br.meusbuds.widget.vitrine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

private const val PRAZO = 6_000L

private suspend fun Context.poe(t: TipoDeWidget, noApp: Lifecycle): Int? {
    val antes = naTelaInicial(t)
    fun novo() = (naTelaInicial(t) - antes).firstOrNull()
    val pediu = runCatching { GlanceAppWidgetManager(this).requestPinGlanceAppWidget(t.receptor) }.getOrDefault(false)
    if (!pediu) return null
    delay(500)
    noApp.withResumed { }
    return withTimeoutOrNull(PRAZO) {
        while (novo() == null) delay(150)
        novo()
    }
}

@Composable
fun resumoDosWidgets(): String {
    val n = TipoDeWidget.entries.sumOf { LocalContext.current.naTelaInicial(it).size }
    return if (n == 0) tr("Nenhum na tela inicial") else tr("Na tela inicial: {0}", n)
}

@Composable
fun GaleriaDosWidgets() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val noApp = LocalLifecycleOwner.current.lifecycle
    val escopo = rememberCoroutineScope()
    val aceita = remember { AppWidgetManager.getInstance(ctx).isRequestPinAppWidgetSupported }
    fun conta() = TipoDeWidget.entries.associateWith { ctx.naTelaInicial(it).size }
    var postos by remember { mutableStateOf(conta()) }
    var pondo by remember { mutableStateOf<TipoDeWidget?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { postos = conta() }
    fun adiciona(t: TipoDeWidget) {
        if (pondo != null) return
        pondo = t
        escopo.launch {
            val id = ctx.poe(t, noApp)
            postos = conta()
            pondo = null
            if (id == null) return@launch fone.avisa(tr("O widget não foi adicionado"))
            if (t == TipoDeWidget.Botao) return@launch ctx.startActivity(EscolheBotao.doApp(ctx, id))
            Toast.makeText(ctx, tr("{0} está na tela inicial", t.nome), Toast.LENGTH_SHORT).show()
            ctx.vaiParaATelaInicial()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TipoDeWidget.entries.forEach { t ->
            Vitrine(t, postos.getValue(t), pondo == t, aceita && (pondo == null || pondo == t)) { adiciona(t) }
        }
    }
    Text(
        tr("Também dá para adicionar pela tela inicial: toque e segure um espaço vazio e abra Widgets"),
        Modifier.padding(top = 16.dp), LocalCores.current.apagado, style = Letra.nota,
    )
}

@Composable
private fun Vitrine(t: TipoDeWidget, postos: Int, pondo: Boolean, pode: Boolean, adiciona: () -> Unit) {
    val c = LocalCores.current
    Column(Modifier.fillMaxWidth().clip(Forma.g).background(c.alto).padding(16.dp).animateContentSize(), Arrangement.spacedBy(14.dp)) {
        Box(Modifier.fillMaxWidth().heightIn(min = 72.dp), Alignment.Center) { Previa(t) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t.nome)
                Text(t.frase, color = c.apagado, style = Letra.nota)
                if (postos > 0) Text(tr("Na tela inicial: {0}", postos), color = c.cor, style = Letra.nota)
            }
            CompositionLocalProvider(LocalNaLinha provides true) {
                Botao(if (pondo) tr("Adicionando…") else if (postos > 0) tr("Adicionar outro") else tr("Adicionar"), ativo = pode && !pondo, faz = adiciona)
            }
        }
    }
}

@Composable
private fun Previa(t: TipoDeWidget) {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val config = preferencias()
    val escuro = LocalCores.current.escuro
    val m = t.vitrine
    val desenho by produceState<RemoteViews?>(null, config.destaque, escuro, Idioma.atual, config.perfis) {
        value = runCatching { withContext(Dispatchers.Default) { withTimeout(PRAZO) { t.desenho().previa(ctx, m) } } }.onFailure { fone.diario.escreve("a prévia de ${t.name} não saiu: $it") }.getOrNull()
    }
    Box(Modifier.widthIn(max = m.largura.dp).fillMaxWidth().height(m.altura.dp).clearAndSetSemantics { }) {
        AndroidView({ FrameLayout(it) }, Modifier.matchParentSize()) { quadro ->
            if (quadro.tag === desenho) return@AndroidView
            quadro.tag = desenho
            quadro.removeAllViews()
            desenho?.let { quadro.addView(it.apply(quadro.context, quadro)) }
        }
        Box(Modifier.matchParentSize().pointerInput(Unit) {
            awaitPointerEventScope { while (true) awaitPointerEvent(PointerEventPass.Main) }
        })
    }
}
