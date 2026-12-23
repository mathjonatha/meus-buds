package br.meusbuds.pecas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.Ajustes
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.Ritmo
import br.meusbuds.visual.tr
import kotlin.math.roundToInt

private val FREQ = listOf("63", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

private val PRONTOS = mapOf(
    1 to listOf(7, 6, 4, 2, 0, 0, 0, 0, 0), 2 to listOf(1, 1, 0, -1, -2, -2, -3, -3, -3), 3 to listOf(5, 3, 0, -2, -1, 1, 3, 5, 4),
    4 to listOf(-2, -2, -1, 1, 3, 5, 5, 3, 2), 5 to listOf(-1, -1, 0, 0, 1, 3, 5, 7, 7),
)
private val PLANO = List(9) { 0 }

fun bandasDe(a: Ajustes) = (if (a.eq == 7) a.eqBandas else PRONTOS[a.eq]) ?: PLANO

@Composable
fun Equalizador(bandas: List<Int>, modifier: Modifier = Modifier, ativo: Boolean = true, muda: ((List<Int>) -> Unit)? = null) {
    val c = LocalCores.current
    val toque = LocalHapticFeedback.current
    val regua = rememberTextMeasurer()
    var arrasto by remember { mutableStateOf<List<Int>?>(null) }
    val atuais by rememberUpdatedState(bandas)
    val envia by rememberUpdatedState(muda)
    val curva = (arrasto ?: bandas).map { animateFloatAsState(it.toFloat(), if (arrasto != null) snap() else tween(420, easing = Ritmo.sai), label = "banda").value }

    val gesto = if (muda == null || !ativo) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val inicio = awaitFirstDown()
            val i = (inicio.position.x / size.width * 9).toInt().coerceIn(0, 8)
            fun poe(y: Float) {
                val v = (10.5f - (y - TOPO.dp.toPx()) / (size.height - (TOPO + BASE).dp.toPx()) * 21).roundToInt().coerceIn(-10, 10)
                val antes = arrasto ?: atuais
                if (antes[i] != v) toque.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                arrasto = antes.toMutableList().also { it[i] = v }
            }
            inicio.consume()
            poe(inicio.position.y)
            drag(inicio.id) { it.consume(); poe(it.position.y) }
            arrasto?.let { envia?.invoke(it) }
            arrasto = null
        }
    }
    val inteiro = muda != null
    Canvas(modifier.fillMaxWidth().height(if (inteiro) 230.dp else 44.dp).then(gesto).semantics { contentDescription = tr("Curva do equalizador") }) {
        val topo = if (inteiro) TOPO.dp.toPx() else 4.dp.toPx()
        val base = size.height - if (inteiro) BASE.dp.toPx() else 4.dp.toPx()
        fun x(i: Int) = size.width * (i + .5f) / 9
        fun y(v: Float) = topo + (10.5f - v) / 21 * (base - topo)
        if (inteiro) for (v in listOf(-8, -4, 0, 4, 8)) {
            drawLine(if (v == 0) c.apagado.copy(.5f) else c.fio, Offset(0f, y(v.toFloat())), Offset(size.width, y(v.toFloat())), 1.dp.toPx())
        }
        val linha = Path().apply {
            moveTo(x(0), y(curva[0]))
            for (i in 1..8) {
                val (a, b, d, e) = listOf(curva.getOrElse(i - 2) { curva[i - 1] }, curva[i - 1], curva[i], curva.getOrElse(i + 1) { curva[i] })
                val t = (x(i) - x(i - 1)) / 3
                cubicTo(x(i - 1) + t, y(b + (d - a) / 6), x(i) - t, y(d - (e - b) / 6), x(i), y(d))
            }
        }
        if (inteiro) {
            val area = Path().apply { addPath(linha); lineTo(x(8), base); lineTo(x(0), base); close() }
            drawPath(area, Brush.verticalGradient(listOf(c.cor.copy(.28f), Color.Transparent), topo, base))
        }
        drawPath(linha, c.cor, style = Stroke(if (inteiro) 3.dp.toPx() else 2.dp.toPx(), cap = StrokeCap.Round))
        if (!inteiro) return@Canvas
        curva.forEachIndexed { i, v ->
            drawCircle(c.fundo, 9.dp.toPx(), Offset(x(i), y(v)))
            drawCircle(c.cor, 6.dp.toPx(), Offset(x(i), y(v)))
            val n = v.roundToInt()
            val valor = regua.measure(if (n > 0) "+$n" else "$n", Letra.nota.copy(color = c.tinta))
            drawText(valor, topLeft = Offset(x(i) - valor.size.width / 2f, y(v) + if (v > 7) 12.dp.toPx() else -30.dp.toPx()))
            val f = regua.measure(FREQ[i], Letra.nota.copy(color = c.apagado))
            drawText(f, topLeft = Offset(x(i) - f.size.width / 2f, size.height - f.size.height))
        }
    }
}

private const val TOPO = 14
private const val BASE = 26
