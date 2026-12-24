package br.meusbuds.telas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import br.meusbuds.pecas.Escolha
import br.meusbuds.servico.PausaDaMusica
import br.meusbuds.visual.hora
import br.meusbuds.visual.tr

private val MINUTOS get() = listOf(0 to tr("Desligado"), 15 to "15 min", 30 to "30 min", 60 to "60 min")

@Composable
fun PausarAMusica() {
    val ctx = LocalContext.current
    val minutos by PausaDaMusica.minutos.collectAsState()
    val fim by PausaDaMusica.fim.collectAsState()
    val nota = fim?.let { tr("Pausa às {0}", hora(ctx, it)) } ?: tr("Para dormir ouvindo algo. Pausa o que estiver tocando aqui")
    Escolha(tr("Pausar depois de"), MINUTOS, minutos, descricao = nota) { PausaDaMusica.escolhe(ctx, it) }
    AoTirar()
}
