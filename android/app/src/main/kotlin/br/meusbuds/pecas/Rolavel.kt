package br.meusbuds.pecas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import br.meusbuds.visual.LocalCores
import kotlin.math.min

@Composable
fun Rolavel(conteudo: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxSize()) {
    val c = LocalCores.current
    val rolagem = rememberScrollState()
    Column(Modifier.fillMaxSize().verticalScroll(rolagem), horizontalAlignment = Alignment.CenterHorizontally, content = conteudo)
    Box(
        Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars)
            .graphicsLayer { alpha = min(1f, rolagem.value / 32.dp.toPx()) }
            .background(Brush.verticalGradient(0f to c.fundo, .7f to c.fundo.copy(.92f), 1f to c.fundo.copy(0f))),
    )
}
