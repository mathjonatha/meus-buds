package br.meusbuds.nucleo

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private class DeLista(val v: ShortArray, val bloco: Int) : LeitorDeSom {
    var pos = 0
    var voltas = 0
    var fechou = false
    override fun pedaco() = if (pos >= v.size) null else v.copyOfRange(pos, minOf(v.size, pos + bloco)).also { pos += it.size }
    override fun recomeca() { pos = 0; voltas++ }
    override fun fecha() { fechou = true }
}

private class Reto(val x: Float) : Trecho {
    var fechou = false
    override fun enche(destino: FloatArray, amostras: Int) = destino.fill(x, 0, amostras)
    override fun fecha() { fechou = true }
}

class SonsTeste {
    @Test fun `catalogo perfis e arquivos combinam`() {
        assertTrue(CATALOGO_DE_SONS.size > 70)
        assertEquals("todo perfil pronto usa sons que existem", MISTURAS_PRONTAS, misturasCertas(MISTURAS_PRONTAS))
        val pasta = File("../../web/sons")
        CATALOGO_DE_SONS.values.forEach { s ->
            if (s.bytes == null) assertTrue(s.id, s.id in Ruido.TODOS) else assertEquals(s.id, s.bytes, File(pasta, "${s.id}.m4a").length())
        }
    }

    @Test fun `so som conhecido ate cinco e sem repetir`() {
        assertEquals(listOf("mar", "vento", "trem", "gato", "rio"), sonsCertos(listOf("mar", "../x", "mar", "vento", "trem", "gato", "rio", "sapos")))
        val cheio = SonsDeAmbiente(listOf("mar", "vento", "trem", "gato", "rio"))
        assertEquals(cheio, cheio.troca("sapos"))
        assertEquals(listOf("mar", "trem", "gato", "rio"), cheio.troca("vento").escolhidos)
    }

    @Test fun `perfil torto nao entra`() {
        val l = misturasCertas(
            listOf(Mistura(" Sono ", listOf("mar")), Mistura("Sono", listOf("rio")), Mistura("", listOf("mar")), Mistura("Vazio", listOf("inventado")), Mistura("a".repeat(50), listOf("mar", "x"))),
        )
        assertEquals(listOf(Mistura("Sono", listOf("mar")), Mistura("a".repeat(30), listOf("mar"))), l)
        assertEquals(480 to 100, SonsDeAmbiente(minutos = 9999, volume = 300).certo().let { it.minutos to it.volume })
    }

    @Test fun `o perfil e achado em qualquer ordem`() {
        val s = SonsDeAmbiente(listOf("vento_suave", "mar"))
        assertEquals("Praia ao entardecer", s.perfil?.nome)
        assertNull(SonsDeAmbiente(listOf("mar")).perfil)
    }

    @Test fun `sem tempo nao acaba e com tempo se despede antes`() {
        val c = ContagemDoSom()
        c.marca(0, 5)
        assertNull(c.resta(Long.MAX_VALUE / 2))
        c.marca(30, 1000)
        assertEquals(30 * 60_000L, c.resta(1000))
        assertEquals(29 * 60_000L + 30_000, c.desceEm(1000))
        assertEquals(0L, c.resta(1000 + 31 * 60_000))
    }

    @Test fun `a volta emenda sem salto e igual ao calculo inteiro`() {
        val quadros = 5000
        val n = 700
        val onda = ShortArray(quadros * 2) { (sin(it / 2 * .0371) * 9000).toInt().toShort() }
        val esperado = FloatArray((quadros - n) * 2) { i ->
            val x = onda[i] / 32_768f
            if (i >= n * 2) x else ((i / 2 + .5) / n * PI / 2).let { x * sin(it).toFloat() + onda[(quadros - n) * 2 + i] / 32_768f * cos(it).toFloat() }
        }
        for (bloco in listOf(2, 246, 4096, quadros * 2)) {
            val leitor = DeLista(onda, bloco)
            val laco = Laco(leitor, n)
            val saida = FloatArray(esperado.size)
            for (i in saida.indices step 100) FloatArray(100).also { laco.enche(it, 100) }.copyInto(saida, i)
            assertArrayEquals("primeira volta", FloatArray(n * 2) { onda[it] / 32_768f }, saida.copyOf(n * 2), 1e-6f)
            repeat(2) {
                laco.enche(saida, saida.size)
                assertArrayEquals("bloco $bloco", esperado, saida, 1e-5f)
            }
            assertTrue(leitor.voltas >= 2)
        }
    }

    @Test fun `som curto ou vazio nao trava`() {
        assertThrows(SomVazio::class.java) { Laco(DeLista(ShortArray(0), 10), 50).enche(FloatArray(10), 10) }
        assertThrows(SomVazio::class.java) { Laco(DeLista(ShortArray(60), 10), 50).enche(FloatArray(10), 10) }
    }

    @Test fun `ruidos tem forca certa e nao estouram`() {
        Ruido.TODOS.forEach { id ->
            val v = FloatArray(TAXA_DO_SOM * 4).also { Ruido(id).enche(it, it.size) }
            val forca = sqrt(v.sumOf { (it * it).toDouble() } / v.size)
            assertTrue("$id $forca", forca in .02..0.12 && v.all { abs(it) < 1 })
        }
    }

    @Test fun `entra e sai aos poucos e troca sem buraco`() {
        val abertos = mutableMapOf<String, Reto>()
        val m = MesaDeSons({ id -> Reto(.5f).also { abertos[id] = it } })
        val d = FloatArray(TAXA_DO_SOM * 2)
        assertFalse(m.mistura(d, listOf("a"), 1f, null))
        assertTrue(abs(d[0]) < .001f && d.last() > .1f)
        repeat(3) { m.mistura(d, listOf("a"), 1f, null) }
        m.mistura(d, listOf("b"), 1f, null)
        assertTrue("um sobe enquanto o outro desce", d.all { it > .3f })
        repeat(2) { m.mistura(d, listOf("b"), 1f, null) }
        assertTrue(abertos.getValue("a").fechou && !abertos.getValue("b").fechou)
        assertFalse(m.mistura(d, listOf("b"), 1f, 2000))
        assertTrue(m.mistura(d, listOf("b"), 1f, 1900))
        assertEquals(0f, d.last())
        m.mistura(d, listOf("b"), 1f, null)
        assertTrue("mudar o tempo na despedida volta a tocar", d.last() > .3f)
    }

    @Test fun `som que falha sai e os outros continuam`() {
        val falhas = mutableListOf<String>()
        val m = MesaDeSons({ id -> when (id) { "ruim" -> null; "quebra" -> Laco(DeLista(ShortArray(0), 1)); else -> Reto(.5f) } }, { falhas += it })
        val d = FloatArray(TAXA_DO_SOM * 2)
        repeat(4) { m.mistura(d, listOf("ruim", "quebra", "bom"), 1f, null) }
        assertEquals("avisa uma vez só", listOf("ruim", "quebra"), falhas)
        assertTrue(d.last() > .45f)
        m.mistura(d, listOf("bom"), 1f, null)
        m.mistura(d, listOf("ruim", "bom"), 1f, null)
        assertEquals("tenta de novo se for escolhido de novo", 3, falhas.size)
    }

    @Test fun `volume no meio e o original`() = assertEquals(listOf(1f, 0f, 4f), listOf(50, 0, 255).map(::ganhoDoSom))
}
