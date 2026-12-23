package br.meusbuds.servico

import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import br.meusbuds.fone
import br.meusbuds.fone.tecla
import br.meusbuds.nucleo.PausaPorTempo
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object PausaDaMusica {
    private const val PASSO = 15_000L
    private val regra = PausaPorTempo()
    private val escopo = MainScope()
    private var espera: Job? = null

    private val _minutos = MutableStateFlow(0)
    val minutos = _minutos.asStateFlow()
    private val _fim = MutableStateFlow<Long?>(null)
    val fim = _fim.asStateFlow()

    var pausouEm = -1L
        private set

    fun escolhe(ctx: Context, minutos: Int) {
        val app = ctx.applicationContext
        espera?.cancel()
        regra.escolhe(minutos, SystemClock.elapsedRealtime())
        mostra()
        espera = escopo.launch { conta(app) }
    }

    private suspend fun conta(ctx: Context) {
        while (true) {
            val ate = regra.fim ?: break
            delay((ate - SystemClock.elapsedRealtime()).coerceIn(0, PASSO))
            if (regra.confere(SystemClock.elapsedRealtime())) pausa(ctx)
        }
        mostra()
    }

    private fun mostra() {
        _minutos.value = regra.minutos
        _fim.value = regra.fim?.let { System.currentTimeMillis() + it - SystemClock.elapsedRealtime() }
    }

    private fun pausa(ctx: Context) {
        if (!ctx.getSystemService(AudioManager::class.java).isMusicActive) return
        pausouEm = SystemClock.elapsedRealtime()
        ctx.fone.diario.escreve("o tempo acabou: pausando a música")
        ctx.tecla(KeyEvent.KEYCODE_MEDIA_PAUSE)
    }
}
