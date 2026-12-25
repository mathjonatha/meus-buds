package br.meusbuds.pecas

import kotlin.math.abs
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

    class Linha {
        private var modo = 0
        private var raio = 0f
        private var dentro = 0f
        private var treme = 0f
        private var fase = 0f

        fun prepara(modo: Int, h: Float, t: Float, n: Float) = apply {
            this.modo = modo
            when (modo) {
                1 -> {
                    raio = .40f + .10f * n
                    dentro = .34f * (1 - n * .97f)
                    treme = (.35f + .3f * sin(t * 5 + h * 9)) * (.4f + .6f * n)
                }
                2 -> {
                    dentro = .45f + 1.05f * n
                    fase = t * 2.6f
                }
                3 -> {
                    raio = .38f + .08f * sin(t * .8f)
                    dentro = mistura(.10f, 1.25f, faixa(h, t))
                }
            }
        }

        fun forca(d: Float): Float = when (modo) {
            1 -> mistura(dentro, 1f, suave(raio - .10f, raio + .16f, d)) + if (abs(d - raio) < .22f) sino(d - raio, .055f) * treme else 0f
            2 -> .5f + (1 - d) * dentro * (.72f + .28f * sin(d * 7 + fase))
            3 -> mistura(dentro, .85f, suave(raio - .10f, raio + .22f, d))
            else -> .66f
        }
    }

    fun forca(modo: Int, d: Float, h: Float, t: Float, n: Float) = Linha().prepara(modo, h, t, n).forca(d)

    fun cor(modo: Int, h: Float, t: Float, n: Float) = when (modo) {
        1 -> .25f + .25f * n
        2 -> 1f
        3 -> faixa(h, t)
        else -> 0f
    }

    private val ritmos = floatArrayOf(1f, .8f, 1.7f, 1.15f)
    fun ritmo(modo: Int) = ritmos[modo]
}
