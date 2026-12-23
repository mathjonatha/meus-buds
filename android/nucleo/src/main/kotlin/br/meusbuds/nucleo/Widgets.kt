package br.meusbuds.nucleo

enum class TipoDeWidget { Completo, Bateria, Ruido, Perfis, Musica, Botao }

data class Medida(val largura: Int, val altura: Int)

enum class FormatoCompleto { Baterias, Modos, Inteiro }
enum class FormatoBateria { Menor, Numeros, Nomes }
enum class FormatoRuido { Icone, IconeENome, Quatro }
enum class FormatoPerfis { Proximo, Lista }
enum class BotaoDeMusica { Anterior, Tocar, Proxima, Trazer, Equalizador }

enum class Toque { Faz, Conecta, Espera }

fun formatoCompleto(m: Medida) = when {
    m.altura >= 210 && m.largura >= 250 -> FormatoCompleto.Inteiro
    m.altura >= 110 -> FormatoCompleto.Modos
    else -> FormatoCompleto.Baterias
}

fun cabemNomesDosFones(m: Medida) = m.largura >= 250

fun cabemNomesDosModos(m: Medida) = m.largura >= 300

fun cabemOsQuatroModos(m: Medida) = m.largura >= 4 * 48 + 3 * 4 + 24

fun formatoBateria(m: Medida) = when {
    m.largura < 140 -> FormatoBateria.Menor
    cabemNomesDosFones(m) -> FormatoBateria.Nomes
    else -> FormatoBateria.Numeros
}

fun formatoRuido(m: Medida) = when {
    m.largura < 110 -> FormatoRuido.Icone
    m.largura < 250 -> FormatoRuido.IconeENome
    else -> FormatoRuido.Quatro
}

fun formatoPerfis(m: Medida) = if (m.largura >= 180 && m.altura >= 110) FormatoPerfis.Lista else FormatoPerfis.Proximo

fun botoesDeMusica(m: Medida, vivo: Boolean): List<BotaoDeMusica> {
    val cabem = when {
        m.largura >= 272 -> BotaoDeMusica.entries
        m.largura >= 220 -> BotaoDeMusica.entries - BotaoDeMusica.Equalizador
        m.largura >= 168 -> listOf(BotaoDeMusica.Anterior, BotaoDeMusica.Tocar, BotaoDeMusica.Proxima)
        m.largura >= 116 -> listOf(BotaoDeMusica.Tocar, BotaoDeMusica.Proxima)
        else -> listOf(BotaoDeMusica.Tocar)
    }
    return if (vivo) cabem else cabem - BotaoDeMusica.Equalizador
}

fun medidas(t: TipoDeWidget): List<Medida> = when (t) {
    TipoDeWidget.Completo -> listOf(56, 110).flatMap { a -> listOf(180, 250, 300).map { Medida(it, a) } } +
        listOf(Medida(250, 210), Medida(300, 210))
    TipoDeWidget.Bateria -> listOf(Medida(40, 40), Medida(140, 40), Medida(250, 40))
    TipoDeWidget.Ruido -> listOf(Medida(40, 40), Medida(110, 40), Medida(250, 40))
    TipoDeWidget.Perfis -> listOf(Medida(40, 40), Medida(110, 40), Medida(180, 40), Medida(180, 110))
    TipoDeWidget.Musica -> listOf(40, 116, 168, 220, 272).map { Medida(it, 40) }
    TipoDeWidget.Botao -> listOf(Medida(40, 40))
}

fun toque(conexao: Conexao, pedeFones: Boolean) = when {
    !pedeFones || conexao == Conexao.Viva -> Toque.Faz
    conexao == Conexao.Chamando -> Toque.Espera
    else -> Toque.Conecta
}

fun menorCarga(esquerdo: Lado, direito: Lado): Int? {
    val lados = listOf(esquerdo, direito)
    val emUso = lados.filter { !it.carregando && !it.lugar.noEstojo }
    return emUso.mapNotNull { it.bateria }.minOrNull() ?: lados.mapNotNull { it.bateria }.minOrNull()
}

sealed interface NoBotao {
    data class DeAcao(val nome: String) : NoBotao
    data class DePerfil(val nome: String) : NoBotao

    fun escrito() = when (this) {
        is DeAcao -> ACAO + nome
        is DePerfil -> PERFIL + nome
    }

    companion object {
        private const val ACAO = "acao:"
        private const val PERFIL = "perfil:"

        fun le(texto: String?): NoBotao? = when {
            texto == null -> null
            texto.startsWith(ACAO) -> DeAcao(texto.removePrefix(ACAO))
            texto.startsWith(PERFIL) -> DePerfil(texto.removePrefix(PERFIL))
            else -> null
        }
    }
}
