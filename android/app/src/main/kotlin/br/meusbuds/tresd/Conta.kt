package br.meusbuds.tresd

import br.meusbuds.nucleo.Quaternio
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin

data class Ponto(val x: Float, val y: Float, val z: Float) {
    operator fun plus(b: Ponto) = Ponto(x + b.x, y + b.y, z + b.z)
    operator fun times(k: Float) = Ponto(x * k, y * k, z * k)
}

fun mistura(a: Float, b: Float, k: Float) = a + (b - a) * k
fun mistura(a: Ponto, b: Ponto, k: Float) = a + (b + a * -1f) * k

private fun meio(graus: Float) = Math.toRadians(graus / 2.0)
fun giraX(g: Float) = Quaternio(sin(meio(g)), 0.0, 0.0, cos(meio(g)))
fun giraY(g: Float) = Quaternio(0.0, sin(meio(g)), 0.0, cos(meio(g)))
fun giraZ(g: Float) = Quaternio(0.0, 0.0, sin(meio(g)), cos(meio(g)))

fun Quaternio.gira(p: Ponto): Ponto {
    val r = this * Quaternio(p.x.toDouble(), p.y.toDouble(), p.z.toDouble(), 0.0) * conjugado
    return Ponto(r.x.toFloat(), r.y.toFloat(), r.z.toFloat())
}

fun mistura(a: Quaternio, b: Quaternio, k: Float): Quaternio {
    var c = a.x * b.x + a.y * b.y + a.z * b.z + a.w * b.w
    val alvo = if (c < 0) -b else b
    c = abs(c).coerceAtMost(1.0)
    val (pa, pb) = if (c > 0.9995) (1.0 - k) to k.toDouble() else {
        val t = acos(c)
        sin((1 - k) * t) / sin(t) to sin(k * t) / sin(t)
    }
    return Quaternio(a.x * pa + alvo.x * pb, a.y * pa + alvo.y * pb, a.z * pa + alvo.z * pb, a.w * pa + alvo.w * pb)
}

fun matriz(p: Ponto, q: Quaternio, tamanho: Float): FloatArray {
    val m = FloatArray(16)
    listOf(Ponto(1f, 0f, 0f), Ponto(0f, 1f, 0f), Ponto(0f, 0f, 1f)).forEachIndexed { i, eixo ->
        val e = q.gira(eixo) * tamanho
        m[i * 4] = e.x
        m[i * 4 + 1] = e.y
        m[i * 4 + 2] = e.z
    }
    m[12] = p.x
    m[13] = p.y
    m[14] = p.z
    m[15] = 1f
    return m
}
