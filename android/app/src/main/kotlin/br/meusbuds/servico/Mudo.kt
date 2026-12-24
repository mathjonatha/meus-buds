package br.meusbuds.servico

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import br.meusbuds.fone
import br.meusbuds.visual.tr

class Mudo(private val ctx: Context) : BroadcastReceiver() {
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private var antes = audio.isMicrophoneMute

    fun observa() {
        ContextCompat.registerReceiver(ctx, this, IntentFilter(AudioManager.ACTION_MICROPHONE_MUTE_CHANGED), ContextCompat.RECEIVER_EXPORTED)
    }

    fun para() {
        ctx.unregisterReceiver(this)
        solta(ctx)
    }

    override fun onReceive(c: Context, i: Intent) {
        val agora = audio.isMicrophoneMute
        if (agora == antes) return
        antes = agora
        if (ctx.fone.preferencias.config.value.avisoDoMicrofone) Toast.makeText(ctx, if (agora) tr("Microfone silenciado") else tr("Microfone ligado"), Toast.LENGTH_SHORT).show()
    }

    companion object {
        private var fuiEu = false

        fun alterna(ctx: Context): Boolean {
            val audio = ctx.getSystemService(AudioManager::class.java)
            val quer = !audio.isMicrophoneMute
            audio.isMicrophoneMute = quer
            fuiEu = quer
            return audio.isMicrophoneMute == quer
        }

        fun solta(ctx: Context) {
            if (!fuiEu) return
            fuiEu = false
            ctx.getSystemService(AudioManager::class.java).isMicrophoneMute = false
        }
    }
}
