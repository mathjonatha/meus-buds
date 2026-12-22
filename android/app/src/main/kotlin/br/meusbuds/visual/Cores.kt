package br.meusbuds.visual

import android.content.Context
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import br.meusbuds.config.Destaque

@Immutable
data class Cores(
    val escuro: Boolean,
    val fundo: Color,
    val alto: Color,
    val toque: Color,
    val fio: Color,
    val tinta: Color,
    val apagado: Color,
    val alerta: Color,
    val cor: Color,
    val sobreCor: Color,
) {
    val aco = Brush.horizontalGradient(0f to Color(0xFF6F7578), .45f to Color(0xFFC3C8CA), 1f to Color(0xFF8A9093))
}

private val ESCURO = Cores(
    true, Color(0xFF141617), Color(0xFF1F2224), Color(0xFF2B2F31), Color(0xFF2C3032),
    Color(0xFFF1F3F3), Color(0xFF9BA3A6), Color(0xFFFF8A75), Color(0xFFF4AD88), Color(0xFF2A1408),
)
private val CLARO = Cores(
    false, Color(0xFFEEF0F0), Color(0xFFFFFFFF), Color(0xFFDFE3E4), Color(0xFFD3D8D9),
    Color(0xFF16191A), Color(0xFF596063), Color(0xFFB3261E), Color(0xFFB4552A), Color.White,
)

private fun tons(d: Destaque) = when (d) {
    Destaque.Gelo -> Triple(Color(0xFFA5DBEE), Color(0xFF06222C), Color(0xFF1F6F8B))
    Destaque.Rosa -> Triple(Color(0xFFF7A8C2), Color(0xFF330D1B), Color(0xFFAB3A62))
    Destaque.Aco -> Triple(Color(0xFFE4E8E9), Color(0xFF16191A), Color(0xFF2B3032))
    else -> Triple(ESCURO.cor, ESCURO.sobreCor, CLARO.cor)
}

fun coresDe(ctx: Context, d: Destaque, escuro: Boolean): Cores {
    val base = if (escuro) ESCURO else CLARO
    if (d == Destaque.Sistema) {
        val s = if (escuro) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
        return base.copy(cor = s.primary, sobreCor = s.onPrimary)
    }
    val (noEscuro, sobre, noClaro) = tons(d)
    return if (escuro) base.copy(cor = noEscuro, sobreCor = sobre) else base.copy(cor = noClaro)
}

val LocalCores = staticCompositionLocalOf { ESCURO }
