package br.meusbuds.fone

import br.meusbuds.nucleo.Ajustes
import br.meusbuds.nucleo.Campo
import br.meusbuds.nucleo.Comando
import br.meusbuds.nucleo.Resposta
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class Envio(
    private val escopo: CoroutineScope,
    private val escreve: suspend (Comando) -> Unit,
    private val aceito: (Campo<*>, certeza: Boolean) -> Unit,
    private val falhou: (Campo<*>, antes: Ajustes) -> Unit,
) {
    private class Espera(val campo: Campo<*>, val id: Int, val antes: Ajustes, val prazo: Job)

    private val fila = ArrayDeque<Comando>()
    private val esperas = mutableListOf<Espera>()
    private var trabalho: Job? = null

    fun poe(c: Comando) {
        val vaiEmDupla = c is Comando.Eq || c is Comando.EqBandas
        if (!vaiEmDupla && c.resposta != Resposta.Nenhuma) fila.removeAll { it.id == c.id }
        fila += c
        if (c.resposta == Resposta.Silencio) fila += c
        if (trabalho?.isActive != true) trabalho = escopo.launch { esvazia() }
    }

    private suspend fun esvazia() {
        while (true) {
            escreve(fila.removeFirstOrNull() ?: return)
            delay(PASSO)
        }
    }

    fun ajuste(campo: Campo<*>, antes: Ajustes, comandos: List<Comando>) {
        val ultimo = comandos.lastOrNull() ?: return
        val anterior = esperas.firstOrNull { it.campo === campo }?.also { esquece(it) }
        comandos.forEach(::poe)
        val quieto = ultimo.resposta == Resposta.Silencio
        val prazo = escopo.launch {
            delay(if (quieto) SILENCIO else RESPOSTA)
            val eu = esperas.first { it.campo === campo }
            esperas -= eu
            if (quieto) aceito(campo, false) else falhou(campo, eu.antes)
        }
        esperas += Espera(campo, ultimo.id, anterior?.antes ?: antes, prazo)
    }

    fun confirmou(id: Int) {
        val e = esperas.firstOrNull { it.id == id } ?: return
        esquece(e)
        aceito(e.campo, true)
    }

    private fun esquece(e: Espera) {
        e.prazo.cancel()
        esperas -= e
    }

    fun limpa() {
        fila.clear()
        esperas.toList().forEach(::esquece)
    }

    private companion object {
        const val PASSO = 60L
        const val SILENCIO = 500L
        const val RESPOSTA = 3000L
    }
}
