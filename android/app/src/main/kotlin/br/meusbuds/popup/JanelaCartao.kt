package br.meusbuds.popup

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import br.meusbuds.fone
import br.meusbuds.visual.Estilo
import kotlinx.coroutines.delay

object JanelaCartao {
    private var aberta: Janela? = null

    val aberto get() = aberta != null

    fun podeMostrar(ctx: Context) = Settings.canDrawOverlays(ctx)

    fun mostra(ctx: Context, c: Cartao): Boolean {
        if (!podeMostrar(ctx) || !ctx.getSystemService(PowerManager::class.java).isInteractive) return false
        JanelaLetreiro.fecha()
        aberta?.let { it.cartao = c; it.vez++ } ?: Janela(ctx.applicationContext, c).also { aberta = it }.abre()
        return true
    }

    private class Janela(private val ctx: Context, c: Cartao) {
        private val telas = ctx.getSystemService(WindowManager::class.java)
        private val dono = DonoDaJanela()
        private lateinit var vista: ComposeView
        var cartao by mutableStateOf(c)
        var vez by mutableLongStateOf(0L)

        fun abre() {
            vista = ComposeView(ctx)
            dono.assume(vista)
            vista.setContent { Estilo { Moldura() } }
            vista.setOnTouchListener { _, e -> (e.action == MotionEvent.ACTION_OUTSIDE).also { if (it) saindo.targetState = false } }
            val p = LayoutParams(
                largura(), LayoutParams.WRAP_CONTENT, LayoutParams.TYPE_APPLICATION_OVERLAY,
                LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT,
            )
            p.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            runCatching { telas.addView(vista, p) }.onFailure {
                ctx.fone.diario.escreve("o cartão não abriu: ${it.message}")
                aberta = null
            }
        }

        private fun largura(): Int {
            val tela = ctx.resources.configuration.screenWidthDp
            return if (tela < 600) LayoutParams.MATCH_PARENT else (460 * ctx.resources.displayMetrics.density).toInt()
        }

        private val saindo = MutableTransitionState(false).apply { targetState = true }

        @Composable
        private fun Moldura() {
            var puxa by remember { mutableFloatStateOf(0f) }
            LaunchedEffect(cartao, vez) {
                saindo.targetState = true
                delay(cartao.dura)
                saindo.targetState = false
            }
            LaunchedEffect(saindo.isIdle, saindo.currentState) {
                if (saindo.isIdle && !saindo.currentState) fecha()
            }
            AnimatedVisibility(
                saindo,
                enter = slideInVertically(spring(.78f, 260f)) { it } + fadeIn(),
                exit = slideOutVertically(tween(260)) { it } + fadeOut(tween(260)),
            ) {
                ConteudoCartao(
                    cartao,
                    aceita = {
                        when (cartao) {
                            Cartao.SemPar -> ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            Cartao.Postura -> ctx.fone.centraliza()
                            else -> ctx.fone.trazAudio()
                        }
                        saindo.targetState = false
                    },
                    fecha = { saindo.targetState = false },
                    modifier = Modifier.padding(12.dp).graphicsLayer { translationY = puxa.coerceAtLeast(0f) }.draggable(
                        rememberDraggableState { puxa += it }, Orientation.Vertical,
                        onDragStopped = { if (puxa > 90 || it > 900) saindo.targetState = false else puxa = 0f },
                    ),
                )
            }
        }

        private fun fecha() {
            if (aberta !== this) return
            aberta = null
            vista.post { runCatching { telas.removeView(vista) }; dono.encerra() }
        }
    }
}
