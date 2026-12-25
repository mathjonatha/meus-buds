package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val SONS_JUNTOS = 5
const val PERFIS_DE_SOM = 40
const val NOME_DA_MISTURA = 30
const val DESPEDIDA_DO_SOM = 30_000L
val MINUTOS_DO_SOM = listOf(0, 10, 15, 20, 30, 45, 60, 90, 120, 180, 240, 480)

internal val leitor = Json { ignoreUnknownKeys = true }

internal fun recurso(nome: String) = checkNotNull(Mistura::class.java.getResourceAsStream("/sons/$nome")) { nome }.use { it.readBytes().decodeToString() }

@Serializable
data class SomGravado(val id: String, val tema: String, val bytes: Long? = null)

val CATALOGO_DE_SONS: Map<String, SomGravado> by lazy { leitor.decodeFromString<List<SomGravado>>(recurso("catalogo.json")).associateBy { it.id } }

val MISTURAS_PRONTAS: List<Mistura> by lazy { leitor.decodeFromString<List<Mistura>>(recurso("perfis.json")) }

@Serializable
data class Mistura(val nome: String = "", val sons: List<String> = emptyList())

fun sonsCertos(l: List<String>) = l.filter { it in CATALOGO_DE_SONS }.distinct().take(SONS_JUNTOS)

fun misturasCertas(l: List<Mistura>) = l
    .map { Mistura(it.nome.filterNot(Char::isISOControl).trim().take(NOME_DA_MISTURA), sonsCertos(it.sons)) }
    .filter { it.nome.isNotEmpty() && it.sons.isNotEmpty() }.distinctBy { it.nome }.take(PERFIS_DE_SOM)

@Serializable
data class SonsDeAmbiente(
    val escolhidos: List<String> = emptyList(),
    val perfis: List<Mistura> = MISTURAS_PRONTAS,
    val minutos: Int = 0,
    val volume: Int = 50,
) {
    val perfil get() = perfis.firstOrNull { it.sons.toSet() == escolhidos.toSet() }

    fun certo() = SonsDeAmbiente(sonsCertos(escolhidos), misturasCertas(perfis), minutos.coerceIn(0, MINUTOS_DO_SOM.last()), volume.coerceIn(0, 100))

    fun troca(id: String) = copy(escolhidos = if (id in escolhidos) escolhidos - id else sonsCertos(escolhidos + id))
}

class ContagemDoSom {
    var fim: Long? = null
        private set

    fun marca(minutos: Int, agora: Long) {
        fim = if (minutos > 0) agora + minutos * 60_000L else null
    }

    fun resta(agora: Long) = fim?.let { (it - agora).coerceAtLeast(0) }

    fun desceEm(agora: Long) = resta(agora)?.let { (it - DESPEDIDA_DO_SOM).coerceAtLeast(0) }
}
