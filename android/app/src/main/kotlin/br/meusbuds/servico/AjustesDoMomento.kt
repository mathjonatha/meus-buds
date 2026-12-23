package br.meusbuds.servico

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import br.meusbuds.fone.Fone
import br.meusbuds.fone.Situacao
import br.meusbuds.nucleo.Campo
import br.meusbuds.nucleo.Campos
import br.meusbuds.nucleo.Daqui
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class AjustesDoMomento(ctx: Context, private val fone: Fone) {
    private class Troca<T>(val campo: Campo<T>, var antes: T, val posto: T)

    private val audio = ctx.getSystemService(AudioManager::class.java)
    private val daqui = Daqui()
    private var trocas = emptyList<Troca<*>>()
    private val config get() = fone.preferencias.config.value

    private val emChamada = callbackFlow {
        val aviso = AudioManager.OnModeChangedListener { trySend(it) }
        audio.addOnModeChangedListener(Dispatchers.Default.asExecutor(), aviso)
        trySend(audio.mode)
        awaitClose { audio.removeOnModeChangedListener(aviso) }
    }.map { it == AudioManager.MODE_IN_CALL || it == AudioManager.MODE_IN_COMMUNICATION }.distinctUntilChanged()

    fun observa(escopo: CoroutineScope) {
        escopo.launch {
            fone.estado.collectLatest { e ->
                if (!e.sincronizado) return@collectLatest daqui.desligou()
                if (daqui.passo(e, agora())) return@collectLatest chegou()
                delay(Daqui.FIRMEZA + 100)
                if (daqui.passo(e, agora())) chegou()
            }
        }
        escopo.launch {
            fone.preferencias.config.map { Triple(it.daquiLigado, it.daquiModo, it.daquiEq) }.distinctUntilChanged().drop(1).collect {
                val e = fone.estado.value
                if (e.sincronizado && e.multiponto?.aqui != false && e.noOuvido > 0) aplicaDaqui()
            }
        }
        escopo.launch {
            val ligada = fone.preferencias.config.map { if (it.reuniao) it.reuniaoModo else null }
            combine(emChamada, fone.situacao, ligada) { fala, s, modo -> modo.takeIf { fala && s == Situacao.Conectado } }
                .distinctUntilChanged().collectLatest { modo ->
                    delay(if (modo == null) SOLTOU else FIRMEZA)
                    devolve()
                    if (modo != null) entra(modo)
                }
        }
    }

    private fun chegou() {
        if (!config.daquiLigado) return
        fone.diario.escreve("o som chegou: usando os ajustes deste aparelho")
        aplicaDaqui()
    }

    private fun aplicaDaqui() {
        if (!config.daquiLigado) return
        config.daquiModo?.takeIf { fone.estado.value.aceitaModo(it) }?.let { usa(Campos.modo, it) }
        config.daquiEq?.let { usa(Campos.eq, it) }
    }

    private fun <T> usa(campo: Campo<T>, valor: T) {
        @Suppress("UNCHECKED_CAST")
        val segura = trocas.firstOrNull { it.campo === campo } as Troca<T>?
        if (segura != null) segura.antes = valor else if (campo.le(fone.estado.value.ajustes) != valor) fone.ajusta(campo, valor)
    }

    private fun entra(modo: Int) {
        fone.diario.escreve("chamada: usando o perfil de reunião")
        trocas = listOfNotNull(poe(Campos.modo, modo), poe(Campos.propriaVoz, true))
    }

    private fun <T> poe(campo: Campo<T>, valor: T): Troca<T>? {
        val antes = campo.le(fone.estado.value.ajustes)
        if (antes == valor) return null
        fone.ajusta(campo, valor)
        return Troca(campo, antes, valor)
    }

    private fun devolve() {
        val lista = trocas
        trocas = emptyList()
        if (fone.situacao.value == Situacao.Conectado) lista.forEach { devolve(it) }
    }

    private fun <T> devolve(t: Troca<T>) {
        if (t.campo.le(fone.estado.value.ajustes) == t.posto) fone.ajusta(t.campo, t.antes)
    }

    private fun agora() = SystemClock.elapsedRealtime()

    private companion object {
        const val FIRMEZA = 1_500L
        const val SOLTOU = 3_000L
    }
}
