package br.meusbuds.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.Confirmacao
import br.meusbuds.nucleo.Lugar
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Secao
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr

@Composable
fun Restaurar() {
    val fone = LocalFone.current
    val ligado = estadoDoFone().sincronizado
    val temOriginal by fone.temOriginal.collectAsState()
    var fabrica by remember { mutableStateOf(false) }
    Secao(tr("Restaurar")) {
        Linha(
            tr("Voltar o fone ao que era"),
            if (temOriginal) tr("Devolve os ajustes guardados na primeira conexão com este app") else tr("Será guardado na próxima conexão"),
            ativo = ligado && temOriginal,
        ) { Botao(tr("Desfazer"), ativo = ligado && temOriginal) { fone.desfazTudo() } }
        Linha(tr("Restauração de fábrica"), tr("Apaga ajustes, nome e aparelhos pareados"), ativo = ligado) {
            Botao(tr("Restaurar"), perigo = true, ativo = ligado) { fabrica = true }
        }
    }
    if (fabrica) Fabrica { fabrica = false }
}

@Composable
private fun Fabrica(fecha: () -> Unit) {
    val fone = LocalFone.current
    val e = estadoDoFone()
    var texto by remember { mutableStateOf("") }
    val fora = e.sincronizado && listOf(e.esquerdo, e.direito).none { it.lugar == Lugar.NoOuvido || it.lugar == Lugar.Desconhecido }
    val prova = Confirmacao.digitada(texto)
    AlertDialog(
        fecha, containerColor = LocalCores.current.alto,
        title = { Text(tr("Apagar tudo no fone?")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(tr("Não dá para desfazer. Será preciso parear de novo em cada aparelho."))
                if (!fora) Text(tr("Tire os dois fones do ouvido primeiro."), color = LocalCores.current.alerta)
                OutlinedTextField(texto, { texto = it }, label = { Text(tr("Digite {0}", tr("RESTAURAR"))) }, singleLine = true)
            }
        },
        confirmButton = { Botao(tr("Apagar tudo"), perigo = true, ativo = fora && prova != null) { prova?.let(fone::restauraFabrica); fecha() } },
        dismissButton = { Botao(tr("Cancelar"), faz = fecha) },
    )
}
