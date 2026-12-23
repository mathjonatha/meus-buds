package br.meusbuds.nucleo

data class Ligado(val tipo: Int, val conta: Int) {
    val celular get() = tipo == CELULAR

    private companion object {
        const val CELULAR = 2
    }
}

private const val INICIO = 15
private const val TAMANHO_DO_BLOCO = 30
private const val ENDERECO = 6
private const val TIPO = 6
private const val CONTA = 19

fun Quadro.eRegistro() = id == 1 && dados.size > INICIO + CONTA + 1 && dados[0] == 0x45 && dados[1] == 0x02

fun Quadro.ligados(): List<Ligado> {
    if (!eRegistro()) return emptyList()
    return listOf(INICIO, INICIO + TAMANHO_DO_BLOCO)
        .filter { b -> b + CONTA + 1 < dados.size && (b until b + ENDERECO).any { dados[it] != 0 } }
        .map { b -> Ligado(dados[b + TIPO], dados[b + CONTA + 1] shl 8 or dados[b + CONTA]) }
}

fun outroAparelho(ligados: List<Ligado>): Aparelho? {
    if (ligados.size < 2) return null
    val eu = ligados.indexOfFirst { it.celular }.coerceAtLeast(0)
    return Aparelho.de(ligados[1 - eu].tipo)
}

fun contaParaSeguir(ligados: List<Ligado>, minha: Int, padrao: Int): Int? =
    ligados.takeIf { it.size > 1 }?.firstOrNull { it.celular && it.conta != 0 && it.conta != minha && it.conta != padrao }?.conta
