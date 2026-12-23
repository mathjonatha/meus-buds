package br.meusbuds.telas

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.meusbuds.config.Curva
import br.meusbuds.fone.Fone
import br.meusbuds.nucleo.Campos
import br.meusbuds.nucleo.CurvaDeFora
import br.meusbuds.nucleo.CurvaPorLink
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Equalizador
import br.meusbuds.pecas.Ficha
import br.meusbuds.pecas.Fileira
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr
import kotlinx.coroutines.flow.MutableStateFlow

object CurvaRecebida {
    val atual = MutableStateFlow<CurvaDeFora?>(null)

    fun abre(texto: String?) {
        CurvaPorLink.le(texto)?.let { atual.value = it }
    }
}

private fun Fone.salva(nome: String, bandas: List<Int>) = preferencias.muda { copy(curvas = curvas.filterNot { it.nome == nome } + Curva(nome, bandas)) }

private fun Context.envia(c: Curva) {
    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, CurvaPorLink.faz(c.nome, c.bandas))
    startActivity(Intent.createChooser(i, null))
}

private fun Context.colado() = getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()

@Composable
fun Curvas() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val c = LocalCores.current
    val e = estadoDoFone()
    val curvas = preferencias().curvas
    var salvando by remember { mutableStateOf(false) }
    if (curvas.isNotEmpty()) Fileira(Modifier.padding(top = 8.dp), segue = false) {
        curvas.forEach { curva -> CurvaSalva(curva, e.ajustes.eq == 7 && e.ajustes.eqBandas == curva.bandas) }
    }
    Row(Modifier.offset(x = (-12).dp)) {
        if (e.sincronizado && e.ajustes.eq == 7 && e.ajustes.eqBandas != null) {
            TextButton({ salvando = true }) { Text(tr("Salvar esta curva"), color = c.cor) }
        }
        TextButton({
            val achada = CurvaPorLink.le(ctx.colado())
            if (achada == null) fone.avisa(tr("Copie antes o link de uma curva do Meus Buds.")) else CurvaRecebida.atual.value = achada
        }) { Text(tr("Colar link de curva"), color = c.cor) }
    }
    if (salvando) NovaCurva(CurvaDeFora("", e.ajustes.eqBandas.orEmpty()), daqui = true) { salvando = false }
}

@Composable
private fun CurvaSalva(curva: Curva, ligada: Boolean) {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    var aberto by remember { mutableStateOf(false) }
    Column {
        Ficha(curva.nome, ligada) { aberto = true }
        DropdownMenu(aberto, { aberto = false }) {
            DropdownMenuItem({ Text(tr("Usar")) }, { aberto = false; fone.ajusta(Campos.eqBandas, curva.bandas) })
            DropdownMenuItem({ Text(tr("Enviar link")) }, { aberto = false; ctx.envia(curva) })
            DropdownMenuItem({ Text(tr("Apagar"), color = LocalCores.current.alerta) }, { aberto = false; fone.preferencias.muda { copy(curvas = curvas - curva) } })
        }
    }
}

@Composable
fun CurvaQueChegou() {
    val recebida by CurvaRecebida.atual.collectAsState()
    recebida?.let { NovaCurva(it, daqui = false) { CurvaRecebida.atual.value = null } }
}

@Composable
private fun NovaCurva(curva: CurvaDeFora, daqui: Boolean, fecha: () -> Unit) {
    val fone = LocalFone.current
    val c = LocalCores.current
    val ligado = estadoDoFone().sincronizado
    val existentes = preferencias().curvas
    var nome by remember(curva) { mutableStateOf(curva.nome) }
    val limpo = nome.trim()
    AlertDialog(
        fecha, containerColor = c.alto,
        title = { Text(if (daqui) tr("Salvar esta curva") else tr("Adicionar curva")) },
        text = {
            Column {
                Equalizador(curva.bandas, Modifier.padding(bottom = 16.dp))
                OutlinedTextField(nome, { nome = it.take(CurvaPorLink.NOME_MAXIMO) }, label = { Text(tr("Nome desta curva")) }, singleLine = true)
                if (existentes.any { it.nome == limpo }) Text(tr("Já existe uma curva com esse nome. Ela será trocada."), Modifier.padding(top = 8.dp), c.apagado, style = Letra.nota)
                if (!daqui && ligado) TextButton({ fone.salva(limpo, curva.bandas); fone.ajusta(Campos.eqBandas, curva.bandas); fecha() }, enabled = limpo.isNotEmpty()) {
                    Text(tr("Salvar e usar"), color = c.cor)
                }
            }
        },
        confirmButton = { Botao(tr("Salvar"), cheio = true, ativo = limpo.isNotEmpty()) { fone.salva(limpo, curva.bandas); fecha() } },
        dismissButton = { Botao(tr("Cancelar"), faz = fecha) },
    )
}
