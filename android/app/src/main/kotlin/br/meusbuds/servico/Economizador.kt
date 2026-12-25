package br.meusbuds.servico

import android.content.Context
import android.os.SystemClock
import br.meusbuds.config.Config
import br.meusbuds.fone.Fone
import br.meusbuds.nucleo.Pilha
import br.meusbuds.nucleo.menorCarga
import br.meusbuds.nucleo.poupados
import br.meusbuds.poeEDevolve
import br.meusbuds.visual.nome
import br.meusbuds.visual.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val PRAZO = 12_000L

class Economizador(ctx: Context, private val fone: Fone) {
    private val motor = ctx.poeEDevolve

    fun observa(escopo: CoroutineScope) = escopo.launch {
        val carga = fone.estado.map { Triple(it.sincronizado, it.menorCarga(), it.multiponto?.emChamada) }.distinctUntilChanged()
        val escolha = fone.preferencias.config.map { it.economia }.distinctUntilChanged()
        combine(carga, escolha, fone.demonstrando) { _, _, _ -> }.collectLatest {
            while (true) delay(motor.economiza(SystemClock.elapsedRealtime()) ?: break)
        }
    }

    suspend fun entraNoLugarDoAviso(): Boolean {
        val e = fone.estado.value
        val vai = fone.preferencias.config.value.economia.vaiEntrar(motor.economia.value, e.menorCarga(), e.multiponto?.emChamada == true)
        return vai && withTimeoutOrNull(PRAZO) { motor.economia.first { it.ativa } } != null
    }
}

fun economizados(pilha: Pilha, c: Config) = pilha.poupados(c.economia, c.gestosCabeca || c.postura).joinToString { it.nome }

fun fraseDaEconomia(pilha: Pilha, c: Config) =
    economizados(pilha, c).let { if (it.isEmpty()) tr("Economia ligada") else tr("Economia ligada. Desligado: {0}", it) }
