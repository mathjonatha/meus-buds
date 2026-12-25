package br.meusbuds.telas

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.Etapa
import br.meusbuds.nucleo.alturas
import br.meusbuds.nucleo.mistura
import br.meusbuds.pecas.Barras
import br.meusbuds.pecas.Carga
import br.meusbuds.visual.Cores
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.Ritmo
import br.meusbuds.visual.tr
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin

@Composable
fun DesenhoDaEtapa(e: Etapa) {
    val area = Modifier.widthIn(max = 280.dp).fillMaxWidth().height(180.dp)
    when (e) {
        Etapa.Bluetooth -> OndasAteOsFones(area)
        Etapa.Avisos -> CapsulaSubindo(area)
        Etapa.Cartao -> CartaoPorCima(area)
        Etapa.Lugar -> AlfinetePousando(area)
        Etapa.Sempre -> CargaPulsando(area)
        Etapa.Microfone -> Box(area, Alignment.Center) { VozNoMicrofone() }
        Etapa.Musica -> Box(area, Alignment.Center) { VozNoMicrofone() }
        Etapa.Instalar -> SetaDescendo(area)
        Etapa.Fim -> MarcaDeCerto(area)
        Etapa.Comeco -> Unit
    }
}

@Composable
private fun ciclo(dura: Int, parado: Float): State<Float> =
    if (!ValueAnimator.areAnimatorsEnabled()) remember { mutableFloatStateOf(parado) }
    else rememberInfiniteTransition(label = "passo").animateFloat(0f, 1f, infiniteRepeatable(tween(dura, easing = LinearEasing)), label = "passo")

private fun trecho(t: Float, de: Float, ate: Float) = Ritmo.sai.transform(((t - de) / (ate - de)).coerceIn(0f, 1f))

private fun DrawScope.haste(centro: Offset, lado: Float, cor: Color) {
    drawRoundRect(cor, Offset(centro.x + lado * 5.dp.toPx() - 4.dp.toPx(), centro.y), Size(8.dp.toPx(), 32.dp.toPx()), CornerRadius(4.dp.toPx()))
    drawCircle(cor, 12.dp.toPx(), centro)
}

