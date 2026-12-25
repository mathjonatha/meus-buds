package br.meusbuds.momento

import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import br.meusbuds.fone
import br.meusbuds.nucleo.Tocando
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn

class AcessoAMusica : NotificationListenerService() {
    override fun onListenerConnected() {
        confere(this)
    }

    override fun onListenerDisconnected() {
        confere(this)
    }

    companion object {
        private val _permitido = MutableStateFlow(false)
        val permitido = _permitido.asStateFlow()

        fun nome(ctx: Context) = ComponentName(ctx, AcessoAMusica::class.java)

        fun confere(ctx: Context) = ctx.getSystemService(NotificationManager::class.java).isNotificationListenerAccessGranted(nome(ctx)).also { _permitido.value = it }
    }
}

private fun MediaController.tocando(): Tocando? {
    if (playbackState?.state != PlaybackState.STATE_PLAYING) return null
    val m = metadata ?: return null
    fun texto(vararg chaves: String) = chaves.firstNotNullOfOrNull { c -> m.getText(c)?.toString()?.trim()?.ifEmpty { null } }.orEmpty().take(200)
    val titulo = texto(MediaMetadata.METADATA_KEY_TITLE, MediaMetadata.METADATA_KEY_DISPLAY_TITLE).ifEmpty { return null }
    val artista = texto(MediaMetadata.METADATA_KEY_ARTIST, MediaMetadata.METADATA_KEY_ALBUM_ARTIST, MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
    return Tocando(titulo, artista, texto(MediaMetadata.METADATA_KEY_GENRE), packageName)
}

fun oQueToca(ctx: Context) = callbackFlow {
    val central = ctx.getSystemService(MediaSessionManager::class.java)
    val ouvidos = mutableMapOf<MediaSession.Token, Pair<MediaController, MediaController.Callback>>()
    fun diz() {
        trySend(ouvidos.values.firstNotNullOfOrNull { (c, _) -> c.tocando() })
    }
    fun junta(l: List<MediaController>) {
        val ativas = l.map { it.sessionToken }.toSet()
        (ouvidos.keys - ativas).forEach { t -> ouvidos.remove(t)?.let { (c, aviso) -> c.unregisterCallback(aviso) } }
        l.filter { it.sessionToken !in ouvidos }.forEach { c ->
            val aviso = object : MediaController.Callback() {
                override fun onMetadataChanged(m: MediaMetadata?) = diz()
                override fun onPlaybackStateChanged(s: PlaybackState?) = diz()
                override fun onSessionDestroyed() {
                    ouvidos.remove(c.sessionToken)
                    diz()
                }
            }
            c.registerCallback(aviso, Handler(Looper.getMainLooper()))
            ouvidos[c.sessionToken] = c to aviso
        }
        diz()
    }
    val mudou = MediaSessionManager.OnActiveSessionsChangedListener { junta(it.orEmpty()) }
    val dono = AcessoAMusica.nome(ctx)
    runCatching {
        central.addOnActiveSessionsChangedListener(mudou, dono, Handler(Looper.getMainLooper()))
        junta(central.getActiveSessions(dono))
    }.onFailure {
        ctx.fone.diario.escreve("sem acesso ao que toca: ${it.message}")
        trySend(null)
    }
    awaitClose {
        central.removeOnActiveSessionsChangedListener(mudou)
        ouvidos.values.forEach { (c, aviso) -> c.unregisterCallback(aviso) }
    }
}.flowOn(Dispatchers.Main)
