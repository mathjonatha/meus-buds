package br.meusbuds.nucleo

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private fun j(v: Any) = when (v) {
    is Int -> JsonPrimitive(v)
    is Boolean -> JsonPrimitive(v)
    else -> JsonArray((v as List<*>).map { JsonPrimitive(it as Int) })
}

private fun mapa(vararg itens: Pair<Item, Any>) = itens.associate { (i, v) -> i to j(v) }

private class Mesa(vararg inicio: Pair<Item, Any>) {
    private val valores = mapa(*inicio).toMutableMap()
    var camadas = Camadas()
    var ligado = true
    var noOuvido = 2
    val enviados = mutableListOf<Pair<Item, JsonElement>>()

    private fun agora(): Agora {
        val lados = List(2) { Lado(lugar = if (it < noOuvido) Lugar.NoOuvido else Lugar.Fora) }
        val e = Estado(lados[0], lados[1])
        return Agora(valores.filterKeys { ligado || !it.pedeFones }, e::cabe)
    }

    private val recusados = mutableSetOf<Item>()
    var limite: Int? = null
    var saiAoMandar = false
    var caiAoMandar = false

    fun recusa(item: Item) {
        recusados += item
    }

    fun aceita() = recusados.clear()

    private fun faz(p: Passo) {
        val anterior = camadas
        camadas = p.camadas
        enviados += p.escreve.toList()
        if (p.escreve.isEmpty()) return
        if (saiAoMandar && Item.Modo in p.escreve) {
            saiAoMandar = false
            noOuvido = 0
            valores[Item.Modo] = j(0)
        } else if (caiAoMandar) {
            caiAoMandar = false
            ligado = false
        } else {
            for ((i, v) in p.escreve) if (i !in recusados) valores[i] = limite?.takeIf { i == Item.VolumeMusica }?.let(::j) ?: v
        }
        camadas = camadas.ficou(anterior, p.escreve, agora())
    }

    fun perfil(vararg pedido: Pair<Item, Any>) = faz(camadas.poe(Camada.Perfil, mapa(*pedido), agora()))
    fun chamada(vararg pedido: Pair<Item, Any>) = faz(camadas.poe(Camada.Chamada, mapa(*pedido), agora()))
    fun aparelho(vararg pedido: Pair<Item, Any>) = faz(camadas.doAparelho(mapa(*pedido), agora()))
    fun passa() = faz(camadas.passa(agora()))
    fun reabre() {
        camadas = Guardado.le(Guardado(camadas = camadas).escrito()).camadas.aoAbrir()
        passa()
    }

    fun desconecta() {
        ligado = false
        camadas = camadas.desligou()
    }

    fun conecta() {
        ligado = true
        passa()
    }

    fun tira() {
        noOuvido = 0
        valores[Item.Modo] = j(0)
        passa()
    }

    fun mao(item: Item, v: Any) {
        valores[item] = j(v)
        passa()
    }

    fun vale(vararg esperado: Pair<Item, Any>) = esperado.forEach { (i, v) -> assertEquals(i.name, j(v), valores[i]) }
    fun mandou(vararg esperado: Pair<Item, Any>) {
        assertEquals(esperado.map { (i, v) -> i to j(v) }, enviados.toList())
        enviados.clear()
    }

    fun limpa() = assertTrue(camadas.presos.toString(), camadas.presos.isEmpty())
}

class CamadasTeste {
    private val modo = Item.Modo
    private val voz = Item.PropriaVoz
    private val eq = Item.Equalizador
    private val nivel = Item.NivelAnc
    private val volume = Item.VolumeMusica
    private val troca = Item.TrocaAutomatica
    private val curva = listOf(-4, -3, 0, 2, 4, 4, 2, 0, -1)

    private fun mesa() = Mesa(modo to 1, voz to false, eq to 0, nivel to 2, volume to 4, troca to true)

    @Test fun `a reuniao poe e devolve`() = with(mesa()) {
        chamada(modo to 2, voz to true)
        mandou(modo to 2, voz to true)
        chamada()
        mandou(modo to 1, voz to false)
        limpa()
    }

    @Test fun `a reuniao nao segura o que ja estava como ela quer`() = with(mesa()) {
        chamada(modo to 1, voz to true)
        mandou(voz to true)
        aparelho(modo to 3)
        mandou(modo to 3)
        chamada()
        mandou(voz to false)
        vale(modo to 3)
        limpa()
    }

    @Test fun `o aparelho durante a reuniao so muda para onde se volta`() = with(mesa()) {
        chamada(modo to 2, voz to true)
        enviados.clear()
        aparelho(modo to 3, eq to 4)
        mandou(eq to 4)
        chamada()
        mandou(modo to 3, voz to false)
    }

    @Test fun `o que mudou a mao no meio da reuniao fica`() = with(mesa()) {
        chamada(modo to 2, voz to true)
        mao(modo, 3)
        enviados.clear()
        chamada()
        mandou(voz to false)
        vale(modo to 3)
        limpa()
    }

