package br.meusbuds.visual

import android.content.Context
import br.meusbuds.nucleo.MINUTOS_DO_SOM
import br.meusbuds.som.SituacaoDoSom

class TemaDeSons(private val frase: String, private vararg val nomes: Pair<String, String>) {
    val nome get() = tr(frase)
    val sons get() = nomes.toList()
}

val TEMAS_DOS_SONS = listOf(
    TemaDeSons(
        marca("Ruídos"),
        "branco" to marca("Ruído branco"), "rosa" to marca("Ruído rosa"), "marrom" to marca("Ruído marrom"), "verde" to marca("Ruído verde"),
        "grave" to marca("Ruído grave"),
    ),
    TemaDeSons(
        marca("Chuva"),
        "chuva_leve" to marca("Chuva leve"), "chuva_telhado" to marca("Chuva no telhado"), "chuva_janela" to marca("Chuva na janela"), "chuva_floresta" to marca("Chuva na floresta"),
        "chuva_bosque" to marca("Chuva no bosque"), "chuva_calha" to marca("Chuva na calha"), "chuva_cabana" to marca("Chuva na cabana"), "trovoada" to marca("Trovoada"),
        "trovoada_verao" to marca("Tempestade de verão"), "trovao_longe" to marca("Trovão ao longe"),
    ),
    TemaDeSons(
        marca("Água"),
        "mar" to marca("Mar"), "mar_calmo" to marca("Mar calmo"), "praia" to marca("Praia"), "ondas" to marca("Ondas"),
        "ondas_longas" to marca("Ondas na costa"), "ondas_lentas" to marca("Ondas lentas"), "rio" to marca("Rio"), "rio_largo" to marca("Rio largo"),
        "riacho" to marca("Riacho"), "riachinho" to marca("Riachinho"), "corrego" to marca("Córrego"), "correnteza" to marca("Correnteza"),
        "cachoeira" to marca("Cachoeira"), "fonte_praca" to marca("Fonte da praça"), "fonte_termal" to marca("Fonte termal"), "barco" to marca("Barco à noite"),
        "aquario" to marca("Aquário"), "chuveiro" to marca("Chuveiro"),
    ),
    TemaDeSons(
        marca("Natureza"),
        "floresta" to marca("Floresta"), "mata_dia" to marca("Mata de dia"), "bosque" to marca("Bosque tranquilo"), "passaros" to marca("Pássaros"),
        "primavera" to marca("Primavera"), "rouxinol" to marca("Cuco e rouxinol"), "grilos" to marca("Grilos"), "noite_mata" to marca("Noite na mata"),
        "noite_varanda" to marca("Noite na varanda"), "sapos" to marca("Sapos e grilos"), "vento" to marca("Vento"), "vento_suave" to marca("Vento suave"),
        "vento_montanha" to marca("Vento na montanha"), "vento_arvores" to marca("Vento nas árvores"), "brisa" to marca("Brisa"),
    ),
    TemaDeSons(
        marca("Aconchego"),
        "lareira" to marca("Lareira"), "lareira_estalos" to marca("Lareira estalando"), "lareira_chuva" to marca("Lareira com chuva"), "fogueira" to marca("Fogueira"),
        "gato" to marca("Gato ronronando"), "sinos_vento" to marca("Sinos de vento"), "taca" to marca("Taça tibetana"),
    ),
    TemaDeSons(
        marca("Calma"),
        "aurora" to marca("Aurora"), "noite_calma" to marca("Noite calma"), "horizonte" to marca("Horizonte"), "profundo" to marca("Profundo"),
    ),
    TemaDeSons(
        marca("Lugares"),
        "cafe" to marca("Refeitório"), "bar" to marca("Bar"), "biblioteca" to marca("Biblioteca"), "sala_estudo" to marca("Sala de estudo"),
        "cidade" to marca("Rua da cidade"), "teclado" to marca("Teclado"), "sinos_igreja" to marca("Sinos de igreja"),
    ),
    TemaDeSons(
        marca("Viagem"),
        "cabine" to marca("Cabine de avião"), "trem" to marca("Trem"), "trem_moderno" to marca("Trem moderno"), "trem_vapor" to marca("Trem a vapor"),
        "metro" to marca("Estação de metrô"), "navio" to marca("Navio por dentro"), "nave" to marca("Nave espacial"),
    ),
    TemaDeSons(
        marca("Máquinas"),
        "ventilador" to marca("Ventilador"), "ar_condicionado" to marca("Ar-condicionado"), "secadora" to marca("Secadora"),
    ),
)

val NOMES_DOS_SONS = TEMAS_DOS_SONS.flatMap { it.sons }.toMap()

private val PRONTAS = setOf(
    marca("Noite no brejo"), marca("Cabana na chuva"), marca("Acampamento"), marca("Praia ao entardecer"), marca("Floresta viva"),
    marca("Sono profundo"), marca("Meditar"), marca("Estudar"), marca("Trem noturno"), marca("Voo tranquilo"),
)

fun nomeDaMistura(nome: String) = if (nome in PRONTAS) tr(nome) else nome

fun situacaoDoSom(ctx: Context, s: SituacaoDoSom) = when {
    !s.ligado -> ""
    s.esperando -> tr("Esperando o fone")
    s.fim != null -> tr("Tocando até {0}", hora(ctx, s.fim))
    else -> tr("Tocando sem parar")
}

fun duracoes(atual: Int) = (MINUTOS_DO_SOM + atual).distinct().sorted().map { it to if (it == 0) tr("Sem parar") else tr("{0} min", it) }
