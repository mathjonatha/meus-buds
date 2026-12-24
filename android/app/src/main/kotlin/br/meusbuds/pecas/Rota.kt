package br.meusbuds.pecas

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.meusbuds.R
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.E_TABLET
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.Ritmo
import br.meusbuds.visual.tr

@Composable
fun Rota(aqui: Boolean?, outro: String, notaDaqui: String, notaDoOutro: String, modifier: Modifier = Modifier) {
    val c = LocalCores.current
    val onde by animateFloatAsState(when (aqui) { true -> 0f; false -> 1f; null -> .5f }, tween(800, easing = Ritmo.sai), label = "onde")
    val luz by animateFloatAsState(if (aqui == null) 0f else 1f, tween(350), label = "luz")
    Row(
        modifier.fillMaxWidth().padding(vertical = 16.dp).drawBehind {
            val y = 32.dp.toPx()
            val de = size.width * .25f + 32.dp.toPx()
            val ate = size.width * .75f - 32.dp.toPx()
            drawLine(c.fio, Offset(de, y), Offset(ate, y), 2.dp.toPx())
            if (luz == 0f) return@drawBehind
            val centro = Offset(de + (ate - de) * onde, y)
            drawLine(Brush.radialGradient(listOf(c.cor.copy(luz), c.cor.copy(0f)), centro, (ate - de) * .7f), Offset(de, y), Offset(ate, y), 2.dp.toPx())
        },
    ) {
        Ponto(if (E_TABLET) R.drawable.ic_tablet else R.drawable.ic_celular, tr("Este {0}", APARELHO), notaDaqui, aqui == true, Modifier.weight(1f))
        Ponto(if (outro == tr("Outro celular")) R.drawable.ic_celular else R.drawable.ic_computador, outro, notaDoOutro, aqui == false, Modifier.weight(1f))
    }
}

@Composable
private fun Ponto(@DrawableRes icone: Int, nome: String, nota: String, aceso: Boolean, modifier: Modifier) {
    val c = LocalCores.current
    val fundo by animateColorAsState(if (aceso) c.cor else c.fundo, tween(350), label = "ponto")
    val tinta by animateColorAsState(if (aceso) c.sobreCor else c.apagado, tween(350), label = "ponto")
    val halo by animateDpAsState(if (aceso) 7.dp else 0.dp, tween(500, easing = Ritmo.sai), label = "halo")
    Column(modifier, Arrangement.spacedBy(2.dp), Alignment.CenterHorizontally) {
        Box(
            Modifier.padding(bottom = 8.dp).size(64.dp)
                .drawBehind { drawCircle(c.cor.copy(.2f), size.minDimension / 2 + halo.toPx()) }
                .background(fundo, CircleShape).border(2.dp, if (aceso) fundo else c.fio, CircleShape),
            Alignment.Center,
        ) { Icon(painterResource(icone), null, Modifier.size(28.dp), tinta) }
        Text(nome, fontWeight = FontWeight.Medium)
        Text(nota, color = c.apagado, style = Letra.nota)
    }
}
