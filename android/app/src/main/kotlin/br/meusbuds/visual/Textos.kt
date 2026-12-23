package br.meusbuds.visual

import br.meusbuds.nucleo.Aparelho
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.Lado
import br.meusbuds.nucleo.Lugar

val MODOS get() = listOf(0 to tr("Desligado"), 1 to "ANC", 2 to tr("Ambiente"), 3 to tr("Adaptativo"))
val EQ get() = listOf(0 to tr("Equilibrado"), 1 to tr("Mais graves"), 2 to tr("Suave"), 3 to tr("Dinâmico"), 4 to tr("Nítido"), 5 to tr("Mais agudos"), 7 to tr("Meu"))
val TEMPOS = listOf(0 to "5 s", 1 to "10 s", 2 to "15 s")
private val SEGURAR get() = listOf(2 to tr("Alternar ruído"), 1 to tr("Assistente de voz"), 3 to tr("Volume"), 4 to "Spotify")
val SEGURAR_E get() = SEGURAR + (5 to tr("Ação deste app"))
val SEGURAR_D get() = SEGURAR + (6 to tr("Ação deste app"))

fun <T> List<Pair<T, String>>.nome(v: T) = firstOrNull { it.first == v }?.second.orEmpty()
fun porcento(v: Int?) = v?.let { "$it%" } ?: "–"

fun Lado.situacao(conectado: Boolean) = when {
    !conectado -> tr("Desconectado")
    carregando -> tr("Carregando")
    else -> when (lugar) {
        Lugar.NoOuvido -> tr("No ouvido")
        Lugar.Fora -> tr("Fora do ouvido")
        Lugar.NoEstojo -> tr("No estojo")
        Lugar.EstojoFechado -> tr("Estojo fechado")
        Lugar.Desconhecido -> tr("Sem sinal")
    }
}

fun nomeDoOutro(e: Estado) = when (e.outro) {
    Aparelho.Computador -> tr("Computador")
    Aparelho.Celular -> tr("Outro celular")
    null -> tr("Outro aparelho")
}

fun somNoOutro(e: Estado) = if (e.outro == Aparelho.Computador) tr("Som no computador") else tr("Som no outro aparelho")
