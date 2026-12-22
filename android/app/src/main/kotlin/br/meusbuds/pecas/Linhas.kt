package br.meusbuds.pecas

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.Ajustes
import br.meusbuds.visual.Cores
import br.meusbuds.visual.LocalCores
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

private const val LINHAS = 26
private const val TROCA = 1.25f

private class Mar {
    var tempo = 0f
    var fase = 0f
    var nivel = 0f
    var ritmo = 1f
    var modo = 0
    var antes = 0
    var frente = 2f

    fun muda(novo: Int) {
        if (novo == modo) return
        antes = modo
        modo = novo
        frente = 0f
    }

    fun passo(dt: Float, alvo: Float) {
        tempo += dt
        fase += dt * ritmo
        nivel += (alvo - nivel) * min(1f, dt * 5)
        ritmo += (Ondas.ritmo(modo) - ritmo) * min(1f, dt * 2)
        frente = min(2f, frente + dt / TROCA * 1.6f)
    }

    fun forca(d: Float, h: Float): Float {
        val nova = Ondas.forca(modo, d, h, tempo, nivel)
        if (frente >= 2f) return nova
        val k = Ondas.suave(d - .12f, d + .12f, frente)
        return Ondas.mistura(Ondas.forca(antes, d, h, tempo, nivel), nova, k) + Ondas.sino(d - frente, .09f) * 1.3f * (1 - frente / 2)
    }

    fun cor(h: Float) = Ondas.mistura(Ondas.cor(antes, h, tempo, nivel), Ondas.cor(modo, h, tempo, nivel), min(1f, frente))
}

@Composable
fun Linhas(a: Ajustes, conectado: Boolean, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val modo = if (conectado) a.modo else 0
    val alvo = listOf(0, a.nivelAnc, a.volumeAmbiente, a.nivelAdaptativo ?: 2)[modo] / 4f
    val mar = remember { Mar() }
    var quadro by remember { mutableLongStateOf(0L) }
    LaunchedEffect(modo, alvo) {
        mar.muda(modo)
        var antes = withFrameNanos { it }
        while (true) withFrameNanos {
            if (it - antes < 15_000_000) return@withFrameNanos
            mar.passo(min(.05f, (it - antes) / 1e9f), alvo)
            antes = it
            quadro = it
        }
    }
    val caminho = remember { Path() }
    Canvas(modifier) {
        quadro
        desenha(mar, caminho, c)
    }
}

private fun DrawScope.desenha(mar: Mar, caminho: Path, c: Cores) {
    val meio = size.width / 2
    val passo = 6.dp.toPx()
    val traco = Stroke(1.dp.toPx())
    val destaque = Brush.horizontalGradient(listOf(c.cor.copy(0f), c.cor, c.cor.copy(0f)))
    for (l in 0 until LINHAS) {
        val h = l / (LINHAS - 1f)
        val v = 1 - abs(h - .46f) * 2f
        if (v <= 0) continue
        val y0 = size.height * (l + .5f) / LINHAS
        caminho.rewind()
        var x = 0f
        while (x <= size.width + passo) {
            val d = sqrt((x - meio) * (x - meio) / (meio * meio) + .004f)
            val y = y0 + mar.forca(d, h) * 13.dp.toPx() * v * (sin(d * 9 + mar.fase * 1.7f + l * .42f) * .6f +
                sin(d * 18 + mar.fase * 2.6f - l * .8f) * .4f * sin(l * 1.3f + mar.tempo * .3f))
            if (x == 0f) caminho.moveTo(x, y) else caminho.lineTo(x, y)
            x += passo
        }
        val k = mar.cor(h)
        val forca = .06f + v * .3f
        drawPath(caminho, c.tinta, forca * (1 - k * .45f), traco)
        if (k > .02f) drawPath(caminho, destaque, min(1f, forca * 2.2f * k), traco)
    }
}
