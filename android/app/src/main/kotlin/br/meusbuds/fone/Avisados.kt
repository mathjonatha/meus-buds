package br.meusbuds.fone

import android.content.Context
import br.meusbuds.nucleo.JaAvisados

private const val LISTA = "lista"

fun Context.jaAvisados(): JaAvisados {
    val memoria = getSharedPreferences("ja_avisados", Context.MODE_PRIVATE)
    return JaAvisados(memoria.getStringSet(LISTA, null).orEmpty()) { memoria.edit().putStringSet(LISTA, it).apply() }
}
