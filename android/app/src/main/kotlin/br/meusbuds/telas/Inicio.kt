package br.meusbuds.telas

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import br.meusbuds.fone.Situacao
import br.meusbuds.nucleo.Aparelho
import br.meusbuds.nucleo.Campos
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.Lado
import br.meusbuds.pecas.Carga
import br.meusbuds.pecas.Equalizador
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Linhas
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Porcento
import br.meusbuds.pecas.Rolavel
import br.meusbuds.pecas.Segmento
import br.meusbuds.pecas.bandasDe
import br.meusbuds.tresd.Controle3d
import br.meusbuds.tresd.Fone3d
import br.meusbuds.tresd.Pose
import br.meusbuds.tresd.corReal
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.EQ
import br.meusbuds.visual.Largura
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.LocalLargura
import br.meusbuds.visual.MODOS
import br.meusbuds.visual.nomeDoOutro
import br.meusbuds.visual.situacao
import br.meusbuds.visual.tr

@Composable
fun Inicio() {
    val e = estadoDoFone()
    val s by LocalFone.current.situacao.collectAsState()
    when (LocalLargura.current) {
        Largura.Estreita -> Rolavel {
            Palco(e, s)
            Comandos(e, s, Modifier.widthIn(max = 640.dp).padding(20.dp, 0.dp, 20.dp, 32.dp))
        }
        Largura.Media -> Rolavel {
            Palco(e, s, escala = 1.3f)
            Comandos(e, s, Modifier.widthIn(max = 600.dp).padding(20.dp, 8.dp, 20.dp, 32.dp))
        }
        Largura.Dupla -> Row(Modifier.fillMaxSize()) {
            BoxWithConstraints(Modifier.weight(1.1f).fillMaxHeight(), Alignment.Center) {
                Palco(e, s, escala = ((maxHeight - 130.dp) / 310.dp).coerceIn(.8f, 1.6f))
            }
            Box(Modifier.weight(1f)) {
                Rolavel { Comandos(e, s, Modifier.statusBarsPadding().widthIn(max = 600.dp).padding(16.dp, 28.dp, 32.dp, 32.dp)) }
            }
        }
    }
}

@Composable
private fun Comandos(e: Estado, s: Situacao, modifier: Modifier) {
    val fone = LocalFone.current
    Column(modifier) {
        if (s != Situacao.Conectado) SemFone(s)
        FaixaDaDemonstracao()
        Segmento(MODOS, e.ajustes.modo.takeIf { e.sincronizado }, ativo = e.sincronizado) { fone.ajusta(Campos.modo, it) }
        AnimatedContent(if (e.sincronizado) e.ajustes.modo else 0, Modifier.fillMaxWidth(), label = "nível") { modo ->
            Column(Modifier.fillMaxWidth()) {
                when (modo) {
                    1 -> Nivel(Campos.nivelAnc, tr("Intensidade do ANC"))
                    2 -> Nivel(Campos.volumeAmbiente, tr("Volume do ambiente"))
                    3 -> e.ajustes.nivelAdaptativo?.let { n -> Nivel(tr("Resposta adaptativa"), n) { fone.ajusta(Campos.nivelAdaptativo, it) } }
                }
            }
        }
        Resumo(e)
    }
}

@Composable
private fun Palco(e: Estado, s: Situacao, escala: Float = 1f) {
    val config = preferencias()
    val controle = remember { Controle3d(afasta = 1.3) }
    val dentro = e.sincronizado && (e.esquerdo.lugar.noEstojo || e.direito.lugar.noEstojo)
    val pose = Pose(!(e.sincronizado && e.esquerdo.lugar.noEstojo), !(e.sincronizado && e.direito.lugar.noEstojo), dentro, dentro)
    LaunchedEffect(pose) { controle.arruma(pose) }
    LaunchedEffect(s == Situacao.Conectado) { controle.gira() }
    Box(Modifier.fillMaxWidth().height(310.dp * escala + 90.dp)) {
        val some = if (LocalLargura.current.menuDoLado) Modifier.someNasPontas() else Modifier
        Linhas(e.ajustes, e.sincronizado, some.fillMaxWidth().height(310.dp * escala))
        Fone3d(controle, corReal(config.corDoFone, e.cor), Modifier.fillMaxWidth().statusBarsPadding().padding(top = 20.dp).height(220.dp * escala))
        Row(Modifier.align(Alignment.BottomCenter).widthIn(max = 520.dp).fillMaxWidth().padding(24.dp, 0.dp, 24.dp, 20.dp), Arrangement.SpaceBetween) {
            Medida(tr("Esquerdo"), e.esquerdo, e.sincronizado, config.alertaBateria, false)
            Medida(tr("Direito"), e.direito, e.sincronizado, config.alertaBateria, true)
        }
    }
}

