package br.meusbuds.nucleo

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

const val VOZ = "voz"
const val FILME = "filme"
const val JOGO = "jogo"
const val OUTRO = "outro"
const val TERMO_NO_MAXIMO = 120

enum class Fonte { Arquivo, Regra, Catalogo, Voce, Nada }

@Serializable
data class Achado(val categoria: String, val genero: String = "", val fonte: Fonte = Fonte.Nada)

data class Tocando(val titulo: String, val artista: String = "", val genero: String = "", val pacote: String = "") {
    val chave get() = "${simples(artista)}\u001f${simples(titulo)}"
    val termo get() = "$titulo $artista".trim().take(TERMO_NO_MAXIMO)
}

private const val COM_ACENTO = "áàâãäéêèëíîïìóôõöòúûüùçñ"
private const val SEM_ACENTO = "aaaaaeeeeiiiiooooouuuucn"

internal fun simples(s: String) = s.lowercase().map { c ->
    val i = COM_ACENTO.indexOf(c)
    if (i >= 0) SEM_ACENTO[i] else if (c.isLetterOrDigit()) c else ' '
}.joinToString("").trim().replace(Regex(" +"), " ")

private val GENEROS = listOf(
    JOGO to listOf("video game"),
    FILME to listOf("trilha sonora", "soundtrack"),
    VOZ to listOf("podcast", "audiolivro", "audiobook", "spoken word", "falado", "comedy", "comedia"),
    "classica" to listOf("classic music", "classical", "classica", "clasica", "opera", "orquestra", "orchestra", "barroc", "baroque", "chamber"),
    "brasileira" to listOf("sertanej", "samba", "pagode", "mpb", "forro", "bossa", "axe", "brasileir", "brazilian", "brasileno", "choro", "piseiro", "arrocha"),
    "urbana" to listOf("hip hop", "rap", "funk", "trap", "reggaeton", "drill", "r b", "urban"),
    "eletronica" to listOf("electr", "eletr", "house", "techno", "trance", "dance", "dubstep", "drum and bass", "drum bass", "edm", "disco"),
    "jazz" to listOf("jazz", "blues", "soul", "swing"),
    "rock" to listOf("rock", "metal", "punk", "grunge", "hardcore", "alternativ", "indie"),
    "pop" to listOf("pop"),
)

fun doGenero(genero: String): String? {
    val g = " ${simples(genero)} "
    return GENEROS.firstOrNull { (_, l) -> l.any { " $it" in g } }?.first
}

private val DE_FILME = listOf("netflix", "amazon.avod", "primevideo", "disney", "hbo", "crunchyroll", "plexapp", "stremio", "globoplay", "globo.globotv", "appletv", "paramount")
private val DE_FALA = listOf("audible", "podcast", "pocketcasts", "castbox", "audiobook", "podcatcher", "ubook")
private val FALA = listOf("podcast", "podcasts", "audiolivro", "audiobook", "aula ", "videoaula", "curso ", "palestra", "webinar")
private val FILMES = listOf("trailer", "teaser", "filme completo", "full movie", "temporada", "season ", "episodio completo")

fun pelaRegra(t: Tocando): Achado? {
    doGenero(t.genero)?.let { return Achado(it, t.genero.take(30), Fonte.Arquivo) }
    val pacote = t.pacote.lowercase()
    val texto = " ${simples(t.titulo)} ${simples(t.artista)} "
    fun tem(l: List<String>) = l.any { " $it" in texto }
    val categoria = when {
        DE_FILME.any { it in pacote } -> FILME
        DE_FALA.any { it in pacote } || tem(FALA) -> VOZ
        tem(FILMES) -> FILME
        else -> return null
    }
    return Achado(categoria, fonte = Fonte.Regra)
}

private fun JsonElement?.texto(chave: String) = ((this as? JsonObject)?.get(chave) as? JsonPrimitive)?.contentOrNull.orEmpty()

fun doCatalogo(resposta: String, t: Tocando): Achado? {
    val raiz = runCatching { Json.parseToJsonElement(resposta) }.getOrNull() as? JsonObject ?: return null
    val titulo = simples(t.titulo)
    val artista = simples(t.artista).removeSuffix(" topic").removeSuffix("vevo").trim()
    return (raiz["results"] as? JsonArray).orEmpty().firstNotNullOfOrNull { x ->
        val a = simples(x.texto("artistName"))
        val n = simples(x.texto("trackName"))
        val mesmo = a.isNotEmpty() && (a == artista || artista.length > 3 && artista in a || a in titulo)
        if (!mesmo || n.length < 2 || titulo.isEmpty() || n !in titulo && titulo !in n) return@firstNotNullOfOrNull null
        val genero = x.texto("primaryGenreName")
        doGenero(genero)?.let { Achado(it, genero.take(30), Fonte.Catalogo) }
    }
}
