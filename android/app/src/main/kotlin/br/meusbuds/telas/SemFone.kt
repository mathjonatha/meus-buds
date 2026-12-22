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
import br.meusbuds.pecas.Botao
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores

@Composable
fun SemFone(s: Situacao) {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val bluetooth = { ctx.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }
    val (titulo, texto) = when {
        !ctx.bluetoothLigado -> "O Bluetooth está desligado" to "Ligue para encontrar seus fones."
        ctx.fonePareado() == null -> "Pareie os fones primeiro" to "Com os fones no estojo aberto, segure o botão de trás por 3 segundos."
        s == Situacao.Chamando -> "Chamando os fones…" to "Leva alguns segundos."
        s == Situacao.Conectando -> "Conectando…" to "Lendo os ajustes do fone."
        s == Situacao.Ocupado -> "Outro app está usando os fones" to "Feche o Galaxy Wearable. O app tenta de novo sozinho."
        else -> "Fones desconectados" to "Tire-os do estojo perto do $APARELHO."
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 20.dp), Arrangement.spacedBy(4.dp)) {
        Text(titulo, style = Letra.titulo)
        Text(texto, color = LocalCores.current.apagado)
        if (s != Situacao.Desconectado) return@Column
        TextButton({ fone.demonstra(true) }, contentPadding = PaddingValues(0.dp)) { Text("Conhecer o app sem os fones", color = LocalCores.current.cor) }
        Row(Modifier.padding(top = 12.dp), Arrangement.spacedBy(10.dp)) {
            if (ctx.bluetoothLigado && ctx.fonePareado() != null) Botao("Conectar agora", cheio = true) { fone.trazAudio() }
            Botao("Abrir Bluetooth", faz = bluetooth)
        }
    }
}
