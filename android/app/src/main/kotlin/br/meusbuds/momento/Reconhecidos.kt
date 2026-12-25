package br.meusbuds.momento

import android.content.Context
import android.util.AtomicFile
import br.meusbuds.leAte
import br.meusbuds.nucleo.Achado
import br.meusbuds.nucleo.Fonte
import br.meusbuds.nucleo.OUTRO
import br.meusbuds.nucleo.Tocando
import br.meusbuds.nucleo.doCatalogo
import br.meusbuds.nucleo.pelaRegra
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

private const val LIMITE = 3000
private const val PRAZO = 8_000
private const val RESPOSTA_NO_MAXIMO = 512 * 1024
private const val CATALOGO = "https://itunes.apple.com/search?entity=song&limit=5&country=BR&term="
private val leitor = Json { ignoreUnknownKeys = true; coerceInputValues = true }

class Reconhecidos(ctx: Context) {
    private val arquivo = AtomicFile(File(ctx.noBackupFilesDir, "conteudo.json"))
    private val lista: LinkedHashMap<String, Achado> by lazy {
        runCatching { LinkedHashMap(leitor.decodeFromString<Map<String, Achado>>(arquivo.readFully().decodeToString())) }.getOrDefault(LinkedHashMap())
    }

    @Synchronized
    fun acha(chave: String) = lista[chave]

    @Synchronized
    fun guarda(chave: String, a: Achado) {
        lista.remove(chave)
        lista[chave] = a
        while (lista.size > LIMITE) lista.remove(lista.keys.first())
        runCatching {
            val saida = arquivo.startWrite()
            runCatching { saida.write(leitor.encodeToString<Map<String, Achado>>(lista).encodeToByteArray()) }
                .onSuccess { arquivo.finishWrite(saida) }.onFailure { arquivo.failWrite(saida) }
        }
    }
}

fun descobre(t: Tocando): Achado = pelaRegra(t) ?: runCatching { pelaInternet(t) }.getOrNull() ?: Achado(OUTRO, fonte = Fonte.Nada)

private fun pelaInternet(t: Tocando): Achado? {
    val c = URL(CATALOGO + URLEncoder.encode(t.termo, "UTF-8")).openConnection() as HttpURLConnection
    c.connectTimeout = PRAZO
    c.readTimeout = PRAZO
    return try {
        if (c.responseCode != 200) return null
        doCatalogo(c.inputStream.use { it.leAte(RESPOSTA_NO_MAXIMO) }.decodeToString(), t)
    } finally {
        c.disconnect()
    }
}
