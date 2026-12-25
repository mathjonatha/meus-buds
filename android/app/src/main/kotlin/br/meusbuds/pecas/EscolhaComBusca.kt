package br.meusbuds.pecas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.meusbuds.R
import br.meusbuds.nucleo.acha
import br.meusbuds.visual.Forma
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr
import kotlinx.coroutines.launch

@Composable
fun <T> EscolhaComBusca(titulo: String, dica: String, nenhum: String, opcoes: List<Pair<T, String>>, valor: T?, ativo: Boolean = true, descricao: String? = null, muda: (T?) -> Unit) {
    val c = LocalCores.current
    var aberto by rememberSaveable { mutableStateOf(false) }
    Linha(titulo, descricao, Modifier.clickable(ativo, role = Role.DropdownList) { aberto = true }, ativo) {
        Row(Modifier.widthIn(max = 180.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            Text(opcoes.firstOrNull { it.first == valor }?.second ?: nenhum, Modifier.weight(1f, false), c.cor, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Seta(c.apagado, 0f, Modifier.padding(end = 4.dp))
        }
    }
    if (aberto) Folha(titulo, dica, nenhum, opcoes, valor, { aberto = false }, muda)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> Folha(titulo: String, dica: String, nenhum: String, opcoes: List<Pair<T, String>>, valor: T?, fecha: () -> Unit, muda: (T?) -> Unit) {
    val c = LocalCores.current
    val foco = LocalFocusManager.current
    val escopo = rememberCoroutineScope()
    val folha = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var texto by rememberSaveable { mutableStateOf("") }
    val vistas = remember(texto, opcoes) {
        if (texto.isBlank()) listOf<Pair<T?, String>>(null to nenhum) + opcoes else opcoes.filter { acha(it.second, texto) }
    }
    val rolagem = rememberLazyListState((vistas.indexOfFirst { it.first == valor } - 2).coerceAtLeast(0))
    LaunchedEffect(texto) { if (texto.isNotBlank()) rolagem.scrollToItem(0) }
    fun escolhe(v: T?) {
        muda(v)
        escopo.launch { folha.hide() }.invokeOnCompletion { fecha() }
    }
    ModalBottomSheet(fecha, sheetState = folha, containerColor = c.alto) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.9f).imePadding().padding(horizontal = 20.dp)) {
            Text(titulo, Modifier.padding(bottom = 12.dp).semantics { heading() }, style = Letra.titulo)
            OutlinedTextField(
                texto, { texto = it }, Modifier.fillMaxWidth(), placeholder = { Text(dica, color = c.apagado) }, singleLine = true, shape = Forma.m,
                leadingIcon = { Icon(painterResource(R.drawable.ic_procura), null, tint = c.apagado) },
                keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, imeAction = ImeAction.Search), keyboardActions = KeyboardActions { foco.clearFocus() },
            )
            if (vistas.isEmpty()) Text(tr("Nada encontrado"), Modifier.padding(vertical = 20.dp), c.apagado)
            LazyColumn(Modifier.weight(1f).padding(top = 8.dp), rolagem) {
                itemsIndexed(vistas) { _, (v, nome) -> Opcao(nome, v == valor) { escolhe(v) } }
            }
        }
    }
}

@Composable
private fun Opcao(nome: String, atual: Boolean, faz: () -> Unit) {
    val c = LocalCores.current
    Box(Modifier.fillMaxWidth().clip(Forma.m).selectable(atual, role = Role.RadioButton, onClick = faz).heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 8.dp), Alignment.CenterStart) {
        Text(nome, color = if (atual) c.cor else c.tinta, fontWeight = if (atual) FontWeight.SemiBold else FontWeight.Normal)
    }
}
