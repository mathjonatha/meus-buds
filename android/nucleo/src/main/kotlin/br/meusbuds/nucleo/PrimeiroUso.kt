package br.meusbuds.nucleo

enum class Etapa { Comeco, Bluetooth, Avisos, Cartao, Lugar, Sempre, Microfone, Musica, Instalar, Fim }

val ETAPAS_DO_COMECO = listOf(Etapa.Bluetooth, Etapa.Avisos, Etapa.Cartao, Etapa.Lugar, Etapa.Sempre)

private const val SEM_PERGUNTA = 400L

data class Liberado(
    val bluetooth: Boolean = false,
    val avisos: Boolean? = false,
    val cartao: Boolean = false,
    val lugarNoUso: Boolean = false,
    val lugarSempre: Boolean = false,
    val semRestricao: Boolean = false,
    val inicioAutomatico: Boolean = false,
    val microfone: Boolean = false,
    val instalar: Boolean = false,
    val musica: Boolean = false,
) {
    fun falta(p: Etapa) = when (p) {
        Etapa.Bluetooth -> !bluetooth
        Etapa.Avisos -> avisos == false
        Etapa.Cartao -> !cartao
        Etapa.Lugar -> !lugarSempre
        Etapa.Sempre -> !semRestricao
        Etapa.Microfone -> !microfone
        Etapa.Instalar -> !instalar
        Etapa.Musica -> !musica
        Etapa.Comeco, Etapa.Fim -> false
    }

    fun mostra(p: Etapa) = p == Etapa.Comeco || p == Etapa.Fim || falta(p) || p == Etapa.Sempre && inicioAutomatico
}

fun roteiro(l: Liberado) = listOf(Etapa.Comeco) + ETAPAS_DO_COMECO.filter(l::mostra) + Etapa.Fim

fun List<Etapa>.depois(atual: Etapa, l: Liberado) = drop(indexOf(atual) + 1).firstOrNull(l::mostra) ?: Etapa.Fim

fun List<Etapa>.antes(atual: Etapa, l: Liberado) = take(indexOf(atual).coerceAtLeast(0)).lastOrNull(l::mostra)

fun List<Etapa>.retoma(parou: Etapa?, l: Liberado) = when {
    parou == null || parou !in this -> Etapa.Comeco
    l.mostra(parou) -> parou
    else -> depois(parou, l)
}

fun List<Etapa>.adiados(l: Liberado) = filter(l::falta)

fun segueSozinho(p: Etapa, l: Liberado, guardaLugar: Boolean) = p in ETAPAS_DO_COMECO && !l.mostra(p) && (p != Etapa.Lugar || guardaLugar)

fun negadaDeVez(explicava: Boolean, explica: Boolean, jaNegou: Boolean, saiuDaTela: Boolean, demora: Long) =
    !explica && !saiuDaTela && (explicava || jaNegou || demora < SEM_PERGUNTA)

fun instalacaoNova(nuncaAtualizado: Boolean, bluetooth: Boolean) = nuncaAtualizado && !bluetooth
