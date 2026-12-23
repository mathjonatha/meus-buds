package br.meusbuds.telas

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import br.meusbuds.config.Config
import br.meusbuds.nucleo.Etapa
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Chave
import br.meusbuds.pecas.Linha
import br.meusbuds.permissao.liberado
import br.meusbuds.permissao.pedido
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolhaDePermissao(e: Etapa, concedida: () -> Unit, fecha: () -> Unit) {
    val c = LocalCores.current
    val pedido = pedido(e)
    val falta = pedido.liberado.falta(e)
    LaunchedEffect(falta) { if (!falta) concedida() }
    if (!falta) return
    ModalBottomSheet(fecha, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = c.alto) {
        PassoDePermissao(e, pedido, false, fecha)
    }
}

@Composable
fun ChaveComPermissao(e: Etapa, titulo: String, descricao: String?, le: (Config) -> Boolean, poe: Config.(Boolean) -> Config) {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    var pedindo by rememberSaveable { mutableStateOf(false) }
    fun muda(liga: Boolean) { fone.preferencias.muda { poe(liga) } }
    Chave(titulo, descricao, le(preferencias())) { liga ->
        if (liga && ctx.liberado().falta(e)) pedindo = true else muda(liga)
    }
    if (pedindo) FolhaDePermissao(e, { pedindo = false; muda(true) }) { pedindo = false }
}

@Composable
fun FaltaPermitir(e: Etapa, titulo: String, descricao: String) {
    var pedindo by rememberSaveable { mutableStateOf(false) }
    Linha(titulo, descricao) { Botao(tr("Permitir"), cheio = true) { pedindo = true } }
    if (pedindo) FolhaDePermissao(e, { pedindo = false }) { pedindo = false }
}
