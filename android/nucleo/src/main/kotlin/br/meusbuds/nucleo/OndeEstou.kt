package br.meusbuds.nucleo

private const val FOLGA = 50

sealed interface Onde {
    data object NaoSei : Onde
    data object Fora : Onde
    data class Em(val id: Long) : Onde
}

class OndeEstou {
    var resposta: Onde = Onde.NaoSei
        private set
    private var firme = false
    private var candidata: Onde? = null
    private var desde = 0L
    private var ultima = Long.MIN_VALUE

    val duvida get() = !firme || candidata != null

    fun mudaram(lugares: List<LugarSalvo>) {
        firme = false
        candidata = null
        ultima = Long.MIN_VALUE
        if (lugares.none { resposta == Onde.Em(it.id) }) resposta = Onde.NaoSei
    }

    fun chegou(p: Posicao, lugares: List<LugarSalvo>): Onde {
        if (p.hora <= ultima) return resposta
        ultima = p.hora
        val diz = diz(p, lugares) ?: return resposta
        if (!firme || diz == resposta) {
            resposta = diz
            firme = true
            candidata = null
        } else if (diz != candidata) {
            candidata = diz
            desde = p.hora
        } else if (p.hora - desde >= FIRMEZA) {
            resposta = diz
            candidata = null
        }
        return resposta
    }

    private fun diz(p: Posicao, lugares: List<LugarSalvo>): Onde? {
        val perto = lugares.filter { l -> l.distancia(p).let { it < l.raio || resposta == Onde.Em(l.id) && it <= l.raio + FOLGA } }.minByOrNull { it.distancia(p) }
            ?: return Onde.Fora.takeIf { p.margem <= MARGEM_GRANDE }
        return Onde.Em(perto.id).takeIf { p.margem <= perto.raio }
    }

    companion object {
        const val FIRMEZA = 60_000L
    }
}
