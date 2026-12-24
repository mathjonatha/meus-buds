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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import br.meusbuds.visual.LocalCores

@Composable
fun Interruptor(ligado: Boolean, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val lugar by animateFloatAsState(if (ligado) 1f else 0f, spring(.7f, 500f), label = "chave")
    val trilho by animateColorAsState(if (ligado) c.cor else c.toque, label = "chave")
    val borda by animateColorAsState(if (ligado) c.cor else c.apagado, label = "chave")
    val bola by animateColorAsState(if (ligado) c.sobreCor else c.apagado, label = "chave")
    Canvas(modifier.size(42.dp, 24.dp)) {
        val fio = 1.5.dp.toPx()
        val meio = size.height / 2
        drawRoundRect(trilho, cornerRadius = CornerRadius(meio))
        drawRoundRect(borda, Offset(fio / 2, fio / 2), Size(size.width - fio, size.height - fio), CornerRadius(meio), Stroke(fio))
        drawCircle(bola, (6 + 2 * lugar).dp.toPx(), Offset(meio + (size.width - size.height) * lugar, meio))
    }
}
