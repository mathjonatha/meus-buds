package br.meusbuds.telas

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.meusbuds.pecas.Secao
import br.meusbuds.pecas.Segmento
import br.meusbuds.servico.PausaDaMusica
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.hora
import br.meusbuds.visual.tr

private val MINUTOS get() = listOf(0 to tr("Desligado"), 15 to "15 min", 30 to "30 min", 60 to "60 min")

@Composable
fun PausarAMusica() {
    val ctx = LocalContext.current
    val c = LocalCores.current
    val minutos by PausaDaMusica.minutos.collectAsState()
    val fim by PausaDaMusica.fim.collectAsState()
    Secao(tr("Pausar a música")) {
        Segmento(MINUTOS, minutos) { PausaDaMusica.escolhe(ctx, it) }
        Text(
            fim?.let { tr("Pausa às {0}", hora(ctx, it)) } ?: tr("Para dormir ouvindo algo. Pausa o que estiver tocando aqui"),
            Modifier.padding(top = 8.dp), c.apagado, style = Letra.nota,
        )
    }
}
