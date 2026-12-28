package br.meusbuds.nucleo

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private val NOMES = mapOf(
    "modo" to Item.Modo, "eq" to Item.Equalizador, "conversa" to Item.Conversa, "sirene" to Item.Sirene, "volume_adaptativo" to Item.VolumeAdaptativo,
    "baixa_latencia" to Item.BaixaLatencia, "propria_voz" to Item.PropriaVoz,
)
private val CAMADAS = Camada.entries.associateBy { it.name.lowercase() }

private fun JsonElement.itens() = jsonObject.entries.associate { (k, v) -> NOMES.getValue(k) to v }

private class Ensaio(inicio: Map<Item, JsonElement>) {
    val valores = inicio.toMutableMap()
    var pilha = Pilha()
    private var ligado = true
    private var noOuvido = 2
    private val recusados = mutableSetOf<Item>()

    private fun agora(): Agora {
        val lados = List(2) { Lado(lugar = if (it < noOuvido) Lugar.NoOuvido else Lugar.Fora) }
        val e = Estado(lados[0], lados[1])
        return Agora(if (ligado) valores.toMap() else emptyMap(), e::cabe)
    }

    private fun faz(p: Passo) {
        val antes = pilha
        pilha = p.pilha
        if (p.escreve.isEmpty()) return
        valores += p.escreve.filterKeys { it !in recusados }
        pilha = pilha.ficou(antes, p.escreve, agora())
    }

    fun passo(p: JsonObject) {
        val (o, v) = p.entries.first()
        when (o) {
            "aparelho" -> faz(pilha.doAparelho(v.itens(), agora()))
            "mao" -> valores += v.itens()
            "recusa" -> recusados += NOMES.getValue(v.jsonPrimitive.content)
            "aceita" -> recusados.clear()
            "desconecta" -> { ligado = false; pilha = pilha.desligou() }
            "conecta" -> { ligado = true; faz(pilha.passa(agora())) }
            "ouvido" -> { noOuvido = v.jsonPrimitive.int; faz(pilha.passa(agora())) }
            "passa" -> faz(pilha.passa(agora()))
            "reabre" -> { pilha = Guardado.le(Guardado(pilha = pilha).escrito()).pilha.aoAbrir(); faz(pilha.passa(agora())) }
            "vale" -> v.itens().forEach { (i, x) -> assertEquals("$i", x, valores[i]) }
            "limpa" -> assertEquals(Pilha(), pilha)
            else -> faz(pilha.poe(agora(), Mudanca(CAMADAS.getValue(o), v.itens(), if ("mesma" in p) "a" else if (o == "economia") "a" else null)))
        }
    }
}

class PilhaTeste {
    @Test fun `casos iguais aos do computador`() {
        val casos = Json.parseToJsonElement(File("../../app/nucleo/casos/camadas.json").readText()).jsonArray
        assertTrue(casos.size > 15)
        for (c in casos) {
            val e = Ensaio(c.jsonObject.getValue("inicio").itens())
            c.jsonObject.getValue("passos").jsonArray.forEachIndexed { n, p ->
                runCatching { e.passo(p.jsonObject) }.onFailure { throw AssertionError("${c.jsonObject["nome"]}, passo $n $p: ${it.message}\n${e.pilha}", it) }
            }
        }
    }

    private fun comPerfil(): Pair<Pilha, (Int, Int) -> Agora> {
        fun agora(modo: Int, noOuvido: Int = 2): Agora {
            val lados = List(2) { Lado(lugar = if (it < noOuvido) Lugar.NoOuvido else Lugar.Fora) }
            return Agora(mapOf(Item.Modo to JsonPrimitive(modo), Item.NivelAnc to JsonPrimitive(4)), Estado(lados[0], lados[1])::cabe)
        }
        val casa = Mudanca(Camada.Perfil, mapOf(Item.Modo to JsonPrimitive(1), Item.NivelAnc to JsonPrimitive(4)))
        return Pilha().poe(agora(1), casa).pilha to ::agora
    }

    @Test fun `o modo escolhido a mao continua depois de o fone cair ou o app reabrir`() {
        val (casa, agora) = comPerfil()
        val mudou = casa.percebeu(agora(2, 2)).passa(agora(2, 2))
        assertEquals("mudar à mão não escreve nada", emptyMap<Item, JsonElement>(), mudou.escreve)
        for (volta in listOf(mudou.pilha.desligou(), Guardado.le(Guardado(pilha = mudou.pilha).escrito()).pilha.aoAbrir())) {
            assertEquals(emptyMap<Item, JsonElement>(), volta.passa(agora(2, 2)).escreve)
        }
        val outraVez = mudou.pilha.poe(agora(2, 2), Mudanca(Camada.Perfil), Mudanca(Camada.Automatico)).pilha
        assertEquals("escolher o perfil de novo volta a valer", JsonPrimitive(1), outraVez.poe(agora(2, 2), Mudanca(Camada.Perfil, casa.camadas.getValue(Camada.Perfil))).escreve[Item.Modo])
    }

