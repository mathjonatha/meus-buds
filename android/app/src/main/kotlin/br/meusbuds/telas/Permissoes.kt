package br.meusbuds.telas

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.ETAPAS_DO_COMECO
import br.meusbuds.nucleo.Etapa
import br.meusbuds.nucleo.Liberado
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Secao
import br.meusbuds.permissao.PrimeiroUso
import br.meusbuds.permissao.abreInicioAutomatico
import br.meusbuds.permissao.liberadoAgora
import br.meusbuds.visual.tr

private fun situacaoDa(e: Etapa, l: Liberado) = when {
    !l.falta(e) -> tr("Permitido")
    e == Etapa.Lugar && l.lugarNoUso -> tr("Só durante o uso")
    else -> tr("Falta permitir")
}

@Composable
fun Permissoes() {
    val ctx = LocalContext.current
    val l = liberadoAgora()
    var pedindo by rememberSaveable { mutableStateOf<Etapa?>(null) }
    Secao(tr("Permissões")) {
        (ETAPAS_DO_COMECO + Etapa.Microfone + Etapa.Instalar).filter { it != Etapa.Avisos || l.avisos != null }.forEach { e ->
            Linha(nomeDaEtapa(e), situacaoDa(e, l)) {
                if (l.falta(e)) Botao(tr("Permitir")) { pedindo = e }
            }
        }
        if (l.inicioAutomatico) Linha(tr("Início automático"), tr("Deixa o app acordar quando os fones conectam")) {
            Botao(tr("Abrir configurações")) { ctx.abreInicioAutomatico() }
        }
        Botao(tr("Ver a apresentação de novo"), Modifier.fillMaxWidth().padding(top = 12.dp), linhas = 2) { PrimeiroUso.reabre(ctx) }
    }
    pedindo?.let { FolhaDePermissao(it, { pedindo = null }) { pedindo = null } }
}
