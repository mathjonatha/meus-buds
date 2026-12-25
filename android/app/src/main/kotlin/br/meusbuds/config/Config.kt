package br.meusbuds.config

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import br.meusbuds.nucleo.Economia
import br.meusbuds.nucleo.NotificacaoFixa
import br.meusbuds.nucleo.Perfil
import br.meusbuds.nucleo.SomInteligente
import br.meusbuds.nucleo.SonsDeAmbiente
import br.meusbuds.visual.marca
import br.meusbuds.visual.tr
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.InputStream
import java.io.OutputStream

enum class Tema { Sistema, Escuro, Claro }
enum class Destaque { Pessego, Gelo, Rosa, Aco, Sistema }
enum class CorDoFone { Auto, Preto, Branco, Pessego }

const val CONTA_PADRAO = 0x4D42
const val PERFIS_NO_MAXIMO = 20
val ALERTA_DE_BATERIA = 5..50
val GRAUS_DA_POSTURA = 10..60
val VOLUME_DA_ESCUTA = 50..800

@Serializable
data class Curva(val nome: String, val bandas: List<Int>)

@Serializable
data class Config(
    val tema: Tema = Tema.Sistema,
    val destaque: Destaque = Destaque.Pessego,
    val corDoFone: CorDoFone = CorDoFone.Auto,
    val trocaAutomatica: Boolean = true,
    val chamarAoTocar: Boolean = true,
    val pausarAoPerder: Boolean = true,
    val cartaoAoConectar: Boolean = true,
    val avisoDeModo: Boolean = true,
    val avisoDoMicrofone: Boolean = true,
    val notificacaoFixa: NotificacaoFixa = NotificacaoFixa.Completa,
    val proximidade: Boolean = false,
    val avisarEmUso: Boolean = false,
    val guardarLugar: Boolean = false,
    val alertaBateria: Int = 15,
    val avisoDeCarga: Boolean = true,
    val tirarPausa: Boolean = false,
    val colocarRetoma: Boolean = false,
    val gestosCabeca: Boolean = false,
    val gestoSim: Acao = Acao.Tocar,
    val gestoNao: Acao = Acao.Proxima,
    val postura: Boolean = false,
    val posturaGraus: Int = 25,
    val segurarE: Acao = Acao.Microfone,
    val segurarD: Acao = Acao.Microfone,
    val curvas: List<Curva> = emptyList(),
    val daquiLigado: Boolean = false,
    val daquiModo: Int? = null,
    val daquiEq: Int? = null,
    val reuniao: Boolean = false,
    val reuniaoModo: Int = 2,
    val atualizarSozinho: Boolean = true,
    val escutaMicrofone: String = "",
    val escutaVolume: Int = 100,
    val eixoSim: List<Double>? = null,
    val eixoNao: List<Double>? = null,
    val conta: Int = CONTA_PADRAO,
    val perfis: List<Perfil> = emptyList(),
    val inteligente: SomInteligente = SomInteligente(),
    val sons: SonsDeAmbiente = SonsDeAmbiente(),
    val economia: Economia = Economia(),
) {
    val chamaAoTocar get() = trocaAutomatica && chamarAoTocar
    val escutaPorPerto get() = proximidade || chamaAoTocar
}

enum class Acao(private val frase: String) {
    Nada(marca("Nada")), Ruido(marca("Alternar ruído")), Anc(marca("Ligar ANC")), Ambiente(marca("Ligar som ambiente")), Conversa(marca("Detectar minha voz")),
    Equalizador(marca("Próximo equalizador")), Microfone(marca("Silenciar microfone")), Tocar(marca("Tocar ou pausar")), Proxima(marca("Próxima faixa")),
    Anterior(marca("Faixa anterior")), Trazer(marca("Trazer áudio para cá")), Assistente(marca("Assistente de voz")),
    Adaptativo(marca("Ligar adaptativo")), Desligado(marca("Desligar controle de ruído")),
    ProximoPerfil(marca("Próximo perfil"));

    val texto get() = tr(frase)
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
