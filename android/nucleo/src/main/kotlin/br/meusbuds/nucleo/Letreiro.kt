package br.meusbuds.nucleo

class Letreiro {
    private var modo: Int? = null
    private var lugares: Pair<Lugar, Lugar>? = null
    private var mexeu = 0L

    fun passo(modo: Int?, lugares: Pair<Lugar, Lugar>, t: Long): Int? {
        if (lugares != this.lugares) mexeu = t
        this.lugares = lugares
        val antes = this.modo
        this.modo = modo
        return antes?.takeIf { modo != null && modo != it && t - mexeu >= DEPOIS_DE_MEXER }
    }

    companion object {
        const val DEPOIS_DE_MEXER = 3000L
    }
}
