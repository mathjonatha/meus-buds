package br.meusbuds.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import br.meusbuds.visual.Cores

object DesenhoDaCarga {
    const val LARGURA = 14
    const val ALTURA = 42

    fun faz(valor: Int?, baixa: Boolean, c: Cores, densidade: Float): Bitmap {
        val largura = LARGURA * densidade
        val altura = ALTURA * densidade
        val traco = 3 * densidade
        val margem = traco * 2
        val util = altura - margem * 2
        val imagem = createBitmap(largura.toInt(), altura.toInt())
        val tela = Canvas(imagem)
        val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
        val x = (largura - traco) / 2
        val pe = altura - margem
        pincel.color = c.toque.toArgb()
        tela.drawRoundRect(x, margem, x + traco, pe, traco / 2, traco / 2, pincel)
        if (valor == null) return imagem
        val tom = if (baixa) c.alerta else c.cor
        val topo = pe - util * valor.coerceIn(0, 100) / 100
        pincel.shader = LinearGradient(0f, topo, 0f, pe, tom.toArgb(), lerp(c.toque, tom, .1f).toArgb(), Shader.TileMode.CLAMP)
        tela.drawRoundRect(x, topo, x + traco, pe, traco / 2, traco / 2, pincel)
        val brilho = traco * 2.2f
        pincel.shader = RadialGradient(largura / 2, topo, brilho, tom.copy(.5f).toArgb(), Color.Transparent.toArgb(), Shader.TileMode.CLAMP)
        tela.drawCircle(largura / 2, topo, brilho, pincel)
        pincel.shader = null
        pincel.color = tom.toArgb()
        tela.drawCircle(largura / 2, topo, traco, pincel)
        return imagem
    }
}
