package br.meusbuds.lugar

import java.io.File

internal fun File.troca(texto: String) {
    val novo = File("$path.novo")
    novo.writeText(texto)
    check(novo.renameTo(this))
}
