package br.meusbuds.nucleo

class AvisoDoEstojo {
    private var avisou = false

    fun passo(e: Estado, limite: Int): Boolean {
        if (!e.sincronizado) return false
        val c = e.estojo
        if (c.carregando || (c.bateria ?: 0) > limite + 5) avisou = false
        val comFone = e.esquerdo.lugar.noEstojo || e.direito.lugar.noEstojo
        if (avisou || !comFone || c.carregando || c.bateria !in 1..limite) return false
        avisou = true
        return true
    }
}