@Composable
private fun OndasAteOsFones(modifier: Modifier) {
    val c = LocalCores.current
    val t = ciclo(2200, .3f)
    Canvas(modifier) {
        val meio = size.height / 2
        val aparelho = Size(54.dp.toPx(), 100.dp.toPx())
        val canto = Offset(16.dp.toPx(), meio - aparelho.height / 2)
        drawRoundRect(c.apagado, canto, aparelho, CornerRadius(12.dp.toPx()), Stroke(2.dp.toPx()))
        drawLine(c.apagado, Offset(canto.x + 19.dp.toPx(), canto.y + 9.dp.toPx()), Offset(canto.x + 35.dp.toPx(), canto.y + 9.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
        val direito = size.width - 30.dp.toPx()
        haste(Offset(direito - 30.dp.toPx(), meio - 14.dp.toPx()), -1f, c.tinta)
        haste(Offset(direito, meio - 14.dp.toPx()), 1f, c.tinta)
        val de = canto.x + aparelho.width + 12.dp.toPx()
        val ate = direito - 52.dp.toPx()
        val raio = 26.dp.toPx()
        repeat(3) { i ->
            val k = (t.value + i / 3f) % 1
            val x = de + (ate - de) * k
            drawArc(
                c.cor, -45f, 90f, false, Offset(x - 2 * raio, meio - raio), Size(2 * raio, 2 * raio),
                sin(k * PI.toFloat()), Stroke(2.5.dp.toPx(), cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun CapsulaSubindo(modifier: Modifier) {
    val c = LocalCores.current
    val t = ciclo(3400, .5f)
    Canvas(modifier) {
        val tela = Size(170.dp.toPx(), size.height + 40.dp.toPx())
        val meio = size.width / 2
        clipRect {
            drawRoundRect(c.fio, Offset(meio - tela.width / 2, 8.dp.toPx()), tela, CornerRadius(26.dp.toPx()), Stroke(2.dp.toPx()))
            val sobe = trecho(t.value, 0f, .18f)
            capsula(c, meio, size.height * .55f + (1 - sobe) * 40.dp.toPx(), sobe * (1 - trecho(t.value, .84f, 1f)))
        }
    }
}

private fun DrawScope.capsula(c: Cores, meio: Float, y: Float, forca: Float) {
    val tamanho = Size(220.dp.toPx(), 56.dp.toPx())
    val canto = CornerRadius(tamanho.height / 2)
    val de = Offset(meio - tamanho.width / 2, y)
    drawRoundRect(c.toque, de, tamanho, canto, alpha = forca)
    drawRoundRect(c.apagado, de, tamanho, canto, Stroke(1.dp.toPx()), forca * .5f)
    val grossura = 3.dp.toPx()
    alturas(1).forEachIndexed { i, k ->
        val alto = (24.dp.toPx() * k).coerceAtLeast(grossura)
        drawRoundRect(c.cor, Offset(de.x + 22.dp.toPx() + i * 6.dp.toPx(), y + (tamanho.height - alto) / 2), Size(grossura, alto), CornerRadius(grossura / 2), alpha = forca)
    }
    listOf(c.tinta to 104.dp, c.apagado to 72.dp).forEachIndexed { i, (cor, largura) ->
        drawRoundRect(cor, Offset(de.x + 72.dp.toPx(), y + 19.dp.toPx() + i * 12.dp.toPx()), Size(largura.toPx(), 6.dp.toPx()), CornerRadius(3.dp.toPx()), alpha = forca * .7f)
    }
}

@Composable
private fun CartaoPorCima(modifier: Modifier) {
    val c = LocalCores.current
    val t = ciclo(3800, .5f)
    Canvas(modifier) {
        val meio = size.width / 2
        clipRect {
            drawRoundRect(c.fio, Offset(meio - 80.dp.toPx(), 2.dp.toPx()), Size(160.dp.toPx(), size.height - 4.dp.toPx()), CornerRadius(22.dp.toPx()), Stroke(2.dp.toPx()))
            listOf(18.dp to 90.dp, 38.dp to 132.dp, 52.dp to 108.dp, 66.dp to 120.dp).forEach { (y, largura) ->
                drawRoundRect(c.fio, Offset(meio - 66.dp.toPx(), y.toPx()), Size(largura.toPx(), 8.dp.toPx()), CornerRadius(4.dp.toPx()))
            }
            val aparece = trecho(t.value, .08f, .3f) * (1 - trecho(t.value, .86f, 1f))
            val cartao = Size(148.dp.toPx(), 96.dp.toPx())
            val y = size.height - (cartao.height + 8.dp.toPx()) * aparece
            drawRoundRect(c.toque, Offset(meio - cartao.width / 2, y), cartao, CornerRadius(20.dp.toPx()))
            haste(Offset(meio - 16.dp.toPx(), y + 34.dp.toPx()), -1f, c.tinta)
            haste(Offset(meio + 16.dp.toPx(), y + 34.dp.toPx()), 1f, c.tinta)
            val nivel = 44.dp.toPx() * trecho(t.value, .3f, .55f)
            listOf(-54.dp, 54.dp).forEach {
                val x = meio + it.toPx()
                drawLine(c.fio, Offset(x, y + 24.dp.toPx()), Offset(x, y + 68.dp.toPx()), 3.5.dp.toPx(), StrokeCap.Round)
                drawLine(c.cor, Offset(x, y + 68.dp.toPx() - nivel), Offset(x, y + 68.dp.toPx()), 3.5.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun AlfinetePousando(modifier: Modifier) {
    val c = LocalCores.current
    val t = ciclo(3600, .7f)
    val mede = rememberTextMeasurer()
    val casa = tr("Casa")
    val trabalho = tr("Trabalho")
    Canvas(modifier) {
        val (l, a) = size.width to size.height
        clipRect {
            listOf(.18f to .1f, .55f to .62f, .9f to .84f).forEach { (de, ate) -> drawLine(c.fio, Offset(0f, a * de), Offset(l, a * ate), 2.dp.toPx()) }
            listOf(.22f to .3f, .62f to .54f, .86f to .92f).forEach { (de, ate) -> drawLine(c.fio, Offset(l * de, 0f), Offset(l * ate, a), 2.dp.toPx()) }
            val ponto = Offset(l / 2, a * .58f)
            val margem = 46.dp.toPx() * trecho(t.value, .24f, .55f)
            drawCircle(c.cor.copy(.16f), margem, ponto)
            drawCircle(c.cor.copy(.6f), margem, ponto, style = Stroke(1.5.dp.toPx()))
            alfinete(c, ponto - Offset(0f, (1 - trecho(t.value, 0f, .24f)) * a * .6f))
            val nomes = trecho(t.value, .5f, .7f)
            lugar(c, mede, casa, Offset(l * .08f, a * .2f), nomes)
            lugar(c, mede, trabalho, Offset(l * .68f, a * .76f), nomes)
        }
    }
}

private fun DrawScope.alfinete(c: Cores, ponta: Offset) {
    val raio = 14.dp.toPx()
    val cabeca = ponta - Offset(0f, 26.dp.toPx())
    val corpo = Path().apply {
        moveTo(ponta.x, ponta.y)
        lineTo(cabeca.x - raio * .88f, cabeca.y + raio * .48f)
        lineTo(cabeca.x + raio * .88f, cabeca.y + raio * .48f)
        close()
    }
    drawPath(corpo, c.cor)
    drawCircle(c.cor, raio, cabeca)
    drawCircle(c.sobreCor, 5.dp.toPx(), cabeca)
}

private fun DrawScope.lugar(c: Cores, mede: TextMeasurer, nome: String, onde: Offset, forca: Float) {
    val texto = mede.measure(nome, Letra.nota.copy(color = c.apagado))
    val x = min(onde.x, size.width - texto.size.width)
    drawCircle(c.apagado, 4.dp.toPx(), Offset(x + 6.dp.toPx(), onde.y - 6.dp.toPx()), forca)
    drawText(texto, topLeft = Offset(x, onde.y), alpha = forca)
}

@Composable
private fun CargaPulsando(modifier: Modifier) {
    val anima = remember { ValueAnimator.areAnimatorsEnabled() }
    Row(modifier, Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally), Alignment.CenterVertically) {
        listOf(82, 64, 79).forEach { Carga(it, anima, 15, 112.dp) }
    }
}

@Composable
private fun VozNoMicrofone() {
    val c = LocalCores.current
    val t = ciclo(1800, .25f)
    Barras(mistura(alturas(2), alturas(3), 1 - abs(t.value * 2 - 1)), c.cor, Modifier.size(104.dp))
}

@Composable
private fun SetaDescendo(modifier: Modifier) {
    val c = LocalCores.current
    val t = ciclo(1800, .5f)
    Canvas(modifier) {
        val meio = size.width / 2
        val y = size.height * .5f + sin(t.value * 2 * PI.toFloat()) * 8.dp.toPx()
        val traco = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val seta = Path().apply {
            moveTo(meio, y - 48.dp.toPx())
            lineTo(meio, y + 14.dp.toPx())
            moveTo(meio - 22.dp.toPx(), y - 8.dp.toPx())
            lineTo(meio, y + 14.dp.toPx())
            lineTo(meio + 22.dp.toPx(), y - 8.dp.toPx())
        }
        drawPath(seta, c.cor, style = traco)
        drawLine(c.apagado, Offset(meio - 44.dp.toPx(), size.height * .82f), Offset(meio + 44.dp.toPx(), size.height * .82f), 6.dp.toPx(), StrokeCap.Round)
    }
}

@Composable
private fun MarcaDeCerto(modifier: Modifier) {
    val c = LocalCores.current
    val k = remember { Animatable(0f) }
    LaunchedEffect(Unit) { k.animateTo(1f, tween(900, easing = Ritmo.sai)) }
    Canvas(modifier) {
        val centro = Offset(size.width / 2, size.height / 2)
        val raio = 56.dp.toPx()
        val traco = Stroke(6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawArc(c.cor, -90f, 360 * trecho(k.value, 0f, .7f), false, centro - Offset(raio, raio), Size(raio * 2, raio * 2), style = traco)
        val pontos = listOf(Offset(-24f, 2f), Offset(-7f, 18f), Offset(25f, -15f)).map { centro + Offset(it.x.dp.toPx(), it.y.dp.toPx()) }
        val certo = Path().apply { moveTo(pontos[0].x, pontos[0].y); pontos.drop(1).forEach { lineTo(it.x, it.y) } }
        clipRect(right = centro.x - raio + raio * 2 * trecho(k.value, .5f, 1f)) { drawPath(certo, c.cor, style = traco) }
    }
}
