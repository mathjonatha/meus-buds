package br.meusbuds.visual

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.meusbuds.config.Tema
import br.meusbuds.fone

object Letra {
    val nota = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, lineBreak = LineBreak.Heading)
    val ficha = TextStyle(fontSize = 14.sp, lineHeight = 20.sp)
    val texto = TextStyle(fontSize = 16.sp, lineHeight = 22.sp)
    val valor = TextStyle(fontSize = 18.sp, lineHeight = 24.sp)
    val titulo = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium, lineBreak = LineBreak.Heading)
    val pagina = TextStyle(fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.Medium, lineBreak = LineBreak.Heading)
    val numero = TextStyle(fontSize = 44.sp, lineHeight = 48.sp, fontWeight = FontWeight.Light, fontFeatureSettings = "tnum")
}

object Forma {
    val p = RoundedCornerShape(8.dp)
    val m = RoundedCornerShape(12.dp)
    val g = RoundedCornerShape(14.dp)
    val cartao = RoundedCornerShape(28.dp)
}

object Ritmo {
    val sai = CubicBezierEasing(.2f, .8f, .2f, 1f)
}

@Composable
private fun Cores.aosPoucos(): Cores {
    @Composable
    fun Color.vai() = animateColorAsState(this, tween(320), label = "cores").value
    return copy(
        fundo = fundo.vai(), alto = alto.vai(), toque = toque.vai(), fio = fio.vai(), tinta = tinta.vai(),
        apagado = apagado.vai(), alerta = alerta.vai(), cor = cor.vai(), sobreCor = sobreCor.vai(),
    )
}

@Composable
fun Estilo(conteudo: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val config by ctx.fone.preferencias.config.collectAsState()
    val escuro = when (config.tema) {
        Tema.Sistema -> isSystemInDarkTheme()
        Tema.Escuro -> true
        Tema.Claro -> false
    }
    val c = remember(config.destaque, escuro) { coresDe(ctx, config.destaque, escuro) }.aosPoucos()
    val material = (if (escuro) darkColorScheme() else lightColorScheme()).copy(
        primary = c.cor, onPrimary = c.sobreCor, background = c.fundo, onBackground = c.tinta, surface = c.fundo, onSurface = c.tinta,
        surfaceContainer = c.alto, surfaceContainerLow = c.alto, surfaceContainerHigh = c.alto, surfaceContainerHighest = c.toque,
        onSurfaceVariant = c.apagado, outline = c.apagado, outlineVariant = c.fio, error = c.alerta,
        secondaryContainer = c.toque, onSecondaryContainer = c.tinta, inverseSurface = c.toque, inverseOnSurface = c.tinta,
    )
    MaterialTheme(colorScheme = material) {
        CompositionLocalProvider(LocalCores provides c, LocalContentColor provides c.tinta, LocalTextStyle provides Letra.texto, content = conteudo)
    }
}
