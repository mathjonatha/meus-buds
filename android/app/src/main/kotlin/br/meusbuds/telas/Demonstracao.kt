package br.meusbuds.telas

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import br.meusbuds.config.CorDoFone
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Ficha
import br.meusbuds.tresd.Controle3d
import br.meusbuds.tresd.Fone3d
import br.meusbuds.tresd.Movimento
import br.meusbuds.tresd.Pose
import br.meusbuds.tresd.corReal
import br.meusbuds.tresd.naTela
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Demonstracao() {
    val c = LocalCores.current
    val controle = remember { Controle3d(deLado = true, afasta = 1.25) }
    val escopo = rememberCoroutineScope()
    var atual by remember { mutableStateOf<Movimento?>(null) }
    var todos by remember { mutableStateOf(false) }
    var roteiro by remember { mutableStateOf<Job?>(null) }

    val corDoFone = corReal(preferencias().corDoFone, estadoDoFone().cor)
    val sulco = if (corDoFone == CorDoFone.Preto) .38f else .12f

    fun mostra(lista: List<Movimento>) {
        roteiro?.cancel()
        todos = lista.size > 1
        roteiro = escopo.launch {
            for (m in lista) {
                atual = m
                controle.demonstra(m)
                delay((m.dura * 1000).toLong() + if (lista.size > 1) 700 else 250)
            }
            atual = null
            roteiro = null
        }
    }
    LaunchedEffect(Unit) {
        controle.arruma(Pose(e = true, d = true, estojo = false, aberto = false), jaNoLugar = true)
        delay(900)
        if (roteiro == null) mostra(listOf(Movimento.Um))
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().padding(top = 12.dp).height(230.dp)) {
            Fone3d(controle, corDoFone, Modifier.fillMaxSize())
            Canvas(Modifier.fillMaxSize()) { dedo(controle, c.cor, sulco) }
        }
        AnimatedContent(atual?.legenda ?: tr("Aperte as laterais da haste"), label = "legenda") { Text(it, color = c.apagado) }
        Row(Modifier.padding(top = 8.dp), Arrangement.spacedBy(6.dp)) {
            Movimento.entries.forEach { m -> Ficha(m.nome, atual == m) { mostra(listOf(m)) } }
        }
        val rodando = todos && atual != null
        Botao(if (rodando) tr("Parar") else tr("Demonstrar todos"), Modifier.padding(top = 8.dp).width(210.dp), cheio = !rodando) {
            if (rodando) {
                roteiro?.cancel()
                roteiro = null
                atual = null
            } else mostra(Movimento.entries)
        }
    }
}

private fun DrawScope.dedo(controle: Controle3d, cor: Color, sulco: Float) {
    if (controle.quadro == 0L) return
    fun ponto(z: Float) = controle.naTela(z, size.width, size.height).let { (x, y, u) -> Offset(x, y) to u }
    val (de, unidade) = ponto(.41f)
    val (ate, _) = ponto(1.15f)
    drawLine(Color.Black.copy(sulco), de, ate, unidade * .24f, StrokeCap.Round)
    val d = controle.dedo
    if (d.forca <= 0) return
    val (lugar, _) = ponto(d.z)
    val raio = unidade * .2f * d.escala
    drawCircle(Brush.radialGradient(listOf(cor.copy(.45f * d.forca), cor.copy(0f)), lugar, raio * 2.6f), raio * 2.6f, lugar)
    drawCircle(cor.copy(.92f * d.forca), raio, lugar)
    drawCircle(cor.copy(.5f * (1 - d.forca)), raio * (1.3f + (1 - d.forca) * .9f), lugar, style = Stroke(1.5.dp.toPx()))
}