    @Test fun `os ajustes do aparelho sozinhos so escrevem o que difere`() = with(mesa()) {
        aparelho(modo to 1, eq to 3)
        mandou(eq to 3)
        limpa()
    }

    @Test fun `reuniao que cai com os fones nao devolve depois`() = with(mesa()) {
        chamada(modo to 2, voz to true)
        enviados.clear()
        desconecta()
        chamada()
        conecta()
        mandou()
        limpa()
    }

    @Test fun `a reuniao nao espera o modo que o fone recusa`() = with(mesa()) {
        noOuvido = 1
        chamada(modo to 3, voz to true)
        mandou(voz to true)
        noOuvido = 2
        passa()
        mandou()
        chamada()
        mandou(voz to false)
        vale(modo to 1)
        limpa()
    }

    @Test fun `perfil poe e devolve na ordem do envio`() = with(mesa()) {
        perfil(eq to curva, nivel to 4, modo to 2, troca to false)
        mandou(modo to 2, nivel to 4, eq to curva, troca to false)
        perfil()
        mandou(modo to 1, nivel to 2, eq to 0, troca to true)
        limpa()
    }

    @Test fun `troca direta entre perfis nao manda valor intermediario`() = with(mesa()) {
        perfil(modo to 2, voz to true)
        enviados.clear()
        perfil(modo to 3, eq to 2)
        mandou(modo to 3, eq to 2, voz to false)
        perfil()
        mandou(modo to 1, eq to 0)
        limpa()
    }

    @Test fun `troca de perfil depois de mudar a mao volta para o que foi mudado`() = with(mesa()) {
        perfil(modo to 2)
        mao(modo, 0)
        enviados.clear()
        perfil(modo to 3)
        mandou(modo to 3)
        perfil()
        mandou(modo to 0)
    }

    @Test fun `parar o perfil deixa o que foi mudado a mao`() = with(mesa()) {
        perfil(modo to 2, voz to true)
        mao(modo, 3)
        enviados.clear()
        perfil()
        mandou(voz to false)
        vale(modo to 3)
        limpa()
    }

    @Test fun `chamada passa por cima do perfil e volta para ele`() = with(mesa()) {
        perfil(modo to 3, eq to 2)
        enviados.clear()
        chamada(modo to 2, voz to true)
        mandou(modo to 2, voz to true)
        chamada()
        mandou(modo to 3, voz to false)
        perfil()
        mandou(modo to 1, eq to 0)
        limpa()
    }

    @Test fun `chamada por cima de mudanca a mao volta para ela e o perfil a deixa`() = with(mesa()) {
        perfil(modo to 3)
        mao(modo, 0)
        chamada(modo to 2)
        enviados.clear()
        chamada()
        mandou(modo to 0)
        perfil()
        mandou()
        vale(modo to 0)
        limpa()
    }

    @Test fun `mudanca a mao durante a chamada por cima do perfil fica`() = with(mesa()) {
        perfil(modo to 3)
        chamada(modo to 2)
        mao(modo, 0)
        enviados.clear()
        chamada()
        perfil()
        mandou()
        vale(modo to 0)
    }

    @Test fun `perfil que entra durante a chamada so vale depois dela`() = with(mesa()) {
        chamada(modo to 1, voz to true)
        enviados.clear()
        perfil(modo to 3, voz to false, eq to 2)
        mandou(eq to 2)
        chamada()
        mandou(modo to 3, voz to false)
        perfil()
        mandou(modo to 1, eq to 0)
        limpa()
    }

    @Test fun `perfil parado durante a chamada nao mexe no que e dela`() = with(mesa()) {
        perfil(modo to 3, eq to 2)
        chamada(modo to 2)
        enviados.clear()
        perfil()
        mandou(eq to 0)
        chamada()
        mandou(modo to 1)
        limpa()
    }

    @Test fun `perfil trocado durante a chamada entra quando ela acaba`() = with(mesa()) {
        perfil(modo to 3)
        chamada(modo to 2)
        enviados.clear()
        perfil(modo to 0)
        mandou()
        chamada()
        mandou(modo to 0)
        perfil()
        mandou(modo to 1)
    }

    @Test fun `o aparelho nao passa por cima do perfil, mesmo no que ja estava igual`() = with(mesa()) {
        perfil(modo to 1)
        mandou()
        aparelho(modo to 3)
        mandou()
        perfil()
        mandou(modo to 3)
    }

    @Test fun `o aparelho com perfil em uso so muda para onde se volta`() = with(mesa()) {
        perfil(modo to 2)
        enviados.clear()
        aparelho(modo to 3, eq to 5)
        mandou(eq to 5)
        perfil()
        mandou(modo to 3)
    }

    @Test fun `sem fones o aparelho vale ja e os fones entram na conexao`() = with(mesa()) {
        desconecta()
        perfil(modo to 2, troca to false)
        mandou(troca to false)
        conecta()
        mandou(modo to 2)
        perfil()
        mandou(modo to 1, troca to true)
        limpa()
    }

