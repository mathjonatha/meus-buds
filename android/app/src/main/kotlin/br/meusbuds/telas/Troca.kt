package br.meusbuds.telas

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.Campos
import br.meusbuds.nucleo.Estado
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Rota
import br.meusbuds.pecas.Secao
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.EQ
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.MODOS
import br.meusbuds.visual.nomeDoOutro
import br.meusbuds.visual.tr

private val NADA get() = listOf<Pair<Int?, String>>(null to tr("Não mudar"))

@Composable
fun OndeToca(e: Estado, comBotao: Boolean) {
    val fone = LocalFone.current
    val m = e.multiponto.takeIf { e.sincronizado }
    val aqui = e.sincronizado && m?.aqui != false
    val faz = if (m?.emChamada == true) tr("Em chamada") else if (m?.tocando == true) tr("Tocando agora") else tr("Com o áudio")
    Column {
        Rota(
            aqui.takeIf { e.sincronizado }, nomeDoOutro(e),
            if (aqui) faz else if (e.sincronizado) tr("Conectado") else tr("Desconectado"),
            if (e.sincronizado && !aqui) faz else if (m?.doisAparelhos == true) tr("Conectado") else if (e.sincronizado) tr("Nenhum conectado") else tr("Talvez conectado"),
        )
        Quando(comBotao && !aqui) {
            Botao(tr("Trazer áudio para cá"), Modifier.fillMaxWidth(), cheio = true) { fone.trazAudio() }
            if (m != null) Text(
                if (preferencias().trocaAutomatica) tr("Os fones estão conectados nos dois. Dê play para ouvir aqui") else tr("Conectados nos dois. Toque em “Trazer áudio para cá” para ouvir aqui"),
                Modifier.padding(top = 8.dp, bottom = 12.dp), LocalCores.current.apagado, style = Letra.nota,
            )
        }
    }
}

@Composable
fun Troca() {
    val config = preferencias()
    OndeToca(estadoDoFone(), comBotao = true)
    ChaveLocal(tr("Troca automática"), tr("Traz o som ao dar play aqui. Desligada, o som só vem quando você tocar em “Trazer áudio para cá”"), { it.trocaAutomatica }) { copy(trocaAutomatica = it) }
    Quando(config.trocaAutomatica) {
        ChaveLocal(tr("Chamar os fones mesmo desconectados"), tr("Ao dar play aqui, conecta os fones que estiverem por perto, mesmo em uso em outro aparelho. Nesse caso o app não sabe se há uma chamada nele"), { it.chamarAoTocar }) { copy(chamarAoTocar = it) }
    }
    ChaveLocal(tr("Pausar aqui quando o outro assumir"), null, { it.pausarAoPerder }) { copy(pausarAoPerder = it) }
    Chave(Campos.conexaoContinua, tr("Conexão contínua"), tr("Conecta a outro aparelho sem precisar desconectar deste"))
    Secao(tr("Ajustes deste {0}", APARELHO)) { Daqui() }
}

@Composable
private fun Daqui() {
    val fone = LocalFone.current
    val config = preferencias()
    ChaveLocal(tr("Usar ajustes próprios aqui"), tr("Entram quando o som vem para este {0}. Cada aparelho guarda os seus", APARELHO), { it.daquiLigado }) { copy(daquiLigado = it) }
    Quando(config.daquiLigado) {
        Escolha(tr("Modo de ruído"), NADA + MODOS, config.daquiModo) { fone.preferencias.muda { copy(daquiModo = it) } }
        Escolha(tr("Equalizador"), NADA + EQ, config.daquiEq) { fone.preferencias.muda { copy(daquiEq = it) } }
    }
}

@Composable
fun AoTirar() {
    val config = preferencias()
    Chave(Campos.pausaAuto, tr("Pausar ao tirar um fone"), tr("Feito pelo próprio fone, em qualquer aparelho"))
    ChaveLocal(tr("Pausar ao tirar os dois"), null, { it.tirarPausa }) { copy(tirarPausa = it) }
    Quando(config.tirarPausa) { ChaveLocal(tr("Retomar ao colocar de volta"), null, { it.colocarRetoma }) { copy(colocarRetoma = it) } }
}
