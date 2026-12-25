package br.meusbuds.telas

import androidx.annotation.DrawableRes
import br.meusbuds.R
import br.meusbuds.visual.marca
import br.meusbuds.visual.tr

enum class Pagina(internal val frase: String, val dentroDe: Pagina? = null) {
    Equalizador(marca("Equalizador")),
    Ruido(marca("Ruído e som ambiente")),
    Chamadas(marca("Chamadas e vídeos")),
    Escuta(marca("Ouvir pelo microfone")),
    Troca(marca("Troca entre aparelhos")),
    Perfis(marca("Perfis e lugares")),
    Pausa(marca("Bateria e pausa")),
    Inteligente(marca("Som inteligente")),
    Ambiente(marca("Som de ambiente")),
    Haste(marca("Toques na haste")),
    Cabeca(marca("Cabeça e voz")),
    Avisos(marca("Avisos e widgets")),
    Widgets(marca("Widgets"), Avisos),
    Aplicativo(marca("Aplicativo")),
    Cuidados(marca("Testes e restauração")),
    Sobre(marca("Sobre"));

    val nome get() = tr(frase)
}

class Categoria(private val frase: String, vararg val paginas: Pagina) {
    val nome get() = tr(frase)
}

enum class Aba(private val frase: String, @param:DrawableRes val icone: Int, vararg val categorias: Categoria) {
    Inicio(marca("Início"), R.drawable.ic_fone, Categoria(marca("Início"), Pagina.Ambiente)),
    Som(
        marca("Som"), R.drawable.ic_som,
        Categoria(marca("Ouvir"), Pagina.Equalizador, Pagina.Inteligente, Pagina.Ruido, Pagina.Chamadas, Pagina.Escuta),
        Categoria(marca("Automação"), Pagina.Troca, Pagina.Perfis, Pagina.Pausa),
    ),
    Ajustes(
        marca("Ajustes"), R.drawable.ic_ajustes,
        Categoria(marca("Controles"), Pagina.Haste, Pagina.Cabeca),
        Categoria(marca("Geral"), Pagina.Avisos, Pagina.Aplicativo, Pagina.Cuidados, Pagina.Sobre),
    );

    val paginas get() = categorias.flatMap { it.paginas.toList() }
    val nome get() = tr(frase)

    companion object {
        fun de(p: Pagina) = entries.first { (p.dentroDe ?: p) in it.paginas }
    }
}

data class Local(val aba: Aba = Aba.Inicio, val pagina: Pagina? = null) {
    val texto get() = "${aba.name}/${pagina?.name.orEmpty()}"

    private val fundo get() = if (pagina == null) 0 else if (pagina.dentroDe == null) 1 else 2

    fun volta() = if (pagina != null) copy(pagina = pagina.dentroDe) else Local()

    fun vemDepoisDe(outro: Local) = if (aba == outro.aba) fundo > outro.fundo else aba > outro.aba

    companion object {
        fun de(texto: String?): Local {
            val (aba, pagina) = texto.orEmpty().split('/').let { it[0] to it.getOrNull(1) }
            return Local(Aba.entries.firstOrNull { it.name == aba } ?: Aba.Inicio, Pagina.entries.firstOrNull { it.name == pagina })
        }
    }
}
