package br.meusbuds.servico

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.SystemClock
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withTimeoutOrNull

object ChamaAoTocar {
    private const val FIRMEZA = 1_000L
    private const val PRAZO = 25_000L
    private const val VALE_POR = 90_000L

    private val vez = Mutex()
    private var usado = false
    private var sinal = 0
    private var ouvidoEm = -VALE_POR

    fun ehMusica(c: AudioPlaybackConfiguration) =
        c.audioAttributes.usage == AudioAttributes.USAGE_MEDIA || c.audioAttributes.usage == AudioAttributes.USAGE_GAME

    private fun toca(ctx: Context) = ctx.getSystemService(AudioManager::class.java).activePlaybackConfigurations.any(::ehMusica)

    fun ouviu(dbm: Int) {
        sinal = dbm
        ouvidoEm = SystemClock.elapsedRealtime()
    }

    fun gasta() {
        usado = true
    }

    fun parou() {
        usado = false
    }

    suspend fun tenta(ctx: Context): Boolean {
        if (!vez.tryLock()) return true
        return try {
            confere(ctx)
        } finally {
            vez.unlock()
        }
    }

    private suspend fun confere(ctx: Context): Boolean {
        val fone = ctx.fone
        if (!toca(ctx)) {
            parou()
            return false
        }
        val perto = SystemClock.elapsedRealtime() - ouvidoEm < VALE_POR
        if (usado || !perto || !fone.preferencias.config.value.chamaAoTocar) return false
        delay(FIRMEZA)
        if (usado || !toca(ctx) || fone.situacao.value != Situacao.Desconectado || !fone.foraDaqui()) return false
        gasta()
        fone.diario.escreve("algo começou a tocar aqui: chamando o fone, a $sinal dBm")
        withTimeoutOrNull(PRAZO) { fone.trazAudio().join() }
        return true
    }
}
