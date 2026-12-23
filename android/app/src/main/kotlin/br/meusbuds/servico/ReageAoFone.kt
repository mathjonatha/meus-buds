package br.meusbuds.servico

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent
import br.meusbuds.JanelaPrincipal
import br.meusbuds.fone.Aviso
import br.meusbuds.fone.Fone
import br.meusbuds.fone.tecla
import br.meusbuds.nucleo.Gesto
import br.meusbuds.popup.Cartao
import br.meusbuds.popup.JanelaCartao
import br.meusbuds.visual.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class ReageAoFone(private val ctx: Context, private val fone: Fone, private val notificacao: Notificacao) {
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private var pausei = false

    fun observa(escopo: CoroutineScope) = escopo.launch { fone.avisos.collect(::reage) }

    private fun reage(a: Aviso) {
        val c = fone.preferencias.config.value
        when (a) {
            Aviso.Conectou -> if (c.cartaoAoConectar && !JanelaPrincipal.naTela) JanelaCartao.mostra(ctx, Cartao.Conectado)
            Aviso.BateriaBaixa -> if (!JanelaCartao.mostra(ctx, Cartao.Bateria)) {
                notificacao.mostra(3, tr("Bateria do fone acabando"), tr("Coloque os fones no estojo quando puder."))
            }
            Aviso.FonesTirados -> if (c.tirarPausa && audio.isMusicActive) {
                pausei = true
                ctx.tecla(KeyEvent.KEYCODE_MEDIA_PAUSE)
            }
            Aviso.FoneColocado -> if (pausei) {
                pausei = false
                if (c.colocarRetoma) ctx.tecla(KeyEvent.KEYCODE_MEDIA_PLAY)
            }
            is Aviso.Cabeca -> if (c.gestosCabeca) fone.age(if (a.gesto == Gesto.Sim) c.gestoSim else c.gestoNao)
            else -> Unit
        }
    }
}
