package br.meusbuds.telas

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import br.meusbuds.R
import br.meusbuds.atualiza.Atualizacao
import br.meusbuds.atualiza.Atualizador
import br.meusbuds.atualiza.versaoDoApp
import br.meusbuds.pecas.Botao
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr

const val PROJETO = "https://github.com/mathjonatha/meus-buds"

fun Context.abrePagina(endereco: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, endereco.toUri())) }
}

private fun novidadesDe(versao: String?) = "$PROJETO/releases/" + if (versao == null) "latest" else "tag/v$versao"

@Composable
fun Versao() {
    val ctx = LocalContext.current
    val c = LocalCores.current
    val s by Atualizador.situacao.collectAsState()
    var pergunta by remember { mutableStateOf<String?>(null) }
    val texto = when (val a = s) {
        Atualizacao.Parada -> tr("Verificar atualização")
        Atualizacao.Procurando -> tr("Procurando…")
        Atualizacao.EmDia -> tr("Está atualizado")
        is Atualizacao.Baixando -> tr("Baixando, {0}%", a.porcento)
        is Atualizacao.Pronta -> tr("Atualizar para {0}", a.versao)
        is Atualizacao.NoGithub -> tr("Baixar pelo GitHub")
        is Atualizacao.Falhou -> a.motivo
    }
    val parado = s != Atualizacao.Procurando && s !is Atualizacao.Baixando
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(c.alto)
            .clickable(parado, role = Role.Button) {
                when (val a = s) {
                    is Atualizacao.Pronta -> pergunta = a.versao
                    is Atualizacao.NoGithub -> ctx.abrePagina(novidadesDe(a.versao))
                    else -> Atualizador.verifica(ctx)
                }
            }.padding(horizontal = 18.dp, vertical = 16.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_versao), null, Modifier.size(28.dp), c.tinta)
        Column {
            Text(tr("Versão {0}", remember { ctx.versaoDoApp }), color = c.tinta)
            Text(texto, color = if (s is Atualizacao.Falhou) c.alerta else c.cor, style = Letra.nota)
        }
    }
    pergunta?.let { Pergunta(it) { pergunta = null } }
}

@Composable
private fun Pergunta(versao: String, fecha: () -> Unit) {
    val ctx = LocalContext.current
    val c = LocalCores.current
    val pode = ctx.packageManager.canRequestPackageInstalls()
    AlertDialog(
        fecha, containerColor = c.alto,
        title = { Text(tr("Versão {0} pronta", versao)) },
        text = {
            Column {
                Text(if (pode) tr("O app fecha por alguns segundos e volta sozinho.") else tr("Permita que o Meus Buds instale a própria atualização."))
                TextButton({ ctx.abrePagina(novidadesDe(versao)) }) { Text(tr("Ver novidades"), color = c.cor) }
            }
        },
        confirmButton = {
            Botao(if (pode) tr("Atualizar agora") else tr("Permitir"), cheio = true) {
                if (pode) Atualizador.instala(ctx) else runCatching {
                    ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${ctx.packageName}".toUri()))
                }
                fecha()
            }
        },
        dismissButton = { Botao(tr("Depois"), faz = fecha) },
    )
}
