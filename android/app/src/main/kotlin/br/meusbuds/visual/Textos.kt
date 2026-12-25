package br.meusbuds.visual

import br.meusbuds.config.Curva
import br.meusbuds.nucleo.Aparelho
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.ItemDaEconomia
import br.meusbuds.nucleo.Lado
import br.meusbuds.nucleo.Lugar
import br.meusbuds.nucleo.Perfil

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

val ItemDaEconomia.nome get() = when (this) {
    ItemDaEconomia.Ruido -> tr("Controle de ruído")
    ItemDaEconomia.Voz -> tr("Detectar minha voz")
    ItemDaEconomia.Volume -> tr("Volume adaptativo")
    ItemDaEconomia.Espacial -> tr("Áudio 360")
    ItemDaEconomia.Sensor -> tr("Gestos de cabeça e postura")
    ItemDaEconomia.Sirene -> tr("Detectar sirenes")
}

fun nomeDoOutro(e: Estado) = when (e.outro) {
    Aparelho.Computador -> tr("Computador")
    Aparelho.Celular -> tr("Outro celular")
    null -> tr("Outro aparelho")
}

fun somNoOutro(e: Estado) = if (e.outro == Aparelho.Computador) tr("Som no computador") else tr("Som no outro aparelho")

private fun minuscula(s: String) = s.replaceFirstChar { it.lowercase(Idioma.local) }

private fun ligado(nome: String, sim: Boolean?) = sim?.let { if (it) minuscula(nome) else "${minuscula(nome)}: ${minuscula(tr("Desligado"))}" }

private const val NO_RESUMO = 3

fun resumo(p: Perfil, curvas: List<Curva>): String {
    val equalizador = p.curva?.let { b -> curvas.firstOrNull { it.bandas == b }?.nome ?: tr("Meu") } ?: p.eq?.let { EQ.nome(it) }
    return listOfNotNull(
        p.modo?.let { MODOS.nome(it) },
        equalizador?.let { tr("equalizador {0}", it) },
        p.conversa?.let { if (it) tr("detectar voz ligado") else tr("detectar voz desligado") },
        p.propriaVoz?.let { if (it) tr("ouvir minha voz") else ligado(tr("Ouvir minha voz em chamadas"), false) },
        ligado(tr("Detectar sirenes"), p.sirene),
        ligado(tr("Volume adaptativo"), p.volumeAdaptativo),
        ligado(tr("Baixa latência"), p.baixaLatencia),
        p.volume?.let { "${minuscula(tr("Volume da música"))} $it%" },
        ligado(tr("Troca automática"), p.trocaAutomatica),
        ligado(tr("Pausar ao tirar os dois"), p.pausaAoTirar),
    ).let { l -> if (l.size > NO_RESUMO + 1) tr("{0} e mais {1}", l.take(NO_RESUMO).joinToString(), l.size - NO_RESUMO) else l.joinToString() }
        .ifEmpty { tr("nada muda") }.replaceFirstChar { it.uppercase(Idioma.local) }
}
