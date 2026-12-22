package br.meusbuds.nucleo

data class Anuncio(val cor: Int, val emUso: Boolean, val convida: Boolean) {
    companion object {
        const val NOME = "Buds4 Pro"
        private val BUDS4_PRO = 0x0167..0x0169

        fun le(cru: ByteArray): Anuncio? {
            fun v(i: Int) = cru[i].toInt() and 0xFF
            var i = 0
            while (i < cru.size) {
                val tamanho = v(i)
                val fim = i + 1 + tamanho
                if (tamanho == 0 || fim > cru.size) return null
                if (tamanho >= 21 && v(i + 1) == 0xFF && v(i + 2) == 0x75 && v(i + 3) == 0 && v(i + 4) == 0x42 && v(i + 5) == 0x09) {
                    return doBloco { v(i + 4 + it) }
                }
                i = fim
            }
            return null
        }

        private fun doBloco(v: (Int) -> Int): Anuncio? {
            val cor = (v(12) shl 8) or v(13)
            val situacao = v(9) shr 6
            if (cor !in BUDS4_PRO || situacao == 3) return null
            return Anuncio(cor, emUso = situacao == 1, convida = v(15) and 0x80 == 0)
        }
    }
}
