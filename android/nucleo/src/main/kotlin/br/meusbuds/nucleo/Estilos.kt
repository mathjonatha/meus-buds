package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement

@Serializable
data class Estilo(val id: String, val nome: String, val curva: List<Int>)

val ESTILOS: List<Estilo> by lazy { leitor.decodeFromString<List<Estilo>>(recurso("estilos.json")) }

fun JsonElement.estilo() = if (this is JsonArray) bandas().let { b -> ESTILOS.firstOrNull { it.curva == b } } else null

fun acha(nome: String, texto: String): Boolean {
    val n = simples(nome)
    val junto = n.replace(" ", "")
    val t = simples(texto)
    return t.split(' ').all { it in n || it in junto } || t.replace(" ", "") in junto
}
