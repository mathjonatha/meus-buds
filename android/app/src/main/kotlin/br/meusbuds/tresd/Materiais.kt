package br.meusbuds.tresd

import br.meusbuds.config.CorDoFone
import com.google.android.filament.Colors
import com.google.android.filament.MaterialInstance

private class Cores(val corpo: Int, val ponta: Int, val haste: Int, val tela: Int)

private val CORES = mapOf(
    CorDoFone.Preto to Cores(0x24282c, 0x3b4043, 0x86888f, 0x626469),
    CorDoFone.Branco to Cores(0xf2f3f4, 0xebeced, 0xe6e7e9, 0xb9babd),
    CorDoFone.Pessego to Cores(0xffdacb, 0xfacfc0, 0xf8e0d7, 0xb49a8f),
)

fun corReal(escolha: CorDoFone, doFone: Int?) = when {
    escolha != CorDoFone.Auto -> escolha
    doFone == 0x168 -> CorDoFone.Branco
    doFone == 0x169 -> CorDoFone.Pessego
    else -> CorDoFone.Preto
}

internal fun clareza(cor: CorDoFone) = if (cor == CorDoFone.Preto) 1f else 1.7f

fun pinta(materiais: Array<MaterialInstance>, cor: CorDoFone) {
    val c = CORES.getValue(cor)
    for (m in materiais) when (m.name) {
        "Shell" -> m.define(c.corpo, fosco = .42f)
        "CaseShell" -> m.define(c.corpo, fosco = .5f)
        "CaseDark" -> m.define(0x16181a, fosco = .6f, metal = .2f)
        "Trim" -> m.define(c.ponta, fosco = .8f)
        "Blade" -> m.define(c.haste, fosco = .4f, metal = .55f)
        "Dark" -> m.define(c.tela, fosco = .5f, metal = .4f)
        "Led" -> m.define(0x0a0c0c, fosco = .5f)
        "Lid" -> m.define(0x3d464c, fosco = .06f, alfa = .36f)
    }
}

private fun MaterialInstance.define(cor: Int, fosco: Float, metal: Float = 0f, alfa: Float = 1f) {
    val clara = cor and 0xFF > 0xC0
    fun canal(b: Int, ajuste: Float) = (cor shr b and 0xFF) / 255f * if (clara) ajuste else 1f
    setParameter("baseColorFactor", Colors.RgbaType.SRGB, canal(16, .95f), canal(8, .975f), canal(0, 1f), alfa)
    setParameter("roughnessFactor", fosco)
    setParameter("metallicFactor", metal)
}
