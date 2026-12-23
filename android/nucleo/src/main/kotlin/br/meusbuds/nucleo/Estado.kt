package br.meusbuds.nucleo

enum class Lugar {
    Desconhecido, NoOuvido, Fora, NoEstojo, EstojoFechado;

    val noEstojo get() = this == NoEstojo || this == EstojoFechado

    companion object {
        internal fun de(b: Int) = entries.getOrElse(b) { Desconhecido }
    }
}

data class Multiponto(val doisAparelhos: Boolean, val aqui: Boolean, val tocando: Boolean, val emChamada: Boolean)

enum class Aparelho {
    Computador, Celular;

    companion object {
        fun de(tipo: Int?) = when (tipo) { 1 -> Computador; 2 -> Celular; else -> null }
    }
}

data class Lado(val bateria: Int? = null, val lugar: Lugar = Lugar.Desconhecido, val carregando: Boolean = false)

data class Informacoes(
    val firmwareE: String? = null,
    val firmwareD: String? = null,
    val hardware: String? = null,
    val serieE: String? = null,
    val serieD: String? = null,
    val estojoVersao: String? = null,
    val temperaturaE: Double? = null,
    val temperaturaD: Double? = null,
    val tensaoE: Double? = null,
    val tensaoD: Double? = null,
    val ciclosE: Long? = null,
    val ciclosD: Long? = null,
)

data class Estado(
    val esquerdo: Lado = Lado(),
    val direito: Lado = Lado(),
    val estojo: Lado = Lado(),
    val cor: Int? = null,
    val ajustes: Ajustes = Ajustes(),
    val info: Informacoes = Informacoes(),
    val multiponto: Multiponto? = null,
    val outro: Aparelho? = null,
    val mudoE: Boolean = false,
    val mudoD: Boolean = false,
    val sincronizado: Boolean = false,
) {
    val noOuvido get() = listOf(esquerdo, direito).count { it.lugar == Lugar.NoOuvido }

    fun aceitaModo(modo: Int) = when (noOuvido) {
        0 -> false
        1 -> ajustes.umFone || modo == 0 || modo == 2
        else -> true
    }

    fun desconectado() = Estado(info = info, ajustes = ajustes, cor = cor, outro = outro, estojo = Lado(estojo.bateria))
}

sealed interface Novidade {
    data object Nada : Novidade
    data object Mudou : Novidade
    data object StatusCompleto : Novidade
    data object BandasEq : Novidade
    data class Confirmado(val id: Int) : Novidade
    data object ModoMudou : Novidade
    data object BuscaParou : Novidade
    data class Encaixe(val e: Int, val d: Int) : Novidade
    data class Autoteste(val erros: Int) : Novidade
    data class AcaoDoApp(val esquerdo: Boolean) : Novidade
    data object Bixby : Novidade
    data class Cabeca(val q: Quaternio) : Novidade
    data object Superaquecimento : Novidade
}
