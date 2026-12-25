package br.meusbuds.tresd

import com.google.android.filament.Engine
import com.google.android.filament.IndirectLight
import com.google.android.filament.Texture
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sqrt

object Estudio {
    private const val LADO = 64
    private const val NIVEIS = 6

    private class Caixa(x: Float, y: Float, z: Float, val abertura: Float, val brilho: Float) {
        private val n = sqrt(x * x + y * y + z * z)
        val x = x / n
        val y = y / n
        val z = z / n
    }

    private val caixas = listOf(
        Caixa(0f, 1f, .15f, .86f, 6f),
        Caixa(-1f, .35f, .5f, .90f, 5f),
        Caixa(1f, .25f, .35f, .93f, 4f),
        Caixa(.2f, .1f, 1f, .97f, 2.2f),
        Caixa(-.4f, .2f, -1f, .92f, 3f),
    )

    private fun suave(a: Float, b: Float, v: Float): Float {
        val k = ((v - a) / (b - a)).coerceIn(0f, 1f)
        return k * k * (3 - 2 * k)
    }

    private fun luz(x: Float, y: Float, z: Float, fosco: Float): Float {
        val parede = .16f + .30f * (y * .5f + .5f)
        val borda = .02f + fosco * .55f
        return parede + caixas.sumOf { c ->
            val d = x * c.x + y * c.y + z * c.z
            (c.brilho * (1 - fosco * .72f) * suave(c.abertura - borda, c.abertura + borda * .4f, d)).toDouble()
        }.toFloat()
    }

    private val niveis by lazy { List(NIVEIS, ::pinta) }

    fun adianta() {
        niveis
    }

    private fun pinta(n: Int): ByteBuffer {
        val lado = LADO shr n
        val b = ByteBuffer.allocateDirect(lado * lado * 6 * 3 * 4).order(ByteOrder.nativeOrder())
        for (face in 0 until 6) for (j in 0 until lado) for (i in 0 until lado) {
            val u = 2f * (i + .5f) / lado - 1
            val v = 1 - 2f * (j + .5f) / lado
            val (x, y, z) = when (face) {
                0 -> Triple(1f, v, -u)
                1 -> Triple(-1f, v, u)
                2 -> Triple(u, 1f, -v)
                3 -> Triple(u, -1f, v)
                4 -> Triple(u, v, 1f)
                else -> Triple(-u, v, -1f)
            }
            val k = 1 / sqrt(x * x + y * y + z * z)
            val c = max(0f, luz(x * k, y * k, z * k, n / (NIVEIS - 1f)))
            b.putFloat(c).putFloat(c).putFloat(c * 1.02f)
        }
        b.flip()
        return b
    }

    fun monta(engine: Engine, forca: Float): Pair<IndirectLight, Texture> {
        val t = Texture.Builder().width(LADO).height(LADO).levels(NIVEIS).sampler(Texture.Sampler.SAMPLER_CUBEMAP)
            .format(Texture.InternalFormat.R11F_G11F_B10F).build(engine)
        niveis.forEachIndexed { n, b ->
            val lado = LADO shr n
            val copia = b.duplicate().order(ByteOrder.nativeOrder())
            t.setImage(engine, n, 0, 0, 0, lado, lado, 6, Texture.PixelBufferDescriptor(copia, Texture.Format.RGB, Texture.Type.FLOAT))
        }
        val e = (1.05 / PI).toFloat() * 2.2f
        val sobe = e * .32f
        val difusa = floatArrayOf(e, e, e, sobe, sobe, sobe, 0f, 0f, 0f, 0f, 0f, 0f)
        val luz = IndirectLight.Builder().reflections(t).irradiance(2, difusa).intensity(forca).build(engine)
        return luz to t
    }
}
