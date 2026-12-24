package br.meusbuds.pecas

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Nivel(
    titulo: String, valor: Int, faixa: IntRange = 0..4, passo: Int = 1, ativo: Boolean = true, doMeio: Boolean = false,
    formato: (Int) -> String = { deCinco(it, faixa) }, muda: (Int) -> Unit,
) {
    val c = LocalCores.current
    val toque = LocalHapticFeedback.current
    val dedos = remember { MutableInteractionSource() }
    val puxando by dedos.collectIsDraggedAsState()
    val apertando by dedos.collectIsPressedAsState()
    val cresce by animateFloatAsState(if (puxando || apertando) 1.16f else 1f, spring(.55f), label = "puxador")
    var dedo by remember(valor) { mutableFloatStateOf(valor.toFloat()) }
    Column(Modifier.fillMaxWidth().graphicsLayer { alpha = if (ativo) 1f else .45f; compositingStrategy = CompositingStrategy.ModulateAlpha }.padding(top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(titulo, Modifier.weight(1f))
            Text(formato(dedo.roundToInt()), color = c.apagado, style = Letra.nota)
        }
        Slider(
            dedo,
            { if (it.roundToInt() != dedo.roundToInt()) toque.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick); dedo = it },
            Modifier.semantics { contentDescription = titulo }, ativo,
            onValueChangeFinished = { muda(dedo.roundToInt()) },
            valueRange = faixa.first.toFloat()..faixa.last.toFloat(), steps = (faixa.last - faixa.first) / passo - 1,
            interactionSource = dedos,
            thumb = {
                Box(Modifier.size(PONTO, 28.dp).drawBehind {
                    val raio = PONTO.toPx() / 2 * cresce
                    drawCircle(Brush.radialGradient(listOf(c.cor.copy(.5f), c.cor.copy(0f)), center, raio * 2.6f), raio * 2.6f)
                    drawCircle(c.cor, raio)
                })
            },
            track = {
                val f = (dedo - faixa.first) / (faixa.last - faixa.first)
                Box(Modifier.fillMaxWidth().height(4.dp).drawBehind {
                    val raio = CornerRadius(size.height / 2)
                    val folga = PONTO.toPx() / 2
                    drawRoundRect(c.toque, Offset(-folga, 0f), Size(size.width + folga * 2, size.height), raio)
                    val nasce = if (doMeio) size.width / 2 else -folga
                    val ponta = f * size.width
                    if (ponta != nasce) drawRoundRect(
                        Brush.horizontalGradient(listOf(lerp(c.toque, c.cor, .1f), c.cor), nasce, ponta),
                        Offset(min(nasce, ponta), 0f), Size(abs(ponta - nasce), size.height), raio,
                    )
                    if (faixa.last - faixa.first <= 5) for (n in faixa) {
                        val k = (n - faixa.first).toFloat() / (faixa.last - faixa.first)
                        if (k > f) drawCircle(c.apagado, 1.dp.toPx(), Offset(k * size.width, size.height / 2))
                    }
                })
            },
        )
    }
}

private val PONTO = 14.dp

internal fun deCinco(v: Int, faixa: IntRange) = tr("{0} de {1}", v - faixa.first + 1, faixa.last - faixa.first + 1)
