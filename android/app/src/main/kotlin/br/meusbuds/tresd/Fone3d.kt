package br.meusbuds.tresd

import android.view.TextureView
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import br.meusbuds.config.CorDoFone
import br.meusbuds.visual.tr
import kotlinx.coroutines.delay
import kotlin.math.min

class Controle3d(deLado: Boolean = false, internal val afasta: Double = 1.0) {
    internal val arranjo = Arranjo().also { it.deLado = deLado }
    internal var pedidos by mutableLongStateOf(0L)
    internal val dedo = MarcaDoDedo()

    internal var tempo = 0f

    internal var quadro by mutableLongStateOf(0L)

    fun demonstra(m: Movimento) = acorda { dedo.faz(m) }

    fun arruma(p: Pose, jaNoLugar: Boolean = false) = acorda { arranjo.arruma(p, jaNoLugar) }
    fun gira(voltas: Int = 1) = acorda { arranjo.gira(voltas) }
    fun olha(x: Float) = acorda { arranjo.olharX = x.coerceIn(-1f, 1f) }

    private inline fun acorda(faz: () -> Unit) {
        faz()
        pedidos++
    }
}

private const val DESCANSO = 12_000L
private const val EMBALO = 29_000_000L

@Composable
fun Fone3d(controle: Controle3d, cor: CorDoFone, modifier: Modifier = Modifier) {
    var palco by remember { mutableStateOf<Palco?>(null) }
    AndroidView(
        factory = { ctx -> TextureView(ctx).also { palco = Palcos.pega(ctx, it, controle.arranjo, controle.afasta) } },
        modifier = modifier
            .semantics { contentDescription = tr("Seus fones em 3D") }
            .pointerInput(controle) {
                detectHorizontalDragGestures(onDragEnd = { controle.olha(0f) }) { _, d ->
                    controle.olha(controle.arranjo.olharX + d / size.width * 2.4f)
                }
            },
    )
    DisposableEffect(Unit) { onDispose { palco?.let(Palcos::devolve); palco = null } }
    LaunchedEffect(palco, cor) { palco?.pinta(cor) }
    LaunchedEffect(palco, controle.pedidos, cor) {
        val p = palco ?: return@LaunchedEffect
        while (!p.pronto) delay(16)
        var antes = withFrameNanos { it }
        var parado = 0L
        var mexe = true
        while (parado < DESCANSO) withFrameNanos { agora ->
            if (!mexe && agora - antes < EMBALO) return@withFrameNanos
            val dt = min(.05f, (agora - antes) / 1e9f)
            controle.tempo += dt
            val girou = controle.arranjo.passo(dt, controle.tempo)
            mexe = controle.dedo.passo(dt) || girou
            parado = if (mexe) 0 else parado + (agora - antes) / 1_000_000
            antes = agora
            p.desenha(agora)
            controle.quadro = agora
        }
    }
}

internal fun Controle3d.naTela(z: Float, largura: Float, altura: Float): Triple<Float, Float, Float> {
    val fone = arranjo.esquerdo
    val p = listOf(-.2f, .41f).map { fone.lugar + fone.giro.gira(Ponto(it, .68f, z)) * fone.tamanho }.maxBy { it.z }
    val proporcao = (largura / altura).toDouble()
    val (x, y, k) = Lente.projeta(p, Lente.distancia(true, proporcao) * afasta, proporcao)
    return Triple((x + 1) * largura / 2, (1 - y) * altura / 2, k * altura / 2)
}
