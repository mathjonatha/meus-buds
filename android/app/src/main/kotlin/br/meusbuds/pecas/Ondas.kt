package br.meusbuds.pecas

import kotlin.math.exp
import kotlin.math.sin

internal object Ondas {
    fun suave(a: Float, b: Float, v: Float): Float {
        val k = ((v - a) / (b - a)).coerceIn(0f, 1f)
        return k * k * (3 - 2 * k)
    }

    fun mistura(a: Float, b: Float, k: Float) = a + (b - a) * k
    fun sino(x: Float, largura: Float) = exp(-(x / largura) * (x / largura))

    private fun faixa(h: Float, t: Float) = sino(h - .5f - .3f * sin(t * .55f), .13f)

    fun forca(modo: Int, d: Float, h: Float, t: Float, n: Float): Float = when (modo) {
        1 -> {
            val r = .40f + .10f * n
            val treme = sino(d - r, .055f) * (.35f + .3f * sin(t * 5 + h * 9))
            mistura(.34f * (1 - n * .97f), 1f, suave(r - .10f, r + .16f, d)) + treme * (.4f + .6f * n)
        }
        2 -> .5f + (1 - d) * (.45f + 1.05f * n) * (.72f + .28f * sin(d * 7 + t * 2.6f))
        3 -> {
            val r = .38f + .08f * sin(t * .8f)
            mistura(mistura(.10f, 1.25f, faixa(h, t)), .85f, suave(r - .10f, r + .22f, d))
        }
        else -> .66f
    }

    fun cor(modo: Int, h: Float, t: Float, n: Float) = when (modo) {
        1 -> .25f + .25f * n
        2 -> 1f
        3 -> faixa(h, t)
        else -> 0f
    }

    fun ritmo(modo: Int) = floatArrayOf(1f, .8f, 1.7f, 1.15f)[modo]
}
