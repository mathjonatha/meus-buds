package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val arquivo = Json { ignoreUnknownKeys = true }

enum class Conexao { Nenhuma, Chamando, Viva }

@Serializable
data class Leitura(
    val esquerdo: Int? = null,
    val direito: Int? = null,
    val estojo: Int? = null,
    val modo: Int = 0,
    val cor: Int? = null,
    val hora: Long = 0,
) {
    fun com(e: Estado, agora: Long): Leitura {
        val nova = Leitura(e.esquerdo.bateria ?: esquerdo, e.direito.bateria ?: direito, e.estojo.bateria ?: estojo, e.ajustes.modo, e.cor ?: cor, hora)
        return if (nova == this) this else nova.copy(hora = agora)
    }

    fun escrita() = arquivo.encodeToString(serializer(), this)

    companion object {
        fun le(texto: String) = runCatching { arquivo.decodeFromString(serializer(), texto) }.getOrDefault(Leitura())
    }
}

data class Retrato(
    val conexao: Conexao = Conexao.Nenhuma,
    val esquerdo: Lado = Lado(),
    val direito: Lado = Lado(),
    val estojo: Lado = Lado(),
    val modo: Int = 0,
    val cor: Int? = null,
    val eq: Int = 0,
    val conversa: Boolean = false,
    val somFora: Boolean = false,
    val perfis: List<String> = emptyList(),
    val emUso: String? = null,
    val aparencia: String = "",
) {
    val vivo get() = conexao == Conexao.Viva

    fun visto(t: TipoDeWidget): List<Any?> = listOf(conexao, aparencia) + when (t) {
        TipoDeWidget.Completo -> listOf(esquerdo, direito, estojo, modo, cor, eq, somFora, perfis.isEmpty(), emUso)
        TipoDeWidget.Bateria -> listOf(esquerdo, direito, estojo)
        TipoDeWidget.Ruido -> listOf(modo)
        TipoDeWidget.Perfis -> listOf(perfis, emUso)
        TipoDeWidget.Musica -> listOf(eq, somFora)
        TipoDeWidget.Botao -> listOf(modo, eq, conversa, somFora, perfis, emUso)
    }

    companion object {
        fun de(conexao: Conexao, e: Estado, l: Leitura, perfis: List<String>, emUso: String?, aparencia: String): Retrato {
            val vivo = conexao == Conexao.Viva
            return Retrato(
                conexao = conexao,
                esquerdo = if (vivo) e.esquerdo else Lado(l.esquerdo),
                direito = if (vivo) e.direito else Lado(l.direito),
                estojo = if (vivo) e.estojo else Lado(l.estojo),
                modo = if (vivo) e.ajustes.modo else l.modo,
                cor = e.cor ?: l.cor,
                eq = if (vivo) e.ajustes.eq else 0,
                conversa = vivo && e.ajustes.conversa,
                somFora = vivo && e.multiponto?.aqui == false,
                perfis = perfis,
                emUso = emUso?.takeIf { it in perfis },
                aparencia = aparencia,
            )
        }
    }
}

fun mudaram(antes: Retrato?, agora: Retrato) = TipoDeWidget.entries.filter { antes == null || antes.visto(it) != agora.visto(it) }
