package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

class CabecaTeste {
    private fun gravacao(nome: String) = Regex("""\[\s*([-\d.eE]+(?:\s*,\s*[-\d.eE]+){4})\s*]""")
        .findAll(javaClass.getResource("/$nome")!!.readText())
        .map { m -> m.groupValues[1].split(",").map { it.trim().toDouble() } }
        .map { it[0] to Quaternio(it[1], it[2], it[3], it[4]) }.toList()

    private fun gestos(l: List<Pair<Double, Quaternio>>) =
        DetectorCabeca().let { d -> l.mapNotNull { (t, q) -> d.passo(q, t)?.let { t to it } } }

    @Test
    fun gravacaoComOsDoisGestos() {
        val g = gestos(gravacao("sim_nao_sim.json"))
        assertTrue(g.any { it.second == Gesto.Sim } && g.any { it.second == Gesto.Nao })
        assertTrue("trocou os gestos: $g", g.all { (t, x) -> (t in 2.5..7.5) == (x == Gesto.Nao) })
    }

    @Test
    fun gravacaoSoComNao() {
        val g = gestos(gravacao("nao.json"))
        assertTrue("$g", g.isNotEmpty() && g.all { it.second == Gesto.Nao })
    }

    @Test
    fun aprendeOsEixos() {
        val l = gravacao("sim_nao_sim.json")
        fun trecho(a: Double, b: Double) = l.filter { it.first >= a && it.first < b }.map { it.second }
        assertTrue(abs(aprendeEixo(trecho(10.8, 12.4))!! escalar Eixos().sim) > 0.97)
        assertTrue(abs(aprendeEixo(trecho(2.6, 6.9))!! escalar Eixos().nao) > 0.95)
        assertNull("parado não ensina nada", aprendeEixo(trecho(1.1, 2.5)))
    }

    private fun oscila(e: Eixo, graus: Double, ritmo: Double) = List(150) {
        val t = it / 40.0
        val m = Math.toRadians(sin(t * ritmo) * graus) / 2
        val v = e * (sin(m) / e.norma)
        t to Quaternio(v.x, v.y, v.z, cos(m))
    }

    @Test
    fun ignoraOQueNaoEGesto() {
        val p = Eixos()
        assertEquals(Gesto.Sim, gestos(oscila(p.sim, 14.0, 10.0)).first().second)
        assertEquals(Gesto.Nao, gestos(oscila(p.nao, 20.0, 10.0)).first().second)
        assertTrue("tremor", gestos(oscila(p.sim, 2.0, 11.0)).isEmpty())
        assertTrue("olhar devagar", gestos(oscila(p.nao, 35.0, 1.2)).isEmpty())
        assertTrue("diagonal", gestos(oscila(p.sim + p.nao, 20.0, 10.0)).isEmpty())
    }

    @Test
    fun medeACabecaBaixa() {
        val d = DetectorCabeca()
        oscila(Eixos().sim, 30.0, 0.8).take(75).forEach { (t, q) -> d.passo(q, t) }
        assertTrue(d.inclinacao!! in 25.0..35.0)
        d.centraliza()
        assertTrue(d.inclinacao!! < 1)
    }
}
