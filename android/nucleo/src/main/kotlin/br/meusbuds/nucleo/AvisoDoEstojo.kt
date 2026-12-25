package br.meusbuds.nucleo

class AvisoDoEstojo(private val avisados: JaAvisados = JaAvisados()) {
    fun passo(e: Estado, limite: Int): Boolean {
        if (!e.sincronizado) return false
        val c = e.estojo
        if (c.carregando || (c.bateria ?: 0) > limite + 5) avisados.libera(JaAvisado.Estojo)
        val comFone = e.esquerdo.lugar.noEstojo || e.direito.lugar.noEstojo
        if (!comFone || c.carregando || c.bateria !in 1..limite) return false
        return avisados.primeiraVez(JaAvisado.Estojo)
    }
}
