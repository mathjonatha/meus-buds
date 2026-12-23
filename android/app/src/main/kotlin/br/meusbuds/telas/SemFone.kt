package br.meusbuds.telas

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.meusbuds.fone.Situacao
import br.meusbuds.fone.bluetoothLigado
import br.meusbuds.fone.fonePareado
import br.meusbuds.nucleo.Etapa
import br.meusbuds.pecas.Botao
import br.meusbuds.permissao.pedido
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr

@Composable
fun SemFone(s: Situacao) {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val lugar = lugarGuardado()
    val perto = pedido(Etapa.Bluetooth)
    val semPermissao = perto.liberado.falta(Etapa.Bluetooth)
    val bluetooth = { ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
    val (titulo, texto) = when {
        semPermissao -> tr("Falta permitir") to tr("É assim que o app conversa com os fones. Sem isso, só dá para ver a demonstração")
        !ctx.bluetoothLigado -> tr("O Bluetooth está desligado") to tr("Ligue para encontrar seus fones.")
        ctx.fonePareado() == null -> tr("Pareie os fones primeiro") to tr("Com os fones no estojo aberto, segure o botão de trás por 3 segundos.")
        s == Situacao.Chamando -> tr("Chamando os fones…") to tr("Leva alguns segundos.")
        s == Situacao.Conectando -> tr("Conectando…") to tr("Lendo os ajustes do fone.")
        s == Situacao.Ocupado -> tr("Outro app está usando os fones") to tr("Feche o Galaxy Wearable. O app tenta de novo sozinho.")
        else -> tr("Fones desconectados") to tr("Tire-os do estojo perto do {0}.", APARELHO)
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 20.dp), Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = Letra.titulo)
        Text(texto, color = LocalCores.current.apagado)
        if (s != Situacao.Desconectado) return@Column
        TextButton({ fone.demonstra(true) }, contentPadding = PaddingValues(0.dp)) { Text(tr("Conhecer o app sem os fones"), color = LocalCores.current.cor) }
        Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(10.dp)) {
            if (semPermissao) Botao(if (perto.deVez) tr("Abrir configurações") else tr("Permitir"), cheio = true, faz = perto.pede)
            else {
                if (ctx.bluetoothLigado && ctx.fonePareado() != null) Botao(tr("Conectar agora"), cheio = true) { fone.trazAudio() }
                Botao(tr("Abrir Bluetooth"), faz = bluetooth)
            }
        }
        lugar?.let { VistosPorUltimo(it) }
    }
}
