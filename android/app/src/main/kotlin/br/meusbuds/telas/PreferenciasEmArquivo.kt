package br.meusbuds.telas

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.CreateDocument
import androidx.activity.result.contract.ActivityResultContracts.OpenDocument
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import br.meusbuds.config.Exportacao
import br.meusbuds.nucleo.Perfil
import br.meusbuds.poeEDevolve
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Linha
import br.meusbuds.servico.Associacao
import br.meusbuds.servico.Perto
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private val TIPOS = arrayOf("application/json", "application/octet-stream", "text/plain")

private suspend fun Context.grava(onde: Uri, texto: String) = withContext(Dispatchers.IO) {
    runCatching { contentResolver.openOutputStream(onde, "wt")!!.use { it.write(texto.encodeToByteArray()) } }.isSuccess
}

private suspend fun Context.traz(de: Uri) = withContext(Dispatchers.IO) {
    runCatching { contentResolver.openInputStream(de)!!.use(Exportacao::le) }.getOrNull()
}

@Composable
fun PreferenciasEmArquivo() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val escopo = rememberCoroutineScope()
    var trazido by remember { mutableStateOf<Exportacao.Trazido?>(null) }
    val exporta = rememberLauncherForActivityResult(CreateDocument("application/json")) { onde ->
        if (onde != null) escopo.launch {
            val salvou = ctx.grava(onde, Exportacao.faz(fone.preferencias.config.value))
            fone.avisa(if (salvou) tr("Preferências exportadas") else tr("Não foi possível salvar o arquivo."))
        }
    }
    val importa = rememberLauncherForActivityResult(OpenDocument()) { de ->
        if (de != null) escopo.launch {
            trazido = ctx.traz(de)
            if (trazido == null) fone.avisa(tr("Este arquivo não é do Meus Buds."))
        }
    }
    Linha(tr("Exportar preferências"), tr("Salva em um arquivo as curvas, os perfis e as escolhas do app")) {
        Botao(tr("Exportar")) { exporta.launch("meus-buds-${LocalDate.now()}.json") }
    }
    Linha(tr("Importar preferências"), tr("Traz de um arquivo feito aqui ou em outro aparelho")) {
        Botao(tr("Importar")) { importa.launch(TIPOS) }
    }
    trazido?.let { t ->
        AlertDialog(
            { trazido = null }, containerColor = LocalCores.current.alto,
            title = { Text(tr("Importar estas preferências?")) },
            text = {
                Text(
                    if (t.mesmaFamilia) tr("As escolhas deste app serão trocadas pelas do arquivo, e as curvas serão somadas às suas. Use só um arquivo que você mesmo exportou.")
                    else tr("Este arquivo veio de outro tipo de aparelho. Só as curvas serão trazidas."),
                )
            },
            confirmButton = {
                Botao(tr("Importar"), cheio = true) {
                    trazido = null
                    escopo.launch {
                        var perfis = emptyList<Perfil>()
                        val associado = Associacao.existe(ctx)
                        fone.preferencias.muda { t.aplica(this, associado).also { perfis = it.perfis } }.join()
                        ctx.poeEDevolve.confere(perfis)
                        Perto.confere(ctx)
                        fone.avisa(tr("Preferências importadas"))
                    }
                }
            },
            dismissButton = { Botao(tr("Cancelar")) { trazido = null } },
        )
    }
}