    @Test fun `tirar um fone nao conta como escolha`() {
        val (casa, agora) = comPerfil()
        for ((modo, noOuvido) in listOf(2 to 1, 0 to 0)) assertEquals(casa, casa.percebeu(agora(modo, noOuvido)))
        assertEquals(casa, casa.percebeu(agora(1, 2)))
        assertEquals(mapOf<Item, JsonElement>(Item.Modo to JsonPrimitive(1)), casa.desligou().passa(agora(2, 2)).escreve)
    }

    private fun velho(texto: String) = Guardado.le(texto)

    @Test fun `arquivo da versao 0_1_11 com perfil e chamada vira pilha`() {
        val g = velho(
            """{"perfil":"Casa","quem":"PorLugar","camadas":{"perfil":{"Modo":3,"Equalizador":2,"TrocaAutomatica":false},"chamada":{"Modo":2,"PropriaVoz":true},
            "presos":{"Modo":{"antes":1,"posto":2,"mao":0},"Equalizador":{"antes":[1,2,3,0,0,0,0,0,0],"posto":2},"PropriaVoz":{"antes":false,"posto":true},"TrocaAutomatica":{"antes":true,"posto":false}}},
            "automatico":{}}""",
        )
        assertEquals("Casa" to Quem.PorLugar, g.perfil to g.quem)
        assertEquals(setOf(Camada.Chamada, Camada.Perfil), g.pilha.camadas.keys)
        assertEquals(mapOf(Camada.Perfil to setOf(Item.Modo)), g.pilha.soltos)
        val agora = Agora(mapOf(Item.Modo to JsonPrimitive(2), Item.Equalizador to JsonPrimitive(2), Item.PropriaVoz to JsonPrimitive(true), Item.TrocaAutomatica to JsonPrimitive(false)))
        val semChamada = g.pilha.poe(agora, Mudanca(Camada.Chamada))
        assertEquals("a mão continua valendo por baixo da chamada", mapOf<Item, JsonElement>(Item.Modo to JsonPrimitive(0), Item.PropriaVoz to JsonPrimitive(false)), semChamada.escreve)
        val livre = Agora(agora.valores + semChamada.escreve)
        val semPerfil = semChamada.pilha.poe(livre, Mudanca(Camada.Perfil))
        assertEquals(mapOf(Item.Equalizador to listOf(1, 2, 3, 0, 0, 0, 0, 0, 0).emJson(), Item.TrocaAutomatica to JsonPrimitive(true)), semPerfil.escreve)
        assertEquals(Pilha(), semPerfil.pilha)
        assertEquals("o arquivo novo é lido como está", g, velho(g.escrito()))
    }

    @Test fun `arquivo da versao 0_1_11 com som inteligente vira pilha`() {
        val rock = CATEGORIAS.getValue("rock").emJson()
        val g = velho("""{"automatico":{"nome":"rock","postas":{"Equalizador":{"antes":3,"posto":$rock}}},"semEstilo":0}""")
        assertEquals(JsonPrimitive(0), g.semEstilo)
        val agora = Agora(mapOf(Item.Equalizador to rock))
        assertTrue(g.pilha.mandaNa(Camada.Automatico, Item.Equalizador))
        assertTrue(g.pilha.poe(agora, Mudanca(Camada.Automatico, mapOf(Item.Equalizador to rock), "rock")).escreve.isEmpty())
        val fim = g.pilha.poe(agora, Mudanca(Camada.Automatico))
        assertEquals(mapOf<Item, JsonElement>(Item.Equalizador to JsonPrimitive(3)), fim.escreve)
        assertEquals(Pilha(), fim.pilha)
        val solta = velho("""{"automatico":{"nome":"rock","postas":{},"solta":"rock"}}""").pilha
        val aMao = Agora(mapOf(Item.Equalizador to JsonPrimitive(5)))
        val segue = solta.poe(aMao, Mudanca(Camada.Automatico, mapOf(Item.Equalizador to rock), "rock"))
        assertTrue("a mão de antes da atualização vale", segue.escreve.isEmpty())
        assertEquals(rock, segue.pilha.poe(aMao, Mudanca(Camada.Automatico, mapOf(Item.Equalizador to rock), "jazz")).escreve[Item.Equalizador])
    }

    @Test fun `perfil entra no lugar do som inteligente sem valor intermediario`() {
        val agora = Agora(mapOf(Item.Equalizador to JsonPrimitive(0)))
        val rock = CATEGORIAS.getValue("rock").emJson()
        val com = agora.valores + agora.let { Pilha().poe(it, Mudanca(Camada.Automatico, mapOf(Item.Equalizador to rock), "rock")).escreve }
        val p = Pilha().poe(agora, Mudanca(Camada.Automatico, mapOf(Item.Equalizador to rock), "rock")).pilha
        val q = p.poe(Agora(com), Mudanca(Camada.Automatico), Mudanca(Camada.Perfil, mapOf(Item.Equalizador to JsonPrimitive(4))))
        assertEquals(mapOf<Item, JsonElement>(Item.Equalizador to JsonPrimitive(4)), q.escreve)
        val fim = q.pilha.poe(Agora(q.escreve), Mudanca(Camada.Perfil))
        assertEquals(mapOf<Item, JsonElement>(Item.Equalizador to JsonPrimitive(0)), fim.escreve)
        assertEquals(Pilha(), fim.pilha)
    }
}
