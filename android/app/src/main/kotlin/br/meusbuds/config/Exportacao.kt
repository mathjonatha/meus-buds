package br.meusbuds.config

import br.meusbuds.nucleo.Ajustes
import br.meusbuds.nucleo.Campo
import br.meusbuds.nucleo.Campos
import br.meusbuds.nucleo.CurvaPorLink
import br.meusbuds.nucleo.NotificacaoFixa
import br.meusbuds.nucleo.Perfil
import br.meusbuds.nucleo.conferidos
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import java.io.ByteArrayOutputStream
import java.io.InputStream

private const val APP = "meus-buds"
private const val ORIGEM = "android"
private const val FORMATO = 1
private const val CURVAS_NO_MAXIMO = 50
private val FORA = setOf("conta", "escutaMicrofone", "guardarLugar", "curvas")
private val rigoroso = Json { encodeDefaults = true }

object Exportacao {
    const val TAMANHO_MAXIMO = 256 * 1024

    class Trazido internal constructor(val mesmaFamilia: Boolean, private val preferencias: Map<String, JsonElement>, private val curvas: List<Curva>) {
        fun aplica(c: Config, associado: Boolean = false): Config {
            val novo = (preferencias - "perfis").entries.fold(c) { atual, (chave, valor) -> atual.junta(chave, valor) }.nosLimites(c)
            val nomes = curvas.map { it.nome }
            val perfis = (preferencias["perfis"] as? JsonArray)?.mapNotNull(::perfil)?.conferidos()?.take(PERFIS_NO_MAXIMO)
            val fixa = novo.notificacaoFixa.takeUnless { it == NotificacaoFixa.Nenhuma && !associado } ?: NotificacaoFixa.Discreta
            return novo.copy(notificacaoFixa = fixa, curvas = c.curvas.filterNot { it.nome in nomes } + curvas, perfis = perfis ?: c.perfis)
        }
    }

    fun faz(c: Config): String {
        val tudo = c.emJson()
        val semCalibrar = listOfNotNull("eixoSim".takeIf { c.eixoSim == null }, "eixoNao".takeIf { c.eixoNao == null })
        return buildJsonObject {
            put("app", APP)
            put("formato", FORMATO)
            put("origem", ORIGEM)
            put("curvas", tudo.getValue("curvas"))
            put("preferencias", JsonObject(tudo - FORA - semCalibrar))
        }.toString()
    }

    fun le(entrada: InputStream): Trazido? {
        val bytes = entrada.ateOLimite()
        if (bytes.size > TAMANHO_MAXIMO) return null
        val raiz = runCatching { rigoroso.parseToJsonElement(bytes.decodeToString().removePrefix("\uFEFF")).jsonObject }.getOrNull() ?: return null
        if (raiz["app"].texto() != APP || raiz["formato"].inteiro() != FORMATO) return null
        val mesma = raiz["origem"].texto() == ORIGEM
        val preferencias = (raiz["preferencias"] as? JsonObject)?.takeIf { mesma }.orEmpty() - FORA
        val curvas = (raiz["curvas"] as? JsonArray).orEmpty().mapNotNull(::curva).associateBy { it.nome }.values.take(CURVAS_NO_MAXIMO)
        return Trazido(mesma, preferencias, curvas)
    }
}

private fun InputStream.ateOLimite(): ByteArray {
    val saida = ByteArrayOutputStream()
    val bloco = ByteArray(8192)
    while (saida.size() <= Exportacao.TAMANHO_MAXIMO) saida.write(bloco, 0, read(bloco).takeIf { it >= 0 } ?: break)
    return saida.toByteArray()
}

private fun JsonElement?.aspas() = (this as? JsonPrimitive)?.isString == true
private fun JsonElement?.texto() = (this as? JsonPrimitive)?.takeIf { it.isString }?.content
private fun JsonElement?.inteiro() = (this as? JsonPrimitive)?.takeUnless { it.isString }?.intOrNull

private fun Config.emJson() = rigoroso.encodeToJsonElement(Config.serializer(), this).jsonObject

private fun Config.junta(chave: String, valor: JsonElement): Config {
    val atual = emJson()
    if (chave !in atual) return this
    val novo = runCatching { rigoroso.decodeFromJsonElement(Config.serializer(), JsonObject(atual + (chave to valor))) }.getOrNull()
    return novo?.takeIf { it.emJson()[chave].aspas() == valor.aspas() } ?: this
}

private fun <T> Campo<T>.aceita(v: T) = muda(Ajustes(), v) != null

private fun <T> T.ou(antes: T, vale: (T) -> Boolean) = if (vale(this)) this else antes

private fun Config.nosLimites(antes: Config) = copy(
    alertaBateria = alertaBateria.coerceIn(ALERTA_DE_BATERIA),
    escutaVolume = escutaVolume.coerceIn(VOLUME_DA_ESCUTA),
    posturaGraus = posturaGraus.coerceIn(GRAUS_DA_POSTURA),
    daquiModo = daquiModo.ou(antes.daquiModo) { it == null || Campos.modo.aceita(it) },
    daquiEq = daquiEq.ou(antes.daquiEq) { it == null || Campos.eq.aceita(it) },
    reuniaoModo = reuniaoModo.ou(antes.reuniaoModo, Campos.modo::aceita),
    eixoSim = eixoSim?.takeIf { it.size == 3 } ?: antes.eixoSim,
    eixoNao = eixoNao?.takeIf { it.size == 3 } ?: antes.eixoNao,
    inteligente = inteligente.certo(),
    sons = sons.certo(),
    economia = economia.certo(),
)

private fun perfil(e: JsonElement) = runCatching { leveza.decodeFromJsonElement(Perfil.serializer(), e) }.getOrNull()

private fun curva(e: JsonElement): Curva? {
    val o = e as? JsonObject ?: return null
    val nome = CurvaPorLink.limpaNome(o["nome"].texto().orEmpty()).ifEmpty { return null }
    val bandas = (o["bandas"] as? JsonArray)?.map { it.inteiro() ?: return null } ?: return null
    return Curva(nome, bandas).takeIf { Campos.eqBandas.aceita(bandas) }
}