private fun Modifier.someNasPontas() = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
    drawContent()
    drawRect(Brush.horizontalGradient(0f to Color.Transparent, .14f to Color.Black, .86f to Color.Black, 1f to Color.Transparent), blendMode = BlendMode.DstIn)
}

@Composable
private fun Medida(nome: String, l: Lado, conectado: Boolean, limite: Int, direita: Boolean) {
    val textos = @Composable {
        Column(horizontalAlignment = if (direita) Alignment.End else Alignment.Start) {
            Porcento(l.bateria)
            Text(nome, style = Letra.nota)
            Text(l.situacao(conectado), color = LocalCores.current.apagado, style = Letra.nota)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (direita) textos()
        Carga(l.bateria, l.carregando && conectado, limite, 92.dp)
        if (!direita) textos()
    }
}

@Composable
private fun Resumo(e: Estado) {
    val fone = LocalFone.current
    val c = LocalCores.current
    var busca by remember { mutableStateOf(false) }
    Bloco(tr("Áudio em"), ondeEsta(e), notaDoLugar(e, preferencias().trocaAutomatica)) {
        if (e.sincronizado && e.multiponto?.aqui != true) TextButton({ fone.trazAudio() }, Modifier.offset(x = 12.dp)) { Text(tr("Trazer para cá"), color = c.cor) }
    }
    Escolha(Campos.eq, tr("Equalizador"), EQ)
    if (e.sincronizado) Equalizador(bandasDe(e.ajustes), Modifier.padding(vertical = 12.dp))
    HorizontalDivider(color = c.fio)
    Bloco(tr("Estojo"), e.estojo.bateria?.let { "$it%" + if (e.estojo.carregando) ", carregando" else "" } ?: "Guarde um fone para ler") {
        Carga(e.estojo.bateria, e.estojo.carregando, 15, 44.dp)
    }
    TextButton({ busca = true }, Modifier.offset(x = (-12).dp).padding(top = 8.dp), e.sincronizado) { Text(tr("Achar meus fones"), color = if (e.sincronizado) c.cor else c.apagado) }
    if (busca) Busca { busca = false }
}

@Composable
private fun Bloco(titulo: String, valor: String, nota: String? = null, controle: @Composable () -> Unit) {
    val c = LocalCores.current
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(vertical = 8.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(titulo, color = c.apagado, style = Letra.nota)
            Text(valor, style = Letra.valor)
            nota?.let { Text(it, color = c.apagado, style = Letra.nota) }
        }
        controle()
    }
    HorizontalDivider(color = c.fio)
}

private fun notaDoLugar(e: Estado, automatica: Boolean): String? {
    val m = e.multiponto?.takeIf { e.sincronizado } ?: return null
    return when {
        !m.aqui && automatica -> tr("Os fones estão conectados nos dois. Dê play para ouvir aqui")
        !m.aqui -> tr("Conectados nos dois. Toque em “Trazer para cá” para ouvir aqui")
        m.doisAparelhos && e.outro == Aparelho.Computador -> tr("O computador também está conectado")
        m.doisAparelhos -> tr("Outro aparelho também está conectado")
        else -> null
    }
}

fun ondeEsta(e: Estado): String {
    val m = e.multiponto
    return when {
        !e.sincronizado -> nomeDoOutro(e)
        m == null -> tr("Este {0}", APARELHO)
        m.aqui -> tr("Este {0}", APARELHO)
        else -> nomeDoOutro(e)
    }
}
