package br.meusbuds.nucleo

class Daqui {
    private var desde: Long? = null
    private var aplicado = false
    private var faltaUm = false

    fun desligou() {
        desde = null
        aplicado = false
    }

    fun passo(e: Estado, t: Long): Boolean {
        val m = e.multiponto?.takeIf { e.sincronizado } ?: return false
        val ativo = m.tocando || m.emChamada
        if (!m.aqui && ativo) aplicado = false
        if (!m.aqui || e.noOuvido == 0 || !ativo && m.doisAparelhos) {
            desde = null
            return false
        }
        val inicio = desde ?: t.also { desde = it }
        if (aplicado && faltaUm && e.noOuvido == 2) {
            faltaUm = false
            return true
        }
        if (aplicado || t - inicio < FIRMEZA) return false
        aplicado = true
        faltaUm = e.noOuvido == 1 && !e.ajustes.umFone
        return true
    }

    companion object {
        const val FIRMEZA = 1500L
    }
}
