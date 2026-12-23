package br.meusbuds.popup

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.meusbuds.fone
import br.meusbuds.nucleo.Lado
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Carga
import br.meusbuds.pecas.Porcento
import br.meusbuds.tresd.Controle3d
import br.meusbuds.tresd.Fone3d
import br.meusbuds.tresd.Pose
import br.meusbuds.tresd.corReal
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.Forma
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.Ritmo
import br.meusbuds.visual.tr
import kotlinx.coroutines.delay

enum class Cartao(val dura: Long) {
    Conectado(6500), PertoLivre(16_000), PertoEmUso(16_000), SemPar(16_000), Bateria(9000)
}

private val SO_ESTOJO = Pose(e = false, d = false, estojo = true, aberto = false)

private suspend fun Controle3d.encena(c: Cartao) {
    if (c == Cartao.Bateria) {
        arruma(Pose(e = true, d = true, estojo = false, aberto = false), jaNoLugar = true)
        return gira()
    }
    arruma(SO_ESTOJO, jaNoLugar = true)
    gira()
    delay(620)
    arruma(SO_ESTOJO.copy(aberto = true))
    if (c != Cartao.Conectado) return
    delay(420)
    arruma(Pose(e = true, d = true, estojo = true, aberto = true))
    gira()
}

@Composable
fun ConteudoCartao(cartao: Cartao, traz: () -> Unit, fecha: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val fone = LocalContext.current.fone
    val e by fone.estado.collectAsState()
    val config by fone.preferencias.config.collectAsState()
    val controle = remember { Controle3d() }
    LaunchedEffect(cartao) { controle.encena(cartao) }

    Column(
        modifier.fillMaxWidth().clip(Forma.cartao).background(c.alto).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            when (cartao) {
                Cartao.Conectado -> tr("Buds4 Pro conectado")
                Cartao.Bateria -> tr("Bateria acabando")
                else -> tr("Buds4 Pro por perto")
            },
            style = Letra.titulo, textAlign = TextAlign.Center,
        )
        val detalhe = when (cartao) {
            Cartao.PertoEmUso -> tr("Em uso em outro aparelho. Trazer?")
            Cartao.PertoLivre -> tr("Quer conectar a este {0}?", APARELHO)
            Cartao.SemPar -> tr("Ainda não estão pareados com este {0}.", APARELHO)
            Cartao.Bateria -> tr("Coloque os fones no estojo quando puder.")
            Cartao.Conectado -> null
        }
        detalhe?.let { Text(it, Modifier.padding(top = 4.dp), c.apagado, textAlign = TextAlign.Center) }
        Fone3d(controle, corReal(config.corDoFone, e.cor), Modifier.fillMaxWidth().padding(top = 10.dp).height(230.dp))
        if (cartao == Cartao.Conectado || cartao == Cartao.Bateria) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                Nivel(tr("Esquerdo"), e.esquerdo, config.alertaBateria, 1200)
                Nivel(tr("Estojo"), e.estojo, config.alertaBateria, 1400)
                Nivel(tr("Direito"), e.direito, config.alertaBateria, 1300)
            }
        } else {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp)) {
                Botao(tr("Agora não"), Modifier.weight(1f), faz = fecha)
                val acao = when (cartao) { Cartao.PertoEmUso -> tr("Trazer para cá"); Cartao.SemPar -> tr("Parear"); else -> tr("Conectar") }
                Botao(acao, Modifier.weight(1f), cheio = true, faz = traz)
            }
        }
    }
}

@Composable
private fun Nivel(nome: String, l: Lado, limite: Int, espera: Long) {
    var chegou by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(espera); chegou = true }
    val k by animateFloatAsState(if (chegou) 1f else 0f, tween(500, easing = Ritmo.sai), label = "chega")
    Row(
        Modifier.graphicsLayer { alpha = k; translationY = (1 - k) * 12.dp.toPx() },
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Carga(l.bateria, l.carregando, limite, 46.dp, espera = espera)
        Column {
            Porcento(l.bateria, Letra.titulo.copy(fontWeight = FontWeight.Light, fontSize = 25.sp), espera)
            Text(nome, color = LocalCores.current.apagado, style = Letra.nota)
        }
    }
}
