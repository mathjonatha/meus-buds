package br.meusbuds.telas

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts.StartIntentSenderForResult
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.meusbuds.lugar.LigacoesSalvas
import br.meusbuds.lugar.LugaresSalvos
import br.meusbuds.nucleo.Ligacoes
import br.meusbuds.nucleo.NotificacaoFixa
import br.meusbuds.pecas.Secao
import br.meusbuds.pecas.Segmento
import br.meusbuds.servico.Associacao
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr

private val OPCOES get() = listOf(NotificacaoFixa.Completa to tr("Completa"), NotificacaoFixa.Discreta to tr("Discreta"), NotificacaoFixa.Nenhuma to tr("Nenhuma"))

private fun explica(n: NotificacaoFixa) = when (n) {
    NotificacaoFixa.Completa -> tr("Bateria, modos e “Trazer para cá” na notificação")
    NotificacaoFixa.Discreta -> tr("Só uma linha, sem som")
    NotificacaoFixa.Nenhuma -> tr("Use os widgets para ver a bateria e trocar o modo")
}

@Composable
fun EscolheNotificacao() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val config = preferencias()
    val escolha = config.notificacaoFixa
    val ligacoes by LigacoesSalvas.atual.collectAsState()
    val lugares by LugaresSalvos.atual.collectAsState()
    val porLugar = ligacoes.validas(config.perfis.map { it.nome }, lugares) != Ligacoes()
    LaunchedEffect(Unit) {
        LigacoesSalvas.confere(ctx)
        LugaresSalvos.confere(ctx)
    }
    fun guarda(n: NotificacaoFixa) { fone.preferencias.muda { copy(notificacaoFixa = n) } }
    fun falhou() = fone.avisa(tr("Não deu para tirar a notificação"))
    val resposta = rememberLauncherForActivityResult(StartIntentSenderForResult()) {
        if (it.resultCode == Activity.RESULT_OK && Associacao.dosFones(ctx)) guarda(NotificacaoFixa.Nenhuma) else falhou()
    }
    fun escolhe(n: NotificacaoFixa) {
        if (n != NotificacaoFixa.Nenhuma || Associacao.dosFones(ctx)) return guarda(n)
        Associacao.pede(ctx, { resposta.launch(IntentSenderRequest.Builder(it).build()) }, ::falhou)
    }
    Secao(tr("Notificação fixa")) {
        Segmento(OPCOES, escolha, Modifier.padding(vertical = 8.dp), muda = ::escolhe)
        Text(explica(escolha), color = LocalCores.current.apagado, style = Letra.nota)
        if (escolha == NotificacaoFixa.Nenhuma && porLugar) Text(tr("Os perfis por lugar podem demorar mais para trocar"), color = LocalCores.current.apagado, style = Letra.nota)
    }
}
