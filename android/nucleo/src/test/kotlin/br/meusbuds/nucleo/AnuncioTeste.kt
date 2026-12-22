package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AnuncioTeste {
    private val real = "0201181BFF7500420981021415062101493C0C016705BCB65700000000340010FF7500002E21F64774806552510005050A0942756473342050726F"

    @Test
    fun achaOBlocoCertoEntreOsDois() = assertEquals(Anuncio(0x0167, emUso = true, convida = false), Anuncio.le(bytes(real)))

    @Test
    fun ignoraOutrosEAnunciosCortados() {
        assertNull(Anuncio.le(bytes("02011810FF7500002E21F64774806552510005050A")))
        for (n in 0 until real.length / 2) Anuncio.le(bytes(real).copyOf(n))
        assertNull("estojo fechado", Anuncio.le(bytes(real.replace("01493C", "01C93C"))))
    }
}
