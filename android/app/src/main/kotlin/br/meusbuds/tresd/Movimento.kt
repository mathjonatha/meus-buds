package br.meusbuds.tresd

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

enum class Movimento(val nome: String, val legenda: String) {
    Um("1×", "Aperte as laterais uma vez"),
    Dois("2×", "Aperte as laterais duas vezes"),
    Tres("3×", "Aperte as laterais três vezes"),
    Segura("Segurar", "Aperte as laterais e segure"),
    Desliza("Deslizar", "Deslize o dedo pela lateral");

    val dura get() = when (this) { Segura -> 1.7f; Desliza -> 1.9f; else -> (ordinal + 1) * APERTO + .1f }

    internal companion object {
        const val APERTO = .34f
    }
}

class MarcaDoDedo {
    private var movimento: Movimento? = null
    private var t = 0f
    var forca = 0f
        private set
    var escala = 1f
        private set

    var z = APERTAR
        private set

    fun faz(m: Movimento) {
        movimento = m
        t = 0f
    }

    fun passo(dt: Float): Boolean {
        val m = movimento ?: return false
        t += dt
        z = APERTAR
        when (m) {
            Movimento.Segura -> {
                forca = minOf(1f, t / .18f, (m.dura - t) / .25f)
                escala = 1.25f - min(1f, t / .25f) * .45f
            }
            Movimento.Desliza -> {
                val k = (1 - cos(t / m.dura * PI.toFloat() * 2)) / 2
                z = .86f + (.3f - .86f) * k
                forca = minOf(1f, t / .2f, (m.dura - t) / .2f)
                escala = .85f
            }
            else -> {
                val onda = sin((t % Movimento.APERTO) / Movimento.APERTO * PI.toFloat())
                forca = if (t < m.dura - .1f) onda else 0f
                escala = 1.35f - onda * .5f
            }
        }
        forca = forca.coerceAtLeast(0f)
        if (t >= m.dura) {
            movimento = null
            forca = 0f
        }
        return true
    }

    private companion object {
        const val APERTAR = 1f
    }
}
