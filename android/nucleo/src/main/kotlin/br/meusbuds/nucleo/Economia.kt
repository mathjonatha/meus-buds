package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

enum class ItemDaEconomia(internal val item: Item?) {
    Ruido(Item.Modo), Voz(Item.Conversa), Volume(Item.VolumeAdaptativo), Espacial(Item.Espacial), Sensor(null), Sirene(Item.Sirene);

    internal val desligado: JsonElement get() = if (this == Ruido) JsonPrimitive(0) else JsonPrimitive(false)
}

@Serializable
data class Economia(val ligada: Boolean = false, val nivel: Int = 20, val itens: Set<ItemDaEconomia> = ItemDaEconomia.entries.toSet() - ItemDaEconomia.Sirene) {
    internal val vale get() = ligada && itens.isNotEmpty()

    fun certo() = copy(nivel = nivel.coerceIn(NIVEIS))

    fun pedido(): Map<Item, JsonElement> = itens.mapNotNull { i -> i.item?.let { it to i.desligado } }.toMap()

    fun vaiEntrar(s: Economizando, menor: Int?, emChamada: Boolean) = vale && !s.ativa && !s.adiada && !emChamada && menor != null && menor <= nivel

    companion object {
        val NIVEIS = 10..50
        const val FOLGA = 10
    }
}

@Serializable
data class Economizando(val ativa: Boolean = false, val adiada: Boolean = false)

class VigiaDaCarga {
    private var desde: Long? = null
    private var nivel: Int? = null

    fun passo(s: Economizando, c: Economia, menor: Int?, emChamada: Boolean, t: Long): Economizando {
        val outroNivel = nivel != null && nivel != c.nivel
        nivel = c.nivel
        val inicio = desde
        desde = null
        if (!c.vale || menor != null && (menor > c.nivel + Economia.FOLGA || outroNivel && menor > c.nivel)) return Economizando()
        if (!c.vaiEntrar(s, menor, emChamada)) return s
        if (inicio != null && t - inicio >= FIRMEZA) return s.copy(ativa = true)
        desde = inicio ?: t
        return s
    }

    fun falta(t: Long) = desde?.let { (it + FIRMEZA - t).coerceAtLeast(0) }

    private companion object {
        const val FIRMEZA = 10_000L
    }
}

fun Estado.menorCarga() = listOf(esquerdo, direito).filter { !it.carregando && !it.lugar.noEstojo }.mapNotNull { it.bateria }.minOrNull()

fun Pilha.poupados(c: Economia, usaSensor: Boolean) = c.itens.sorted().filter { i ->
    if (i.item == null) usaSensor else dona(i.item) == Camada.Economia && presos[i.item]?.base.let { it != null && it != i.desligado }
}
