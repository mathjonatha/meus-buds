package br.meusbuds.pecas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun Seta(cor: Color, giro: Float, modifier: Modifier = Modifier) = Canvas(modifier.size(11.dp).rotate(giro)) {
    val alto = size.height * .23f
    val seta = Path().apply { moveTo(0f, alto); lineTo(size.width / 2, size.height - alto); lineTo(size.width, alto) }
    drawPath(seta, cor, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
}
