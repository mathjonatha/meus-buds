package br.meusbuds.nucleo

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

const val TAXA_DO_SOM = 48_000
const val EMENDA = TAXA_DO_SOM * 5 / 2
private const val ENTRADA = 1f / (TAXA_DO_SOM * 2)
private const val TETO = .98f

interface Trecho {
    fun enche(destino: FloatArray, amostras: Int)
    fun fecha() = Unit
}

interface LeitorDeSom {
    fun pedaco(): ShortArray?
    fun recomeca()
    fun fecha() = Unit
}

class SomVazio : Exception()

class Laco(private val leitor: LeitorDeSom, private val emenda: Int = EMENDA) : Trecho {
    private var fila = ShortArray(0)
    private var inicio = 0
    private var fim = 0
    private var cauda = ShortArray(0)
    private var feitas = 0
    private var saiuNestaVolta = false
    private val tem get() = fim - inicio
    private val guarda = emenda * 2

    override fun enche(destino: FloatArray, amostras: Int) {
        var pos = 0
        while (pos < amostras) {
            if (tem <= guarda && !puxa()) {
                vira()
                continue
            }
            val n = min(tem - guarda, amostras - pos)
            if (n <= 0) continue
            repeat(n) { destino[pos + it] = proxima() }
            pos += n
            saiuNestaVolta = true
        }
    }

    private fun proxima(): Float {
        val x = fila[inicio++] / 32_768f
        if (feitas >= cauda.size) return x
        val quadros = cauda.size / 2
        val k = ((feitas / 2 + .5) / quadros * PI / 2)
        val y = x * sin(k).toFloat() + cauda[feitas] / 32_768f * cos(k).toFloat()
        feitas++
        return y
    }

    private fun puxa(): Boolean {
        val novo = leitor.pedaco() ?: return false
        if (fim + novo.size > fila.size) {
            val resto = tem
            val destino = if (resto + novo.size > fila.size) ShortArray((resto + novo.size) * 2) else fila
            fila.copyInto(destino, 0, inicio, fim)
            fila = destino
            inicio = 0
            fim = resto
        }
        novo.copyInto(fila, fim)
        fim += novo.size
        return true
    }

    private fun vira() {
        if (!saiuNestaVolta) throw SomVazio()
        cauda = fila.copyOfRange(inicio, fim)
        feitas = 0
        inicio = 0
        fim = 0
        saiuNestaVolta = false
        leitor.recomeca()
    }

    override fun fecha() = leitor.fecha()
}

private class Acaso(private var x: Int) {
    fun passo(): Float {
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        return x.toUInt().toFloat() / UInt.MAX_VALUE.toFloat() * 2 - 1
    }
}

private class Cor(private val id: String, semente: Int) {
    private val acaso = Acaso(semente)
    private val b = FloatArray(6)
    private var medio = 0f
    private var grave = 0f

    fun passo(): Float {
        val x = acaso.passo()
        return when (id) {
            "branco" -> x
            "rosa" -> {
                b[0] = .99886f * b[0] + x * .0555179f
                b[1] = .99332f * b[1] + x * .0750759f
                b[2] = .96900f * b[2] + x * .1538520f
                b[3] = .86650f * b[3] + x * .3104856f
                b[4] = .55000f * b[4] + x * .5329522f
                b[5] = -.7616f * b[5] - x * .0168980f
                b.sum() + x * .5362f
            }
            "marrom" -> {
                medio = .998f * medio + .02f * x
                medio
            }
            else -> {
                medio = .985f * medio + .02f * x
                grave = .9985f * grave + .004f * x
                medio + grave * 2 + x * .012f
            }
        }
    }
}

class Ruido(id: String) : Trecho {
    private val esquerda = Cor(id, SEMENTE_E)
    private val direita = Cor(id, SEMENTE_D)
    private val ganho = when (id) { "branco" -> .035f; "rosa" -> .055f; else -> .08f } / forca(Cor(id, SEMENTE_E))

    override fun enche(destino: FloatArray, amostras: Int) {
        for (i in 0 until amostras step 2) {
            val a = esquerda.passo() * ganho
            destino[i] = a
            destino[i + 1] = a * .35f + direita.passo() * ganho * .94f
        }
    }

    companion object {
        private const val SEMENTE_E = -0x61c88647
        private const val SEMENTE_D = 0x7F4A7C15
        private const val MEDIDA = TAXA_DO_SOM * 5
        val TODOS = setOf("branco", "rosa", "marrom", "cabine")

        private fun forca(c: Cor): Float {
            var soma = 0.0
            repeat(MEDIDA) { c.passo().let { soma += it * it } }
            return sqrt(soma / MEDIDA).toFloat()
        }
    }
}

fun ganhoDoSom(volume: Int) = (volume.coerceIn(0, 100) / 100f).let { it * it * 4 }

class MesaDeSons(private val abre: (String) -> Trecho?, private val falhou: (String) -> Unit = {}) {
    private class Camada(val id: String, val trecho: Trecho) {
        var ganho = 0f
        var quebrou = false
    }

    private val camadas = mutableListOf<Camada>()
    private val recusados = mutableSetOf<String>()
    private var parte = FloatArray(0)
    private var volume = 0f
    private var geral = 1f
    val vazia get() = camadas.isEmpty()

    fun mistura(destino: FloatArray, sons: List<String>, alvoDoVolume: Float, desceEmMs: Long?): Boolean {
        recusados.retainAll(sons.toSet())
        sons.filter { id -> id !in recusados && camadas.none { it.id == id } }.forEach { id -> abre(id)?.let { camadas += Camada(id, it) } ?: recusa(id) }
        if (parte.size < destino.size) parte = FloatArray(destino.size)
        destino.fill(0f)
        val cada = 1 / sqrt(camadas.count { it.id in sons }.coerceAtLeast(1).toFloat())
        camadas.forEach { soma(it, destino, if (it.id in sons) cada else 0f) }
        camadas.filter { it.quebrou || it.ganho <= 0 && it.id !in sons }.forEach {
            it.trecho.fecha()
            camadas -= it
        }
        val passo = desceEmMs?.let { 1000f / (it.coerceAtLeast(1) * TAXA_DO_SOM) }
        for (i in destino.indices step 2) {
            volume += (alvoDoVolume - volume).coerceIn(-ENTRADA * 4, ENTRADA * 4)
            geral = if (passo == null) 1f else (geral - passo).coerceAtLeast(0f)
            for (c in 0..1) destino[i + c] = (destino[i + c] * volume * geral).coerceIn(-TETO, TETO)
        }
        return passo != null && geral <= 0
    }

    private fun recusa(id: String) {
        recusados += id
        falhou(id)
    }

    private fun soma(c: Camada, destino: FloatArray, alvo: Float) {
        if (runCatching { c.trecho.enche(parte, destino.size) }.isFailure) {
            c.quebrou = true
            return recusa(c.id)
        }
        for (i in destino.indices step 2) {
            c.ganho += (alvo - c.ganho).coerceIn(-ENTRADA, ENTRADA)
            destino[i] += parte[i] * c.ganho
            destino[i + 1] += parte[i + 1] * c.ganho
        }
    }

    fun fecha() {
        camadas.forEach { it.trecho.fecha() }
        camadas.clear()
    }
}
