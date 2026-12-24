package br.meusbuds.pecas

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.meusbuds.visual.Forma
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores

val LocalNaLinha = staticCompositionLocalOf { false }

@Composable
fun Botao(texto: String, modifier: Modifier = Modifier, cheio: Boolean = false, perigo: Boolean = false, ativo: Boolean = true, linhas: Int = 1, faz: () -> Unit) {
    val c = LocalCores.current
    val naLinha = LocalNaLinha.current
    val dedos = remember { MutableInteractionSource() }
    val apertado by dedos.collectIsPressedAsState()
    val tamanho by animateFloatAsState(if (apertado) .965f else 1f, spring(.6f, Spring.StiffnessMedium), label = "botão")
    Button(
        faz, modifier.graphicsLayer { scaleX = tamanho; scaleY = tamanho }.heightIn(min = if (naLinha) 38.dp else 48.dp), ativo, if (naLinha) Forma.m else Forma.g,
        ButtonDefaults.buttonColors(
            containerColor = if (cheio) c.cor else c.toque,
            contentColor = if (cheio) c.sobreCor else if (perigo) c.alerta else c.tinta,
            disabledContainerColor = c.toque.copy(.5f), disabledContentColor = c.apagado,
        ),
        elevation = null, contentPadding = if (naLinha) PaddingValues(14.dp, 6.dp) else PaddingValues(16.dp, 8.dp), interactionSource = dedos,
    ) { Text(texto, style = if (naLinha) Letra.ficha else Letra.texto, fontWeight = if (cheio) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center, maxLines = linhas) }
}
