package br.meusbuds.telas

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import br.meusbuds.pecas.Botao
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr

@Composable
fun Busca(fecha: () -> Unit) {
    val fone = LocalFone.current
    val tocando by fone.buscando.collectAsState()
    val sai = { if (tocando) fone.buscar(false); fecha() }
    AlertDialog(
        sai, containerColor = LocalCores.current.alto,
        title = { Text(tr("Achar meus fones")) },
        text = { Text(if (tocando) tr("Tocando nos dois fones. O som começa baixo e cresce aos poucos: espere até um minuto.") else tr("Tire os dois do ouvido. O som fica alto e é mais forte com os fones no estojo aberto.")) },
        confirmButton = { Botao(if (tocando) tr("Parar") else tr("Tocar som"), cheio = true) { fone.buscar(!tocando) } },
        dismissButton = { Botao(tr("Fechar"), faz = sai) },
    )
}
