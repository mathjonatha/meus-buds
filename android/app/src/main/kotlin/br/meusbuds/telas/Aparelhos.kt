package br.meusbuds.telas

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import br.meusbuds.nucleo.Campos
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Rota
import br.meusbuds.pecas.Secao
import br.meusbuds.popup.Cartao
import br.meusbuds.popup.JanelaCartao
import br.meusbuds.servico.Perto
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.EQ
import br.meusbuds.visual.MODOS
import br.meusbuds.visual.nomeDoOutro
import br.meusbuds.visual.tr

private val NADA get() = listOf<Pair<Int?, String>>(null to tr("Não mudar"))

@Composable
fun Aparelhos() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val config = preferencias()
    val e = estadoDoFone()
    Secao(tr("Áudio entre aparelhos")) {
        val m = e.multiponto.takeIf { e.sincronizado }
        val aqui = e.sincronizado && m?.aqui != false
        val faz = if (m?.emChamada == true) tr("Em chamada") else if (m?.tocando == true) tr("Tocando agora") else tr("Com o áudio")
        Rota(
            aqui, nomeDoOutro(e),
            if (aqui) faz else if (e.sincronizado) tr("Conectado") else tr("Desconectado"),
            if (e.sincronizado && !aqui) faz else if (m?.doisAparelhos == true) tr("Conectado") else if (e.sincronizado) tr("Nenhum conectado") else tr("Talvez conectado"),
        )
        Quando(!aqui) {
            Botao(tr("Trazer áudio para cá"), Modifier.fillMaxWidth().padding(bottom = 12.dp), cheio = true) { fone.trazAudio() }
        }
        ChaveLocal(tr("Troca automática"), tr("Traz o som ao dar play aqui. Desligada, o som só vem quando você tocar em “Trazer áudio para cá”"), { it.trocaAutomatica }) { copy(trocaAutomatica = it) }
        Quando(config.trocaAutomatica) {
            ChaveLocal(tr("Chamar os fones mesmo desconectados"), tr("Ao dar play aqui, conecta os fones que estiverem por perto, mesmo em uso em outro aparelho. Nesse caso o app não sabe se há uma chamada nele"), { it.chamarAoTocar }) { copy(chamarAoTocar = it) }
        }
        ChaveLocal(tr("Pausar aqui quando o outro assumir"), null, { it.pausarAoPerder }) { copy(pausarAoPerder = it) }
        Chave(Campos.conexaoContinua, tr("Conexão contínua"), tr("Conecta a outro aparelho sem precisar desconectar deste"))
    }
    Secao(tr("Ajustes deste {0}", APARELHO)) {
        ChaveLocal(tr("Usar ajustes próprios aqui"), tr("Entram quando o som vem para este {0}. Cada aparelho guarda os seus", APARELHO), { it.daquiLigado }) { copy(daquiLigado = it) }
        Quando(config.daquiLigado) {
            Escolha(tr("Modo de ruído"), NADA + MODOS, config.daquiModo) { fone.preferencias.muda { copy(daquiModo = it) } }
            Escolha(tr("Equalizador"), NADA + EQ, config.daquiEq) { fone.preferencias.muda { copy(daquiEq = it) } }
        }
        ChaveLocal(tr("Perfil de reunião"), tr("Em chamadas, inclusive no Meet e no WhatsApp, troca o modo e deixa você ouvir a própria voz. Depois volta ao que era"), { it.reuniao }) { copy(reuniao = it) }
        Quando(config.reuniao) { Escolha(tr("Modo na chamada"), MODOS, config.reuniaoModo) { fone.preferencias.muda { copy(reuniaoModo = it) } } }
    }
    Secao(tr("Cartão animado")) {
        PermissaoDoCartao()
        ChaveLocal(tr("Mostrar ao conectar"), tr("Os fones saem do estojo, com a bateria de cada um"), { it.cartaoAoConectar }) { copy(cartaoAoConectar = it) }
        Linha(tr("Ver como fica")) { Botao(tr("Mostrar")) { JanelaCartao.mostra(ctx, Cartao.Conectado) } }
    }
    Secao(tr("Fone por perto")) {
        ChaveLocal(tr("Avisar quando o fone estiver por perto"), tr("Só ouve o anúncio que o fone já transmite. Nada é enviado"), { it.proximidade }) { copy(proximidade = it) }
        Quando(config.proximidade) {
            ChaveLocal(tr("Oferecer também em uso em outro aparelho"), null, { it.avisarEmUso }) { copy(avisarEmUso = it) }
        }
        LaunchedEffect(config.escutaPorPerto) { Perto.confere(ctx) }
    }
    Secao(tr("Regras")) {
        Chave(Campos.pausaAuto, tr("Pausar ao tirar um fone"), tr("Feito pelo próprio fone, em qualquer aparelho"))
        ChaveLocal(tr("Pausar ao tirar os dois"), null, { it.tirarPausa }) { copy(tirarPausa = it) }
        Quando(config.tirarPausa) { ChaveLocal(tr("Retomar ao colocar de volta"), null, { it.colocarRetoma }) { copy(colocarRetoma = it) } }
        Nivel(tr("Avisar bateria em"), config.alertaBateria, 5..50, 5, formato = { "$it%" }) { v ->
            fone.preferencias.muda { copy(alertaBateria = v) }
        }
    }
}

@Composable
private fun PermissaoDoCartao() {
    val ctx = LocalContext.current
    var pode by remember { mutableStateOf(JanelaCartao.podeMostrar(ctx)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { pode = JanelaCartao.podeMostrar(ctx) }
    if (pode) return
    Linha(tr("Permitir sobre outros apps"), tr("Sem isso, o aviso vira uma notificação comum")) {
        Botao(tr("Permitir"), cheio = true) {
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
        }
    }
}
