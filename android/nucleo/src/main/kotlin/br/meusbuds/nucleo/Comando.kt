package br.meusbuds.nucleo

class Confirmacao private constructor() {
    companion object {
        fun digitada(texto: String) = if (texto.trim().uppercase() in listOf("RESTAURAR", "RESET")) Confirmacao() else null
    }
}

enum class Consulta(internal val id: Int) {
    Sku(0x22), Diagnostico(0x26), Serie(0x29), Estojo(0xCD), Ciclos(0xCE), TipoBateria(0x94), Multiponto(0x76)
}

enum class Resposta { Confirma, Silencio, Nenhuma }

sealed class Comando(
    internal vararg val corpo: Int,
    val resposta: Resposta = Resposta.Confirma,
    val canal: Canal = Canal.Ajustes,
    private val sinais: Int = 0,
) {
    val id get() = corpo[0]

    fun quadro() = monta(canal, corpo, sinais)

    class Modo(v: Int) : Comando(0x78, v.coerceIn(0, 3))
    class NivelAnc(v: Int) : Comando(0x83, v.coerceIn(0, 4))
    class VolumeAmbiente(v: Int) : Comando(0x84, v.coerceIn(0, 4))
    class Adaptativo(nivel: Int, sonsAltos: Boolean) : Comando(0x49, nivel, sonsAltos.n, 0)
    class Conversa(v: Boolean) : Comando(0x7A, v.n)
    class ConversaTempo(v: Int) : Comando(0x7B, v.coerceIn(0, 2))
    class Sirene(v: Boolean) : Comando(0xDE, v.n)
    class UmFone(v: Boolean) : Comando(0x6F, v.n)
    class VolumeAdaptativo(v: Boolean) : Comando(0xD9, v.n)
    class PausaAuto(v: Boolean) : Comando(0x6C, v.n)
    class Ambiente(a: Ajustes) : Comando(
        0x82, a.ambLigado.n, a.ambE.coerceIn(0, 4), a.ambD.coerceIn(0, 4), a.ambFeixe, a.ambVoz.n, a.ambReducao.coerceIn(0, 14),
    )
    class AmbienteExtra(v: Boolean) : Comando(0x96, v.n)
    class Eq(v: Int) : Comando(0x86, if (v == 7) 7 else v.coerceIn(0, 5))
    class EqBandas(ganhos: List<Int>) : Comando(
        0x89, 9, *IntArray(9) { ganhos[it].coerceIn(-10, 10) and 0xFF },
    )
    data object LerEq : Comando(0x69, resposta = Resposta.Nenhuma)
    class EqAdaptativo(v: Boolean) : Comando(0xDA, v.n, resposta = Resposta.Silencio)
    class Balanco(v: Int) : Comando(0x8F, v.coerceIn(0, 32))
    class Toques(a: Ajustes) : Comando(
        0x90, 1, a.toqueUm.n, a.toqueDois.n, a.toqueTres.n, a.toqueSegurar.n,
        a.toqueDoisChamada.n, a.toqueSegurarChamada.n, a.toqueDeslizar.n, 1, 1,
    )
    class AcaoSegurar(e: Int, d: Int) : Comando(0x92, e.coerceIn(1, 6), d.coerceIn(1, 6), resposta = Resposta.Silencio)
    class Ciclo(e: Int, d: Int) : Comando(0x79, e and 15, d and 15)
    class ConexaoContinua(v: Boolean) : Comando(0xAF, (!v).n)
    class PropriaVoz(v: Boolean) : Comando(0x8B, v.n)
    class CaminhoChamada(v: Boolean) : Comando(0x6E, (!v).n)
    class ChamadaNitida(v: Boolean) : Comando(0x48, v.n)
    class BaixaLatencia(v: Boolean) : Comando(0x85, v.n)
    class FalarSemParar(v: Boolean) : Comando(0x7D, v.n)
    class ComandosVoz(v: Boolean) : Comando(0x64, 1, v.n)
    class Bixby(v: Boolean) : Comando(0x97, v.n)
    class BixbyIdioma(v: Int) : Comando(0x99, v.coerceIn(0, 9), resposta = Resposta.Silencio)
    class Espacial(audio: Boolean, rastreio: Boolean) : Comando(0x7C, audio.n, rastreio.n)

    data object SensorLiga : Comando(0xC3, 0, resposta = Resposta.Nenhuma)
    data object SensorMantem : Comando(0xC3, 4, resposta = Resposta.Nenhuma)
    data object SensorDesliga : Comando(0xC3, 1, resposta = Resposta.Nenhuma)

    data object BuscaInicia : Comando(0xA0, resposta = Resposta.Nenhuma)
    data object BuscaPara : Comando(0xA1, resposta = Resposta.Nenhuma)
    class Mudo(e: Boolean, d: Boolean) : Comando(0xA2, e.n, d.n)
    class Encaixe(v: Boolean) : Comando(0x9D, v.n, resposta = Resposta.Nenhuma)
    data object Autoteste : Comando(0xAB, resposta = Resposta.Nenhuma)

    data object Identifica : Comando(0x88, 1, 1, 34, resposta = Resposta.Nenhuma)
    class Pergunta(c: Consulta) : Comando(c.id, resposta = Resposta.Nenhuma)
    data object Pareamento : Comando(0x72, resposta = Resposta.Nenhuma)

    @Suppress("UNUSED_PARAMETER")
    class RestauraFabrica(prova: Confirmacao) : Comando(0x50, resposta = Resposta.Nenhuma)

    class TrocaAutomatica(conta: Int) : Comando(
        0x01, 0x43, 0x04, 0x03, 0x07, 0x00, 0x00, 0x0B, 0x02, 0x01, conta shr 8 and 0xFF, conta and 0xFF,
        resposta = Resposta.Nenhuma, canal = Canal.Troca,
    )

    data object LerTroca : Comando(0x01, 0x44, 0x00, 0x02, resposta = Resposta.Nenhuma, canal = Canal.Troca)

    data object TrazAudio : Comando(0x01, 0x71, 0x02, resposta = Resposta.Nenhuma, canal = Canal.Troca, sinais = 0x1000)
    data object TrazAudioPelosAjustes : Comando(0x71, 0x02, resposta = Resposta.Nenhuma)
}

private val Boolean.n get() = if (this) 1 else 0
