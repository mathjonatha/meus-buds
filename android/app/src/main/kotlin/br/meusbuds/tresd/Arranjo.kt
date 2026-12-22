package br.meusbuds.tresd

import br.meusbuds.nucleo.Quaternio
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

data class Pose(val e: Boolean, val d: Boolean, val estojo: Boolean, val aberto: Boolean)

private val NO_BERCO = giraX(4.5f)

class Arranjo {
    class Peca(val lugar: Ponto, val giro: Quaternio, val tamanho: Float, val visivel: Boolean)

    private class FoneSolto(val sinal: Float, val casa: Ponto) {
        var fora = 0f
        var alvo = 0f
    }

    private val fones = listOf(
        FoneSolto(-1f, Ponto(-1.13361f, -.05599f, -.20735f)),
        FoneSolto(1f, Ponto(1.13361f, -.05599f, -.20735f)),
    )
    private var pose = Pose(e = true, d = true, estojo = false, aberto = false)
    private var giro = 0f
    private var estojoVisto = 0f
    private var recuo = 0f

    val recuoDaCamera get() = 1 + .16f * estojoVisto

    var tampa = 0f
        private set
    private var abertura = 0f
    lateinit var estojo: Peca
        private set
    lateinit var esquerdo: Peca
        private set
    lateinit var direito: Peca
        private set

    var deLado = false

    var olharX = 0f
    var olharY = 0f

    private val recuoAlvo get() = if (pose.estojo && (pose.e || pose.d)) 1f else 0f

    fun arruma(p: Pose, jaNoLugar: Boolean = false) {
        pose = p
        fones[0].alvo = if (p.e) 1f else 0f
        fones[1].alvo = if (p.d) 1f else 0f
        if (!jaNoLugar) return
        fones.forEach { it.fora = it.alvo }
        estojoVisto = if (p.estojo) 1f else 0f
        abertura = if (p.aberto) 1f else 0f
        recuo = recuoAlvo
    }

    fun gira(voltas: Int = 1) {
        giro += voltas * 360
    }

    fun passo(dt: Float, t: Float): Boolean {
        val v = min(1f, dt * 4.2f)
        var mexeu = abs(giro) > .3f
        fun rumo(a: Float, b: Float): Float {
            if (abs(a - b) < .002f) return b
            mexeu = true
            return mistura(a, b, v)
        }
        abertura = rumo(abertura, if (pose.aberto) 1f else 0f)
        estojoVisto = rumo(estojoVisto, if (pose.estojo) 1f else 0f)
        recuo = rumo(recuo, recuoAlvo)
        giro = if (abs(giro) < .3f) 0f else giro * (1 - min(1f, dt * 2.6f))
        tampa = -abertura * 97

        val semFones = fones.all { it.fora < .5f }
        val lugarE = Ponto(0f, mistura(-.75f, -1.55f, recuo), mistura(0f, -1.6f, recuo))
        val giroE = giraX(38 + olharY * 6) *
            giraY((if (semFones) giro else 0f) + olharX * 14 + sin(t * .5f) * 7)
        val tamanhoE = max(.001f, estojoVisto * mistura(.49f, .41f, recuo))
        estojo = Peca(lugarE, giroE, tamanhoE, estojoVisto > .01f)

        val pecas = fones.map { f ->
            if (f.alvo == 0f || abertura > .6f || !pose.estojo) f.fora = rumo(f.fora, f.alvo)
            val m = 1 - (1 - f.fora) * (1 - f.fora) * (1 - f.fora)
            val naCasa = lugarE + giroE.gira(f.casa) * tamanhoE
            val lateral = if (deLado) 1f else 0f
            val noAr = Ponto(f.sinal * 1.18f * (1 - lateral), recuo * .5f + .02f, 0f)
            val sobe = sin(m * PI.toFloat()) * .5f + sin(t * 1.1f + f.sinal) * .05f * m
            val alvo = giraX(90 + olharY * 9) * giraZ(-(giro + f.sinal * 4 + olharX * 16 - f.sinal * 82 * lateral))
            Peca(
                mistura(naCasa, noAr, m) + Ponto(0f, sobe, 0f), mistura(giroE * NO_BERCO, alvo, m), mistura(tamanhoE, 1f, m),
                if (deLado) f.sinal < 0 else f.fora > .02f || estojoVisto > .3f,
            )
        }
        esquerdo = pecas[0]
        direito = pecas[1]
        return mexeu
    }
}
