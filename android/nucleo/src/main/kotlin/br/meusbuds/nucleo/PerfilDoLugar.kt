package br.meusbuds.nucleo

import kotlinx.serialization.Serializable

@Serializable
data class Ligacoes(val lugares: Map<Long, String> = emptyMap(), val fora: String? = null) {
    fun de(onde: Onde) = when (onde) {
        is Onde.Em -> lugares[onde.id]
        Onde.Fora -> fora
        Onde.NaoSei -> null
    }

    fun ondeEntra(perfil: String, salvos: List<LugarSalvo>): List<Onde> =
        (salvos.map { Onde.Em(it.id) } + listOfNotNull(Onde.Fora.takeIf { salvos.isNotEmpty() })).filter { de(it) == perfil }

    fun liga(perfil: String, onde: Set<Onde>) = Ligacoes(
        lugares.filterValues { it != perfil } + onde.filterIsInstance<Onde.Em>().associate { it.id to perfil },
        if (Onde.Fora in onde) perfil else fora.takeIf { it != perfil },
    )

    fun renomeia(antes: String, novo: String): Ligacoes {
        if (antes == novo) return this
        val livre = semPerfil(novo)
        return Ligacoes(livre.lugares.mapValues { if (it.value == antes) novo else it.value }, if (livre.fora == antes) novo else livre.fora)
    }

    fun semPerfil(nome: String) = liga(nome, emptySet())

    fun semLugar(id: Long) = copy(lugares = lugares - id)

    fun validas(perfis: List<String>, salvos: List<LugarSalvo>) = Ligacoes(
        lugares.filter { (id, nome) -> nome in perfis && salvos.any { it.id == id } },
        fora?.takeIf { it in perfis && salvos.isNotEmpty() },
    )
}

@Serializable
data class Decidido(val lugar: Long? = null, val perfil: String? = null) {
    fun renomeia(antes: String, novo: String) = if (perfil == antes) copy(perfil = novo) else this
}

sealed interface PeloLugar {
    data class Usa(val perfil: String) : PeloLugar
    data object Para : PeloLugar
    data object Nada : PeloLugar
}

data class Decisao(val decidido: Decidido?, val faz: PeloLugar)

fun Guardado.noLugar(onde: Onde, ligacoes: Ligacoes, escolheuNaBusca: Boolean = false): Decisao {
    if (onde == Onde.NaoSei) return Decisao(decidido, PeloLugar.Nada)
    val aqui = Decidido((onde as? Onde.Em)?.id, ligacoes.de(onde))
    val faz = when {
        escolheuNaBusca || aqui == decidido || aqui.perfil == perfil -> PeloLugar.Nada
        aqui.perfil != null -> PeloLugar.Usa(aqui.perfil)
        quem == Quem.PorLugar -> PeloLugar.Para
        else -> PeloLugar.Nada
    }
    return Decisao(aqui, faz)
}
