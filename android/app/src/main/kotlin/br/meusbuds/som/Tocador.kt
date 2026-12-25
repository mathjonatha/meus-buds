package br.meusbuds.som

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import br.meusbuds.fone
import br.meusbuds.nucleo.Laco
import br.meusbuds.nucleo.MesaDeSons
import br.meusbuds.nucleo.Ruido
import br.meusbuds.nucleo.TAXA_DO_SOM
import br.meusbuds.nucleo.Trecho
import br.meusbuds.nucleo.ganhoDoSom
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

private const val BLOCO = TAXA_DO_SOM / 10 * 2
private const val FOLGA = BLOCO * 5 * Float.SIZE_BYTES
private const val SAIDA = 1_500L

class Tocador(private val ctx: Context, sons: List<String>, volume: Int, private val aoFalhar: (String) -> Unit, private val aoCair: (Tocador) -> Unit) {
    @Volatile var sons = sons
    @Volatile var volume = volume
    @Volatile private var desce: Long? = null
    @Volatile private var ja = false

    init {
        thread(name = "ambiente") { roda() }
    }

    fun desceEm(ms: Long) {
        desce = ms
    }

    fun continua() {
        desce = null
    }

    fun para() = desceEm(SAIDA)

    fun corta() {
        ja = true
    }

    private fun abre(id: String): Trecho? = if (id in Ruido.TODOS) Ruido(id) else runCatching { Laco(SomDoArquivo(ctx.assets.openFd("$id.m4a"))) }
        .onFailure { ctx.fone.diario.escreve("o som $id não abriu: ${it.message}") }.getOrNull()

    private fun roda() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val mesa = MesaDeSons(::abre, aoFalhar)
        val certo = runCatching { toca(mesa) }.onFailure { ctx.fone.diario.escreve("o som de ambiente caiu: ${it.message}") }.getOrDefault(false)
        mesa.fecha()
        if (!certo) aoCair(this)
    }

    private fun toca(mesa: MesaDeSons): Boolean {
        val saida = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_FLOAT).setSampleRate(TAXA_DO_SOM).setChannelMask(AudioFormat.CHANNEL_OUT_STEREO).build())
            .setBufferSizeInBytes(FOLGA).setPerformanceMode(AudioTrack.PERFORMANCE_MODE_POWER_SAVING).build()
        var contado = true
        fun solta() {
            if (contado) naSaida.decrementAndGet()
            contado = false
        }
        naSaida.incrementAndGet()
        try {
            val bloco = FloatArray(BLOCO)
            saida.play()
            while (!ja) {
                val acabou = mesa.mistura(bloco, sons, ganhoDoSom(volume), desce)
                if (saida.write(bloco, 0, bloco.size, AudioTrack.WRITE_BLOCKING) < 0) return false
                if (acabou) {
                    solta()
                    saida.stop()
                    Thread.sleep(FOLGA * 1000L / (TAXA_DO_SOM * 2 * Float.SIZE_BYTES))
                    return true
                }
            }
            solta()
            saida.pause()
            return true
        } finally {
            solta()
            saida.release()
        }
    }

    companion object {
        val naSaida = AtomicInteger()
    }
}
