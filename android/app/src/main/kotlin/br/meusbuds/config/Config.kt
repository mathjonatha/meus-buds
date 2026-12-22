package br.meusbuds.config

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

enum class Tema { Sistema, Escuro, Claro }
enum class Destaque { Pessego, Gelo, Rosa, Aco, Sistema }
enum class CorDoFone { Auto, Preto, Branco, Pessego }

const val CONTA_PADRAO = 0x4D42

@Serializable
data class Curva(val nome: String, val bandas: List<Int>)

@Serializable
data class Config(
    val tema: Tema = Tema.Sistema,
    val destaque: Destaque = Destaque.Pessego,
    val corDoFone: CorDoFone = CorDoFone.Auto,
    val trocaAutomatica: Boolean = true,
    val pausarAoPerder: Boolean = true,
    val cartaoAoConectar: Boolean = true,
    val proximidade: Boolean = false,
    val avisarEmUso: Boolean = false,
    val alertaBateria: Int = 15,
    val tirarPausa: Boolean = false,
    val colocarRetoma: Boolean = false,
    val gestosCabeca: Boolean = false,
    val gestoSim: Acao = Acao.Tocar,
    val gestoNao: Acao = Acao.Proxima,
    val segurarE: Acao = Acao.Microfone,
    val segurarD: Acao = Acao.Microfone,
    val curvas: List<Curva> = emptyList(),
    val escutaMicrofone: String = "",
    val escutaVolume: Int = 100,
    val eixoSim: List<Double>? = null,
    val eixoNao: List<Double>? = null,
    val conta: Int = CONTA_PADRAO,
)

enum class Acao(val texto: String) {
    Nada("Nada"), Ruido("Alternar ruído"), Anc("Ligar ANC"), Ambiente("Ligar som ambiente"), Conversa("Detectar minha voz"),
    Equalizador("Próximo equalizador"), Microfone("Silenciar microfone"), Tocar("Tocar ou pausar"), Proxima("Próxima faixa"),
    Anterior("Faixa anterior"), Trazer("Trazer áudio para cá"), Assistente("Assistente de voz"),
    Adaptativo("Ligar adaptativo"), Desligado("Desligar controle de ruído"),
}

val leveza = Json { ignoreUnknownKeys = true; coerceInputValues = true }

object ConfigEmArquivo : Serializer<Config> {
    override val defaultValue = Config()
    override suspend fun readFrom(input: InputStream): Config = try {
        leveza.decodeFromString(Config.serializer(), input.readBytes().decodeToString())
    } catch (e: SerializationException) {
        throw CorruptionException("preferências ilegíveis", e)
    }

    override suspend fun writeTo(t: Config, output: OutputStream) =
        output.write(leveza.encodeToString(Config.serializer(), t).encodeToByteArray())
}
