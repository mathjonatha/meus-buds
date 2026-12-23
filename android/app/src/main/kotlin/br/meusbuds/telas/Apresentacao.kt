package br.meusbuds.telas

import android.animation.ValueAnimator
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import br.meusbuds.nucleo.ETAPAS_DO_COMECO
import br.meusbuds.nucleo.Etapa
import br.meusbuds.nucleo.adiados
import br.meusbuds.nucleo.antes
import br.meusbuds.nucleo.depois
import br.meusbuds.nucleo.segueSozinho
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Chave
import br.meusbuds.permissao.Apresentando
import br.meusbuds.permissao.Pedido
import br.meusbuds.permissao.PrimeiroUso
import br.meusbuds.permissao.liberado
import br.meusbuds.permissao.liberadoAgora
import br.meusbuds.permissao.pedido
import br.meusbuds.tresd.Controle3d
import br.meusbuds.tresd.Fone3d
import br.meusbuds.tresd.Pose
import br.meusbuds.tresd.corReal
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.Ritmo
import br.meusbuds.visual.tr
import kotlinx.coroutines.delay

@Composable
fun Apresentacao() {
    val ctx = LocalContext.current
    val c = LocalCores.current
    val a = PrimeiroUso.aberta ?: return
    fun agora() = a.fingido ?: ctx.liberado()
    val adiante = { PrimeiroUso.vai(ctx, a.etapas.depois(a.atual, agora())) }
    BackHandler(a.atual != Etapa.Comeco || !a.grava) {
        val antes = a.etapas.antes(a.atual, agora())
        if (antes == null) PrimeiroUso.encerra(ctx) else PrimeiroUso.vai(ctx, antes)
    }
    CompositionLocalProvider(LocalFone provides ctx.fone) {
        Column(Modifier.fillMaxSize().background(c.fundo).safeDrawingPadding().padding(top = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.weight(1f).fillMaxWidth()) {
                key(a.atual) {
                    Chega {
                        when (a.atual) {
                            Etapa.Comeco -> BoasVindas(adiante)
                            Etapa.Fim -> TudoPronto(a)
                            else -> EtapaDaApresentacao(a, adiante)
                        }
                    }
                }
            }
            Pontos(a)
        }
    }
}

@Composable
private fun Chega(conteudo: @Composable () -> Unit) {
    val k = remember { Animatable(0f) }
    LaunchedEffect(Unit) { k.animateTo(1f, tween(340, easing = Ritmo.sai)) }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = k.value; translationX = (1 - k.value) * size.width / 14 }) { conteudo() }
}

@Composable
private fun BoasVindas(adiante: () -> Unit) {
    val ctx = LocalContext.current
    val c = LocalCores.current
    val fone = LocalFone.current
    val s by fone.situacao.collectAsState()
    PecaDoPasso("Meus Buds", tr("Seus Buds4 Pro com bateria, modos e ajustes num só lugar"), true, { FonesGirando() }) {
        Botao(tr("Começar"), Modifier.fillMaxWidth(), cheio = true, linhas = 2, faz = adiante)
        if (s != Situacao.Conectado) TextButton({ fone.demonstra(true); PrimeiroUso.encerra(ctx) }) { Text(tr("Conhecer sem os fones"), color = c.cor) }
    }
}

@Composable
private fun FonesGirando() {
    val config = preferencias()
    val e = estadoDoFone()
    val controle = remember { Controle3d(afasta = 1.3) }
    LaunchedEffect(Unit) {
        controle.arruma(Pose(e = true, d = true, estojo = false, aberto = false), jaNoLugar = true)
        while (ValueAnimator.areAnimatorsEnabled()) {
            controle.gira()
            delay(4000)
        }
    }
    Fone3d(controle, corReal(config.corDoFone, e.cor), Modifier.fillMaxWidth().height(240.dp))
}

@Composable
private fun EtapaDaApresentacao(a: Apresentando, adiante: () -> Unit) {
    val e = a.atual
    val pedido = pedido(e, a.fingido)
    val config = preferencias()
    LaunchedEffect(pedido.liberado, config.guardarLugar) { if (segueSozinho(e, pedido.liberado, config.guardarLugar)) adiante() }
    PassoDePermissao(e, pedido, true, adiante) {
        if (e == Etapa.Lugar && pedido.liberado.lugarNoUso) ChaveDoLugar(pedido)
    }
}

@Composable
private fun ChaveDoLugar(pedido: Pedido) {
    val fone = LocalFone.current
    val config = preferencias()
    val falta = pedido.liberado.falta(Etapa.Lugar)
    var quer by rememberSaveable { mutableStateOf(false) }
    fun guarda(liga: Boolean) { fone.preferencias.muda { copy(guardarLugar = liga) } }
    LaunchedEffect(falta, quer) {
        if (quer && !falta) {
            quer = false
            guarda(true)
        }
    }
    Box(Modifier.padding(top = 16.dp)) {
        Chave(tr("Guardar o último lugar"), tr("Anota onde os fones estavam ao desconectar. Fica só neste {0}", APARELHO), config.guardarLugar) { liga ->
            quer = liga && falta
            if (quer) pedido.pede() else guarda(liga)
        }
    }
}

@Composable
private fun TudoPronto(a: Apresentando) {
    val ctx = LocalContext.current
    val real = liberadoAgora()
    val adiados = a.etapas.adiados(a.fingido ?: real)
    val frase = if (adiados.isEmpty()) tr("Está tudo permitido")
    else tr("Ficou para depois: {0}. Dá para permitir em Ajustes, em Permissões", adiados.joinToString { nomeDaEtapa(it) })
    PecaDoPasso(tr("Tudo pronto"), frase, true, { DesenhoDaEtapa(Etapa.Fim) }) {
        Botao(tr("Começar"), Modifier.fillMaxWidth(), cheio = true, linhas = 2) { PrimeiroUso.encerra(ctx) }
    }
}

@Composable
private fun Pontos(a: Apresentando) {
    val c = LocalCores.current
    val etapas = a.etapas.filter { it in ETAPAS_DO_COMECO }
    val onde = etapas.indexOf(a.atual)
    if (onde < 0) return Spacer(Modifier.height(24.dp))
    val diz = tr("Passo {0} de {1}", onde + 1, etapas.size)
    Row(Modifier.padding(vertical = 8.dp).semantics(mergeDescendants = true) { contentDescription = diz }, Arrangement.spacedBy(8.dp)) {
        etapas.forEach { Box(Modifier.size(8.dp).clip(CircleShape).background(if (it == a.atual) c.cor else c.toque)) }
    }
}
