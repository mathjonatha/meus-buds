package br.meusbuds.nucleo

private fun IntArray.texto(de: Int, ate: Int) =
    slice(de until ate).filter { it in 0x20..0x7E }.joinToString("") { it.toChar().toString() }.trim().ifEmpty { null }

private fun IntArray.curto(o: Int) = if (o + 1 < size) (this[o] or (this[o + 1] shl 8)).toShort().toInt() else null

private fun IntArray.longo(o: Int) = (o until o + 8).fold(0L) { n, i -> (n shl 8) or this[i].toLong() }

internal fun Informacoes.com(id: Int, p: IntArray): Informacoes? = when {
    id == 0x29 && p.size >= 22 -> copy(serieE = p.texto(0, 11), serieD = p.texto(11, 22))
    id == 0x68 && p.size >= 40 -> copy(firmwareE = p.texto(0, 20), firmwareD = p.texto(20, 40))
    id == 0xCD && p.size >= 27 -> copy(estojoVersao = p.texto(0, 13))
    id == 0xCE && p.size >= 16 -> copy(ciclosE = p.longo(0) / 10_000, ciclosD = p.longo(p.size - 8) / 10_000)
    id == 0x26 && p.size >= 22 + 49 -> {
        fun temperatura(o: Int) = p.curto(20 + o)?.let { it * 0.1 }?.takeIf { it in -20.0..80.0 }
        fun tensao(o: Int) = p.curto(20 + o)?.let { it * 0.01 }?.takeIf { it in 2.0..5.5 }
        copy(
            hardware = "rev%X.%X".format(p[1] shr 4, p[1] and 15),
            temperaturaE = temperatura(35), temperaturaD = temperatura(37),
            tensaoE = tensao(41), tensaoD = tensao(47),
            firmwareE = firmwareE ?: p.texto(2, 22),
        )
    }
    else -> null
}
