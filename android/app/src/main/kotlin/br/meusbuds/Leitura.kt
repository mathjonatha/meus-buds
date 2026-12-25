package br.meusbuds

import java.io.ByteArrayOutputStream
import java.io.InputStream

fun InputStream.leAte(limite: Int): ByteArray {
    val saida = ByteArrayOutputStream()
    val bloco = ByteArray(8192)
    while (saida.size() < limite) {
        val n = read(bloco, 0, minOf(bloco.size, limite - saida.size()))
        if (n < 0) break
        saida.write(bloco, 0, n)
    }
    return saida.toByteArray()
}
