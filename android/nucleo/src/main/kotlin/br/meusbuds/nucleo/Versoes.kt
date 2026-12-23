package br.meusbuds.nucleo

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class VersaoPublicada(
    val versao: String,
    val codigo: Long,
    @SerialName("sdk_minimo") val sdkMinimo: Int = 0,
    val url: String,
    val tamanho: Long,
    val sha256: String,
)

@Serializable
private data class Lista(val android: VersaoPublicada? = null)

private val leitura = Json { ignoreUnknownKeys = true }

fun leVersao(texto: String): VersaoPublicada? = leitura.decodeFromString(Lista.serializer(), texto).android

fun VersaoPublicada.serve(codigoAtual: Long, sdk: Int) = codigo > codigoAtual && sdk >= sdkMinimo

private val CASAS = listOf("github.com", "release-assets.githubusercontent.com", "objects.githubusercontent.com")

fun casaConfiavel(protocolo: String, casa: String) = protocolo == "https" && casa in CASAS
