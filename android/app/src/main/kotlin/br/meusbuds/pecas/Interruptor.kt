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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import br.meusbuds.visual.LocalCores

private val LADO = 24.dp
private val FIO = 2.dp

private fun DrawScope.luz(cor: Color, centro: Offset, raio: Float, forca: Float) {
    if (forca > 0f) drawCircle(Brush.radialGradient(listOf(cor.copy(.5f * forca), cor.copy(0f)), centro, raio), raio, centro)
}

@Composable
private fun acende(sim: Boolean) = animateFloatAsState(if (sim) 1f else 0f, spring(.7f, 500f), label = "acende").value

@Composable
fun Interruptor(ligado: Boolean, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val lugar = acende(ligado)
    val bola by animateColorAsState(if (ligado) c.cor else c.apagado, label = "chave")
    Canvas(modifier.size(48.dp, 26.dp)) {
        val k = lugar.coerceIn(0f, 1f)
        val meio = size.height / 2
        val canto = CornerRadius(meio)
        val ponto = Offset(meio + (size.width - size.height) * lugar, meio)
        val raio = 9.dp.toPx() * (.78f + .12f * k)
        drawRoundRect(c.toque, cornerRadius = canto)
        if (k > 0f) clipRect(right = size.width * k) {
            drawRoundRect(Brush.horizontalGradient(listOf(c.cor.copy(0f), c.cor.copy(.62f)), 0f, size.width * k), cornerRadius = canto)
        }
        luz(c.cor, ponto, raio * 2.4f, k)
        drawCircle(c.fundo.copy(k), raio + FIO.toPx(), ponto)
        drawCircle(bola, raio, ponto)
    }
}

@Composable
fun MarcadorUnico(escolhido: Boolean, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val acende = acende(escolhido)
    Canvas(modifier.size(LADO)) {
        val k = acende.coerceIn(0f, 1f)
        val fio = FIO.toPx()
        luz(c.cor, center, size.width * .75f, k)
        drawCircle(lerp(c.apagado, c.cor, k), (size.width - fio) / 2, style = Stroke(fio))
        if (acende > 0f) drawCircle(c.cor, size.width / 4 * acende)
    }
}

@Composable
fun Marcador(marcado: Boolean, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val acende = acende(marcado)
    Canvas(modifier.size(LADO)) {
        val k = acende.coerceIn(0f, 1f)
        val fio = FIO.toPx()
        val u = size.width / 24
        luz(c.cor, center, size.width * .95f, k)
        drawRoundRect(lerp(c.apagado, c.cor, k), Offset(fio / 2, fio / 2), Size(size.width - fio, size.height - fio), CornerRadius(7 * u), Stroke(fio))
        if (k > 0f) drawRoundRect(c.cor.copy(k), cornerRadius = CornerRadius(8 * u))
        clipRect(right = size.width * k) {
            val visto = Path().apply {
                moveTo(6.5f * u, 12.5f * u)
                lineTo(10.3f * u, 16.3f * u)
                lineTo(17.5f * u, 8.3f * u)
            }
            drawPath(visto, c.sobreCor, style = Stroke(2.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
