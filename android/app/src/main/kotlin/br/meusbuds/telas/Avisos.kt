package br.meusbuds.telas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import br.meusbuds.config.ALERTA_DE_BATERIA
import br.meusbuds.config.GRAUS_DA_POSTURA
import br.meusbuds.nucleo.Etapa
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Entrada
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Secao
import br.meusbuds.permissao.liberadoAgora
import br.meusbuds.popup.Cartao
import br.meusbuds.popup.JanelaCartao
import br.meusbuds.servico.Perto
import br.meusbuds.visual.tr

@Composable
fun AvisosEWidgets() {
    val abre = LocalAbre.current
    EscolheNotificacao()
    Entrada(Pagina.Widgets.nome, resumoDa(Pagina.Widgets)) { abre(Pagina.Widgets) }
    Secao(tr("Mostrar na tela")) { NaTela() }
    Secao(tr("Bateria")) { AvisosDaBateria() }
}

@Composable
private fun NaTela() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val config = preferencias()
    if (liberadoAgora().falta(Etapa.Cartao)) FaltaPermitir(Etapa.Cartao, tr("Permitir sobre outros apps"), tr("Sem isso, o aviso vira uma notificação comum"))
    ChaveComPermissao(Etapa.Cartao, tr("Cartão ao conectar"), tr("Os fones saem do estojo, com a bateria de cada um"), { it.cartaoAoConectar }) { copy(cartaoAoConectar = it) }
    VerComoFica()
    ChaveLocal(tr("Avisar quando o fone estiver por perto"), tr("Só ouve o anúncio que o fone já transmite. Nada é enviado"), { it.proximidade }) { copy(proximidade = it) }
    Quando(config.proximidade) {
        ChaveLocal(tr("Oferecer também em uso em outro aparelho"), null, { it.avisarEmUso }) { copy(avisarEmUso = it) }
    }
    LaunchedEffect(config.escutaPorPerto) { Perto.confere(ctx) }
    ChaveComPermissao(Etapa.Cartao, tr("Aviso ao trocar o modo de ruído"), tr("Aparece embaixo por um instante, como o do volume"), { it.avisoDeModo }) { copy(avisoDeModo = it) }
    ChaveLocal(tr("Aviso ao silenciar o microfone"), tr("Aparece também quando o microfone volta"), { it.avisoDoMicrofone }) { copy(avisoDoMicrofone = it) }
    ChaveLocal(tr("Lembrete de postura"), tr("Avisa se a cabeça ficar inclinada por 3 minutos. Usa o sensor de movimento"), { it.postura }) { copy(postura = it) }
    Quando(config.postura) {
        Nivel(tr("Inclinação para avisar"), config.posturaGraus, GRAUS_DA_POSTURA, 5, formato = { "$it°" }) { v ->
            fone.preferencias.muda { copy(posturaGraus = v) }
        }
    }
}

@Composable
private fun AvisosDaBateria() {
    val fone = LocalFone.current
    Nivel(tr("Avisar bateria em"), preferencias().alertaBateria, ALERTA_DE_BATERIA, 5, formato = { "$it%" }) { v ->
        fone.preferencias.muda { copy(alertaBateria = v) }
    }
    ChaveLocal(tr("Avisar quando terminar de carregar"), tr("Com a tampa aberta ou com um fone em uso. De tampa fechada, os fones desconectam"), { it.avisoDeCarga }) { copy(avisoDeCarga = it) }
}

@Composable
private fun VerComoFica() {
    val ctx = LocalContext.current
    var pedindo by rememberSaveable { mutableStateOf(false) }
    fun mostra() { JanelaCartao.mostra(ctx, Cartao.Conectado) }
    Linha(tr("Ver como fica")) { Botao(tr("Mostrar")) { if (JanelaCartao.podeMostrar(ctx)) mostra() else pedindo = true } }
    if (pedindo) FolhaDePermissao(Etapa.Cartao, { pedindo = false; mostra() }) { pedindo = false }
}
