package br.meusbuds.pecas

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.meusbuds.visual.Forma
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores

@Composable
fun <T> Segmento(opcoes: List<Pair<T, String>>, valor: T?, modifier: Modifier = Modifier, ativo: Boolean = true, muda: (T) -> Unit) {
    val c = LocalCores.current
    val toque = LocalHapticFeedback.current
    val i = opcoes.indexOfFirst { it.first == valor }
    val lugar by animateFloatAsState(i.coerceAtLeast(0).toFloat(), spring(.62f, Spring.StiffnessMediumLow), label = "segmento")
    Box(modifier.alpha(if (ativo) 1f else .45f).fillMaxWidth().height(52.dp).clip(Forma.g).background(c.toque).padding(4.dp)) {
        if (i >= 0) {
            Box(
                Modifier.fillMaxWidth(1f / opcoes.size).fillMaxHeight()
                    .graphicsLayer { translationX = lugar * size.width }
                    .background(c.cor, RoundedCornerShape(10.dp)),
            )
        }
        Row(Modifier.selectableGroup()) {
            opcoes.forEachIndexed { n, (v, texto) ->
                val cor by animateColorAsState(if (n == i) c.sobreCor else c.tinta, label = "texto")
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(Forma.p).selectable(n == i, ativo, Role.RadioButton) {
                        toque.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        muda(v)
                    },
                    Alignment.Center,
                ) {
                    Text(texto, color = cor, style = Letra.texto.copy(fontSize = Letra.nota.fontSize * 1.08f), maxLines = 1,
                        fontWeight = if (n == i) FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
}
