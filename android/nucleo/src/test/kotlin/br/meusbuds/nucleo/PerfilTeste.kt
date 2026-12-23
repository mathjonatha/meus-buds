package br.meusbuds.nucleo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerfilTeste {
    private val curva = listOf(-4, -3, 0, 2, 4, 4, 2, 0, -1)
    private val emLista = JsonArray(curva.map(::JsonPrimitive))

    @Test fun `vai para o arquivo e volta igual`() {
        val p = Perfil("Casa", modo = 2, nivel = 3, curva = curva, sirene = true, volume = 40, conversa = false, pausaAoTirar = false)
        assertEquals(p, Json.decodeFromString(Perfil.serializer(), Json.encodeToString(Perfil.serializer(), p)))
        assertEquals(Perfil("Rua"), Json.decodeFromString(Perfil.serializer(), """{"nome":"Rua"}"""))
    }

    @Test fun `o que vem fora da faixa vira nao mudar`() {
        val p = Perfil("Casa", modo = 9, nivel = 2, eq = 7, curva = listOf(1), volume = 101).confere()
        assertEquals(Perfil("Casa"), p)
        assertEquals(Perfil("Casa", modo = 1), Perfil("Casa", modo = 1, nivel = 5, eq = -1, volume = -1, curva = List(9) { 11 }).confere())
        val bom = Perfil("Casa", modo = 2, nivel = 0, eq = 5, volume = 100, propriaVoz = false)
        assertEquals(bom, bom.confere())
    }

    @Test fun `nivel sem o modo dele nao fica e a curva vence o pronto`() {
        assertNull(Perfil("a", nivel = 2).confere()!!.nivel)
        assertNull(Perfil("a", modo = 3, nivel = 2).confere()!!.nivel)
        assertEquals(Perfil("a", curva = curva), Perfil("a", eq = 2, curva = curva).confere())
    }

    @Test fun `o nome e limpo como o das curvas e sem nome e ignorado`() {
        assertNull(Perfil("  \u0007 ", modo = 1).confere())
        assertEquals("a".repeat(24), Perfil(" " + "a".repeat(30)).confere()!!.nome)
        val lista = listOf(Perfil(""), Perfil("Casa", modo = 1), Perfil(" Casa", modo = 2), Perfil("Rua"))
        assertEquals(listOf(Perfil("Casa", modo = 1), Perfil("Rua")), lista.conferidos())
    }

    @Test fun `so muda o que o perfil diz`() {
        assertTrue(Perfil("a").itens(15).isEmpty())
        assertEquals(
            mapOf(Item.Modo to JsonPrimitive(1), Item.NivelAnc to JsonPrimitive(3), Item.Equalizador to JsonPrimitive(2)),
            Perfil("a", modo = 1, nivel = 3, eq = 2).itens(15),
        )
        assertEquals(
            listOf(Item.Modo, Item.NivelAmbiente, Item.Equalizador, Item.BaixaLatencia, Item.VolumeMusica, Item.TrocaAutomatica),
            Perfil("a", modo = 2, nivel = 1, curva = curva, baixaLatencia = true, volume = 50, trocaAutomatica = false).itens(15).keys.toList(),
        )
        assertEquals(emLista, Perfil("a", curva = curva).itens(15)[Item.Equalizador])
        assertFalse(Item.NivelAnc in Perfil("a", nivel = 3).itens(15))
    }

    @Test fun `detectar e ouvir a propria voz sao itens diferentes`() {
        assertEquals(mapOf(Item.Conversa to JsonPrimitive(true), Item.PropriaVoz to JsonPrimitive(false)), Perfil("a", propriaVoz = false, conversa = true).itens(15))
        assertEquals(JsonPrimitive(true), Ajustes(conversa = true).valores()[Item.Conversa])
        assertEquals(JsonPrimitive(false), Ajustes(conversa = true).valores()[Item.PropriaVoz])
    }

    @Test fun `o volume vira degrau do aparelho sem passar do maximo`() {
        fun degrau(v: Int, max: Int) = Perfil("a", volume = v).itens(max)[Item.VolumeMusica]
        assertEquals(JsonPrimitive(0), degrau(0, 15))
        assertEquals(JsonPrimitive(8), degrau(50, 15))
        assertEquals(JsonPrimitive(15), degrau(100, 15))
        assertEquals(JsonPrimitive(150), degrau(100, 150))
        assertEquals(JsonPrimitive(15), degrau(300, 15))
    }

    @Test fun `o perfil do jeito que esta volta nos mesmos valores`() {
        val a = Ajustes(modo = 2, nivelAnc = 4, volumeAmbiente = 1, eq = 7, eqBandas = curva, propriaVoz = true)
        for (max in listOf(15, 25, 30)) for (degrau in 0..max) {
            val p = Perfil.doJeitoQueEsta("Casa", a, degrau, max, trocaAutomatica = true, pausaAoTirar = false)
            assertEquals(p, p.confere())
            assertEquals(JsonPrimitive(degrau), p.itens(max)[Item.VolumeMusica])
            p.itens(max).forEach { (item, v) -> a.valores()[item]?.let { assertEquals(item.name, it, v) } }
        }
        assertNull(Perfil.doJeitoQueEsta("Casa", a, 0, 0, trocaAutomatica = true, pausaAoTirar = false).volume)
    }

    @Test fun `equalizador pronto e curva sao o mesmo item`() {
        assertEquals(JsonPrimitive(3), Ajustes(eq = 3, eqBandas = curva).valores()[Item.Equalizador])
        assertEquals(emLista, Ajustes(eq = 7, eqBandas = curva).valores()[Item.Equalizador])
        assertEquals(JsonPrimitive(7), Ajustes(eq = 7).valores()[Item.Equalizador])
    }

    @Test fun `o modo so cabe como o fone aceita`() {
        fun estado(noOuvido: Int) = Estado(
            Lado(lugar = if (noOuvido > 0) Lugar.NoOuvido else Lugar.Fora), Lado(lugar = if (noOuvido > 1) Lugar.NoOuvido else Lugar.Fora),
        )
        fun cabem(n: Int) = (0..3).filter { estado(n).cabe(Item.Modo, JsonPrimitive(it)) }
        assertEquals(listOf(0), cabem(0))
        assertEquals(listOf(0, 2), cabem(1))
        assertEquals(listOf(0, 1, 2, 3), cabem(2))
        assertTrue(estado(0).cabe(Item.Equalizador, JsonPrimitive(3)))
    }

    @Test fun `o proximo perfil percorre todos e termina em nenhum`() {
        val lista = listOf(Perfil("a"), Perfil("b"))
        assertEquals("a", lista.depois(null)?.nome)
        assertEquals("b", lista.depois("a")?.nome)
        assertNull(lista.depois("b"))
        assertEquals("a", lista.depois("apagado")?.nome)
        assertNull(emptyList<Perfil>().depois(null))
    }
}
