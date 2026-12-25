package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

val PRONTOS = listOf(
    List(9) { 0 }, listOf(7, 6, 4, 2, 0, 0, 0, 0, 0), listOf(1, 1, 0, -1, -2, -2, -3, -3, -3), listOf(5, 3, 0, -2, -1, 1, 3, 5, 4),
    listOf(-2, -2, -1, 1, 3, 5, 5, 3, 2), listOf(-1, -1, 0, 0, 1, 3, 5, 7, 7),
)

val CATEGORIAS = linkedMapOf(
    "rock" to listOf(3, 4, 2, 0, -1, 1, 3, 4, 3),
    "eletronica" to listOf(5, 4, 1, 0, -1, 0, 2, 3, 3),
    "urbana" to listOf(5, 5, 2, 0, -1, 1, 1, 2, 2),
    "pop" to listOf(2, 2, 0, 0, 1, 2, 2, 2, 2),
    "brasileira" to listOf(1, 2, 1, 0, 1, 2, 2, 1, 1),
    "classica" to listOf(0, 0, 0, 0, 0, 0, 1, 1, 1),
    "jazz" to listOf(1, 1, 1, 0, 0, 1, 1, 1, 1),
    FILME to listOf(3, 2, 0, 0, 2, 3, 2, 1, 0),
    VOZ to listOf(-3, -2, 0, 2, 3, 3, 2, 0, -1),
    JOGO to listOf(2, 1, 0, 0, 1, 3, 4, 2, 1),
)

private val NOITE = listOf(-3, -2, -1, 0, 0, 0, 0, -1, -2)
private val BAIXINHO = listOf(3, 2, 1, 0, 0, 0, 0, 1, 2)
private const val RESERVA = "reserva"
private const val ABAIXO = 25
private const val ACIMA = 32

@Serializable
data class SomInteligente(
    val pelaMusica: Boolean = false,
    val soMusica: Boolean = true,
    val reserva: String = "",
    val peloVolume: Boolean = false,
    val pelaHora: Boolean = false,
    val noiteDe: Int = 22,
    val noiteAte: Int = 7,
    val tabela: Map<String, List<Int>> = emptyMap(),
) {
    val ligado get() = pelaMusica || peloVolume || pelaHora

    fun certo() = copy(
        noiteDe = noiteDe.takeIf { it in 0..23 } ?: 22, noiteAte = noiteAte.takeIf { it in 0..23 } ?: 7,
        tabela = tabela.filter { (c, b) -> c in CATEGORIAS && b.size == 9 && b.all { it in -10..10 } },
    )

    fun alvo(m: Momento, salvas: Map<String, List<Int>>): Alvo? {
        val c = m.categoria.takeIf { pelaMusica && it in CATEGORIAS && !(soMusica && it in FALADOS) }
        val guarda = if (pelaMusica && c == null) curvaReserva(salvas) else null
        val noite = pelaHora && deNoite(m.hora, noiteDe, noiteAte)
        val baixo = !noite && peloVolume && m.baixo
        if (c == null && !noite && !baixo) return guarda?.let { Alvo(RESERVA, mapOf(Item.Equalizador to it)) }
        val base = (if (c != null) tabela[c] ?: CATEGORIAS.getValue(c) else guarda?.bandas() ?: m.minha) ?: return null
        val curva = when {
            noite -> soma(base, NOITE)
            baixo && c != VOZ -> soma(base, BAIXINHO)
            else -> base
        }
        val nome = listOfNotNull(c ?: RESERVA.takeIf { guarda != null }, "noite".takeIf { noite }, "baixo".takeIf { baixo }).joinToString("+")
        val rapido = if (c == FILME || c == JOGO) mapOf(Item.BaixaLatencia to JsonPrimitive(true)) else emptyMap()
        return Alvo(nome, mapOf(Item.Equalizador to curva.emJson()) + rapido)
    }

    private fun curvaReserva(salvas: Map<String, List<Int>>): JsonElement? = when {
        reserva.startsWith("eq:") -> reserva.drop(3).toIntOrNull()?.takeIf { it in PRONTOS.indices }?.let(::JsonPrimitive)
        reserva.startsWith("curva:") -> salvas[reserva.drop(6)]?.let { it.emJson() }
        else -> null
    }

    private companion object {
        val FALADOS = setOf(FILME, JOGO, VOZ)
    }
}

data class Momento(val categoria: String? = null, val hora: Int = 12, val baixo: Boolean = false, val minha: List<Int>? = null)

data class Alvo(val nome: String, val ajustes: Map<Item, JsonElement>)

fun deNoite(hora: Int, de: Int, ate: Int) = if (de <= ate) hora in de until ate else hora >= de || hora < ate

fun volumeBaixo(porcento: Int, estava: Boolean) = porcento < if (estava) ACIMA else ABAIXO

private fun soma(a: List<Int>, b: List<Int>) = a.zip(b) { x, y -> (x + y).coerceIn(-10, 10) }

fun List<Int>.emJson() = JsonArray(map(::JsonPrimitive))

fun JsonElement.bandas(): List<Int>? = when (this) {
    is JsonArray -> mapNotNull { (it as? JsonPrimitive)?.intOrNull }.takeIf { it.size == 9 }
    is JsonPrimitive -> intOrNull?.let(PRONTOS::getOrNull)
    else -> null
}

@Serializable
data class Posta(val antes: JsonElement, val posto: JsonElement, val falta: Boolean = false)

class PassoAutomatico(val automatico: Automatico, val escreve: Map<Item, JsonElement>)

@Serializable
data class Automatico(val nome: String? = null, val postas: Map<Item, Posta> = emptyMap(), val solta: String? = null) {
    val naCurva get() = Item.Equalizador in postas

    fun passa(alvo: Alvo?, agora: Agora): PassoAutomatico {
        if (agora.valores[Item.Equalizador] == null) return PassoAutomatico(this, emptyMap())
        val ficam = postas.filter { (i, p) -> agora.valores[i].let { it == p.posto || p.falta && it == p.antes } }
        val mexeu = ficam.size < postas.size
        val solto = if (mexeu) nome else solta
        if (alvo != null && solto == alvo.nome) return PassoAutomatico(Automatico(nome, ficam, solto), emptyMap())
        val novas = alvo?.ajustes.orEmpty().mapValues { (i, v) -> Posta(ficam[i]?.antes ?: agora.valores.getValue(i), v) }
        val volta = ficam.filterKeys { it !in novas }.mapValues { it.value.antes }
        val quer = volta + novas.mapValues { it.value.posto }
        return PassoAutomatico(Automatico(alvo?.nome, novas), quer.filter { (i, v) -> agora.valores[i] != v })
    }

    fun ficou(anterior: Automatico, escritos: Map<Item, JsonElement>, confirmados: Set<Item>): Automatico {
        val faltam = (escritos.keys - confirmados).mapNotNull { i -> (postas[i]?.copy(falta = true) ?: anterior.postas[i])?.let { i to it } }
        return copy(postas = postas + faltam)
    }

    fun base(eq: JsonElement) = postas[Item.Equalizador]?.takeIf { it.posto == eq }?.antes ?: eq

    fun porBaixo(pedido: Map<Item, JsonElement>): Pair<Automatico, Map<Item, JsonElement>> {
        val meus = pedido.filterKeys { it in postas }
        val novas = postas.mapValues { (i, p) ->
            val v = meus[i] ?: return@mapValues p
            p.copy(antes = if (v == MINHA && p.antes is JsonArray) p.antes else v)
        }
        return copy(postas = novas) to pedido - meus.keys
    }
}
