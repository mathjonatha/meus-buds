package br.meusbuds.visual

import android.content.res.Resources
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Largura {
    Estreita, Media, Dupla;

    val menuDoLado get() = this == Dupla

    companion object {
        fun de(tela: Dp) = when {
            tela < 600.dp -> Estreita
            tela < 900.dp -> Media
            else -> Dupla
        }
    }
}

val LocalLargura = staticCompositionLocalOf { Largura.Estreita }

val E_TABLET = Resources.getSystem().configuration.smallestScreenWidthDp >= 600
val APARELHO get() = if (E_TABLET) tr("tablet") else tr("celular")
