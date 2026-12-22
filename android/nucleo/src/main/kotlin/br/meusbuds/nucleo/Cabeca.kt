package br.meusbuds.nucleo

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp

enum class Gesto { Sim, Nao }

data class Eixos(
    val sim: Eixo = Eixo(-0.141, -0.382, 0.913),
    val nao: Eixo = Eixo(0.925, 0.201, 0.322),
)

private class Oscila {
    private var angulo = 0.0
    private var extremo = 0.0
    private var sentido = 0
    private val voltas = ArrayDeque<Double>()

    fun passo(graus: Double, t: Double): Boolean {
        angulo += graus
        val d = angulo - extremo
        val s = if (d > 0) 1 else -1
        if (s == sentido) {
            extremo = angulo
        } else if (abs(d) >= 9) {
            sentido = s
            extremo = angulo
            voltas += t
        }
        while (voltas.isNotEmpty() && t - voltas.first() > 1.6) voltas.removeFirst()
        return voltas.size >= 3
    }
}

class DetectorCabeca(private val eixos: Eixos = Eixos()) {
    private var antes: Pair<Quaternio, Double>? = null
    private var neutro: Quaternio? = null
    private var sim = Oscila()
    private var nao = Oscila()
    private var forcaSim = 0.0
    private var forcaNao = 0.0
    private var forca = 0.0
    private var livreEm = 0.0

    fun passo(q: Quaternio, t: Double): Gesto? {
        if (neutro == null) neutro = q
        val (a, ta) = antes.also { antes = q to t } ?: return null
        val dt = t - ta
        if (dt < 0 || dt >= 0.45) {
            recomeca()
            return null
        }
        val g = giro(a, q)
        val gs = g escalar eixos.sim
        val gn = g escalar eixos.nao
        val f = exp(-dt / 0.8)
        forcaSim = forcaSim * f + abs(gs)
        forcaNao = forcaNao * f + abs(gn)
        forca = forca * f + g.norma
        val fezSim = sim.passo(gs, t)
        val fezNao = nao.passo(gn, t)
        if (t < livreEm) return null
        val gesto = when {
            fezSim && domina(forcaSim, forcaNao) -> Gesto.Sim
            fezNao && domina(forcaNao, forcaSim) -> Gesto.Nao
            else -> return null
        }
        livreEm = t + 1.5
        recomeca()
        return gesto
    }

    private fun domina(eu: Double, outro: Double) = eu > outro * 1.7 && eu > forca * 0.72

    private fun recomeca() {
        sim = Oscila()
        nao = Oscila()
        forcaSim = 0.0
        forcaNao = 0.0
        forca = 0.0
    }

    val inclinacao: Double?
        get() {
            val r = (neutro ?: return null).conjugado * (antes ?: return null).first
            val a = Math.toDegrees(2 * atan2(r.eixo escalar eixos.sim, r.w))
            return abs((a + 540) % 360 - 180)
        }

    fun centraliza() {
        neutro = antes?.first
    }
}
