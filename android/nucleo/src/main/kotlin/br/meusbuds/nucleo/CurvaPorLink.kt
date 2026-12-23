package br.meusbuds.nucleo

import java.net.URLDecoder
import java.net.URLEncoder

data class CurvaDeFora(val nome: String, val bandas: List<Int>)

object CurvaPorLink {
    const val NOME_MAXIMO = 24
    private const val PAGINA = "https://mathjonatha.github.io/meus-buds/"
    private const val ZERO = 'k'
    private val PARTES = Regex("curva=([a-u]{9})(?:&nome=([^\\s&#]*))?(?=[\\s&#]|$)")

    fun faz(nome: String, bandas: List<Int>): String {
        val letras = bandas.joinToString("") { (ZERO + it.coerceIn(-10, 10)).toString() }
        return "$PAGINA#curva=$letras&nome=${URLEncoder.encode(nome, "UTF-8").replace("+", "%20")}"
    }

    fun limpaNome(nome: String) = nome.filterNot { it.isISOControl() || it.category == CharCategory.FORMAT }.trim().take(NOME_MAXIMO)

    fun le(texto: String?): CurvaDeFora? {
        val (letras, nome) = PARTES.find(texto ?: return null)?.destructured ?: return null
        val escrito = runCatching { URLDecoder.decode(nome, "UTF-8") }.getOrDefault("")
        return CurvaDeFora(limpaNome(escrito), letras.map { it - ZERO })
    }
}
