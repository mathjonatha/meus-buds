package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

enum class Item(val pedeFones: Boolean = true) {
    Modo, NivelAnc, NivelAmbiente, Equalizador, Conversa, PropriaVoz, Sirene, VolumeAdaptativo, BaixaLatencia, VolumeMusica,
    TrocaAutomatica(false), PausaAoTirar(false)
}

enum class Camada { Perfil, Chamada }

class Agora(val valores: Map<Item, JsonElement>, val cabe: (Item, JsonElement) -> Boolean = { _, _ -> true })

@Serializable
data class Preso(val antes: JsonElement? = null, val posto: JsonElement? = null, val mao: JsonElement? = null, val falta: Boolean = false)

data class Passo(val camadas: Camadas, val escreve: Map<Item, JsonElement>)

@Serializable
data class Camadas(
    val perfil: Map<Item, JsonElement> = emptyMap(),
    val chamada: Map<Item, JsonElement> = emptyMap(),
    val presos: Map<Item, Preso> = emptyMap(),
) {
    fun poe(camada: Camada, pedido: Map<Item, JsonElement>, agora: Agora): Passo {
        val doPerfil = camada == Camada.Perfil
        val antigo = if (doPerfil) perfil else chamada
        return Conta(agora, if (doPerfil) pedido else perfil, if (doPerfil) chamada else pedido).run {
            for (i in Item.entries) {
                val v = pedido[i]
                if (v == null && i !in antigo) continue
                when {
                    doPerfil && i in chamada -> porBaixo(i, v)
                    v != null -> if (doPerfil) usa(i, v) else cobre(i, v)
                    !doPerfil && i in perfil -> descobre(i)
                    else -> presos[i]?.let { devolve(i, it, espera = doPerfil) }
                }
            }
            passo()
        }
    }

    fun doAparelho(pedido: Map<Item, JsonElement>, agora: Agora): Passo = Conta(agora, perfil, chamada).run {
        for ((i, v) in pedido) muda(i, v)
        passo()
    }

    fun passa(agora: Agora): Passo = Conta(agora, perfil, chamada).run {
        for ((i, p) in presos.toMap()) {
            if (!p.falta) continue
            val alvo = chamada[i] ?: perfil[i]?.let { p.mao ?: it }
            if (alvo == null) devolve(i, p, espera = true) else presos[i] = aplica(i, p, alvo)
        }
        passo()
    }

    fun ficou(anterior: Camadas, escritos: Map<Item, JsonElement>, depois: Agora): Camadas {
        val novos = presos.toMutableMap()
        for ((i, v) in escritos) {
            val lido = depois.valores[i]
            if (lido == v) continue
            val tentaDeNovo = lido == null || !depois.cabe(i, v)
            val era = anterior.presos[i]
            val p = novos[i]
            when {
                p == null -> if (tentaDeNovo && era != null) novos[i] = era.copy(falta = true)
                tentaDeNovo && i in perfil -> novos[i] = p.copy(posto = lido ?: era?.posto ?: p.posto, falta = true)
                lido != null -> novos[i] = p.copy(posto = lido)
            }
        }
        return copy(presos = novos)
    }

    fun desligou() = copy(presos = presos.mapValues { (i, p) -> if (i.pedeFones && (i in perfil || i in chamada)) p.copy(falta = true) else p })

    fun aoAbrir() = copy(chamada = emptyMap(), presos = presos.mapValues { (i, p) -> if (i.pedeFones || i !in perfil) p.copy(falta = true) else p })

    private inner class Conta(private val agora: Agora, val perfil: Map<Item, JsonElement>, val chamada: Map<Item, JsonElement>) {
        val presos = this@Camadas.presos.toMutableMap()
        private val escreve = mutableMapOf<Item, JsonElement>()

        fun passo() = Passo(Camadas(perfil, chamada, presos), escreve.toSortedMap())

        private fun da(i: Item, v: JsonElement) = agora.valores[i].let { it != null && (it == v || agora.cabe(i, v)) }

        private fun trocou(i: Item, p: Preso): Boolean {
            val atual = agora.valores[i] ?: return false
            return !p.falta && p.posto != null && atual != p.posto && agora.cabe(i, p.posto)
        }

        fun aplica(i: Item, p: Preso, alvo: JsonElement): Preso {
            if (!da(i, alvo)) return p.copy(falta = true)
            val atual = agora.valores.getValue(i)
            if (atual != alvo) escreve[i] = alvo
            return p.copy(antes = if (p.posto == null) atual else p.antes, posto = alvo, falta = false)
        }

        fun usa(i: Item, v: JsonElement) {
            val p = presos[i] ?: Preso()
            val antes = if (p.mao != null || trocou(i, p)) agora.valores[i] ?: p.mao else p.antes
            presos[i] = aplica(i, p.copy(antes = antes, mao = null), v)
        }

        fun cobre(i: Item, v: JsonElement) {
            val atual = agora.valores[i] ?: return
            val p = presos[i]
            if (!da(i, v) || p == null && atual == v) return
            val q = p ?: Preso()
            val daMao = q.mao != null || trocou(i, q)
            val novo = when {
                !daMao -> q
                i in perfil -> q.copy(mao = atual)
                else -> q.copy(antes = atual, mao = null)
            }
            presos[i] = aplica(i, novo, v)
        }

        fun descobre(i: Item) {
            val p = presos[i] ?: return
            presos[i] = if (trocou(i, p)) agora.valores.getValue(i).let { p.copy(posto = it, mao = it) }
            else aplica(i, p, p.mao ?: perfil.getValue(i))
        }

        fun porBaixo(i: Item, v: JsonElement?) {
            val p = presos[i]
            if (p != null) presos[i] = p.copy(antes = p.mao ?: p.antes, mao = null)
            else if (v != null) agora.valores[i].let { presos[i] = Preso(it, it, falta = it == null) }
        }

        fun devolve(i: Item, p: Preso, espera: Boolean) {
            val posto = p.posto
            val antes = p.antes
            val atual = agora.valores[i]
            if (posto != null && antes != null && p.mao == null) {
                if (atual == posto && da(i, antes)) {
                    if (atual != antes) escreve[i] = antes
                } else if (espera && (atual == null || atual == posto || !agora.cabe(i, posto))) {
                    presos[i] = p.copy(falta = true)
                    return
                }
            }
            presos.remove(i)
        }

        fun muda(i: Item, pedido: JsonElement) {
            val p = presos[i]
            val meu = pedido == MINHA && i == Item.Equalizador
            val v = if (meu) (p?.antes ?: agora.valores[i]) as? JsonArray ?: pedido else pedido
            val emUso = i in perfil || i in chamada
            if (p != null && (emUso && p.posto != null || !da(i, v))) {
                presos[i] = p.copy(antes = v)
                return
            }
            if (!emUso) presos.remove(i)
            if (da(i, v) && agora.valores[i] != v) escreve[i] = v
        }
    }
}

enum class Quem { Mao, PorLugar }

internal val MINHA = JsonPrimitive(7)

private val arquivo = Json { ignoreUnknownKeys = true }

@Serializable
data class Guardado(val perfil: String? = null, val quem: Quem = Quem.Mao, val camadas: Camadas = Camadas(), val decidido: Decidido? = null, val automatico: Automatico = Automatico(), val semEstilo: JsonElement? = null) {
    fun escrito() = arquivo.encodeToString(serializer(), this)

    companion object {
        fun le(texto: String) = runCatching { arquivo.decodeFromString(serializer(), texto) }.getOrDefault(Guardado())
    }
}
