package br.meusbuds.pecas

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.Ritmo
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun Carga(valor: Int?, carregando: Boolean, limite: Int, altura: Dp, modifier: Modifier = Modifier, espera: Long = 0) {
    val c = LocalCores.current
    val baixa = valor != null && valor <= limite && !carregando
    val tom = if (baixa) c.alerta else c.cor
    val nivel = sobe(valor, espera)
    val volta = if (carregando || baixa) volta() else 0f
    Canvas(modifier.size(12.dp, altura)) {
        val traco = 3.5.dp.toPx()
        val canto = CornerRadius(traco / 2)
        val x = (size.width - traco) / 2
        drawRoundRect(c.toque, Offset(x, 0f), Size(traco, size.height), canto)
        if (valor == null) return@Canvas
        val alto = size.height * nivel / 100
        val topo = size.height - alto
        drawRoundRect(Brush.verticalGradient(listOf(tom, lerp(c.toque, tom, .1f)), topo, size.height), Offset(x, topo), Size(traco, alto), canto)
        if (carregando) {
            val y = size.height - (alto + 24.dp.toPx()) * volta
            clipRect(top = topo) {
                val luz = Brush.verticalGradient(listOf(Color.Transparent, Color.White.copy(.8f), Color.Transparent), y - 18.dp.toPx(), y + 18.dp.toPx())
                drawRoundRect(luz, Offset(x, topo), Size(traco, alto), canto)
            }
        }
        val pulso = if (baixa) .55f + .45f * cos(volta * 2 * PI.toFloat()) else 1f
        val ponta = Offset(size.width / 2, topo.coerceAtLeast(traco))
        drawCircle(Brush.radialGradient(listOf(tom.copy(.5f * pulso), tom.copy(0f)), ponta, traco * 3.2f), traco * 3.2f, ponta)
        drawCircle(tom, traco * (.75f + .25f * pulso), ponta)
    }
}

@Composable
private fun volta() = rememberInfiniteTransition(label = "carga")
    .animateFloat(0f, 1f, infiniteRepeatable(tween(1700, easing = LinearEasing)), label = "carga").value

@Composable
fun Porcento(valor: Int?, estilo: TextStyle = Letra.numero, espera: Long = 0) {
    val nivel = sobe(valor, espera).roundToInt()
    val apagado = LocalCores.current.apagado
    Text(
        buildAnnotatedString {
            append(if (valor == null) "–" else "$nivel")
            if (valor != null) withStyle(SpanStyle(apagado, .46.em)) { append(" %") }
        },
        style = estilo,
    )
}

@Composable
private fun sobe(valor: Int?, espera: Long): Float {
    var alvo by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(valor) {
        delay(espera)
        alvo = (valor ?: 0).toFloat()
    }
    return animateFloatAsState(alvo, tween(1200, easing = Ritmo.sai), label = "bateria").value
}
