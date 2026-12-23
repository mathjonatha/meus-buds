package br.meusbuds.nucleo

fun alturas(modo: Int): List<Float> = when (modo) {
    1 -> listOf(.95f, .5f, .18f, .5f, .95f)
    2 -> listOf(.34f, .68f, 1f, .68f, .34f)
    3 -> listOf(.42f, .9f, .55f, 1f, .36f)
    else -> List(5) { .18f }
}

fun mistura(a: List<Float>, b: List<Float>, k: Float) = a.zip(b) { x, y -> x + (y - x) * k }
