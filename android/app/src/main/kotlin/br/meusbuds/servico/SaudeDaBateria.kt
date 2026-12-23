package br.meusbuds.servico

import android.content.Context
import br.meusbuds.config.leveza
import br.meusbuds.fone.Fone
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.Medidor
import br.meusbuds.nucleo.Mes
import br.meusbuds.nucleo.Resultado
import br.meusbuds.nucleo.calcula
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.time.YearMonth

object SaudeDaBateria {
    private val fio = Dispatchers.IO.limitedParallelism(1)
    private val formato = ListSerializer(Mes.serializer())
    private var meses: List<Mes>? = null

    private val _atual = MutableStateFlow<Resultado?>(null)
    val atual = _atual.asStateFlow()

    fun observa(ctx: Context, fone: Fone, escopo: CoroutineScope) = escopo.launch(fio) {
        val medidor = Medidor()
        fone.estado.collect { e ->
            val visto = if (fone.demonstrando.value) Estado() else e
            val novos = medidor.passo(lidos(ctx), visto, System.currentTimeMillis() / 1000, mesAtual()) ?: return@collect
            meses = novos
            grava(ctx, novos)
            mostra(novos)
        }
    }

    suspend fun confere(ctx: Context) = withContext(fio) { mostra(lidos(ctx)) }

    private fun mostra(m: List<Mes>) {
        _atual.value = calcula(m, mesAtual())
    }

    private fun mesAtual() = YearMonth.now().toString()

    private fun arquivo(ctx: Context) = File(ctx.filesDir, "saude.json")

    private fun lidos(ctx: Context) = meses ?: runCatching { leveza.decodeFromString(formato, arquivo(ctx).readText()) }
        .getOrDefault(emptyList()).also { meses = it }

    private fun grava(ctx: Context, m: List<Mes>) {
        val destino = arquivo(ctx)
        val novo = File(destino.path + ".novo")
        runCatching {
            novo.writeText(leveza.encodeToString(formato, m))
            check(novo.renameTo(destino))
        }
    }
}
