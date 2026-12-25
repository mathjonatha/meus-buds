package br.meusbuds.fone

import br.meusbuds.nucleo.Gesto

sealed interface Aviso {
    data class Aceito(val campo: String, val certeza: Boolean) : Aviso
    data class Erro(val texto: String, val campo: String? = null) : Aviso
    data object PrecisaDoSistema : Aviso
    data object Conectou : Aviso
    data object Desconectou : Aviso
    data object BateriaBaixa : Aviso
    data object EstojoBaixo : Aviso
    data object Economizando : Aviso
    data class Carregado(val e: Boolean, val d: Boolean) : Aviso
    data object FonesTirados : Aviso
    data object FoneColocado : Aviso
    data object Postura : Aviso
    data class Cabeca(val gesto: Gesto) : Aviso
    data class Encaixe(val e: Int, val d: Int) : Aviso
    data class Autoteste(val erros: Int) : Aviso
}
