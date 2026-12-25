package br.meusbuds.servico

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent
import br.meusbuds.JanelaPrincipal
import br.meusbuds.fone.Aviso
import br.meusbuds.fone.Fone
import br.meusbuds.fone.tecla
import br.meusbuds.nucleo.Gesto
import br.meusbuds.nucleo.JaAvisado
import br.meusbuds.popup.Cartao
import br.meusbuds.popup.JanelaCartao
import br.meusbuds.visual.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class ReageAoFone(private val ctx: Context, private val fone: Fone, private val notificacao: Notificacao, private val economizador: Economizador) {
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private var pausei = false

    fun observa(escopo: CoroutineScope) = escopo.launch { fone.avisos.collect { reage(it) } }

    private fun CoroutineScope.reage(a: Aviso) {
        val c = fone.preferencias.config.value
        when (a) {
            Aviso.Conectou -> if (fone.avisados.primeiraVez(JaAvisado.Conexao) && c.cartaoAoConectar && !JanelaPrincipal.naTela) JanelaCartao.mostra(ctx, Cartao.Conectado)
            Aviso.BateriaBaixa -> launch { if (!economizador.entraNoLugarDoAviso()) bateria(Cartao.Bateria) }
            Aviso.Economizando -> {
                fone.avisados.primeiraVez(JaAvisado.Bateria)
                bateria(Cartao.Economia)
            }
            Aviso.EstojoBaixo -> naVez(Cartao.Estojo, 6)
            Aviso.Postura -> if (c.postura) naVez(Cartao.Postura, 8)
            is Aviso.Carregado -> if (c.avisoDeCarga) {
                naVez(if (!a.d) Cartao.EsquerdoCarregado else if (!a.e) Cartao.DireitoCarregado else Cartao.Carregados, 7, calada = true)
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

    private fun bateria(cartao: Cartao) {
        if (!JanelaCartao.mostra(ctx, cartao)) notificacao.mostra(3, tr("Bateria do fone acabando"), cartao.frase(ctx).orEmpty())
    }

    private fun CoroutineScope.naVez(cartao: Cartao, id: Int, calada: Boolean = false) = launch {
        while (JanelaCartao.aberto) delay(500)
        if (!JanelaCartao.mostra(ctx, cartao)) notificacao.mostra(id, cartao.titulo, cartao.detalhe.orEmpty(), calada = calada)
    }
}
