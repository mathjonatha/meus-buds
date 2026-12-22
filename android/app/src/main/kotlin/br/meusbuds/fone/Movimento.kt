package br.meusbuds.fone

import br.meusbuds.config.Config
import br.meusbuds.nucleo.Comando
import br.meusbuds.nucleo.DetectorCabeca
import br.meusbuds.nucleo.Eixo
import br.meusbuds.nucleo.Eixos
import br.meusbuds.nucleo.Gesto
import br.meusbuds.nucleo.Quaternio
import br.meusbuds.nucleo.aprendeEixo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Movimento(private val escopo: CoroutineScope, private val envia: (Comando) -> Unit) {
    private var detector = DetectorCabeca()
    private var ligado: Job? = null
    private var gravando: MutableList<Quaternio>? = null

    fun calibra(c: Config) {
        fun eixo(l: List<Double>?, padrao: Eixo) = l?.takeIf { it.size == 3 }?.let { Eixo(it[0], it[1], it[2]) } ?: padrao
        val p = Eixos()
        detector = DetectorCabeca(Eixos(eixo(c.eixoSim, p.sim), eixo(c.eixoNao, p.nao)))
    }

    fun liga(sim: Boolean) {
        if (sim == (ligado?.isActive == true)) return
        ligado?.cancel()
        ligado = if (!sim) null.also { envia(Comando.SensorDesliga) } else escopo.launch {
            envia(Comando.SensorLiga)
            while (true) {
                delay(2000)
                envia(Comando.SensorMantem)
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

    suspend fun aprende(): Eixo? {
        val l = mutableListOf<Quaternio>().also { gravando = it }
        delay(5000)
        gravando = null
        return aprendeEixo(l)
    }
}
