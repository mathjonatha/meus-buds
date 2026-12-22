package br.meusbuds.nucleo

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sign

private const val JOELHO = 0.7f

internal fun protege(x: Float): Float {
    val a = abs(x)
    if (a <= JOELHO) return x
    val sobra = 1 - JOELHO
    return sign(x) * (JOELHO + sobra * (1 - exp(-(a - JOELHO) / sobra))).coerceAtMost(.99f)
}

fun trataEscuta(bloco: ShortArray, quantos: Int, volume: Float, entrada: Float) {
    for (i in 0 until quantos) bloco[i] = (protege(bloco[i] / 32768f * volume * entrada) * 32767).toInt().toShort()
}
