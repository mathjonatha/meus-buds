package br.meusbuds.popup

import android.content.Context
import android.graphics.PixelFormat
import android.os.PowerManager
import android.view.Gravity
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.meusbuds.fone
import br.meusbuds.nucleo.Ajustes
import br.meusbuds.nucleo.alturas
import br.meusbuds.nucleo.mistura
import br.meusbuds.pecas.Barras
import br.meusbuds.visual.Estilo
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.Ritmo
import br.meusbuds.visual.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val ENTRA = 220
private const val FICA = 1700L
private const val SAI = 200
private const val TROCA = 380
private val FOLGA = 8.dp
private val SOBE = 16.dp
private val DO_CHAO = 48.dp
private val TEXTO_MAXIMO = 240.dp

private class Dizeres(val titulo: String, val detalhe: String, val modo: Int, val doPerfil: Boolean = false)

private fun textos(a: Ajustes) = when (a.modo) {
    1 -> "ANC" to tr("Intensidade {0} de 5", a.nivelAnc + 1)
    2 -> tr("Som ambiente") to tr("Volume {0} de 5", a.volumeAmbiente + 1)
    3 -> tr("Adaptativo") to a.nivelAdaptativo?.let { tr("Resposta {0} de 5", it + 1) }.orEmpty()
    else -> tr("Desligado") to tr("Sem controle de ruído")
}

object JanelaLetreiro {
    private var aberta: Janela? = null

    fun mostra(ctx: Context, antes: Int, a: Ajustes) {
        val (titulo, detalhe) = textos(a)
        poe(ctx, antes, Dizeres(titulo, detalhe, a.modo))
    }

    fun mostraPerfil(ctx: Context, nome: String, detalhe: String, antes: Int, modo: Int) =
        poe(ctx, antes, Dizeres(tr("Perfil {0}", nome), detalhe, modo, doPerfil = true))

    private fun poe(ctx: Context, antes: Int, dizeres: Dizeres) {
        if (!JanelaCartao.podeMostrar(ctx) || !ctx.getSystemService(PowerManager::class.java).isInteractive || JanelaCartao.aberto) return
        val janela = aberta ?: return Janela(ctx.applicationContext, antes, dizeres).also { aberta = it }.abre()
        if (janela.dizeres.doPerfil && !dizeres.doPerfil) return
        janela.dizeres = dizeres
        janela.vez++
    }

    fun fecha() {
        aberta?.fecha()
    }

    private class Janela(private val ctx: Context, private val antes: Int, primeiro: Dizeres) {
        private val telas = ctx.getSystemService(WindowManager::class.java)
        private val dono = DonoDaJanela()
        private lateinit var vista: ComposeView
        var dizeres by mutableStateOf(primeiro)
        var vez by mutableIntStateOf(0)

        fun abre() {
            vista = ComposeView(ctx)
            dono.assume(vista)
            vista.setContent { Estilo { Capsula() } }
            val p = LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, LayoutParams.TYPE_APPLICATION_OVERLAY,
                LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCH_MODAL or LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT,
            )
            p.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            p.y = (DO_CHAO.value * ctx.resources.displayMetrics.density).toInt()
            runCatching { telas.addView(vista, p) }.onFailure {
                ctx.fone.diario.escreve("o aviso de modo não abriu: ${it.message}")
                aberta = null
            }
        }

        @Composable
        private fun Capsula() {
            val c = LocalCores.current
            val entrada = remember { Animatable(0f) }
            val saida = remember { Animatable(1f) }
            var forma by remember { mutableStateOf(alturas(antes)) }
            LaunchedEffect(vez) {
                saida.snapTo(1f)
                launch { entrada.animateTo(1f, tween(ENTRA, easing = Ritmo.sai)) }
                launch {
                    val de = forma
                    val para = alturas(dizeres.modo)
                    animate(0f, 1f, animationSpec = tween(TROCA, easing = Ritmo.sai)) { k, _ -> forma = mistura(de, para, k) }
                }
                delay(FICA)
                saida.animateTo(0f, tween(SAI, easing = LinearEasing))
                fecha()
            }
            Box(
                Modifier.graphicsLayer { alpha = entrada.value * saida.value }
                    .pointerInput(Unit) { detectTapGestures(onPress = { fecha() }) }
                    .padding(FOLGA, FOLGA, FOLGA, SOBE),
            ) {
                Row(
                    Modifier.graphicsLayer { translationY = (1 - entrada.value) * SOBE.toPx() }
                        .shadow(6.dp, CircleShape).background(c.alto).border(1.dp, c.fio, CircleShape)
                        .heightIn(min = 60.dp).widthIn(min = 166.dp).padding(start = 20.dp, end = 26.dp),
                    Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
                ) {
                    Barras(forma, if (dizeres.modo == 0) c.apagado else c.cor)
                    Column(Modifier.widthIn(max = TEXTO_MAXIMO)) {
                        Text(dizeres.titulo, style = Letra.texto.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (dizeres.detalhe.isNotEmpty()) {
                            Text(dizeres.detalhe, color = c.apagado, style = Letra.nota, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        fun fecha() {
            if (aberta !== this) return
            aberta = null
            vista.post { runCatching { telas.removeView(vista) }; dono.encerra() }
        }
    }
}
