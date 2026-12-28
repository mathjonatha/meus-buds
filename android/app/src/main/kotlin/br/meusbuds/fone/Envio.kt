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
    private val escreve: suspend (Comando) -> Boolean,
    private val aceito: (Campo<*>, certeza: Boolean) -> Unit,
    private val falhou: (Campo<*>, antes: Ajustes) -> Unit,
) {
    private class Espera(val campo: Campo<*>, var comando: Comando, val antes: Ajustes) {
        var saiu = false
        var prazo: Job? = null
    }

    private val fila = ArrayDeque<Comando>()
    private val esperas = mutableListOf<Espera>()
    private var trabalho: Job? = null

    fun poe(c: Comando) {
        val vaiEmDupla = c is Comando.Eq || c is Comando.EqBandas
        if (!vaiEmDupla && c.resposta != Resposta.Nenhuma) {
            fila.removeAll { it.id == c.id }
            esperas.filter { it.prazo == null && it.comando.id == c.id }.forEach { it.comando = c }
        }
        fila += c
        if (c.resposta == Resposta.Silencio) fila += c
        if (trabalho?.isActive != true) trabalho = escopo.launch { esvazia() }
    }

    private suspend fun esvazia() {
        while (true) {
            val c = fila.removeFirstOrNull() ?: return
            enviou(c, escreve(c))
            delay(PASSO)
        }
    }

    private fun enviou(c: Comando, foi: Boolean) {
        val minhas = esperas.filter { it.comando === c }
        if (foi) minhas.forEach { it.saiu = true }
        if (fila.none { it === c }) minhas.forEach(::contaOPrazo)
    }

    private fun contaOPrazo(e: Espera) {
        if (!e.saiu) {
            esquece(e)
            return falhou(e.campo, e.antes)
        }
        val quieto = e.comando.resposta == Resposta.Silencio
        e.prazo = escopo.launch {
            delay(if (quieto) SILENCIO else RESPOSTA)
            esperas -= e
            if (quieto) aceito(e.campo, false) else falhou(e.campo, e.antes)
        }
    }

    fun ajuste(campo: Campo<*>, antes: Ajustes, comandos: List<Comando>) {
        val ultimo = comandos.lastOrNull() ?: return
        val anterior = esperas.firstOrNull { it.campo === campo }?.also { esquece(it) }
        comandos.forEach(::poe)
        esperas += Espera(campo, ultimo, anterior?.antes ?: antes)
    }

    fun confirmou(id: Int) {
        val prontas = esperas.filter { e -> e.comando.id == id && fila.none { it === e.comando } }
        val primeira = prontas.firstOrNull() ?: return
        prontas.filter { it.comando === primeira.comando }.forEach {
            esquece(it)
            aceito(it.campo, true)
        }
    }

    private fun esquece(e: Espera) {
        e.prazo?.cancel()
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
