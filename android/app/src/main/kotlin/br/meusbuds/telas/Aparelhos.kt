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
import br.meusbuds.fone.TROCA_DO_SISTEMA
import br.meusbuds.nucleo.Campos
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Rota
import br.meusbuds.pecas.Secao
import br.meusbuds.popup.Cartao
import br.meusbuds.popup.JanelaCartao
import br.meusbuds.servico.Perto

@Composable
fun Aparelhos() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val config = preferencias()
    val e = estadoDoFone()
    Secao("Áudio entre aparelhos") {
        val m = e.multiponto.takeIf { e.sincronizado }
        val aqui = e.sincronizado && m?.aqui != false
        val faz = if (m?.emChamada == true) "Em chamada" else if (m?.tocando == true) "Tocando agora" else "Com o áudio"
        Rota(
            aqui,
            if (aqui) faz else if (e.sincronizado) "Conectado" else "Desconectado",
            if (e.sincronizado && !aqui) faz else if (m?.doisAparelhos == true) "Conectado" else if (e.sincronizado) "Nenhum conectado" else "Talvez conectado",
        )
        Quando(!aqui) {
            Botao("Trazer áudio para cá", Modifier.fillMaxWidth().padding(bottom = 12.dp), cheio = true) { fone.trazAudio() }
        }
        ChaveLocal("Troca automática", if (TROCA_DO_SISTEMA) "Traz o áudio ao dar play. O sistema da Samsung mantém os dois ligados" else "Mantém o fone ligado aqui e em outro aparelho, e traz o áudio ao dar play", { it.trocaAutomatica }) { copy(trocaAutomatica = it) }
        ChaveLocal("Pausar aqui quando o outro assumir", null, { it.pausarAoPerder }) { copy(pausarAoPerder = it) }
        Chave(Campos.conexaoContinua, "Conexão contínua", "Conecta a outro aparelho sem precisar desconectar deste")
    }
    Secao("Cartão animado") {
        PermissaoDoCartao()
        ChaveLocal("Mostrar ao conectar", "Os fones saem do estojo, com a bateria de cada um", { it.cartaoAoConectar }) { copy(cartaoAoConectar = it) }
        Linha("Ver como fica") { Botao("Mostrar") { JanelaCartao.mostra(ctx, Cartao.Conectado) } }
    }
    Secao("Fone por perto") {
        ChaveLocal("Avisar quando o fone estiver por perto", "Só ouve o anúncio que o fone já transmite. Nada é enviado", { it.proximidade }) { copy(proximidade = it) }
        Quando(config.proximidade) {
            ChaveLocal("Oferecer também em uso em outro aparelho", null, { it.avisarEmUso }) { copy(avisarEmUso = it) }
        }
        LaunchedEffect(config.proximidade) { Perto.confere(ctx) }
    }
    Secao("Regras") {
        Chave(Campos.pausaAuto, "Pausar ao tirar um fone", "Feito pelo próprio fone, em qualquer aparelho")
        ChaveLocal("Pausar ao tirar os dois", null, { it.tirarPausa }) { copy(tirarPausa = it) }
        Quando(config.tirarPausa) { ChaveLocal("Retomar ao colocar de volta", null, { it.colocarRetoma }) { copy(colocarRetoma = it) } }
        Nivel("Avisar bateria em", config.alertaBateria, 5..50, 5, formato = { "$it%" }) { v ->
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
    Linha("Permitir sobre outros apps", "Sem isso, o aviso vira uma notificação comum") {
        Botao("Permitir", cheio = true) {
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
        }
    }
}
