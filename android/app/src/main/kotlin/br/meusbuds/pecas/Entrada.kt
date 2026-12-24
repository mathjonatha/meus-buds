package br.meusbuds.pecas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr

@Composable
fun Titulo(texto: String, modifier: Modifier = Modifier) = Text(texto, modifier.semantics { heading() }, style = Letra.pagina)

@Composable
fun Grupo(titulo: String, conteudo: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
    Text(titulo, Modifier.semantics { heading() }, LocalCores.current.cor, style = Letra.ficha)
    conteudo()
}

@Composable
fun Entrada(titulo: String, resumo: String?, abre: () -> Unit) = Linha(titulo, resumo, Modifier.clickable(role = Role.Button, onClick = abre)) {
    Seta(LocalCores.current.apagado, -90f, Modifier.padding(end = 4.dp))
}

@Composable
fun Cabecalho(titulo: String, volta: () -> Unit) {
    val nome = tr("Voltar")
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp), Arrangement.spacedBy(4.dp), Alignment.CenterVertically) {
        Box(
            Modifier.offset(x = (-16).dp).size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = volta).semantics { contentDescription = nome },
            Alignment.Center,
        ) { Seta(LocalCores.current.tinta, 90f, Modifier.size(15.dp)) }
        Titulo(titulo, Modifier.offset(x = (-16).dp))
    }
}
