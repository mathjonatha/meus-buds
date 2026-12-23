package br.meusbuds.visual

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.serialization.json.Json
import java.util.Locale

object Idioma {
    class Opcao(val id: String, val nome: String, val regiao: String)

    val OPCOES = listOf(Opcao("pt", "Português", "pt-BR"), Opcao("en", "English", "en-US"), Opcao("es", "Español", "es-419"))
    var atual by mutableStateOf(OPCOES[0])
        private set
    private var frases by mutableStateOf(emptyMap<String, String>())
    val local: Locale get() = Locale.forLanguageTag(atual.regiao)

    private fun Context.guardado() = getSharedPreferences("idioma", Context.MODE_PRIVATE)
    private fun Context.doSistema() = if (Build.VERSION.SDK_INT >= 33) getSystemService(LocaleManager::class.java) else null

    fun le(ctx: Context) {
        val escolhido = ctx.guardado().getString("id", null)
        val doApp = if (Build.VERSION.SDK_INT >= 33) ctx.doSistema()?.applicationLocales?.get(0)?.language else null
        val doAparelho = Resources.getSystem().configuration.locales.let { l -> (0 until l.size()).map { l[it].language } }
        aplica(ctx, (listOf(doApp, escolhido.takeIf { Build.VERSION.SDK_INT < 33 }) + doAparelho).firstNotNullOfOrNull { id -> OPCOES.firstOrNull { it.id == id } } ?: OPCOES[1])
    }

    fun troca(ctx: Context, nova: Opcao) {
        ctx.guardado().edit().putString("id", nova.id).apply()
        aplica(ctx, nova)
        if (Build.VERSION.SDK_INT >= 33) ctx.doSistema()?.applicationLocales = LocaleList.forLanguageTags(nova.regiao)
    }

    private fun aplica(ctx: Context, nova: Opcao) {
        if (nova == atual && (frases.isNotEmpty() || nova.id == "pt")) return
        frases = if (nova.id == "pt") emptyMap() else runCatching {
            Json.decodeFromString<Map<String, String>>(ctx.assets.open("${nova.id}.json").use { it.readBytes().decodeToString() })
        }.getOrDefault(emptyMap())
        atual = nova
    }

    internal fun busca(frase: String) = frases[frase] ?: frase
}

fun marca(frase: String) = frase
fun tr(frase: String, vararg partes: Any?) = partes.foldIndexed(Idioma.busca(frase)) { i, s, p -> s.replace("{$i}", "$p") }
