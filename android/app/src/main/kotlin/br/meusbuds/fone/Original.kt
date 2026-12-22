package br.meusbuds.fone

import android.content.Context
import br.meusbuds.config.leveza
import br.meusbuds.nucleo.Ajustes
import java.io.File

class Original(ctx: Context) {
    private val arquivo = File(ctx.filesDir, "original.json")
    var ajustes: Ajustes? = runCatching { leveza.decodeFromString(Ajustes.serializer(), arquivo.readText()) }.getOrNull()
        private set

    fun guarda(a: Ajustes) {
        if (ajustes != null) return
        val novo = File(arquivo.path + ".novo")
        runCatching {
            novo.writeText(leveza.encodeToString(Ajustes.serializer(), a))
            check(novo.renameTo(arquivo))
            ajustes = a
        }
    }
}
