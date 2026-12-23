package br.meusbuds.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import br.meusbuds.nucleo.alturas
import kotlin.math.max

object DesenhoDasBarras {
    fun faz(modo: Int, cor: Color, lado: Float, densidade: Float): Bitmap {
        val tamanho = lado * densidade
        val imagem = createBitmap(tamanho.toInt(), tamanho.toInt())
        val tela = Canvas(imagem)
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cor.toArgb() }
        val grossura = tamanho * .115f
        val passo = (tamanho - grossura) / 4
        alturas(modo).forEachIndexed { i, k ->
            val alto = max(tamanho * k, grossura)
            val topo = (tamanho - alto) / 2
            tela.drawRoundRect(passo * i, topo, passo * i + grossura, topo + alto, grossura / 2, grossura / 2, pincel)
        }
        return imagem
    }
}
