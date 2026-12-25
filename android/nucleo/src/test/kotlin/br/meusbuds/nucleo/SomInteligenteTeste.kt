package br.meusbuds.nucleo

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SomInteligenteTeste {
    private val minha = listOf(1, 2, 3, 0, 0, 0, 0, 0, 0)
    private fun j(l: List<Int>): JsonElement = JsonArray(l.map(::JsonPrimitive))
    private fun Alvo?.curva() = this?.ajustes?.get(Item.Equalizador)?.bandas()

    private inner class Fones(var eq: JsonElement = j(minha)) {
        var latencia = false
        var a = Pilha()
        var recusa = false
        var ligado = true

        fun vai(alvo: Alvo?): Set<Item> {
            val antes = a
            val valores = mapOf(Item.Equalizador to eq, Item.BaixaLatencia to JsonPrimitive(latencia))
            val agora = Agora(if (ligado) valores else emptyMap())
            val p = a.poe(agora, Mudanca(Camada.Automatico, alvo?.ajustes.orEmpty(), alvo?.nome))
            if (!recusa) p.escreve.forEach { (i, v) -> if (i == Item.Equalizador) eq = v else latencia = v == JsonPrimitive(true) }
            a = p.pilha.ficou(antes, p.escreve, Agora(mapOf(Item.Equalizador to eq, Item.BaixaLatencia to JsonPrimitive(latencia))))
            return p.escreve.keys
        }

        fun aparelho(vararg pedido: Pair<Item, JsonElement>): Set<Item> {
            val valores = mapOf(Item.Equalizador to eq, Item.BaixaLatencia to JsonPrimitive(latencia), Item.Modo to JsonPrimitive(0))
            val p = a.doAparelho(mapOf(*pedido), Agora(valores))
            a = p.pilha
            return p.escreve.keys
        }

        fun base() = a.base(Item.Equalizador, eq)
    }

    private val tudo = SomInteligente(pelaMusica = true, soMusica = false)
    private fun alvo(c: String?, r: SomInteligente = tudo) = r.alvo(Momento(c, minha = minha), emptyMap())

    @Test fun `a noite atravessa a meia noite`() {
        assertTrue(listOf(22, 23, 0, 6).all { deNoite(it, 22, 7) })
        assertFalse(listOf(7, 12, 21).any { deNoite(it, 22, 7) })
        assertTrue(deNoite(1, 0, 6) && !deNoite(6, 0, 6) && !deNoite(5, 8, 8))
    }

    @Test fun `volume baixo nao fica trocando na beirada`() {
        assertTrue(volumeBaixo(24, false) && volumeBaixo(30, true))
        assertFalse(volumeBaixo(30, false) || volumeBaixo(32, true))
    }

    @Test fun `so com musica filme jogo e podcast usam a reserva`() {
        val r = SomInteligente(pelaMusica = true, reserva = "eq:1")
        listOf(FILME, JOGO, VOZ, null, "inventada").forEach { assertEquals(it, PRONTOS[1], alvo(it, r).curva()) }
        assertEquals(CATEGORIAS["rock"], alvo("rock", r).curva())
        assertNull(alvo(FILME, r.copy(reserva = "")))
        assertEquals(minha, r.copy(reserva = "curva:Casa").alvo(Momento(), mapOf("Casa" to minha)).curva())
        assertNull("curva apagada", r.copy(reserva = "curva:Casa").alvo(Momento(), emptyMap()))
        assertNull(alvo(null, r.copy(reserva = "eq:9")))
        assertNull("desligado", alvo("rock", SomInteligente(reserva = "eq:1")))
    }

    @Test fun `noite e volume somam sem passar do limite`() {
        val noite = SomInteligente(pelaHora = true).alvo(Momento(hora = 23, minha = List(9) { -9 }), emptyMap())
        assertEquals(-10, noite.curva()!![0])
        val baixo = SomInteligente(peloVolume = true)
        assertEquals(10, baixo.alvo(Momento(baixo = true, minha = List(9) { 9 }), emptyMap()).curva()!![0])
        assertNull(baixo.alvo(Momento(baixo = false, minha = minha), emptyMap()))
        assertNull("sem saber a curva da pessoa, não mexe", baixo.alvo(Momento(baixo = true), emptyMap()))
        assertEquals("a fala não ganha grave", CATEGORIAS[VOZ], tudo.copy(peloVolume = true).alvo(Momento(VOZ, baixo = true), emptyMap()).curva())
    }

    @Test fun `entra troca e devolve o que era`() {
        val f = Fones()
        f.vai(alvo("rock"))
        assertEquals(CATEGORIAS["rock"], f.eq.bandas())
        assertTrue(f.vai(alvo("rock")).isEmpty())
        f.vai(alvo(FILME))
        assertTrue(f.latencia)
        f.vai(alvo("jazz"))
        assertFalse(f.latencia)
        f.vai(null)
        assertEquals(j(minha), f.eq)
        assertEquals(Pilha(), f.a)
    }

    @Test fun `a mao vale ate o tipo mudar`() {
        val f = Fones()
        f.vai(alvo("rock"))
        f.eq = JsonPrimitive(2)
        repeat(3) { assertTrue(f.vai(alvo("rock")).isEmpty()) }
        assertFalse(f.a.naCurva)
        f.vai(alvo("jazz"))
        assertEquals(CATEGORIAS["jazz"], f.eq.bandas())
        f.vai(null)
        assertEquals("volta ao que a mão escolheu", JsonPrimitive(2), f.eq)
    }

    @Test fun `escolher outra regra vale na hora mesmo depois da mao`() {
        val f = Fones()
        val r = SomInteligente(pelaMusica = true, reserva = "eq:1")
        f.vai(alvo(null, r))
        f.eq = JsonPrimitive(3)
        f.vai(alvo(null, r))
        f.vai(alvo(null, r.copy(reserva = "eq:2")))
        assertEquals("sem avisar que a regra mudou, a mão vale", JsonPrimitive(3), f.eq)
        f.a = f.a.prende(Camada.Automatico)
        f.vai(alvo(null, r.copy(reserva = "eq:2")))
        assertEquals(JsonPrimitive(2), f.eq)
        f.vai(null)
        assertEquals(JsonPrimitive(3), f.eq)
    }

    @Test fun `mudar a mao e desligar nao desfaz a mao`() {
        val f = Fones()
        f.vai(alvo("rock"))
        f.eq = JsonPrimitive(3)
        f.vai(null)
        assertEquals(JsonPrimitive(3), f.eq)
    }

    @Test fun `sem fone espera e depois devolve`() {
        val f = Fones()
        f.vai(alvo("rock"))
        f.ligado = false
        assertTrue(f.vai(null).isEmpty())
        val lido = Guardado.le(Guardado(pilha = f.a).escrito()).pilha
        assertEquals(f.a, lido)
        f.ligado = true
        f.vai(null)
        assertEquals(j(minha), f.eq)
    }

    @Test fun `escrita recusada tenta de novo e nao perde o que era`() {
        val f = Fones()
        f.recusa = true
        f.vai(alvo("rock"))
        assertEquals(j(minha), f.eq)
        f.recusa = false
        f.vai(alvo("rock"))
        assertEquals(CATEGORIAS["rock"], f.eq.bandas())
        f.recusa = true
        f.vai(null)
        assertTrue(f.a.naCurva)
        f.recusa = false
        f.vai(null)
        assertEquals(j(minha), f.eq)
    }

    @Test fun `ajuste deste aparelho entra por baixo`() {
        val f = Fones()
        f.vai(alvo("rock"))
        assertEquals(setOf(Item.Modo), f.aparelho(Item.Equalizador to JsonPrimitive(1), Item.Modo to JsonPrimitive(2)))
        f.vai(null)
        assertEquals(JsonPrimitive(1), f.eq)
        f.eq = j(minha)
        f.vai(alvo("rock"))
        f.aparelho(Item.Equalizador to JsonPrimitive(7))
        f.vai(null)
        assertEquals("a minha continua sendo a minha", j(minha), f.eq)
    }

    @Test fun `imitacao fica por baixo da curva da musica`() {
        val f = Fones(ESTILOS.first { it.id == "sony-xm5" }.curva.emJson())
        assertEquals("sony-xm5", f.base().estilo()?.id)
        f.vai(alvo("rock"))
        assertNull(f.eq.estilo())
        assertEquals("sony-xm5", f.base().estilo()?.id)
        f.aparelho(Item.Equalizador to JsonPrimitive(2))
        assertNull(f.base().estilo())
        f.vai(null)
        assertEquals(JsonPrimitive(2), f.eq)
        assertNull(JsonPrimitive(7).estilo())
    }

    @Test fun `curvas iguais as do computador`() {
        val rust = File("../../app/src-tauri/src/ia/mod.rs").readText()
        fun lista(funcao: String) = Regex("""\b$funcao\("([^"]+)", [^\[]+\[([^]]+)]\)""").findAll(rust).associate { m -> m.groupValues[1] to m.groupValues[2].split(", ").map(String::toInt) }
        assertEquals(lista("c"), CATEGORIAS.toMap())
    }

    @Test fun `lista de fones confere`() {
        assertTrue(ESTILOS.size > 70)
        assertTrue(ESTILOS.all { e -> e.nome.isNotBlank() && e.curva.size == 9 && e.curva.all { it in -10..10 } })
        listOf<(Estilo) -> Any>({ it.id }, { it.nome }, { it.curva }).forEach { por -> assertEquals(ESTILOS.size, ESTILOS.distinctBy(por).size) }
        assertEquals(ESTILOS.map { it.nome.lowercase() }.sorted(), ESTILOS.map { it.nome.lowercase() })
    }

    @Test fun `procura aceita junto separado e com acento`() {
        fun nomes(t: String) = ESTILOS.filter { acha(it.nome, t) }.map { it.nome }
        assertEquals(listOf("Sony WF-1000XM5"), nomes("xm5"))
        assertEquals(listOf("Sony WF-1000XM6"), nomes("WF1000 xm6"))
        assertEquals(listOf("Sennheiser Momentum 5"), nomes("MÔMENTUM 5"))
        assertEquals(listOf("Sennheiser IE 200"), nomes("ie200"))
        assertEquals(emptyList<String>(), nomes("nao existe"))
        assertEquals(ESTILOS.size, nomes("").size)
    }

    @Test fun `guardado torto e arrumado`() {
        val c = SomInteligente(noiteDe = 40, noiteAte = -1, tabela = mapOf("rock" to minha, "x" to minha, "pop" to listOf(1), "jazz" to List(9) { 20 })).certo()
        assertEquals(SomInteligente(tabela = mapOf("rock" to minha)), c)
    }
}
