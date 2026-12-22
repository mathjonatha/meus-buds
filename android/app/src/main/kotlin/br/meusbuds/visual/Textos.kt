package br.meusbuds.visual

import br.meusbuds.nucleo.Lado
import br.meusbuds.nucleo.Lugar

val MODOS = listOf(0 to "Desligado", 1 to "ANC", 2 to "Ambiente", 3 to "Adaptativo")
val EQ = listOf(0 to "Equilibrado", 1 to "Mais graves", 2 to "Suave", 3 to "Dinâmico", 4 to "Nítido", 5 to "Mais agudos", 7 to "Meu")
val TEMPOS = listOf(0 to "5 s", 1 to "10 s", 2 to "15 s")
private val SEGURAR = listOf(2 to "Alternar ruído", 1 to "Assistente de voz", 3 to "Volume", 4 to "Spotify")
val SEGURAR_E = SEGURAR + (5 to "Ação deste app")
val SEGURAR_D = SEGURAR + (6 to "Ação deste app")

fun <T> List<Pair<T, String>>.nome(v: T) = firstOrNull { it.first == v }?.second.orEmpty()
fun porcento(v: Int?) = v?.let { "$it%" } ?: "–"

fun Lado.situacao(conectado: Boolean) = when {
    !conectado -> "Desconectado"
    carregando -> "Carregando"
    else -> when (lugar) {
        Lugar.NoOuvido -> "No ouvido"
        Lugar.Fora -> "Fora do ouvido"
        Lugar.NoEstojo -> "No estojo"
        Lugar.EstojoFechado -> "Estojo fechado"
        Lugar.Desconhecido -> "Sem sinal"
    }
}
