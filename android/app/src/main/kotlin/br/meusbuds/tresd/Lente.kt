package br.meusbuds.tresd

import kotlin.math.max
import kotlin.math.tan

internal object Lente {
    const val ABERTURA = 9.0
    private val meia = tan(Math.toRadians(ABERTURA / 2))
    private val referencia = tan(Math.toRadians(13.0))

    fun distancia(deLado: Boolean, proporcao: Double): Double {
        val (perto, largura) = if (deLado) 7.6 to 1.45 else 9.0 to 2.75
        return max(perto, largura / (referencia * proporcao)) * referencia / meia
    }

    fun projeta(p: Ponto, camera: Double, proporcao: Double): Triple<Float, Float, Float> {
        val k = 1 / ((camera - p.z) * meia)
        return Triple((p.x * k / proporcao).toFloat(), (p.y * k).toFloat(), k.toFloat())
    }
}
