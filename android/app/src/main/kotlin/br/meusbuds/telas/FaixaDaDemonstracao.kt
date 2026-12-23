package br.meusbuds.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import br.meusbuds.fone.Demonstracao
import br.meusbuds.pecas.Ficha
import br.meusbuds.pecas.Fileira
import br.meusbuds.visual.Forma
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr

@Composable
fun FaixaDaDemonstracao() {
    val fone = LocalFone.current
    val c = LocalCores.current
    val ligada by fone.demonstrando.collectAsState()
    var cena by rememberSaveable { mutableStateOf(Demonstracao.Cena.NoOuvido) }
    if (!ligada || Demonstracao.discreta) return
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).clip(Forma.g).background(c.alto).padding(16.dp, 8.dp, 8.dp, 8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(tr("Demonstração"), Modifier.weight(1f))
            TextButton({ fone.demonstra(false) }) { Text(tr("Sair"), color = c.cor) }
        }
        Fileira {
            Demonstracao.Cena.entries.forEach { Ficha(it.nome, it == cena) { cena = it; fone.encena(it) } }
        }
    }
}
