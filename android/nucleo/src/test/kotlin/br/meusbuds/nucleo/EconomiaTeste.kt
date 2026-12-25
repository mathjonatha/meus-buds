package br.meusbuds.nucleo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.long
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class EconomiaTeste {
    private val ligada = Economia(ligada = true)

    @Test fun `casos iguais aos do computador`() {
        for (c in Json.parseToJsonElement(File("../../app/nucleo/casos/economia.json").readText()).jsonArray.map { it.jsonObject }) {
            val v = VigiaDaCarga()
            var s = Economizando()
            for (p in c.getValue("passos").jsonArray.map { it.jsonObject }) {
                fun sim(k: String, padrao: Boolean) = p[k]?.jsonPrimitive?.boolean ?: padrao
                if (sim("adia", false)) s = Economizando(adiada = true)
                val e = Economia(sim("ligada", true), p["nivel"]?.jsonPrimitive?.int ?: 20, if (p["itens"] == null) ligada.itens else emptySet())
                s = v.passo(s, e, p["menor"]?.jsonPrimitive?.intOrNull, sim("chamada", false), p.getValue("t").jsonPrimitive.long * 1000)
                assertEquals("${c["nome"]} $p", sim("ativa", false), s.ativa)
            }
        }
    }

    @Test fun `diz quanto falta para conferir de novo`() {
        val v = VigiaDaCarga()
        v.passo(Economizando(), ligada, 30, false, 0)
        assertNull(v.falta(0))
        v.passo(Economizando(), ligada, 20, false, 1000)
        assertEquals(10_000L, v.falta(1000))
        assertEquals(0L, v.falta(90_000))
    }

    @Test fun `menor carga so conta o fone fora do estojo e sem carregar`() {
        fun carga(e: Lado, d: Lado) = Estado(e, d).menorCarga()
        assertEquals(12, carga(Lado(12, Lugar.NoOuvido), Lado(30, Lugar.Fora)))
        assertEquals(30, carga(Lado(12, Lugar.NoEstojo), Lado(30, Lugar.NoOuvido)))
        assertEquals(30, carga(Lado(12, Lugar.NoOuvido, carregando = true), Lado(30, Lugar.NoOuvido)))
        assertNull(carga(Lado(12, Lugar.NoEstojo), Lado(9, Lugar.EstojoFechado)))
        assertNull(carga(Lado(), Lado()))
    }

    @Test fun `desliga so o escolhido e diz so o que estava ligado`() {
        assertEquals(setOf(Item.Modo, Item.Conversa, Item.VolumeAdaptativo, Item.Espacial), ligada.pedido().keys)
        val valores = Ajustes(modo = 1, conversa = true, sirene = true).valores()
        val p = Pilha().poe(Agora(valores), Mudanca(Camada.Economia, ligada.pedido(), "economia"))
        assertEquals(mapOf<Item, JsonElement>(Item.Modo to JsonPrimitive(0), Item.Conversa to JsonPrimitive(false)), p.escreve)
        assertEquals(listOf(ItemDaEconomia.Ruido, ItemDaEconomia.Voz), p.pilha.poupados(ligada, usaSensor = false))
        assertEquals(listOf(ItemDaEconomia.Ruido, ItemDaEconomia.Voz, ItemDaEconomia.Sensor), p.pilha.poupados(ligada, usaSensor = true))
        val aMao = p.pilha.poe(Agora(valores + p.escreve + (Item.Modo to JsonPrimitive(1))), Mudanca(Camada.Economia, ligada.pedido(), "economia"))
        assertEquals("ligou o ruído à mão", listOf(ItemDaEconomia.Voz), aMao.pilha.poupados(ligada, usaSensor = false))
        assertEquals(emptyMap<Item, JsonElement>(), aMao.escreve)
    }

    @Test fun `escolher outro item no meio nao desfaz a mao`() {
        val valores = Ajustes(modo = 1, conversa = true, sirene = true).valores()
        val p = Pilha().poe(Agora(valores), Mudanca(Camada.Economia, ligada.pedido(), "economia"))
        val mexido = valores + p.escreve + (Item.Modo to JsonPrimitive(2))
        val outros = ligada.copy(itens = setOf(ItemDaEconomia.Ruido, ItemDaEconomia.Sirene))
        val q = p.pilha.poe(Agora(mexido), Mudanca(Camada.Economia, outros.pedido(), "economia"))
        assertEquals(mapOf<Item, JsonElement>(Item.Conversa to JsonPrimitive(true), Item.Sirene to JsonPrimitive(false)), q.escreve)
    }

    @Test fun `estado da economia sobrevive ao fechar o app`() {
        val g = Guardado(economia = Economizando(ativa = true), pilha = Pilha().poe(Agora(Ajustes(modo = 1).valores()), Mudanca(Camada.Economia, ligada.pedido(), "economia")).pilha)
        assertEquals(g, Guardado.le(g.escrito()))
        assertEquals(Economia.NIVEIS.last, Economia(nivel = 90).certo().nivel)
    }
}
