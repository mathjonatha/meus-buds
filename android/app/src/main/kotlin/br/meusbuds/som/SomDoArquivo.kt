package br.meusbuds.som

import android.content.res.AssetFileDescriptor
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import br.meusbuds.nucleo.LeitorDeSom
import java.nio.ByteOrder

private const val ESPERA = 10_000L
private const val TENTATIVAS = 200

class SomDoArquivo(arquivo: AssetFileDescriptor) : LeitorDeSom {
    private val extrator = MediaExtractor()
    private val codec: MediaCodec
    private val info = MediaCodec.BufferInfo()
    private var entrouTudo = false
    private var saiuTudo = false

    init {
        try {
            arquivo.use { extrator.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            val formato = extrator.getTrackFormat(0)
            extrator.selectTrack(0)
            codec = MediaCodec.createDecoderByType(checkNotNull(formato.getString(MediaFormat.KEY_MIME)))
            runCatching {
                codec.configure(formato, null, null, 0)
                codec.start()
            }.onFailure { codec.release() }.getOrThrow()
        } catch (e: Exception) {
            extrator.release()
            throw e
        }
    }

    override fun pedaco(): ShortArray? {
        if (saiuTudo) return null
        repeat(TENTATIVAS) {
            if (!entrouTudo) entra()
            val i = codec.dequeueOutputBuffer(info, ESPERA)
            if (i < 0) return@repeat
            saiuTudo = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
            val v = ShortArray(info.size / 2)
            if (v.isNotEmpty()) codec.getOutputBuffer(i)?.apply { position(info.offset) }?.order(ByteOrder.nativeOrder())?.asShortBuffer()?.get(v)
            codec.releaseOutputBuffer(i, false)
            if (v.isNotEmpty()) return v
            if (saiuTudo) return null
        }
        error("o decodificador parou")
    }

    private fun entra() {
        val i = codec.dequeueInputBuffer(ESPERA)
        if (i < 0) return
        val n = extrator.readSampleData(checkNotNull(codec.getInputBuffer(i)), 0)
        entrouTudo = n < 0
        codec.queueInputBuffer(i, 0, n.coerceAtLeast(0), extrator.sampleTime.coerceAtLeast(0), if (n < 0) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0)
        if (n >= 0) extrator.advance()
    }

    override fun recomeca() {
        extrator.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
        codec.flush()
        entrouTudo = false
        saiuTudo = false
    }

    override fun fecha() {
        runCatching { codec.stop() }
        codec.release()
        extrator.release()
    }
}
