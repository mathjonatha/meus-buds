package br.meusbuds.pecas

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.nome
import br.meusbuds.visual.tr

@Composable
fun Secao(titulo: String, modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) = Column(modifier.fillMaxWidth().padding(top = 28.dp)) {
    Text(titulo, Modifier.padding(bottom = 4.dp).semantics { heading() }, style = Letra.titulo)
    conteudo()
}

@Composable
fun Linha(
    titulo: String, descricao: String? = null, modifier: Modifier = Modifier, ativo: Boolean = true, abaixo: (@Composable () -> Unit)? = null,
    controle: @Composable RowScope.() -> Unit,
) {
    val c = LocalCores.current
    Column(modifier.alpha(if (ativo) 1f else .45f)) {
        val folga = Modifier.padding(top = 8.dp, bottom = if (abaixo == null) 8.dp else 0.dp)
        Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).then(folga), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(titulo)
                descricao?.let { Text(it, color = c.apagado, style = Letra.nota) }
                abaixo?.invoke()
            }
            CompositionLocalProvider(LocalNaLinha provides true) { controle() }
        }
        HorizontalDivider(color = c.fio)
    }
}

@Composable
fun Chave(titulo: String, descricao: String? = null, ligado: Boolean, ativo: Boolean = true, muda: (Boolean) -> Unit) {
    val c = LocalCores.current
    val toque = LocalHapticFeedback.current
    Linha(titulo, descricao, Modifier.toggleable(ligado, enabled = ativo, role = Role.Switch) {
        toque.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        muda(it)
    }, ativo) {
        Interruptor(ligado)
    }
}

@Composable
fun Marca(titulo: String, descricao: String? = null, marcado: Boolean, ativo: Boolean = true, unica: Boolean = false, muda: (Boolean) -> Unit) {
    val toque = LocalHapticFeedback.current
    Linha(titulo, descricao, Modifier.toggleable(marcado, enabled = ativo, role = if (unica) Role.RadioButton else Role.Checkbox) {
        toque.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        muda(it)
    }, ativo) {
        if (unica) MarcadorUnico(marcado) else Marcador(marcado)
    }
}

@Composable
fun <T> Escolha(
    titulo: String, opcoes: List<Pair<T, String>>, valor: T, ativo: Boolean = true, descricao: String? = null, amostra: ((T) -> Color)? = null, muda: (T) -> Unit,
) {
    val c = LocalCores.current
    var aberto by remember { mutableStateOf(false) }
    val vira by animateFloatAsState(if (aberto) 180f else 0f, label = "seta")
    Linha(titulo, descricao, Modifier.clickable(ativo, role = Role.DropdownList) { aberto = true }, ativo) {
        Box {
            Row(Modifier.widthIn(max = 220.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
                amostra?.let { Amostra(it(valor)) }
                Text(opcoes.nome(valor).ifEmpty { tr("Escolher") }, Modifier.weight(1f, false), c.cor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Seta(c.apagado, vira, Modifier.padding(end = 4.dp))
            }
            Box(Modifier.align(Alignment.BottomEnd)) {
                DropdownMenu(aberto, { aberto = false }) {
                    opcoes.forEach { (v, texto) -> Opcao(texto, v == valor, amostra?.invoke(v)) { aberto = false; muda(v) } }
                }
            }
        }
    }
}

@Composable
private fun Amostra(cor: Color) = Box(Modifier.size(16.dp).background(cor, CircleShape))

@Composable
private fun Opcao(texto: String, atual: Boolean, cor: Color?, faz: () -> Unit) {
    val c = LocalCores.current
    DropdownMenuItem(
        { Text(texto, color = if (atual) c.cor else c.tinta, fontWeight = if (atual) FontWeight.SemiBold else FontWeight.Normal) },
        onClick = faz, modifier = Modifier.semantics { selected = atual }, leadingIcon = cor?.let { { Amostra(it) } },
    )
}

@Composable
fun Quando(sim: Boolean, conteudo: @Composable ColumnScope.() -> Unit) = AnimatedVisibility(sim) { Column(content = conteudo) }
