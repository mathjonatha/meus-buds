package br.meusbuds.escuta

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Process
import br.meusbuds.nucleo.trataEscuta
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.marca
import br.meusbuds.visual.tr
import kotlin.math.max

enum class Fim(private val frase: String) {
    SemFone(marca("O som do fone saiu deste {0}.")),
    SemMicrofone(marca("O microfone escolhido não está ligado.")),
    Falhou(marca("O microfone não pôde ser aberto agora. Outro app pode estar usando."));

    val texto get() = tr(frase, APARELHO)
}

class Fluxo(private val microfone: AudioDeviceInfo, private val fone: AudioDeviceInfo) {
    @Volatile var volume = 1f
    @Volatile private var parando = false

    fun para() {
        parando = true
    }

    @SuppressLint("MissingPermission")
    fun roda(): Fim? {
        Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
        val entrada = AudioRecord.Builder()
            .setAudioSource(MediaRecorder.AudioSource.UNPROCESSED)
            .setAudioFormat(formato(AudioFormat.CHANNEL_IN_MONO))
            .setBufferSizeInBytes(max(AudioRecord.getMinBufferSize(TAXA, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT), BLOCO * 8))
            .build()
        val saida = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            .setAudioFormat(formato(AudioFormat.CHANNEL_OUT_MONO))
            .setBufferSizeInBytes(AudioTrack.getMinBufferSize(TAXA, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        return try {
            entrada.preferredDevice = microfone
            saida.preferredDevice = fone
            copia(entrada, saida)
        } catch (_: IllegalStateException) {
            Fim.Falhou
        } finally {
            entrada.release()
            saida.release()
        }
    }

    private fun copia(entrada: AudioRecord, saida: AudioTrack): Fim? {
        entrada.startRecording()
        if (entrada.recordingState != AudioRecord.RECORDSTATE_RECORDING) return Fim.Falhou
        saida.play()
        val b = ShortArray(BLOCO)
        var passaram = 0L
        while (!parando) {
            val n = entrada.read(b, 0, BLOCO)
            if (n <= 0) return if (n == AudioRecord.ERROR_DEAD_OBJECT) Fim.SemMicrofone else Fim.Falhou
            val destino = saida.routedDevice
            if (destino != null && destino.type != AudioDeviceInfo.TYPE_BLUETOOTH_A2DP) return Fim.SemFone
            trataEscuta(b, n, volume, (passaram.toFloat() / TAXA / ENTRADA).coerceAtMost(1f))
            passaram += n
            if (saida.write(b, 0, n) < 0) return Fim.SemFone
        }
        return null
    }

    private fun formato(canais: Int) =
        AudioFormat.Builder().setSampleRate(TAXA).setEncoding(AudioFormat.ENCODING_PCM_16BIT).setChannelMask(canais).build()

    private companion object {
        const val TAXA = 48_000
        const val BLOCO = TAXA / 100
        const val ENTRADA = .4f
    }
}
