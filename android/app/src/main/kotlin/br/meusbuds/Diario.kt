package br.meusbuds

import android.content.Context
import android.util.Log
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class Diario(ctx: Context) {
    private val arquivo = File(ctx.filesDir, "diario.log")
    private val hora = DateTimeFormatter.ofPattern("dd/MM HH:mm:ss.SSS")

    @Synchronized
    fun escreve(texto: String) {
        Log.i("MeusBuds", texto)
        runCatching {
            if (arquivo.length() > 200_000) arquivo.writeText(arquivo.readText().takeLast(100_000))
            arquivo.appendText("${LocalDateTime.now().format(hora)} $texto\n")
        }
    }

    fun ultimas(n: Int) = runCatching { arquivo.readLines().takeLast(n) }.getOrDefault(emptyList())
}
