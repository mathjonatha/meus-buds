package br.meusbuds.lugar

import android.content.Context
import br.meusbuds.config.leveza
import br.meusbuds.nucleo.Ligacoes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

object LigacoesSalvas {
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private var lidas: Ligacoes? = null

    private val _atual = MutableStateFlow(Ligacoes())
    val atual = _atual.asStateFlow()

    fun confere(ctx: Context) = muda(ctx) { this }

    fun muda(ctx: Context, como: Ligacoes.() -> Ligacoes) = escopo.launch {
        val destino = File(ctx.applicationContext.noBackupFilesDir, "ligacoes.json")
        val antes = lidas ?: runCatching { leveza.decodeFromString(Ligacoes.serializer(), destino.readText()) }.getOrDefault(Ligacoes())
        val novas = antes.como()
        if (novas != antes && runCatching { destino.troca(leveza.encodeToString(Ligacoes.serializer(), novas)) }.isFailure) return@launch
        lidas = novas
        _atual.value = novas
    }
}
