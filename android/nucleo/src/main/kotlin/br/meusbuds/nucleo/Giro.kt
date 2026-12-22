package br.meusbuds.nucleo

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

data class Quaternio(val x: Double, val y: Double, val z: Double, val w: Double) {
    val conjugado get() = Quaternio(-x, -y, -z, w)
    operator fun unaryMinus() = Quaternio(-x, -y, -z, -w)
    operator fun times(b: Quaternio) = Quaternio(
        w * b.x + x * b.w + y * b.z - z * b.y,
        w * b.y - x * b.z + y * b.w + z * b.x,
        w * b.z + x * b.y - y * b.x + z * b.w,
        w * b.w - x * b.x - y * b.y - z * b.z,
    )
    val eixo get() = Eixo(x, y, z)
}

data class Eixo(val x: Double, val y: Double, val z: Double) {
    operator fun plus(b: Eixo) = Eixo(x + b.x, y + b.y, z + b.z)
    operator fun times(k: Double) = Eixo(x * k, y * k, z * k)
    infix fun escalar(b: Eixo) = x * b.x + y * b.y + z * b.z
    val norma get() = sqrt(this escalar this)
}

internal fun giro(a: Quaternio, b: Quaternio): Eixo {
    val d = (a.conjugado * b).let { if (it.w < 0) -it else it }
    val s = d.eixo.norma
    return d.eixo * (if (s < 1e-6) 0.0 else Math.toDegrees(2 * atan2(s, d.w)) / s)
}

fun aprendeEixo(leituras: List<Quaternio>): Eixo? {
    val g = leituras.zipWithNext(::giro).filter { it.norma < 45 }
    val total = g.sumOf { it.norma }
    if (total < 90) return null
    var e = g.maxBy { it.norma }
    repeat(30) {
        val n = g.fold(Eixo(0.0, 0.0, 0.0)) { s, v -> s + v * (v escalar e) }
        if (n.norma < 1e-6) return null
        e = n * (1 / n.norma)
    }
    return e.takeIf { g.sumOf { v -> abs(v escalar e) } / total > 0.8 }
}

internal fun cabeca(p: IntArray): Quaternio? {
    if (p.firstOrNull() != 32 || p.size < 9) return null
    val v = List(4) { (p[1 + it * 2] or (p[2 + it * 2] shl 8)).toShort() / 10_000.0 }
    val n = sqrt(v.sumOf { it * it })
    return if (n in 0.8..1.2) Quaternio(v[0] / n, v[1] / n, v[2] / n, v[3] / n) else null
}
