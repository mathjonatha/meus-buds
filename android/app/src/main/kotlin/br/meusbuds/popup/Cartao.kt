package br.meusbuds.popup

import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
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
import br.meusbuds.poeEDevolve
import br.meusbuds.servico.fraseDaEconomia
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

enum class Cartao(val dura: Long, val saiE: Boolean = false, val saiD: Boolean = false, val curto: Boolean = false) {
    Conectado(6500, saiE = true, saiD = true), PertoLivre(16_000), PertoEmUso(16_000), SemPar(16_000), Bateria(9000), Economia(9000), Estojo(9000),
    EsquerdoCarregado(6500, saiE = true), DireitoCarregado(6500, saiD = true), Carregados(6500, saiE = true, saiD = true),
    Postura(12_000, curto = true);

    val titulo get() = when (this) {
        Conectado -> tr("Buds4 Pro conectado")
        Bateria, Economia -> tr("Bateria acabando")
        Estojo -> tr("Estojo com pouca carga")
        EsquerdoCarregado -> tr("Fone esquerdo carregado")
        DireitoCarregado -> tr("Fone direito carregado")
        Carregados -> tr("Fones carregados")
        Postura -> tr("Hora de endireitar o pescoço")
        PertoLivre, PertoEmUso, SemPar -> tr("Buds4 Pro por perto")
    }

    val detalhe get() = when (this) {
        PertoEmUso -> tr("Em uso em outro aparelho. Trazer?")
        PertoLivre -> tr("Quer conectar a este {0}?", APARELHO)
        SemPar -> tr("Ainda não estão pareados com este {0}.", APARELHO)
        Bateria, Economia -> tr("Coloque os fones no estojo quando puder.")
        Estojo -> tr("Carregue o estojo quando puder.")
        EsquerdoCarregado, DireitoCarregado, Carregados -> tr("Já pode voltar a usar.")
        Postura -> tr("Sua cabeça está inclinada há alguns minutos.")
        Conectado -> null
    }

    fun frase(ctx: Context) = if (this == Economia) fraseDaEconomia(ctx.poeEDevolve.pilha.value, ctx.fone.preferencias.config.value) else detalhe
}

private val SO_ESTOJO = Pose(e = false, d = false, estojo = true, aberto = false)

private suspend fun Controle3d.encena(c: Cartao) {
    if (c == Cartao.Bateria || c == Cartao.Economia) {
        arruma(Pose(e = true, d = true, estojo = false, aberto = false), jaNoLugar = true)
        return gira()
    }
    arruma(SO_ESTOJO, jaNoLugar = true)
    gira()
    if (c == Cartao.Estojo) return
    delay(620)
    arruma(SO_ESTOJO.copy(aberto = true))
    if (!c.saiE && !c.saiD) return
    delay(420)
    arruma(Pose(e = c.saiE, d = c.saiD, estojo = true, aberto = true))
    gira()
}

@Composable
fun ConteudoCartao(cartao: Cartao, aceita: () -> Unit, fecha: () -> Unit, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val ctx = LocalContext.current
    val fone = ctx.fone
    val e by fone.estado.collectAsState()
    val config by fone.preferencias.config.collectAsState()
    val controle = remember { Controle3d() }
    val frase = remember(cartao) { cartao.frase(ctx) }
    LaunchedEffect(cartao) { if (!cartao.curto) controle.encena(cartao) }

    Column(
        modifier.fillMaxWidth().clip(Forma.cartao).background(c.alto).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(cartao.titulo, style = Letra.titulo, textAlign = TextAlign.Center)
        frase?.let { Text(it, Modifier.padding(top = 4.dp), c.apagado, textAlign = TextAlign.Center) }
        if (!cartao.curto) {
            val cabe = if (cartao == Cartao.Estojo) 160.dp else 230.dp
            Fone3d(controle, corReal(config.corDoFone, e.cor), Modifier.fillMaxWidth().padding(top = 10.dp).height(cabe).wrapContentHeight(Alignment.Bottom, unbounded = true).height(230.dp))
        }
        if (cartao == Cartao.Estojo) {
            Nivel(tr("Estojo"), e.estojo, config.alertaBateria, 1200)
        } else if (cartao == Cartao.Conectado || cartao == Cartao.Bateria || cartao == Cartao.Economia) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                Nivel(tr("Esquerdo"), e.esquerdo, config.alertaBateria, 1200)
                Nivel(tr("Estojo"), e.estojo, config.alertaBateria, 1400)
                Nivel(tr("Direito"), e.direito, config.alertaBateria, 1300)
            }
        } else if (cartao.saiE || cartao.saiD) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
                if (cartao.saiE) Nivel(tr("Esquerdo"), e.esquerdo, config.alertaBateria, 1200)
                if (cartao.saiD) Nivel(tr("Direito"), e.direito, config.alertaBateria, 1300)
            }
        } else {
            Row(Modifier.fillMaxWidth().padding(top = if (cartao.curto) 14.dp else 0.dp), Arrangement.spacedBy(10.dp)) {
                Botao(if (cartao == Cartao.Postura) tr("Certo") else tr("Agora não"), if (cartao == Cartao.Postura) Modifier else Modifier.weight(1f), faz = fecha)
                val acao = when (cartao) {
                    Cartao.PertoEmUso -> tr("Trazer para cá")
                    Cartao.SemPar -> tr("Parear")
                    Cartao.Postura -> tr("Estou reto agora")
                    else -> tr("Conectar")
                }
                Botao(acao, Modifier.weight(1f), cheio = true, faz = aceita)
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
