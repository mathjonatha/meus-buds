package br.meusbuds

import br.meusbuds.telas.Aba
import br.meusbuds.telas.Local
import br.meusbuds.telas.Pagina
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrganizacaoTeste {
    private val listadas = Aba.entries.flatMap { it.paginas.toList() }

    @Test
    fun toda_pagina_aparece_uma_vez_so() {
        val soltas = Pagina.entries.filter { it.dentroDe == null }
        assertEquals(soltas.toSet(), listadas.toSet())
        assertEquals(soltas.size, listadas.size)
    }

    @Test
    fun nenhuma_aba_passa_de_sete_paginas_e_som_de_oito() {
        Aba.entries.filter { it != Aba.Inicio }.forEach { assertTrue(it.name, it.paginas.size in 1..(if (it == Aba.Som) 8 else 7)) }
    }

    @Test
    fun nomes_nao_se_repetem() {
        assertEquals(Pagina.entries.size, Pagina.entries.map { it.frase }.toSet().size)
    }

    @Test
    fun voltar_passa_pela_lista_e_depois_pelo_inicio() {
        val pagina = Local(Aba.Som, Pagina.Equalizador)
        assertEquals(Local(Aba.Som), pagina.volta())
        assertEquals(Local(), pagina.volta().volta())
        assertEquals(Local(), Local(Aba.Inicio, Pagina.Troca).volta())
        assertEquals(Local(Aba.Ajustes, Pagina.Avisos), Local(Aba.Ajustes, Pagina.Widgets).volta())
    }

    @Test
    fun o_lugar_guardado_volta_igual_e_o_desconhecido_vira_inicio() {
        Pagina.entries.forEach { p -> Local(Aba.de(p), p).let { assertEquals(it, Local.de(it.texto)) } }
        Aba.entries.forEach { assertEquals(Local(it), Local.de(Local(it).texto)) }
        assertEquals(Local(), Local.de("Aparelhos/Nada"))
        assertEquals(Local(), Local.de(null))
    }

    @Test
    fun a_tela_entra_pelo_lado_certo() {
        val lista = Local(Aba.Som)
        val pagina = Local(Aba.Som, Pagina.Ruido)
        assertTrue(pagina.vemDepoisDe(lista))
        assertFalse(lista.vemDepoisDe(pagina))
        assertTrue(Local(Aba.Ajustes, Pagina.Widgets).vemDepoisDe(Local(Aba.Ajustes, Pagina.Avisos)))
        assertFalse(Local(Aba.Ajustes, Pagina.Avisos).vemDepoisDe(Local(Aba.Ajustes, Pagina.Widgets)))
        assertTrue(Local(Aba.Ajustes).vemDepoisDe(lista))
        assertFalse(Local().vemDepoisDe(pagina))
    }
}
