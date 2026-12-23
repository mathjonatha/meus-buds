package br.meusbuds.atualiza

import android.content.Context
import android.content.pm.ApplicationInfo
import br.meusbuds.JanelaPrincipal
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import br.meusbuds.nucleo.serve
import br.meusbuds.servico.Notificacao
import br.meusbuds.visual.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext

sealed interface Atualizacao {
    data object Parada : Atualizacao
    data object Procurando : Atualizacao
    data object EmDia : Atualizacao
    data class Baixando(val porcento: Int) : Atualizacao
    data class Pronta(val versao: String) : Atualizacao
    data class NoGithub(val versao: String?) : Atualizacao
    data class Falhou(val motivo: String) : Atualizacao
}

val Context.versaoDoApp get() = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()

object Atualizador {
    private const val AVISO = 5
    private const val UM_DIA = 24 * 60 * 60_000L
    private const val EM_DIA_POR = 6_000L

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val vez = Mutex()
    private val _situacao = MutableStateFlow<Atualizacao>(Atualizacao.Parada)
    val situacao = _situacao.asStateFlow()

    private fun Context.memoria() = getSharedPreferences("atualizacao", Context.MODE_PRIVATE)
    private val Context.deTestes get() = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    fun aoAbrir(ctx: Context) {
        confereTroca(ctx)
        escopo.launch {
            val guardada = withContext(Dispatchers.IO) { Baixa(ctx).guardada() }
            if (guardada != null && _situacao.value == Atualizacao.Parada) _situacao.value = Atualizacao.Pronta(guardada.versionName.orEmpty())
            if (System.currentTimeMillis() - ctx.memoria().getLong("busca", 0) > UM_DIA && Procura.redeLivre(ctx)) procura(ctx, naMao = false)
        }
    }

    fun verifica(ctx: Context) = escopo.launch { procura(ctx, naMao = true) }

    suspend fun procura(ctx: Context, naMao: Boolean) {
        if (!naMao && (ctx.deTestes || !ctx.fone.preferencias.config.value.atualizarSozinho)) return
        if (!vez.tryLock()) return
        try {
            busca(ctx.applicationContext, naMao)
        } finally {
            vez.unlock()
        }
    }

    private suspend fun busca(ctx: Context, naMao: Boolean) {
        val diario = ctx.fone.diario
        val baixa = Baixa(ctx)
        val antes = _situacao.value
        _situacao.value = Atualizacao.Procurando
        try {
            val atual = baixa.atual().longVersionCode
            val achada = withContext(Dispatchers.IO) { baixa.procura() }?.takeIf { it.serve(atual, android.os.Build.VERSION.SDK_INT) }
            ctx.memoria().edit().putLong("busca", System.currentTimeMillis()).apply()
            if (achada == null) {
                baixa.apaga()
                return emDia()
            }
            if (withContext(Dispatchers.IO) { baixa.guardada() }?.longVersionCode != achada.codigo) {
                _situacao.value = Atualizacao.Baixando(0)
                withContext(Dispatchers.IO) { baixa.baixa(achada) { _situacao.value = Atualizacao.Baixando(it) } }
                diario.escreve("versão ${achada.versao} baixada e conferida")
            }
            _situacao.value = Atualizacao.Pronta(achada.versao)
            if (!naMao) pronta(ctx, achada.versao)
        } catch (e: Recusada) {
            diario.escreve("atualização recusada: ${e.message}")
            _situacao.value = if (naMao) Atualizacao.Falhou(tr("O arquivo baixado não passou na conferência e foi descartado.")) else Atualizacao.Parada
        } catch (e: java.io.IOException) {
            diario.escreve("atualização: ${e.message}")
            _situacao.value = if (naMao) Atualizacao.Falhou(tr("Não consegui procurar agora. Confira a internet e tente de novo.")) else antes
        } catch (e: kotlinx.serialization.SerializationException) {
            diario.escreve("atualização: a lista de versões veio ilegível")
            _situacao.value = if (naMao) Atualizacao.Falhou(tr("Não consegui procurar agora. Confira a internet e tente de novo.")) else antes
        }
    }

    private fun emDia() {
        _situacao.value = Atualizacao.EmDia
        escopo.launch {
            delay(EM_DIA_POR)
            _situacao.compareAndSet(Atualizacao.EmDia, Atualizacao.Parada)
        }
    }

    private fun pronta(ctx: Context, versao: String) {
        val emUso = JanelaPrincipal.naTela || ctx.fone.situacao.value != Situacao.Desconectado
        val m = ctx.memoria()
        val tentou = m.getString("tentada", null) == versao
        if (!emUso && !tentou && ctx.packageManager.canRequestPackageInstalls()) {
            m.edit().putString("tentada", versao).apply()
            return instala(ctx)
        }
        if (m.getString("avisada", null) == versao) return
        m.edit().putString("avisada", versao).apply()
        Notificacao(ctx).mostra(AVISO, tr("Versão {0} pronta", versao), tr("Abra os Ajustes do app para atualizar."))
    }

    fun instala(ctx: Context) {
        ctx.memoria().edit().putString("tentada", (_situacao.value as? Atualizacao.Pronta)?.versao).apply()
        escopo.launch(Dispatchers.IO) {
            val arquivo = Baixa(ctx).takeIf { it.guardada() != null }?.arquivo ?: return@launch naoInstalou(ctx, "o arquivo guardado não confere")
            runCatching { Instala.entrega(ctx.applicationContext, arquivo) }.onFailure { naoInstalou(ctx, it.message) }
        }
    }

    fun naoInstalou(ctx: Context, motivo: String?, aviso: String = tr("A atualização não foi instalada.")) {
        ctx.fone.diario.escreve("a atualização não foi instalada: $motivo")
        val versao = (_situacao.value as? Atualizacao.Pronta)?.versao
        _situacao.value = Atualizacao.NoGithub(versao)
        ctx.fone.avisa(aviso)
    }

    fun confereTroca(ctx: Context) {
        val m = ctx.memoria()
        val atual = ctx.packageManager.getPackageInfo(ctx.packageName, 0).longVersionCode
        val antes = m.getLong("codigo", 0)
        if (antes == atual) return
        m.edit().putLong("codigo", atual).apply()
        if (antes in 1..<atual || antes == 0L && m.contains("tentada")) terminou(ctx)
    }

    private fun terminou(ctx: Context) {
        val versao = ctx.versaoDoApp
        ctx.fone.diario.escreve("app trocado pela versão $versao")
        Baixa(ctx).apaga()
        ctx.memoria().edit().remove("tentada").apply()
        Notificacao(ctx).mostra(AVISO, tr("Meus Buds atualizado"), tr("Agora na versão {0}.", versao))
    }
}
