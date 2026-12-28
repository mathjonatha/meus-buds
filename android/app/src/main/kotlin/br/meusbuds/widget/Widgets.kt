package br.meusbuds.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.res.Configuration.UI_MODE_NIGHT_MASK
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.os.Build
import android.util.AtomicFile
import androidx.compose.runtime.snapshotFlow
import androidx.glance.appwidget.GlanceAppWidgetManager
import br.meusbuds.R
import br.meusbuds.config.Tema
import br.meusbuds.fone
import br.meusbuds.fone.Demonstracao
import br.meusbuds.fone.Situacao
import br.meusbuds.nucleo.Conexao
import br.meusbuds.nucleo.Leitura
import br.meusbuds.nucleo.Retrato
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.nucleo.mudaram
import br.meusbuds.poeEDevolve
import br.meusbuds.visual.Idioma
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import java.io.File

private const val ASSENTA = 1_500L
private const val JUNTA = 120L

class Widgets(private val ctx: Context) {
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val fone = ctx.fone
    private val arquivo = AtomicFile(File(ctx.filesDir, "ultima_leitura.json"))
    private var leitura = runCatching { Leitura.le(arquivo.readFully().decodeToString()) }.getOrDefault(Leitura())
    private val noite = MutableStateFlow(noiteNoSistema())
    private val _retrato = MutableStateFlow(monta())
    val retrato = _retrato.asStateFlow()
    private var previasPedidas = ""

    fun observa() {
        escopo.launch {
            merge(
                fone.estado, fone.situacao, fone.demonstrando, fone.preferencias.config, ctx.poeEDevolve.emUso, noite, snapshotFlow { Idioma.atual },
            ).collect {
                anota()
                _retrato.value = monta()
            }
        }
        escopo.launch {
            var antes: Retrato? = null
            retrato.collectLatest { r ->
                delay(if (antes == null) ASSENTA else JUNTA)
                mudaram(antes, r).forEach { atualiza(it) }
                antes = r
                escopo.launch { publicaPrevias(r.aparencia) }
            }
        }
    }

    fun confereTema() {
        noite.value = noiteNoSistema()
    }

    fun exemplo(): Retrato {
        val perfis = fone.preferencias.config.value.perfis.map { it.nome }
            .ifEmpty { listOf(ctx.getString(R.string.widget_exemplo_um), ctx.getString(R.string.widget_exemplo_dois)) }
        return Retrato.de(Conexao.Viva, Demonstracao.estado, Leitura(), perfis, perfis.first(), aparencia())
    }

    fun escuro() = when (fone.preferencias.config.value.tema) {
        Tema.Escuro -> true
        Tema.Claro -> false
        Tema.Sistema -> noite.value
    }

    private fun noiteNoSistema() = ctx.resources.configuration.uiMode and UI_MODE_NIGHT_MASK == UI_MODE_NIGHT_YES

    private fun aparencia(): String {
        val c = fone.preferencias.config.value
        return "${escuro()} ${c.tema} ${c.destaque} ${c.corDoFone} ${c.alertaBateria} ${Idioma.atual.id}"
    }

    private fun conexao() = when (fone.situacao.value) {
        Situacao.Conectado -> if (fone.estado.value.sincronizado) Conexao.Viva else Conexao.Chamando
        Situacao.Chamando, Situacao.Conectando -> Conexao.Chamando
        Situacao.Desconectado, Situacao.Ocupado -> Conexao.Nenhuma
    }

    private fun monta() = Retrato.de(
        conexao(), fone.estado.value, leitura, fone.preferencias.config.value.perfis.map { it.nome }, ctx.poeEDevolve.emUso.value, aparencia(),
    )

    private fun anota() {
        if (fone.demonstrando.value || conexao() != Conexao.Viva) return
        val nova = leitura.com(fone.estado.value, System.currentTimeMillis())
        if (fone.demonstrando.value || nova == leitura) return
        leitura = nova
        runCatching {
            val saida = arquivo.startWrite()
            runCatching { saida.write(nova.escrita().encodeToByteArray()) }
                .onSuccess { arquivo.finishWrite(saida) }.onFailure { arquivo.failWrite(saida) }
        }.onFailure { fone.diario.escreve("a última leitura não foi guardada: ${it.message}") }
    }

    private suspend fun atualiza(t: TipoDeWidget) {
        val naTela = AppWidgetManager.getInstance(ctx).getAppWidgetIds(ComponentName(ctx, t.receptor))
        if (naTela.isEmpty()) return
        val widget = t.desenho()
        val central = GlanceAppWidgetManager(ctx)
        naTela.forEach { id ->
            runCatching { widget.update(ctx, central.getGlanceIdBy(id)) }
                .onFailure {
                    currentCoroutineContext().ensureActive()
                    fone.diario.escreve("um widget não atualizou: ${it.message}")
                }
        }
    }

    private suspend fun publicaPrevias(aparencia: String) {
        if (Build.VERSION.SDK_INT < 35) return
        val chave = "${ctx.packageManager.getPackageInfo(ctx.packageName, 0).longVersionCode} $aparencia"
        if (chave == previasPedidas) return
        previasPedidas = chave
        val feitas = ctx.getSharedPreferences("widgets", Context.MODE_PRIVATE)
        val central = GlanceAppWidgetManager(ctx)
        TipoDeWidget.entries.filter { feitas.getString(it.name, null) != chave }.forEach { t ->
            val foi = runCatching { central.setWidgetPreviews(t.receptor.kotlin) == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS }
                .onFailure { fone.diario.escreve("a prévia de um widget não foi publicada: ${it.message}") }
                .getOrDefault(false)
            if (foi) feitas.edit().putString(t.name, chave).apply()
        }
    }
}
