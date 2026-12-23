package br.meusbuds.fone

import br.meusbuds.config.Config
import br.meusbuds.nucleo.Comando
import br.meusbuds.nucleo.DetectorCabeca
import br.meusbuds.nucleo.Eixo
import br.meusbuds.nucleo.Eixos
import br.meusbuds.nucleo.Gesto
import br.meusbuds.nucleo.Postura
import br.meusbuds.nucleo.Quaternio
import br.meusbuds.nucleo.aprendeEixo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Movimento(private val escopo: CoroutineScope, private val envia: (Comando) -> Unit) {
    private var eixos = Eixos()
    private var detector = DetectorCabeca()
    private val postura = Postura()
    private var ligado: Job? = null
    private var gravando: MutableList<Quaternio>? = null

    fun calibra(c: Config) {
        fun eixo(l: List<Double>?, padrao: Eixo) = l?.takeIf { it.size == 3 }?.let { Eixo(it[0], it[1], it[2]) } ?: padrao
        val p = Eixos()
        eixos = Eixos(eixo(c.eixoSim, p.sim), eixo(c.eixoNao, p.nao))
        detector = DetectorCabeca(eixos)
    }

    fun liga(sim: Boolean) {
        if (sim == (ligado?.isActive == true)) return
        ligado?.cancel()
        ligado = if (!sim) null.also { envia(Comando.SensorDesliga) } else {
            detector = DetectorCabeca(eixos)
            postura.recomeca()
            escopo.launch {
                envia(Comando.SensorLiga)
                while (true) {
                    delay(2000)
                    envia(Comando.SensorMantem)
                }
            }
        }
    }

    fun esquece() {
        ligado?.cancel()
        ligado = null
    }

    fun chegou(q: Quaternio): Gesto? {
        gravando?.let { it += q; return null }
        return detector.passo(q, System.nanoTime() / 1e9)
    }

    fun curvado(limite: Int, t: Long) = gravando == null && postura.confere(detector.inclinacao, limite, t)

    fun centraliza() {
        detector.centraliza()
        postura.recomeca()
    }

    suspend fun aprende(): Eixo? {
        val l = mutableListOf<Quaternio>().also { gravando = it }
        delay(5000)
        gravando = null
        return aprendeEixo(l)
    }
}
