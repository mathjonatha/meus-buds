package br.meusbuds.pecas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlin.math.max

@Composable
fun Barras(alturas: List<Float>, cor: Color, modifier: Modifier = Modifier) = Canvas(modifier.size(26.dp)) {
    val grossura = size.width * .115f
    val passo = (size.width - grossura) / 4
    alturas.forEachIndexed { i, k ->
        val alto = max(size.height * k, grossura)
        drawRoundRect(cor, Offset(passo * i, (size.height - alto) / 2), Size(grossura, alto), CornerRadius(grossura / 2))
    }
}
