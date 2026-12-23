package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

internal const val MARGEM_GRANDE = 200f
private const val MARGEM_MAXIMA = 2_000f
private const val AINDA_RECENTE = 5 * 60_000L
private const val MARGEM_QUE_BASTA = 100f
const val ULTIMA_SERVE = 10 * 60_000L
private const val TERRA = 6_371_000.0
private const val RAIO_INICIAL = 150
const val PASSO_DO_RAIO = 50
const val LUGARES_NO_MAXIMO = 20
val RAIOS = 100..500

@Serializable
data class Posicao(val latitude: Double, val longitude: Double, val margem: Float, val hora: Long) {
    val serveDeLugar get() = margem <= MARGEM_GRANDE
    val basta get() = margem <= MARGEM_QUE_BASTA

    fun substitui(guardada: Posicao?): Boolean {
        if (margem > MARGEM_MAXIMA) return false
        if (guardada == null) return true
        if (hora <= guardada.hora) return false
        return margem <= MARGEM_GRANDE || margem <= guardada.margem || hora - guardada.hora >= AINDA_RECENTE
    }
}

fun Posicao?.ouMelhor(nova: Posicao) = if (this == null || nova.margem < margem) nova else this

fun List<Posicao>.ultimaQueServe(agora: Long, idade: Long = ULTIMA_SERVE) = filter { agora - it.hora <= idade }.maxByOrNull { it.hora }

@Serializable
data class LugarSalvo(val id: Long, val nome: String, val latitude: Double, val longitude: Double, val raio: Int = RAIO_INICIAL) {
    fun confere(): LugarSalvo? {
        val limpo = CurvaPorLink.limpaNome(nome).ifEmpty { return null }
        return copy(nome = limpo, raio = (raio.coerceIn(RAIOS) + PASSO_DO_RAIO / 2) / PASSO_DO_RAIO * PASSO_DO_RAIO)
    }

    fun distancia(p: Posicao): Double {
        val norte = Math.toRadians(p.latitude - latitude)
        val leste = Math.toRadians(p.longitude - longitude)
        val meio = sin(norte / 2).pow(2) + cos(Math.toRadians(latitude)) * cos(Math.toRadians(p.latitude)) * sin(leste / 2).pow(2)
        return 2 * TERRA * asin(min(1.0, sqrt(meio)))
    }
}

fun List<LugarSalvo>.repete(nome: String, id: Long) = any { it.id != id && it.nome.equals(CurvaPorLink.limpaNome(nome), ignoreCase = true) }

fun List<LugarSalvo>.com(lugar: LugarSalvo): List<LugarSalvo> {
    val certo = lugar.confere()?.takeUnless { repete(it.nome, it.id) } ?: return this
    if (any { it.id == certo.id }) return map { if (it.id == certo.id) certo else it }
    return if (size < LUGARES_NO_MAXIMO) this + certo else this
}

fun List<LugarSalvo>.sem(id: Long) = filterNot { it.id == id }

fun List<LugarSalvo>.onde(p: Posicao) = filter { p.margem <= it.raio && it.distancia(p) < it.raio }.minByOrNull { it.distancia(p) }
