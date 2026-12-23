package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min

private const val GUARDA = 24
private const val ANTES = 6
private const val SALTO = 5
private const val PARADO = 60 * 60L
private const val GASTO_MINIMO = 30L
private const val TEMPO_MINIMO = 2 * 60 * 60L

@Serializable
data class Soma(val gasto: Long = 0, val segundos: Long = 0) {
    operator fun plus(s: Soma) = Soma(gasto + s.gasto, segundos + s.segundos)
    val vale get() = gasto >= GASTO_MINIMO && segundos >= TEMPO_MINIMO
    val minutos get() = (100 * segundos + 300 * gasto) / (600 * gasto) * 10
}

@Serializable
data class Mes(val mes: String, val e: Soma = Soma(), val d: Soma = Soma())

enum class Rapido { Esquerdo, Direito }

data class Antes(val meses: Int, val e: Long, val d: Long)

data class Resultado(val e: Long, val d: Long, val rapido: Rapido? = null, val antes: Antes? = null)

class Medidor {
    private data class Trecho(val nivel: Int, val desde: Long?, val visto: Long)

    private val trechos = arrayOfNulls<Trecho>(2)

    fun passo(meses: List<Mes>, e: Estado, t: Long, mes: String): List<Mes>? {
        var novos: List<Mes>? = null
        listOf(e.esquerdo, e.direito).forEachIndexed { i, lado ->
            val nivel = lado.bateria?.takeIf { e.sincronizado && lado.lugar == Lugar.NoOuvido && !lado.carregando }
            mede(i, nivel, t)?.let { novos = guarda(novos ?: meses, mes, i, it) }
        }
        return novos
    }

    private fun mede(i: Int, nivel: Int?, t: Long): Soma? {
        val a = trechos[i]
        if (nivel == null || a == null || t < a.visto || a.nivel - nivel !in 0..SALTO) {
            trechos[i] = nivel?.let { Trecho(it, null, t) }
            return null
        }
        val desde = a.desde?.takeIf { t - it <= PARADO }
        if (nivel == a.nivel) {
            trechos[i] = Trecho(nivel, desde, t)
            return null
        }
        trechos[i] = Trecho(nivel, t, t)
        return desde?.let { Soma((a.nivel - nivel).toLong(), t - it) }
    }
}

private fun guarda(meses: List<Mes>, mes: String, lado: Int, s: Soma): List<Mes> {
    val antigo = meses.find { it.mes == mes }
    val base = antigo ?: Mes(mes)
    val novo = if (lado == 0) base.copy(e = base.e + s) else base.copy(d = base.d + s)
    val todos = if (antigo == null) meses + novo else meses.map { if (it === antigo) novo else it }
    return todos.filter { numero(mes) - numero(it.mes) < GUARDA }
}

private fun numero(mes: String) = runCatching { mes.split('-').let { (a, m) -> a.toInt() * 12 + m.toInt() - 1 } }.getOrDefault(0)

private fun trio(meses: List<Mes>, fim: Int): Pair<Soma, Soma>? {
    val dele = meses.filter { fim - numero(it.mes) in 0..2 }
    val e = dele.fold(Soma()) { s, m -> s + m.e }
    val d = dele.fold(Soma()) { s, m -> s + m.d }
    return (e to d).takeIf { e.vale && d.vale }
}

fun calcula(meses: List<Mes>, mes: String): Resultado? {
    val atual = numero(mes)
    val (e, d) = trio(meses, atual) ?: return null
    val a = e.gasto * d.segundos
    val b = d.gasto * e.segundos
    val rapido = if (max(a, b) * 5 < min(a, b) * 6) null else if (a > b) Rapido.Esquerdo else Rapido.Direito
    val antes = (meses.minOf { numero(it.mes) }..atual - ANTES).firstNotNullOfOrNull { fim ->
        trio(meses, fim)?.let { (ea, da) -> Antes(atual - fim, ea.minutos, da.minutos) }
    }
    return Resultado(e.minutos, d.minutos, rapido, antes)
}
