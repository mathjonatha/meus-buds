package br.meusbuds.nucleo

data class Carregados(val esquerdo: Boolean, val direito: Boolean)

class AvisoDeCarga {
    private enum class Fase { Nada, Enchendo, Encheu }

    private val fases = arrayOf(Fase.Nada, Fase.Nada)
    private var avisou = false

    fun passo(e: Estado): Carregados? {
        if (!e.sincronizado) return null
        val lados = listOf(e.esquerdo, e.direito)
        val dentro = lados.map { l -> l.bateria?.takeIf { l.lugar.noEstojo } }
        lados.forEachIndexed { i, l -> fases[i] = segue(fases[i], l) }
        val cargas = dentro.filterNotNull()
        if (cargas.any { it < REARMA }) avisou = false
        if (cargas.isEmpty() || cargas.any { it < 100 }) return null
        val novo = dentro.indices.any { dentro[it] != null && fases[it] == Fase.Encheu }
        fases.fill(Fase.Nada)
        if (!novo || avisou) return null
        avisou = true
        return Carregados(dentro[0] != null, dentro[1] != null)
    }

    private fun segue(antes: Fase, l: Lado): Fase {
        val bateria = l.bateria
        return when {
            !l.lugar.noEstojo -> if (antes == Fase.Enchendo) Fase.Nada else antes
            bateria == null -> antes
            bateria < 100 -> Fase.Enchendo
            antes == Fase.Enchendo -> Fase.Encheu
            else -> antes
        }
    }

    companion object {
        const val REARMA = 95
    }
}
