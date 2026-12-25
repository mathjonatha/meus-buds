package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ConteudoTeste {
    private fun t(titulo: String, artista: String = "", pacote: String = "", genero: String = "") = Tocando(titulo, artista, genero, pacote)

    @Test fun `generos nos tres idiomas`() {
        mapOf(
            "Hard rock" to "rock", "Sertanejo" to "brasileira", "Hip-Hop/Rap" to "urbana", "R&B/Soul" to "urbana", "Clássica" to "classica",
            "Electronic" to "eletronica", "Eletrônica" to "eletronica", "Pop latino" to "pop", "K-Pop" to "pop", "MPB" to "brasileira",
            "Trilha sonora" to FILME, "Jazz" to "jazz", "Dance" to "eletronica",
        ).forEach { (g, c) -> assertEquals(g, c, doGenero(g)) }
        listOf("New Age", "Ligeira", "", "Worldwide").forEach { assertNull(it, doGenero(it)) }
    }

    @Test fun `regras sem internet`() {
        assertEquals(FILME, pelaRegra(t("Interestelar | Trailer Dublado", "Warner"))?.categoria)
        assertEquals(VOZ, pelaRegra(t("Podcast do Zé #12"))?.categoria)
        assertEquals(FILME, pelaRegra(t("Qualquer", pacote = "com.netflix.mediaclient"))?.categoria)
        assertEquals(VOZ, pelaRegra(t("Qualquer", pacote = "com.audible.application"))?.categoria)
        assertEquals("rock", pelaRegra(t("x", "y", genero = "Metal"))?.categoria)
        assertNull(pelaRegra(t("Back In Black", "AC/DC", "com.spotify.music")))
        assertNull("não confunde com aula", pelaRegra(t("Paula", "Zoé")))
    }

    @Test fun `catalogo so vale com o mesmo artista`() {
        val r = """{"results":[{"artistName":"Johann Debussy","trackName":"Clair De Lune","primaryGenreName":"Rock"},
            {"artistName":"AC/DC","trackName":"Back In Black","primaryGenreName":"Hard rock"}]}"""
        assertNull(doCatalogo(r, t("Clair de Lune", "Claude Debussy")))
        assertEquals("rock", doCatalogo(r, t("Back In Black", "AC/DC"))?.categoria)
        assertEquals("rock", doCatalogo(r, t("AC/DC - Back In Black (Official Video)", "acdcVEVO"))?.categoria)
        listOf("{}", "", "[]", "{\"results\":[1,null,{}]}").forEach { assertNull(it, doCatalogo(it, t("a", "b"))) }
        assertNull(doCatalogo(r, t("", "AC/DC")))
    }

    @Test fun `a mesma musica tem a mesma chave`() = assertEquals(t("Evidências ", "Chitãozinho & Xororó").chave, t("EVIDENCIAS", "chitaozinho  xororo").chave)
}
