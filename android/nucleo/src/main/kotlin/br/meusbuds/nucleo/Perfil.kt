package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive

private val PORCENTO = 0..100

@Serializable
data class Perfil(
    val nome: String = "",
    val modo: Int? = null,
    val nivel: Int? = null,
    val eq: Int? = null,
    val curva: List<Int>? = null,
    val conversa: Boolean? = null,
    val propriaVoz: Boolean? = null,
    val sirene: Boolean? = null,
    val volumeAdaptativo: Boolean? = null,
    val baixaLatencia: Boolean? = null,
    val volume: Int? = null,
    val trocaAutomatica: Boolean? = null,
    val pausaAoTirar: Boolean? = null,
) {
    fun confere(): Perfil? {
        val limpo = CurvaPorLink.limpaNome(nome).ifEmpty { return null }
        val desenho = curva?.takeIf { Campos.eqBandas.vale(it) }
        val certo = modo?.takeIf { Campos.modo.vale(it) }
        return copy(
            nome = limpo, modo = certo, nivel = nivel?.takeIf { certo in 1..2 && Campos.nivelAnc.vale(it) },
            eq = eq?.takeIf { desenho == null && it in 0..5 }, curva = desenho, volume = volume?.takeIf { it in PORCENTO },
        )
    }

    fun itens(degraus: Int): Map<Item, JsonElement> = listOfNotNull(
        item(Item.Modo, modo?.let(::JsonPrimitive)),
        item(Item.NivelAnc, nivel?.takeIf { modo == 1 }?.let(::JsonPrimitive)),
        item(Item.NivelAmbiente, nivel?.takeIf { modo == 2 }?.let(::JsonPrimitive)),
        item(Item.Equalizador, curva?.let(::bandas) ?: eq?.let(::JsonPrimitive)),
        item(Item.Conversa, conversa?.let(::JsonPrimitive)),
        item(Item.PropriaVoz, propriaVoz?.let(::JsonPrimitive)),
        item(Item.Sirene, sirene?.let(::JsonPrimitive)),
        item(Item.VolumeAdaptativo, volumeAdaptativo?.let(::JsonPrimitive)),
        item(Item.BaixaLatencia, baixaLatencia?.let(::JsonPrimitive)),
        item(Item.VolumeMusica, volume?.let { JsonPrimitive(((it * degraus + 50) / 100).coerceIn(0, degraus)) }),
        item(Item.TrocaAutomatica, trocaAutomatica?.let(::JsonPrimitive)),
        item(Item.PausaAoTirar, pausaAoTirar?.let(::JsonPrimitive)),
    ).toMap()

    companion object {
        fun doJeitoQueEsta(nome: String, a: Ajustes, volume: Int, degraus: Int, trocaAutomatica: Boolean, pausaAoTirar: Boolean) = Perfil(
            nome, modo = a.modo, nivel = when (a.modo) { 1 -> a.nivelAnc; 2 -> a.volumeAmbiente; else -> null },
            eq = a.eq.takeIf { it != 7 }, curva = a.eqBandas?.takeIf { a.eq == 7 }, conversa = a.conversa,
            propriaVoz = a.propriaVoz, sirene = a.sirene,
            volumeAdaptativo = a.volumeAdaptativo, baixaLatencia = a.baixaLatencia,
            volume = if (degraus > 0) (volume * 100 + degraus / 2) / degraus else null,
            trocaAutomatica = trocaAutomatica, pausaAoTirar = pausaAoTirar,
        )
    }
}

fun List<Perfil>.conferidos() = mapNotNull { it.confere() }.distinctBy { it.nome }

fun List<Perfil>.depois(nome: String?) = getOrNull(indexOfFirst { it.nome == nome } + 1)

fun Ajustes.valores(): Map<Item, JsonElement> = mapOf(
    Item.Modo to JsonPrimitive(modo),
    Item.NivelAnc to JsonPrimitive(nivelAnc),
    Item.NivelAmbiente to JsonPrimitive(volumeAmbiente),
    Item.Equalizador to (eqBandas?.takeIf { eq == 7 }?.let(::bandas) ?: JsonPrimitive(eq)),
    Item.Conversa to JsonPrimitive(conversa),
    Item.PropriaVoz to JsonPrimitive(propriaVoz),
    Item.Sirene to JsonPrimitive(sirene),
    Item.VolumeAdaptativo to JsonPrimitive(volumeAdaptativo),
    Item.BaixaLatencia to JsonPrimitive(baixaLatencia),
    Item.Espacial to JsonPrimitive(espacial),
)

fun Estado.cabe(item: Item, valor: JsonElement) = item != Item.Modo || valor.jsonPrimitive.int.let { it == 0 || aceitaModo(it) }

private fun <T> Campo<T>.vale(v: T) = muda(Ajustes(), v) != null

private fun bandas(l: List<Int>) = JsonArray(l.map(::JsonPrimitive))

private fun item(i: Item, v: JsonElement?) = v?.let { i to it }
