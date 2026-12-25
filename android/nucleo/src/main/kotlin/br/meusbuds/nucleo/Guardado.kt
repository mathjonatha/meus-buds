package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonObject

enum class Quem { Mao, PorLugar }

private val arquivo = Json { ignoreUnknownKeys = true }

@Serializable
data class Guardado(val perfil: String? = null, val quem: Quem = Quem.Mao, val pilha: Pilha = Pilha(), val decidido: Decidido? = null, val semEstilo: JsonElement? = null, val economia: Economizando = Economizando()) {
    fun escrito() = arquivo.encodeToString(serializer(), this)

    companion object {
        fun le(texto: String) = runCatching {
            val json = arquivo.parseToJsonElement(texto).jsonObject
            val g = arquivo.decodeFromJsonElement(serializer(), json)
            if ("pilha" in json) g else g.copy(pilha = arquivo.decodeFromJsonElement(DeAntes.serializer(), json).pilha())
        }.getOrDefault(Guardado())
    }
}

@Serializable
private data class DeAntes(val camadas: Camadas = Camadas(), val automatico: Automatico = Automatico()) {
    @Serializable
    data class Preso(val antes: JsonElement? = null, val posto: JsonElement? = null, val mao: JsonElement? = null, val falta: Boolean = false)

    @Serializable
    data class Camadas(val perfil: Map<Item, JsonElement> = emptyMap(), val chamada: Map<Item, JsonElement> = emptyMap(), val presos: Map<Item, Preso> = emptyMap())

    @Serializable
    data class Posta(val antes: JsonElement, val posto: JsonElement, val falta: Boolean = false)

    @Serializable
    data class Automatico(val nome: String? = null, val postas: Map<Item, Posta> = emptyMap(), val solta: String? = null)

    fun pilha(): Pilha {
        val a = automatico
        val mexidos = camadas.presos.filterValues { it.mao != null }.keys
        val largados = if (a.nome != null && a.solta == a.nome) setOf(Item.Equalizador, Item.BaixaLatencia) - a.postas.keys else emptySet()
        val automatica = a.postas.mapValues { it.value.posto }
        return Pilha(
            camadas = mapOf(Camada.Chamada to camadas.chamada, Camada.Perfil to camadas.perfil, Camada.Automatico to automatica).filterValues { it.isNotEmpty() },
            nomes = a.nome?.let { mapOf(Camada.Automatico to it) }.orEmpty(),
            soltos = mapOf(Camada.Perfil to mexidos, Camada.Automatico to largados).filterValues { it.isNotEmpty() },
            presos = camadas.presos.mapValues { (_, p) -> Preso(p.mao ?: p.antes, p.posto, p.falta) } +
                a.postas.mapValues { (_, p) -> Preso(p.antes, p.posto, p.falta) },
        )
    }
}
