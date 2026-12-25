package br.meusbuds.servico

import android.content.Context
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.SystemClock
import android.view.KeyEvent
import br.meusbuds.fone.Fone
import br.meusbuds.fone.Situacao
import br.meusbuds.som.ServicoDoAmbiente
import br.meusbuds.som.Tocador
import br.meusbuds.fone.tecla
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ReageAMusica(private val ctx: Context, private val fone: Fone) {
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private var agora = false
    private var ouvindo = false
    private var pediuEm = -10_000L
    private var outroEntrouEm = -OUTRO_CHEGANDO

    private val tocando = callbackFlow {
        val aviso = object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(l: List<AudioPlaybackConfiguration>) {
                trySend(l.temMusica())
            }
        }
        audio.registerAudioPlaybackCallback(aviso, null)
        trySend(audio.activePlaybackConfigurations.temMusica())
        awaitClose { audio.unregisterAudioPlaybackCallback(aviso) }
    }.distinctUntilChanged()

    private fun List<AudioPlaybackConfiguration>.temMusica() = count(ChamaAoTocar::ehMusica) > Tocador.naSaida.get()

    fun observa(escopo: CoroutineScope) {
        escopo.launch {
            ServicoDoAmbiente.situacao.map { it.ligado && !it.esperando }.distinctUntilChanged().collectLatest { if (it) comecouOAmbiente() }
        }
        escopo.launch {
            tocando.collectLatest { toca ->
                agora = toca
                if (toca && !ouvindo) {
                    delay(200)
                    ouvindo = true
                    comecou()
                } else if (!toca) {
                    delay(2000)
                    ouvindo = false
                    ChamaAoTocar.parou()
                }
            }
        }
        escopo.launch {
            fone.situacao.drop(1).collect { if (agora && (it == Situacao.Conectado || it == Situacao.Desconectado)) ChamaAoTocar.gasta() }
        }
        escopo.launch {
            fone.estado.map { it.multiponto?.doisAparelhos == true }.distinctUntilChanged().drop(1).collect {
                if (it) outroEntrouEm = SystemClock.elapsedRealtime()
            }
        }
        escopo.launch {
            fone.estado.map { it.multiponto?.aqui }.distinctUntilChanged().drop(1).collectLatest { aqui ->
                if (aqui == false && ouvindo) perdeu()
                if (aqui == true) retoma()
            }
        }
    }

    private suspend fun comecou() {
        if (!fone.preferencias.config.value.trocaAutomatica) return
        val m = fone.estado.value.multiponto
        if (m == null && fone.situacao.value == Situacao.Desconectado) return Unit.also { ChamaAoTocar.tenta(ctx) }
        if (m == null || m.aqui || m.emChamada) return
        fone.diario.escreve("play aqui: pedindo o áudio")
        pediuEm = SystemClock.elapsedRealtime()
        fone.trazAudio()
    }

    private suspend fun comecouOAmbiente() {
        if (!fone.preferencias.config.value.trocaAutomatica) return
        val m = fone.estado.value.multiponto
        if (m == null && fone.situacao.value == Situacao.Desconectado) {
            delay(AMBIENTE_ABRE)
            ChamaAoTocar.tenta(ctx)
        } else if (m != null && !m.aqui && !m.emChamada) {
            fone.diario.escreve("som de ambiente aqui: pedindo o áudio")
            fone.trazAudio()
        }
    }

    private suspend fun retoma() {
        if (SystemClock.elapsedRealtime() - pediuEm > 5000) return
        val pedido = pediuEm
        pediuEm = -10_000
        repeat(5) {
            delay(500)
            if (PausaDaMusica.pausouEm >= pedido) return
            if (!agora) {
                fone.diario.escreve("o fone pausou a música na troca: retomando")
                return ctx.tecla(KeyEvent.KEYCODE_MEDIA_PLAY)
            }
        }
    }

    private fun perdeu() {
        if (SystemClock.elapsedRealtime() - outroEntrouEm < OUTRO_CHEGANDO) {
            outroEntrouEm = -OUTRO_CHEGANDO
            fone.diario.escreve("o outro aparelho só entrou: a música daqui continua")
            pediuEm = SystemClock.elapsedRealtime()
            fone.trazAudio()
        } else if (fone.preferencias.config.value.pausarAoPerder) pausa()
    }

    private fun pausa() {
        fone.diario.escreve("o outro aparelho assumiu: pausando aqui")
        ctx.tecla(KeyEvent.KEYCODE_MEDIA_PAUSE)
    }

    private companion object {
        const val OUTRO_CHEGANDO = 10_000L
        const val AMBIENTE_ABRE = 1_000L
    }
}