    @Test fun `ao voltar o perfil reaplica e guarda para onde voltar`() = with(mesa()) {
        perfil(modo to 2, volume to 9, troca to false)
        desconecta()
        mao(troca, true)
        mao(modo, 0)
        mao(volume, 3)
        enviados.clear()
        conecta()
        mandou(modo to 2, volume to 9)
        vale(troca to true)
        perfil()
        mandou(modo to 1, volume to 4)
    }

    @Test fun `parar sem fones devolve quando eles voltam`() = with(mesa()) {
        perfil(modo to 2, voz to true, troca to false)
        desconecta()
        enviados.clear()
        perfil()
        mandou(troca to true)
        conecta()
        mandou(modo to 1, voz to false)
        limpa()
    }

    @Test fun `trocar de perfil sem fones volta ao de antes do primeiro`() = with(mesa()) {
        perfil(modo to 2, voz to true)
        desconecta()
        enviados.clear()
        perfil(modo to 3)
        conecta()
        mandou(modo to 3, voz to false)
        perfil()
        mandou(modo to 1)
        limpa()
    }

    @Test fun `com um fone so o modo espera o segundo`() = with(mesa()) {
        mao(modo, 2)
        noOuvido = 1
        perfil(modo to 1, voz to true)
        mandou(voz to true)
        noOuvido = 2
        passa()
        mandou(modo to 1)
        perfil()
        mandou(modo to 2, voz to false)
    }

    @Test fun `o modo que o fone muda sozinho nao conta como mudanca a mao`() = with(mesa()) {
        perfil(modo to 2)
        tira()
        perfil(modo to 3)
        mandou(modo to 2)
        noOuvido = 2
        passa()
        mandou(modo to 3)
        perfil()
        mandou(modo to 1)
    }

    @Test fun `parar com os fones fora do ouvido devolve quando eles voltam`() = with(mesa()) {
        perfil(modo to 2)
        tira()
        enviados.clear()
        perfil()
        mandou()
        noOuvido = 2
        mao(modo, 2)
        mandou(modo to 1)
        limpa()
    }

    @Test fun `o que o fone recusou nao vira mudanca a mao`() = with(mesa()) {
        recusa(modo)
        perfil(modo to 2, voz to true)
        vale(modo to 1, voz to true)
        aceita()
        enviados.clear()
        perfil(modo to 3)
        mandou(modo to 3, voz to false)
        perfil()
        mandou(modo to 1)
        limpa()
    }

    @Test fun `troca recusada depois de aceita ainda volta ao de antes`() = with(mesa()) {
        perfil(modo to 2)
        recusa(modo)
        perfil(modo to 3)
        aceita()
        passa()
        vale(modo to 2)
        enviados.clear()
        perfil()
        mandou(modo to 1)
        limpa()
    }

    @Test fun `o que ficou diferente do pedido vira o valor posto`() = with(mesa()) {
        limite = 6
        perfil(volume to 12)
        vale(volume to 6)
        limite = null
        enviados.clear()
        perfil()
        mandou(volume to 4)
        limpa()
    }

    @Test fun `modo recusado porque o fone saiu do ouvido espera ele voltar`() = with(mesa()) {
        saiAoMandar = true
        perfil(modo to 2)
        vale(modo to 0)
        noOuvido = 2
        passa()
        vale(modo to 2)
        perfil()
        vale(modo to 1)
        limpa()
    }

    @Test fun `devolucao que nao chegou porque a conexao caiu fica para a volta`() = with(mesa()) {
        perfil(modo to 2, voz to true)
        caiAoMandar = true
        perfil()
        vale(modo to 2, voz to true)
        enviados.clear()
        conecta()
        mandou(modo to 1, voz to false)
        limpa()
    }

    @Test fun `ajuste do aparelho na curva propria nao reenvia nem a perde`() = with(mesa()) {
        mao(eq, curva)
        aparelho(eq to 7)
        mandou()
        perfil(eq to 2)
        aparelho(eq to 7)
        enviados.clear()
        perfil()
        mandou(eq to curva)
        limpa()
    }

    @Test fun `guardado no meio e lido de volta continua igual`() = with(mesa()) {
        perfil(modo to 3, eq to curva)
        chamada(modo to 2, voz to true)
        val antes = Guardado("Casa", Quem.PorLugar, camadas)
        val lido = Guardado.le(antes.escrito())
        assertEquals(antes, lido)
        camadas = lido.camadas
        enviados.clear()
        chamada()
        mandou(modo to 3, voz to false)
        perfil()
        mandou(modo to 1, eq to 0)
        limpa()
    }

    @Test fun `ao reabrir o app a chamada que sobrou devolve e o perfil fica`() = with(mesa()) {
        perfil(modo to 3, troca to false)
        chamada(modo to 2, voz to true)
        mao(troca, true)
        enviados.clear()
        reabre()
        mandou(modo to 3, voz to false)
        vale(troca to true)
        perfil()
        mandou(modo to 1)
        limpa()
    }

    @Test fun `arquivo ilegivel comeca sem perfil`() {
        listOf("", "{", """{"camadas":{"perfil":{"Novo":1}}}""", "[1]").forEach { assertEquals(it, Guardado(), Guardado.le(it)) }
    }
}
