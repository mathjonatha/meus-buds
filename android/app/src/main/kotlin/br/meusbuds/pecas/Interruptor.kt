package br.meusbuds.pecas

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import br.meusbuds.visual.LocalCores

private val RAIO = 7.dp

private fun DrawScope.luz(cor: Color, centro: Offset, raio: Float, forca: Float) {
    if (forca > 0f) drawCircle(Brush.radialGradient(listOf(cor.copy(.5f * forca), cor.copy(0f)), centro, raio * 2.6f), raio * 2.6f, centro)
}

@Composable
fun Interruptor(ligado: Boolean, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val lugar by animateFloatAsState(if (ligado) 1f else 0f, spring(.8f, 500f), label = "chave")
    val bola by animateColorAsState(if (ligado) c.cor else c.apagado, label = "chave")
    Canvas(modifier.size(42.dp, 24.dp)) {
        val k = lugar.coerceIn(0f, 1f)
        val raio = RAIO.toPx()
        val alto = 4.dp.toPx()
        val topo = (size.height - alto) / 2
        val ponto = Offset(raio + (size.width - raio * 2) * lugar, size.height / 2)
        val canto = CornerRadius(alto / 2)
        drawRoundRect(c.toque, Offset(0f, topo), Size(size.width, alto), canto)
        if (k > 0f) drawRoundRect(Brush.horizontalGradient(listOf(lerp(c.toque, c.cor, .1f), c.cor), 0f, ponto.x), Offset(0f, topo), Size(ponto.x, alto), canto)
        luz(c.cor, ponto, raio, k)
        drawCircle(bola, raio * (.8f + .2f * k), ponto)
    }
}

@Composable
fun Marcador(marcado: Boolean, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val acende by animateFloatAsState(if (marcado) 1f else 0f, spring(.6f, 500f), label = "marcador")
    Canvas(modifier.size(24.dp)) {
        val k = acende.coerceIn(0f, 1f)
        val raio = RAIO.toPx()
        val fio = 2.dp.toPx()
        luz(c.cor, center, raio, k)
        drawCircle(lerp(c.apagado, c.cor, k), raio - fio / 2, style = Stroke(fio))
        if (acende > 0f) drawCircle(c.cor, raio * acende)
    }
}
