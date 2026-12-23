package br.meusbuds.permissao

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.meusbuds.fone.podeUsarBluetooth
import br.meusbuds.nucleo.ETAPAS_DO_COMECO
import br.meusbuds.nucleo.Etapa
import br.meusbuds.nucleo.Liberado
import br.meusbuds.nucleo.instalacaoNova
import br.meusbuds.nucleo.retoma
import br.meusbuds.nucleo.roteiro

class Apresentando(val etapas: List<Etapa>, val atual: Etapa, val grava: Boolean, val fingido: Liberado? = null) {
    fun em(e: Etapa) = Apresentando(etapas, e, grava, fingido)
}

private const val MOSTRAR = "mostrar"
private const val ROTEIRO = "roteiro"
private const val ETAPA = "etapa"

private fun etapa(nome: String) = Etapa.entries.firstOrNull { it.name == nome }

object PrimeiroUso {
    var aberta by mutableStateOf<Apresentando?>(null)
        private set

    private fun Context.memoria() = getSharedPreferences("primeiro_uso", Context.MODE_PRIVATE)

    private fun Context.primeiraVez(): Boolean {
        val pacote = packageManager.getPackageInfo(packageName, 0)
        return instalacaoNova(pacote.firstInstallTime == pacote.lastUpdateTime, podeUsarBluetooth)
    }

    private fun Context.decide(mostrar: Boolean) =
        memoria().edit().putLong(INSTALACAO, instaladoEm).putBoolean(MOSTRAR, mostrar).remove(ROTEIRO).remove(ETAPA).apply()

    fun le(ctx: Context) {
        if (aberta != null) return
        val m = ctx.memoria()
        if (m.getLong(INSTALACAO, 0) != ctx.instaladoEm) ctx.decide(ctx.primeiraVez())
        if (!m.getBoolean(MOSTRAR, false)) return
        val l = ctx.liberado()
        val etapas = m.getString(ROTEIRO, null)?.split(",")?.mapNotNull(::etapa) ?: roteiro(l)
        poe(ctx, Apresentando(etapas, etapas.retoma(m.getString(ETAPA, null)?.let(::etapa), l), grava = true))
    }

    private fun poe(ctx: Context, a: Apresentando) {
        aberta = a
        if (a.grava) ctx.memoria().edit().putString(ROTEIRO, a.etapas.joinToString(",") { it.name }).putString(ETAPA, a.atual.name).apply()
    }

    fun vai(ctx: Context, e: Etapa) {
        aberta?.let { poe(ctx, it.em(e)) }
    }

    fun reabre(ctx: Context) {
        aberta = Apresentando(roteiro(ctx.liberado()), Etapa.Comeco, grava = false)
    }

    fun dispensa(ctx: Context) {
        ctx.decide(false)
        aberta = null
    }

    fun encerra(ctx: Context) {
        if (aberta?.grava == true) dispensa(ctx) else aberta = null
    }

    fun amostra(ctx: Context, nome: String) {
        val noUso = nome == "LugarSempre"
        val escolhida = if (noUso) Etapa.Lugar else etapa(nome)
        aberta = escolhida?.let { e ->
            val etapas = (listOf(Etapa.Comeco) + ETAPAS_DO_COMECO + e + Etapa.Fim).distinct()
            Apresentando(etapas, e, grava = false, Liberado(lugarNoUso = noUso, inicioAutomatico = ctx.liberado().inicioAutomatico))
        }
    }
}
