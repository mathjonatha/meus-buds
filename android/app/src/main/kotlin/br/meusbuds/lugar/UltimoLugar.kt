package br.meusbuds.lugar

import android.content.Context
import br.meusbuds.config.leveza
import br.meusbuds.fone
import br.meusbuds.fone.Aviso
import br.meusbuds.fone.Fone
import br.meusbuds.nucleo.Posicao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

private const val PRAZO_SEGURADO = 8_000L

object UltimoLugar {
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private var vigia: Job? = null

    private val _atual = MutableStateFlow<Posicao?>(null)
    val atual = _atual.asStateFlow()

    fun observa(ctx: Context, fone: Fone, doServico: CoroutineScope, segura: (Job) -> Unit) {
        val app = ctx.applicationContext
        confere(app)
        doServico.launch {
            fone.avisos.collect {
                if ((it == Aviso.Conectou || it == Aviso.Desconectou) && fone.preferencias.config.value.guardarLugar) segura(anota(app))
            }
        }
    }

    fun confere(ctx: Context) {
        if (vigia != null) return
        val app = ctx.applicationContext
        vigia = escopo.launch {
            app.fone.preferencias.config.map { it.guardarLugar }.distinctUntilChanged().collect { liga ->
                if (liga) _atual.value = lido(app) else apaga(app)
            }
        }
    }

    fun esquece(ctx: Context) = escopo.launch { apaga(ctx.applicationContext) }

    private fun anota(app: Context) = escopo.launch {
        if (!app.fone.preferencias.config.value.guardarLugar) return@launch
        val nova = app.leOLugar(PRAZO_SEGURADO) ?: return@launch app.fone.diario.escreve("não deu para ler o lugar")
        if (!app.fone.preferencias.config.value.guardarLugar || !nova.substitui(lido(app))) return@launch
        grava(app, nova)
    }

    private fun arquivo(ctx: Context) = File(ctx.noBackupFilesDir, "lugar.json")

    private fun lido(ctx: Context) = runCatching { leveza.decodeFromString(Posicao.serializer(), arquivo(ctx).readText()) }.getOrNull()

    private fun grava(ctx: Context, p: Posicao) {
        runCatching {
            arquivo(ctx).troca(leveza.encodeToString(Posicao.serializer(), p))
            _atual.value = p
            ctx.fone.diario.escreve("o lugar dos fones foi anotado")
        }
    }

    private fun apaga(ctx: Context) {
        val destino = arquivo(ctx)
        destino.delete()
        File(destino.path + ".novo").delete()
        _atual.value = null
    }
}
