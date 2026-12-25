package br.meusbuds

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class LeituraTeste {
    private val tudo = ByteArray(20_000) { it.toByte() }

    @Test fun `le ate o limite e nada alem`() = listOf(0, 1, 8192, 8193, 20_000, 50_000).forEach {
        assertArrayEquals("$it", tudo.copyOf(minOf(it, tudo.size)), tudo.inputStream().leAte(it))
    }
}
