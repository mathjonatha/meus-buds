package br.meusbuds.nucleo

class Postura {
    private var desde: Long? = null
    private var visto = 0L

    fun confere(graus: Double?, limite: Int, t: Long): Boolean {
        val parou = t - visto > PAUSA_MAXIMA
        visto = t
        if (graus == null || graus < limite) {
            recomeca()
            return false
        }
        val inicio = desde?.takeUnless { parou } ?: t
        desde = inicio
        if (t - inicio < ESPERA) return false
        desde = t
        return true
    }

    fun recomeca() {
        desde = null
    }

    companion object {
        const val ESPERA = 3 * 60_000L
        const val PAUSA_MAXIMA = 10_000L
    }
}
