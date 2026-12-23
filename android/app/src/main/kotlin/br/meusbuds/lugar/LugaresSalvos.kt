package br.meusbuds.lugar

import android.content.Context
import br.meusbuds.config.leveza
import br.meusbuds.nucleo.LugarSalvo
import br.meusbuds.nucleo.com
import br.meusbuds.nucleo.sem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.ListSerializer
import java.io.File

object LugaresSalvos {
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val formato = ListSerializer(LugarSalvo.serializer())
    private var lidos: List<LugarSalvo>? = null

    private val _atual = MutableStateFlow(emptyList<LugarSalvo>())
    val atual = _atual.asStateFlow()

    fun confere(ctx: Context) = muda(ctx) { this }

    fun poe(ctx: Context, lugar: LugarSalvo) = muda(ctx) { com(lugar) }

    fun apaga(ctx: Context, id: Long) = muda(ctx) { sem(id) }

    private fun muda(ctx: Context, como: List<LugarSalvo>.() -> List<LugarSalvo>) = escopo.launch {
        val destino = File(ctx.applicationContext.noBackupFilesDir, "lugares.json")
        val antes = lidos ?: runCatching { leveza.decodeFromString(formato, destino.readText()) }.getOrDefault(emptyList())
        val novos = antes.como()
        if (novos != antes && runCatching { destino.troca(leveza.encodeToString(formato, novos)) }.isFailure) return@launch
        lidos = novos
        _atual.value = novos
    }
}
