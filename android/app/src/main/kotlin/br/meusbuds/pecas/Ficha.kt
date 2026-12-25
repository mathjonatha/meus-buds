package br.meusbuds.pecas

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.meusbuds.visual.Forma
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import kotlin.math.min
import kotlin.math.roundToInt

private val LocalFileira = compositionLocalOf<ScrollState?> { null }

@Composable
fun Ficha(texto: String, ligada: Boolean, modifier: Modifier = Modifier, ativo: Boolean = true, varias: Boolean = false, faz: () -> Unit) {
    val c = LocalCores.current
    val toque = LocalHapticFeedback.current
    val fundo by animateColorAsState(if (ligada) c.cor else c.toque, label = "ficha")
    val tinta by animateColorAsState(if (ligada) c.sobreCor else c.tinta, label = "ficha")
    val fileira = LocalFileira.current
    var lugar by remember { mutableStateOf(0 to 0) }
    LaunchedEffect(ligada, lugar) {
        val (x, largura) = lugar
        if (ligada && fileira != null && largura > 0) fileira.animateScrollTo((x - (fileira.viewportSize - largura) / 2).coerceAtLeast(0))
    }
    Box(
        modifier.minimumInteractiveComponentSize().onPlaced { lugar = it.positionInParent().x.roundToInt() to it.size.width }.alpha(if (ativo || ligada) 1f else .45f)
            .clip(Forma.m).background(fundo)
            .selectable(ligada, ativo, if (varias) Role.Checkbox else Role.RadioButton) {
                toque.performHapticFeedback(HapticFeedbackType.SegmentTick)
                faz()
            }
            .heightIn(min = 38.dp).padding(horizontal = 13.dp),
        Alignment.Center,
    ) { Text(texto, color = tinta, style = Letra.ficha, fontWeight = if (ligada) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1) }
}

@Composable
fun Fileira(modifier: Modifier = Modifier, segue: Boolean = true, fichas: @Composable RowScope.() -> Unit) {
    val rolagem = rememberScrollState()
    Row(
        modifier.fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val borda = 28.dp.toPx()
                val antes = min(1f, rolagem.value / borda)
                val depois = min(1f, (rolagem.maxValue - rolagem.value) / borda)
                if (antes > 0) drawRect(
                    Brush.horizontalGradient(listOf(Color.Black.copy(1 - antes), Color.Black), 0f, borda),
                    size = Size(borda, size.height), blendMode = BlendMode.DstIn,
                )
                if (depois > 0) drawRect(
                    Brush.horizontalGradient(listOf(Color.Black, Color.Black.copy(1 - depois)), size.width - borda, size.width),
                    Offset(size.width - borda, 0f), Size(borda, size.height), blendMode = BlendMode.DstIn,
                )
            }
            .horizontalScroll(rolagem),
        Arrangement.spacedBy(6.dp),
    ) { CompositionLocalProvider(LocalFileira provides rolagem.takeIf { segue }) { fichas() } }
}
