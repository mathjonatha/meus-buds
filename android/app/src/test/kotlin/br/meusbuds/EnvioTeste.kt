package br.meusbuds

import br.meusbuds.fone.Envio
import br.meusbuds.nucleo.Ajustes
import br.meusbuds.nucleo.Campo
import br.meusbuds.nucleo.Campos
import br.meusbuds.nucleo.Comando
import br.meusbuds.nucleo.Consulta
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EnvioTeste {
    private val saiu = mutableListOf<Int>()
    private val avisos = mutableListOf<String>()
    private var conectado = true

    private fun envio(escopo: CoroutineScope, aoEscrever: (Comando) -> Unit = {}) = Envio(
        escopo,
        escreve = { c -> saiu += c.id; aoEscrever(c); conectado },
        aceito = { campo, certeza -> avisos += "${campo.nome} $certeza ${saiu.size}" },
        falhou = { campo, _ -> avisos += "${campo.nome} falhou" },
    )

    private fun <T> Envio.pede(campo: Campo<T>, valor: T) = ajuste(campo, Ajustes(), campo.muda(Ajustes(), valor)!!.second)

    @Test fun `o prazo do ajuste sem confirmacao so corre depois de ele sair`() = runBlocking {
        val e = envio(this)
        repeat(2) { Consulta.entries.forEach { c -> e.poe(Comando.Pergunta(c)) } }
        e.pede(Campos.eqAdaptativo, true)
        delay(700)
        assertTrue("ainda na fila: $avisos", avisos.isEmpty())
        delay(1_200)
        assertEquals(listOf("eqAdaptativo false 16"), avisos)
        assertEquals(listOf(0xDA, 0xDA), saiu.takeLast(2))
    }

    @Test fun `sem conseguir escrever nunca diz que foi enviado`() = runBlocking {
        conectado = false
        val e = envio(this)
        e.pede(Campos.acaoE, 3)
        e.pede(Campos.sirene, true)
        delay(900)
        assertEquals(listOf("acaoE falhou", "sirene falhou"), avisos)
    }

    @Test fun `a confirmacao que chega durante a escrita vale`() = runBlocking {
        lateinit var e: Envio
        e = envio(this) { e.confirmou(it.id) }
        e.pede(Campos.sirene, true)
        delay(200)
        assertEquals(listOf("sirene true 1"), avisos)
    }

    @Test fun `dois ajustes que viram um comando so sao confirmados juntos`() = runBlocking {
        val e = envio(this)
        e.pede(Campos.toqueUm, true)
        e.pede(Campos.toqueDois, true)
        delay(100)
        e.confirmou(0x90)
        assertEquals(listOf(0x90), saiu)
        assertEquals(listOf("toqueUm true 1", "toqueDois true 1"), avisos)
    }

    @Test fun `limpar a fila nao deixa resposta para tras`() = runBlocking {
        val e = envio(this)
        e.pede(Campos.eqAdaptativo, true)
        delay(200)
        e.limpa()
        delay(600)
        assertTrue(avisos.isEmpty())
    }
}
