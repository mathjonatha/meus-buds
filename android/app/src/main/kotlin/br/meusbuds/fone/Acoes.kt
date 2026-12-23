package br.meusbuds.fone

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.view.KeyEvent
import br.meusbuds.config.Acao
import br.meusbuds.nucleo.Campos
import br.meusbuds.poeEDevolve
import br.meusbuds.servico.Mudo
import br.meusbuds.visual.tr

class Acoes(private val ctx: Context, private val fone: Fone) {
    fun faz(a: Acao) {
        val e = fone.estado.value
        val aj = e.ajustes
        when (a) {
            Acao.Nada -> Unit
            Acao.Ruido -> fone.ajusta(Campos.modo, proximoModo(aj.modo))
            Acao.Anc -> fone.ajusta(Campos.modo, 1)
            Acao.Ambiente -> fone.ajusta(Campos.modo, 2)
            Acao.Adaptativo -> fone.ajusta(Campos.modo, 3)
            Acao.Desligado -> fone.ajusta(Campos.modo, 0)
            Acao.Conversa -> fone.ajusta(Campos.conversa, !aj.conversa)
            Acao.Equalizador -> fone.ajusta(Campos.eq, (aj.eq + 1) % 6)
            Acao.Microfone -> if (!Mudo.alterna(ctx)) fone.avisa(tr("Este aparelho não deixou silenciar o microfone."))
            Acao.Tocar -> tecla(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            Acao.Proxima -> tecla(KeyEvent.KEYCODE_MEDIA_NEXT)
            Acao.Anterior -> tecla(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            Acao.Trazer -> fone.trazAudio()
            Acao.ProximoPerfil -> ctx.poeEDevolve.proximo()
            Acao.Assistente -> runCatching {
                ctx.startActivity(Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    private fun tecla(t: Int) = ctx.tecla(t)
}

fun proximoModo(m: Int) = when (m) { 1 -> 2; 2 -> 3; 3 -> 0; else -> 1 }

fun Context.tecla(t: Int) {
    val audio = getSystemService(AudioManager::class.java)
    audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, t))
    audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, t))
}
