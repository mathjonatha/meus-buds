package br.meusbuds.nucleo

class PausaPorTempo {
    var minutos = 0
        private set
    var fim: Long? = null
        private set

    fun escolhe(minutos: Int, t: Long) {
        this.minutos = minutos
        fim = if (minutos > 0) t + minutos * 60_000L else null
    }

    fun confere(t: Long): Boolean {
        val ate = fim ?: return false
        if (t < ate) return false
        escolhe(0, t)
        return t - ate <= ATRASO_MAXIMO
    }

    companion object {
        const val ATRASO_MAXIMO = 60_000L
    }
}
