package br.meusbuds.telas

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import br.meusbuds.pecas.Botao
import br.meusbuds.visual.LocalCores

@Composable
fun Busca(fecha: () -> Unit) {
    val fone = LocalFone.current
    val tocando by fone.buscando.collectAsState()
    val sai = { if (tocando) fone.buscar(false); fecha() }
    AlertDialog(
        sai, containerColor = LocalCores.current.alto,
        title = { Text("Achar meus fones") },
        text = { Text(if (tocando) "Tocando nos dois fones…" else "Tire os dois do ouvido: o som é alto e aumenta aos poucos.") },
        confirmButton = { Botao(if (tocando) "Parar" else "Tocar som", cheio = true) { fone.buscar(!tocando) } },
        dismissButton = { Botao("Fechar", faz = sai) },
    )
}
