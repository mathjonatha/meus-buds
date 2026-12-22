package br.meusbuds.nucleo

class Leitor(private val canal: Canal) {
    private var fila = IntArray(0)

    private sealed interface Tentativa {
        class Inteiro(val quadro: Quadro, val total: Int) : Tentativa
        data object Incompleto : Tentativa
        data object Invalido : Tentativa
    }

    fun alimenta(bytes: ByteArray, quantos: Int = bytes.size): List<Quadro> {
        fila += IntArray(quantos) { bytes[it].toInt() and 0xFF }
        val saida = mutableListOf<Quadro>()
        while (true) {
            val pula = when (val t = tenta(0)) {
                is Tentativa.Inteiro -> t.total.also { saida += t.quadro }
                Tentativa.Invalido -> proximoInicio(1) ?: fila.size
                Tentativa.Incompleto -> inteiroAdiante() ?: break
            }
            fila = fila.copyOfRange(pula, fila.size)
        }
        return saida
    }

    private fun proximoInicio(de: Int) = (de until fila.size).firstOrNull { fila[it] == canal.inicio }

    private fun inteiroAdiante(): Int? {
        var de = 1
        while (true) {
            val p = proximoInicio(de) ?: return null
            if (tenta(p) is Tentativa.Inteiro) return p
            de = p + 1
        }
    }

    private fun tenta(pos: Int): Tentativa {
        val resta = fila.size - pos
        if (resta <= 0) return Tentativa.Incompleto
        if (fila[pos] != canal.inicio) return Tentativa.Invalido
        if (resta < 3) return Tentativa.Incompleto
        val cabecalho = fila[pos + 1] or (fila[pos + 2] shl 8)
        val tamanho = cabecalho and 0x3FF
        if (tamanho < 3) return Tentativa.Invalido
        val total = tamanho + 4
        if (resta < total) return Tentativa.Incompleto
        val corpo = fila.copyOfRange(pos + 3, pos + tamanho + 1)
        val crc = fila[pos + tamanho + 1] or (fila[pos + tamanho + 2] shl 8)
        if (fila[pos + total - 1] != canal.fim || crc16(corpo) != crc) return Tentativa.Invalido
        val q = Quadro(corpo[0], corpo.copyOfRange(1, corpo.size), cabecalho and 0x2000 != 0)
        return Tentativa.Inteiro(q, total)
    }
}
