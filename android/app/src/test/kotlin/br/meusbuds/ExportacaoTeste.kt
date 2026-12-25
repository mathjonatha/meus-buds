package br.meusbuds

import br.meusbuds.config.Acao
import br.meusbuds.config.Config
import br.meusbuds.config.Curva
import br.meusbuds.config.Destaque
import br.meusbuds.config.Exportacao
import br.meusbuds.config.Tema
import br.meusbuds.nucleo.NotificacaoFixa
import br.meusbuds.nucleo.CATALOGO_DE_SONS
import br.meusbuds.nucleo.Mistura
import br.meusbuds.nucleo.Perfil
import br.meusbuds.nucleo.SomInteligente
import br.meusbuds.nucleo.SonsDeAmbiente
import br.meusbuds.visual.NOMES_DOS_SONS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportacaoTeste {
    private val plano = List(9) { 0 }
    private val cheia = Config(
        tema = Tema.Claro, destaque = Destaque.Gelo, alertaBateria = 25, daquiModo = 2, daquiEq = 7, segurarE = Acao.Trazer,
        curvas = listOf(Curva("Podcast", listOf(-4, -3, 0, 2, 4, 4, 2, 0, -1))), escutaVolume = 300, eixoSim = listOf(1.0, 0.0, 0.0),
        conta = 123, escutaMicrofone = "usb",
    )

    private fun le(texto: String) = Exportacao.le(texto.byteInputStream())
    private fun arquivo(preferencias: String = "{}", curvas: String = "[]", origem: String = "android") =
        """{"app":"meus-buds","formato":1,"origem":"$origem","curvas":$curvas,"preferencias":$preferencias}"""
    private fun traz(texto: String, sobre: Config = Config()) = le(texto)!!.aplica(sobre)

    @Test fun `vai e volta igual`() {
        val volta = le(Exportacao.faz(cheia))!!
        assertTrue(volta.mesmaFamilia)
        assertEquals(cheia.copy(conta = Config().conta, escutaMicrofone = ""), volta.aplica(Config()))
    }

    @Test fun `os valores de fabrica tambem vao no arquivo`() {
        assertEquals(Config(eixoSim = cheia.eixoSim), traz(Exportacao.faz(Config()), cheia.copy(curvas = emptyList(), conta = Config().conta, escutaMicrofone = "")))
    }

    @Test fun `quem nao calibrou a cabeca nao apaga a calibracao do outro`() {
        val texto = Exportacao.faz(Config())
        listOf("eixoSim", "eixoNao").forEach { assertFalse(it, it in texto) }
        val calibrada = cheia.copy(eixoNao = listOf(0.0, 1.0, 0.0))
        val c = traz(arquivo("""{"eixoSim":null,"eixoNao":null}"""), calibrada)
        assertEquals(calibrada, c)
    }

    @Test fun `o que e deste aparelho nao sai nem entra`() {
        val texto = Exportacao.faz(cheia)
        listOf("conta", "escutaMicrofone").forEach { assertFalse(it, it in texto) }
        assertEquals(1, Regex("\"curvas\"").findAll(texto).count())
        assertEquals(Config(), traz(arquivo("""{"conta":9,"escutaMicrofone":"x","curvas":[{"nome":"a","bandas":$plano}]}""")))
    }

    @Test fun `guardar o lugar so liga quem esta no aparelho`() {
        assertFalse("guardarLugar" in Exportacao.faz(cheia.copy(guardarLugar = true)))
        assertFalse(traz(arquivo("""{"guardarLugar":true}""")).guardarLugar)
        assertTrue(traz(Exportacao.faz(cheia), Config(guardarLugar = true)).guardarLugar)
    }

    @Test fun `chave estranha e tipo errado nao derrubam os outros`() {
        val c = traz(arquivo(
            """{"novidade":1,"trocaAutomatica":"false","chamarAoTocar":"sim","alertaBateria":"30","destaque":"Antigo","gestoSim":null,
            "daquiModo":9,"daquiEq":"1","reuniaoModo":-1,"eixoSim":[1],"escutaVolume":[1],"tema":"Escuro"}""",
        ), cheia)
        assertEquals(cheia.copy(tema = Tema.Escuro), c)
    }

    @Test fun `os limites da tela continuam valendo`() {
        val alto = traz(arquivo("""{"alertaBateria":90,"escutaVolume":5000}"""))
        assertEquals(50 to 800, alto.alertaBateria to alto.escutaVolume)
        val baixo = traz(arquivo("""{"alertaBateria":-3,"escutaVolume":0}"""))
        assertEquals(5 to 50, baixo.alertaBateria to baixo.escutaVolume)
    }

    @Test fun `o que nao veio continua como esta`() = assertEquals(cheia.copy(reuniao = true), traz(arquivo("""{"reuniao":true}"""), cheia))

    @Test fun `curva invalida fica de fora e a repetida e trocada`() {
        val curvas = """[{"nome":" Pod\u0007cast ","bandas":$plano},{"nome":"","bandas":$plano},{"nome":"curta","bandas":[0]},
            {"nome":"alta","bandas":[11,0,0,0,0,0,0,0,0]},{"nome":"texto","bandas":["1",0,0,0,0,0,0,0,0]},{"nome":"quebrada","bandas":[1.5,0,0,0,0,0,0,0,0]},
            {"nome":5,"bandas":$plano},{"bandas":$plano},7,{"nome":"${"x".repeat(40)}","bandas":$plano}]"""
        val antes = Config(curvas = listOf(Curva("Podcast", List(9) { 3 }), Curva("Festa", plano)))
        assertEquals(listOf(Curva("Festa", plano), Curva("Podcast", plano), Curva("x".repeat(24), plano)), traz(arquivo(curvas = curvas), antes).curvas)
    }

    @Test fun `no maximo cinquenta curvas do arquivo`() {
        val curvas = (1..60).joinToString(",", "[", "]") { """{"nome":"c$it","bandas":$plano}""" }
        assertEquals(50, traz(arquivo(curvas = curvas)).curvas.size)
    }

    @Test fun `de outra familia vem so as curvas`() {
        listOf("windows", "web", "outra").forEach { origem ->
            val t = le(arquivo("""{"tema":"Claro","alertaBateria":40}""", """[{"nome":"a","bandas":$plano}]""", origem))!!
            assertFalse(t.mesmaFamilia)
            assertEquals(Config(curvas = listOf(Curva("a", plano))), t.aplica(Config()))
        }
    }

    @Test fun `o que nao e do app e recusado`() {
        listOf(
            "", "lixo", "[]", "{}", "{estragado", "[".repeat(100_000), arquivo().replace("meus-buds", "outro"),
            arquivo().replace("\"formato\":1", "\"formato\":2"), arquivo().replace("\"formato\":1", "\"formato\":\"1\""),
        ).forEach { assertNull(it.take(60), le(it)) }
    }

    @Test fun `arquivo grande demais e recusado`() {
        val justo = arquivo().padEnd(Exportacao.TAMANHO_MAXIMO)
        assertNotNull(le(justo))
        assertNull(le("$justo "))
    }

    @Test fun `sem notificacao so vale onde ja ha associacao`() {
        val texto = Exportacao.faz(cheia.copy(notificacaoFixa = NotificacaoFixa.Nenhuma))
        assertEquals(NotificacaoFixa.Discreta, traz(texto).notificacaoFixa)
        assertEquals(NotificacaoFixa.Nenhuma, le(texto)!!.aplica(Config(), associado = true).notificacaoFixa)
    }

    @Test fun `os perfis vao no arquivo e um ruim nao derruba os outros`() {
        val casa = Perfil("Casa", modo = 2, nivel = 1, curva = plano, volume = 40, trocaAutomatica = false)
        val c = cheia.copy(perfis = listOf(casa, Perfil("Rua")))
        assertEquals(c.perfis, traz(Exportacao.faz(c)).perfis)
        val lidos = traz(arquivo(
            """{"perfis":[{"nome":"Casa","modo":9,"volume":200},{"nome":"a","modo":"x"},5,{"modo":1},{"nome":"Casa"},{"nome":"Rua","novo":1,"sirene":true}]}""",
        ), c).perfis
        assertEquals(listOf(Perfil("Casa"), Perfil("Rua", sirene = true)), lidos)
    }

    @Test fun `som inteligente e perfis de som vao e voltam e o torto e arrumado`() {
        val c = cheia.copy(
            conta = Config().conta, escutaMicrofone = "", inteligente = SomInteligente(true, false, "eq:1", true, true, 21, 6, mapOf("rock" to plano)),
            sons = SonsDeAmbiente(listOf("mar"), listOf(Mistura("Meu", listOf("mar", "vento"))), 30, 70),
        )
        assertEquals(c, traz(Exportacao.faz(c)))
        val torto = traz(arquivo("""{"inteligente":{"pelaMusica":true,"noiteDe":99,"tabela":{"rock":[1]}},"sons":{"escolhidos":["mar","../x"],"minutos":-5,"volume":900}}"""))
        assertEquals(SomInteligente(pelaMusica = true), torto.inteligente)
        assertEquals(SonsDeAmbiente(listOf("mar"), volume = 100), torto.sons)
    }

    @Test fun `todo som do catalogo tem nome e tema na tela`() = assertEquals(CATALOGO_DE_SONS.keys, NOMES_DOS_SONS.keys)

    @Test fun `no maximo vinte perfis e sem a lista os daqui ficam`() {
        val muitos = (1..30).joinToString(",") { """{"nome":"p$it"}""" }
        assertEquals((1..20).map { Perfil("p$it") }, traz(arquivo("""{"perfis":[$muitos]}""")).perfis)
        val meus = Config(perfis = listOf(Perfil("Meu")))
        assertEquals(meus.perfis, traz(arquivo("""{"alertaBateria":30}"""), meus).perfis)
        assertEquals(meus.perfis, traz(arquivo("""{"perfis":"x"}"""), meus).perfis)
    }
}
