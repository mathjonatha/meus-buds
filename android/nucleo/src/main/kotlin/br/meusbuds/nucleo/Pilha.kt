package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

enum class Item(val pedeFones: Boolean = true) {
    Modo, NivelAnc, NivelAmbiente, Equalizador, Conversa, PropriaVoz, Sirene, VolumeAdaptativo, BaixaLatencia, Espacial, VolumeMusica,
    TrocaAutomatica(false), PausaAoTirar(false)
}

enum class Camada { Chamada, Economia, Perfil, Rotina, Automatico }

class Agora(val valores: Map<Item, JsonElement>, val cabe: (Item, JsonElement) -> Boolean = { _, _ -> true })

@Serializable
data class Preso(val base: JsonElement? = null, val posto: JsonElement? = null, val falta: Boolean = false, val vezes: Int = 0)

data class Mudanca(val camada: Camada, val pedido: Map<Item, JsonElement> = emptyMap(), val nome: String? = null)

data class Passo(val pilha: Pilha, val escreve: Map<Item, JsonElement>)

@Serializable
data class Pilha(
    val camadas: Map<Camada, Map<Item, JsonElement>> = emptyMap(),
    val nomes: Map<Camada, String> = emptyMap(),
    val soltos: Map<Camada, Set<Item>> = emptyMap(),
    val presos: Map<Item, Preso> = emptyMap(),
) {
    private fun donas(i: Item) = Camada.entries.filter { i in camadas[it].orEmpty() }

    private fun solta(c: Camada, i: Item) = i in soltos[c].orEmpty()

    fun dona(i: Item) = donas(i).firstOrNull { !solta(it, i) }

    fun tem(c: Camada) = c in camadas

    fun poe(agora: Agora, vararg mudancas: Mudanca): Passo {
        val tocados = mudancas.flatMap { camadas[it.camada].orEmpty().keys + it.pedido.keys } + presos.keys.filter { donas(it).isEmpty() }
        val visto = Conta(this, agora).apply { tocados.toSortedSet().forEach(::percebe) }.pilha()
        val saiu = mudancas.filter { it.pedido.isEmpty() }.map { it.camada }.toSet()
        val novas = mudancas.filter { it.camada !in saiu && (it.nome == null || it.nome != nomes[it.camada]) }.map { it.camada }.toSet()
        val nova = visto.copy(
            camadas = (visto.camadas + mudancas.associate { it.camada to it.pedido }) - saiu,
            nomes = visto.nomes + mudancas.mapNotNull { m -> m.nome?.let { m.camada to it } } - saiu,
            soltos = visto.soltos - saiu - novas + naChamada(visto, mudancas.filter { it.camada in novas }),
        )
        return Conta(nova, agora).run {
            for (i in tocados.toSortedSet()) acerta(i, visto, mudancas.map { it.camada })
            passo()
        }
    }

    private fun naChamada(visto: Pilha, novas: List<Mudanca>): Map<Camada, Set<Item>> {
        val daMao = visto.soltos[Camada.Chamada].orEmpty()
        return novas.filter { it.camada != Camada.Chamada }.associate { it.camada to it.pedido.keys.intersect(daMao) }.filterValues { it.isNotEmpty() }
    }

    fun doAparelho(pedido: Map<Item, JsonElement>, agora: Agora): Passo = Conta(this, agora).run {
        pedido.keys.forEach(::percebe)
        val visto = pilha()
        Conta(visto, agora).run {
            for ((i, v) in pedido) porBaixo(i, v)
            passo()
        }
    }

    fun passa(agora: Agora): Passo = Conta(this, agora).run {
        for ((i, p) in presos.toMap()) if (p.falta) if (donas(i).isEmpty()) devolve(i, p, espera = true) else presos[i] = aplica(i, p, certo(i) ?: p.base)
        passo()
    }

    fun ficou(anterior: Pilha, escritos: Map<Item, JsonElement>, depois: Agora): Pilha {
        val novos = presos.toMutableMap()
        for ((i, v) in escritos) {
            val lido = depois.valores[i]
            if (lido == v) continue
            val tentaDeNovo = lido == null || !depois.cabe(i, v)
            val era = anterior.presos[i]
            val p = novos[i]
            when {
                p == null -> if (era != null && (tentaDeNovo || lido == era.posto && era.vezes < TENTATIVAS)) novos[i] = era.copy(falta = true, vezes = era.vezes + 1)
                tentaDeNovo && donas(i).any { it != Camada.Chamada } -> novos[i] = p.copy(posto = lido ?: era?.posto ?: p.posto, falta = true)
                lido != null -> novos[i] = p.copy(posto = lido)
            }
        }
        return copy(presos = novos)
    }

    fun percebeu(agora: Agora): Pilha {
        val doFone = presos.keys.filter { it.pedeFones && it != Item.VolumeMusica && agora.valores[it] != MINHA }
        return Conta(this, agora).apply { doFone.forEach(::percebe) }.pilha()
    }

    fun prende(c: Camada) = copy(soltos = soltos - c)

    fun desligou() = copy(presos = presos.mapValues { (i, p) -> if (i.pedeFones && donas(i).any { it != Camada.Automatico }) p.copy(falta = true) else p })

    fun aoAbrir(): Pilha {
        val sem = copy(camadas = camadas - Camada.Chamada, nomes = nomes - Camada.Chamada, soltos = soltos - Camada.Chamada)
        return sem.copy(presos = presos.mapValues { (i, p) ->
            val donas = sem.donas(i)
            val segue = donas == listOf(Camada.Automatico) || !i.pedeFones && donas.isNotEmpty()
            if (segue) p else p.copy(falta = true)
        })
    }

    val naCurva get() = mandaNa(Camada.Automatico, Item.Equalizador)

    fun mandaNa(c: Camada, i: Item) = i in presos && dona(i).let { it == c || it == null && donas(i).isEmpty() }

    fun base(i: Item, atual: JsonElement) = presos[i]?.takeIf { mandaNa(Camada.Automatico, i) && it.posto == atual }?.base ?: atual

    private inner class Conta(private val de: Pilha, private val agora: Agora) {
        val presos = de.presos.toMutableMap()
        private val soltos = de.soltos.toMutableMap()
        private val escreve = mutableMapOf<Item, JsonElement>()

        fun pilha() = de.copy(presos = presos.toMap(), soltos = soltos.toMap())

        fun passo() = Passo(pilha(), escreve.toSortedMap())

        fun certo(i: Item) = de.dona(i)?.let { de.camadas.getValue(it)[i] }

        private fun da(i: Item, v: JsonElement) = agora.valores[i].let { it != null && (it == v || agora.cabe(i, v)) }

        fun percebe(i: Item) {
            val p = presos[i] ?: return
            val atual = agora.valores[i] ?: return
            if (p.falta || p.posto == null || atual == p.posto || !agora.cabe(i, p.posto)) return
            presos[i] = p.copy(base = atual, posto = atual)
            for (c in de.donas(i)) soltos[c] = soltos[c].orEmpty() + i
        }

        fun aplica(i: Item, p: Preso, alvo: JsonElement?): Preso {
            if (alvo == null || !da(i, alvo)) return p.copy(falta = true)
            val atual = agora.valores.getValue(i)
            if (atual != alvo) escreve[i] = alvo
            return Preso(if (p.posto == null) atual else p.base, alvo)
        }

        fun acerta(i: Item, antes: Pilha, mexidas: List<Camada>) {
            val p = presos[i]
            val dona = de.dona(i)
            when {
                de.donas(i).isEmpty() -> p?.let { devolve(i, it, espera = antes.donas(i) != listOf(Camada.Chamada), solto = antes.donas(i).any { c -> antes.solta(c, i) }) }
                dona == null -> p?.let { presos[i] = aplica(i, it, it.base) }
                dona == Camada.Chamada && dona in mexidas -> cobre(i, certo(i)!!)
                mexidas.any { it <= dona } -> presos[i] = aplica(i, p ?: Preso(), certo(i))
                p == null && de.donas(i) != listOf(Camada.Chamada) -> agora.valores[i].let { presos[i] = Preso(it, it, falta = it == null) }
            }
        }

        private fun cobre(i: Item, v: JsonElement) {
            val p = presos[i]
            if (da(i, v) && (p != null || agora.valores[i] != v)) presos[i] = aplica(i, p ?: Preso(), v)
        }

        fun devolve(i: Item, p: Preso, espera: Boolean, solto: Boolean = false) {
            val atual = agora.valores[i]
            if (p.posto != null && p.base != null && !solto) {
                if (atual == p.posto && da(i, p.base)) {
                    if (atual != p.base) escreve[i] = p.base
                } else if (espera && (atual == null || atual == p.posto || !agora.cabe(i, p.posto))) {
                    presos[i] = p.copy(falta = true)
                    return
                }
            }
            presos.remove(i)
        }

        fun porBaixo(i: Item, pedido: JsonElement) {
            val p = presos[i]
            val donas = de.donas(i)
            if (donas.any { it != Camada.Automatico && de.solta(it, i) }) return
            val meu = pedido == MINHA && i == Item.Equalizador
            val v = if (meu) (p?.base ?: agora.valores[i]) as? JsonArray ?: pedido else pedido
            val segura = de.dona(i) != null
            if (p != null && (segura && p.posto != null || !da(i, v))) {
                presos[i] = p.copy(base = v)
                return
            }
            if (donas.isEmpty()) presos.remove(i) else if (p != null && !segura) presos[i] = Preso(v, v)
            if (da(i, v) && agora.valores[i] != v) escreve[i] = v
        }
    }

    private companion object {
        const val TENTATIVAS = 4
    }
}

internal val MINHA = JsonPrimitive(7)
