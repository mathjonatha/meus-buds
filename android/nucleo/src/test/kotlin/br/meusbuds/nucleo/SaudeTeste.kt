package br.meusbuds.nucleo

import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SaudeTeste {
    private val hoje = "2026-12"

    private fun lado(nivel: Int?, lugar: Lugar = Lugar.NoOuvido, carregando: Boolean = false) = Lado(nivel, lugar, carregando)

    private fun fone(e: Lado, d: Lado) = Estado(esquerdo = e, direito = d, sincronizado = true)

    private fun esquerdo(nivel: Int) = fone(lado(nivel), lado(null, Lugar.Fora))

    private inner class Uso(var meses: List<Mes> = emptyList()) {
        private val medidor = Medidor()

        fun passo(e: Estado, t: Long, mes: String = hoje) = medidor.passo(meses, e, t, mes)?.also { meses = it } != null

        fun esquerdo(vararg leituras: Pair<Int, Long>): Soma {
            leituras.forEach { (nivel, t) -> passo(this@SaudeTeste.esquerdo(nivel), t) }
            return meses.firstOrNull()?.e ?: Soma()
        }
    }

    @Test
    fun aPrimeiraQuedaSoMarcaOComeco() {
        val u = Uso()
        assertEquals(Soma(), u.esquerdo(90 to 0L, 89 to 500L))
        assertEquals(Soma(1, 300), u.esquerdo(88 to 800L))
    }

    @Test
    fun somaDeQuedaAQuedaESoAvisaQuandoSoma() {
        val u = Uso()
        assertEquals(Soma(8, 1900), u.esquerdo(90 to 0L, 89 to 100L, 89 to 300L, 87 to 700L, 86 to 1000L, 81 to 2000L))
        assertEquals(false, u.passo(esquerdo(81), 2001))
        assertEquals(true, u.passo(esquerdo(80), 2400))
    }

    @Test
    fun cadaMotivoDescartaOTrechoEmAberto() {
        val motivos = listOf(
            fone(lado(89, Lugar.Fora), lado(50)),
            fone(lado(89, Lugar.NoEstojo), lado(50)),
            fone(lado(89, carregando = true), lado(50)),
            fone(lado(null), lado(50)),
            esquerdo(89).copy(sincronizado = false),
            esquerdo(89).desconectado(),
        )
        motivos.forEach { motivo ->
            val u = Uso()
            u.esquerdo(90 to 0L, 89 to 100L)
            u.passo(motivo, 200)
            assertEquals("$motivo", Soma(), u.esquerdo(89 to 300L, 88 to 400L))
            assertEquals("$motivo", Soma(1, 100), u.esquerdo(87 to 500L))
        }
    }

    @Test
    fun subirDescarta() {
        val u = Uso()
        assertEquals(Soma(), u.esquerdo(90 to 0L, 89 to 100L, 95 to 200L, 94 to 300L))
        assertEquals(Soma(1, 100), u.esquerdo(93 to 400L))
    }

    @Test
    fun cairMaisDeCincoDeUmaVezDescarta() {
        val u = Uso()
        assertEquals(Soma(), u.esquerdo(90 to 0L, 89 to 100L, 83 to 200L, 82 to 300L))
        assertEquals(Soma(5, 100), u.esquerdo(77 to 400L))
    }

    @Test
    fun maisDeUmaHoraSemQuedaDescarta() {
        val u = Uso()
        assertEquals(Soma(), u.esquerdo(90 to 0L, 89 to 100L, 89 to 3701L, 88 to 3800L))
        assertEquals(Soma(), u.esquerdo(87 to 7401L))
        assertEquals(Soma(1, 3600), u.esquerdo(86 to 11001L))
    }

    @Test
    fun relogioParaTrasDescarta() {
        val u = Uso()
        assertEquals(Soma(), u.esquerdo(90 to 0L, 89 to 1000L, 89 to 5000L, 89 to 4000L, 88 to 4100L))
        assertEquals(Soma(1, 100), u.esquerdo(87 to 4200L))
    }

    @Test
    fun umLadoNaoAfetaOOutro() {
        val u = Uso()
        u.passo(fone(lado(90), lado(80)), 0)
        u.passo(fone(lado(89), lado(79)), 100)
        u.passo(fone(lado(89, Lugar.Fora), lado(78)), 200)
        u.passo(fone(lado(89), lado(77)), 400)
        u.passo(fone(lado(88), lado(77)), 500)
        u.passo(fone(lado(87), lado(76)), 700)
        assertEquals(Soma(1, 200) to Soma(3, 600), u.meses.single().let { it.e to it.d })
    }

    @Test
    fun cadaMesTemASuaSoma() {
        val u = Uso()
        listOf(90 to 0L, 89 to 100L, 88 to 200L).forEach { (n, t) -> u.passo(esquerdo(n), t, "2026-11") }
        u.passo(esquerdo(86), 500, hoje)
        assertEquals(listOf("2026-11" to Soma(1, 100), hoje to Soma(2, 300)), u.meses.map { it.mes to it.e })
    }

    private fun mes(mes: String, e: Soma, d: Soma = e) = Mes(mes, e, d)

    @Test
    fun guardaOsUltimos24Meses() {
        val u = Uso(listOf("2024-12", "2025-01", "2025-02").map { mes(it, Soma(1, 1)) })
        u.esquerdo(90 to 0L, 89 to 100L, 88 to 200L)
        assertEquals(listOf("2025-01", "2025-02", hoje), u.meses.map { it.mes })
    }

    private val bom = Soma(50, 9000)

    @Test
    fun poucoDadoNaoMostra() {
        assertNull(calcula(emptyList(), hoje))
        listOf(Soma(29, 9000), Soma(50, 7199)).forEach { pouco ->
            assertNull(calcula(listOf(mes(hoje, pouco, bom)), hoje))
            assertNull(calcula(listOf(mes(hoje, bom, pouco)), hoje))
        }
        assertNotNull(calcula(listOf(mes(hoje, Soma(30, 7200))), hoje))
    }

    @Test
    fun agoraSomaTresMesesEArredondaParaDezMinutos() {
        val meses = listOf(
            mes("2026-09", Soma(90, 900)), mes("2026-10", Soma(10, 2400)),
            mes("2026-11", Soma(10, 2400), Soma(10, 2520)), mes(hoje, Soma(10, 2400), Soma(10, 2520)),
        )
        assertEquals(400L to 410L, calcula(meses, hoje)!!.let { it.e to it.d })
        assertNull(calcula(meses, "2027-02"))
    }

    @Test
    fun ritmoSoEDiferenteAPartirDeVintePorCento() {
        fun ritmo(e: Long, d: Long) = calcula(listOf(mes(hoje, Soma(e, 36_000), Soma(d, 36_000))), hoje)!!.rapido
        assertNull(ritmo(100, 100))
        assertNull(ritmo(119, 100))
        assertNull(ritmo(100, 119))
        assertEquals(Rapido.Esquerdo, ritmo(120, 100))
        assertEquals(Rapido.Esquerdo, ritmo(121, 100))
        assertEquals(Rapido.Direito, ritmo(100, 121))
    }

    @Test
    fun comparaComOTrioMaisAntigoDeSeisMesesOuMais() {
        fun antigo(vararg meses: Mes) = calcula(meses.toList(), hoje)!!.antes
        val agora = mes(hoje, bom)
        assertNull(antigo(agora))
        assertNull("só cinco meses", antigo(mes("2026-07", bom), agora))
        assertEquals(Antes(6, 300, 300), antigo(mes("2026-06", bom), agora))
        assertEquals(Antes(10, 330, 330), antigo(mes("2026-01", Soma(20, 3600)), mes("2026-02", Soma(20, 4200)), mes("2026-05", Soma(50, 12_000)), agora))
        assertNull(antigo(mes("2025-12", Soma(20, 3600), bom), agora))
    }

    @Test
    fun oArquivoUsaOsMesmosNomesDoWindows() {
        val texto = """[{"mes":"2026-12","e":{"gasto":3,"segundos":900},"d":{"gasto":0,"segundos":0}}]"""
        assertEquals(listOf(Mes(hoje, Soma(3, 900))), Json.decodeFromString(ListSerializer(Mes.serializer()), texto))
    }
}
