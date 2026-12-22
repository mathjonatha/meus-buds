package br.meusbuds.nucleo

import java.util.UUID

enum class Canal(val uuid: UUID, internal val inicio: Int, internal val fim: Int) {
    Ajustes(UUID.fromString("2e73a4ad-332d-41fc-90e2-16bef06523f2"), 0xFD, 0xDD),

    Troca(UUID.fromString("f8620674-a1ed-41ab-a8b9-de9ad655729d"), 0xFC, 0xCC),
}

class Quadro(val id: Int, val dados: IntArray, val fragmento: Boolean = false)

private const val TAMANHO = 0x3FF

internal fun crc16(corpo: IntArray): Int = corpo.fold(0) { crc, b ->
    (0 until 8).fold(crc xor (b shl 8)) { c, _ ->
        (if (c and 0x8000 != 0) (c shl 1) xor 0x1021 else c shl 1) and 0xFFFF
    }
}

internal fun monta(canal: Canal, corpo: IntArray, sinais: Int = 0): ByteArray {
    val tamanho = corpo.size + 2
    require(tamanho <= TAMANHO) { "corpo grande demais" }
    val cabecalho = tamanho or sinais
    val crc = crc16(corpo)
    val q = intArrayOf(canal.inicio, cabecalho and 0xFF, cabecalho shr 8) + corpo +
        intArrayOf(crc and 0xFF, crc shr 8, canal.fim)
    return ByteArray(q.size) { q[it].toByte() }
}
