package br.meusbuds.nucleo

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComandoTeste {
    @Test
    fun bytesDosComandos() {
        fun confere(c: Comando, vararg b: Int) = assertArrayEquals(b, c.corpo)
        val a = Ajustes(ambLigado = true, ambE = 4, ambFeixe = 3, ambVoz = true, ambReducao = 14, toqueUm = true, toqueTres = true,
            toqueSegurar = true, toqueSegurarChamada = true, toqueDeslizar = true)
        confere(Comando.Ambiente(a), 0x82, 1, 4, 0, 3, 1, 14)
        confere(Comando.Toques(a), 0x90, 1, 1, 0, 1, 1, 0, 1, 1, 1, 1)
        confere(Comando.EqBandas(listOf(-10, 0, 10, 0, 0, 0, 0, 0, -1)), 0x89, 9, 0xF6, 0, 10, 0, 0, 0, 0, 0, 0xFF)
        confere(Comando.ConexaoContinua(true), 0xAF, 0)
        confere(Comando.VolumeAdaptativo(true), 0xD9, 1)
    }

    @Test
    fun nenhumComandoPerigoso() {
        val proibidos = (0x0F..0x15) + (0x2D..0x3D) + listOf(0x52, 0x53, 0x56) + (0xB0..0xBF)
        val a = estado().ajustes.copy(eqBandas = List(9) { 0 })
        val dosCampos = Campos.todos.flatMap { it.comandos(a) }
        val soltos = Consulta.entries.map(Comando::Pergunta) + listOf(
            Comando.LerEq, Comando.SensorLiga, Comando.SensorMantem, Comando.SensorDesliga, Comando.BuscaInicia, Comando.BuscaPara,
            Comando.Mudo(true, false), Comando.Encaixe(true), Comando.Autoteste, Comando.Identifica, Comando.Pareamento,
            Comando.RestauraFabrica(Confirmacao.digitada("restaurar")!!),
        )
        assertTrue(dosCampos.size >= Campos.todos.size)
        (dosCampos + soltos).forEach { assertFalse("%02X".format(it.id), it.id in proibidos) }
        assertNull(Confirmacao.digitada("sim"))
    }

    private fun <T> Campo<T>.comandos(a: Ajustes) = muda(a, le(a))?.second ?: error("$nome recusou o próprio valor")

    @Test
    fun valoresInvalidosSaoRecusados() {
        val a = estado().ajustes
        assertNull(Campos.modo.muda(a, 4))
        assertNull(Campos.nivelAnc.muda(a, -1))
        assertNull(Campos.eq.muda(a, 6))
        assertNull(Campos.cicloE.muda(a, 8))
        assertNull(Campos.eqBandas.muda(a, listOf(0, 0, 0)))
        assertNull(Campos.eqBandas.muda(a, List(9) { 99 }))
        assertNull(Campos.acaoE.muda(a, 6))
    }

    @Test
    fun desfazerTudoEnviaSoOQueMudou() {
        val base = estado().ajustes.copy(eqBandas = List(9) { 1 })
        val outro = base.copy(sirene = !base.sirene, eqBandas = List(9) { 3 }, eqAdaptativo = !base.eqAdaptativo, bixbyIdioma = 2)
        assertTrue(base.copy(modo = 3).chegouA(base.copy(modo = 1)))
        assertFalse(base.comSemConfirmacao(outro).chegouA(outro))
        assertTrue(base.comSemConfirmacao(outro).copy(sirene = outro.sirene).chegouA(outro))
        assertTrue(Campos.caminho(base, base).isEmpty())
        val mudado = base.copy(modo = 1, sirene = !base.sirene, eqBandas = List(9) { 5 }, eq = 7, toqueUm = !base.toqueUm)
        val c = Campos.caminho(mudado, base)
        assertEquals(listOf(0xDE, 0x90, 0x78, 0x89, 0x86), c.map { it.id })
        assertArrayEquals(intArrayOf(0x86, base.eq), c.last().corpo)
    }
}
