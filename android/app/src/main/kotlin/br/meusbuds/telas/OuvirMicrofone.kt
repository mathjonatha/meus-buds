package br.meusbuds.telas

import android.Manifest.permission.RECORD_AUDIO
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import br.meusbuds.escuta.Microfone
import br.meusbuds.escuta.ServicoEscuta
import br.meusbuds.escuta.audio
import br.meusbuds.escuta.microfones
import br.meusbuds.pecas.Chave
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Secao
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.tr

@Composable
fun OuvirMicrofone() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val config = preferencias()
    val ligado = estadoDoFone().sincronizado
    val ouvindo by ServicoEscuta.ouvindo.collectAsState()
    val pede = rememberLauncherForActivityResult(RequestPermission()) { deixou ->
        if (deixou) ServicoEscuta.liga(ctx) else fone.avisa(tr("Sem a permissão de microfone, não há o que ouvir."))
    }
    Secao(tr("Ouvir pelo microfone")) {
        Chave(
            tr("Ouvir o som em volta do {0}", APARELHO),
            if (ouvindo) tr("Ouvindo agora. O som chega com um pequeno atraso") else tr("Deixe o {0} perto do som e ouça de longe, pelo fone", APARELHO),
            ouvindo, ligado,
        ) { quer ->
            when {
                !quer -> ServicoEscuta.desliga(ctx)
                ServicoEscuta.permitida(ctx) -> ServicoEscuta.liga(ctx)
                else -> pede.launch(RECORD_AUDIO)
            }
        }
        val lista = microfonesAgora()
        val escolhido = lista.firstOrNull { it.chave == config.escutaMicrofone } ?: lista.firstOrNull()
        Escolha(tr("Microfone"), lista.map { it.chave to it.nome }, escolhido?.chave.orEmpty()) { fone.preferencias.muda { copy(escutaMicrofone = it) } }
        Nivel(tr("Volume da escuta"), config.escutaVolume, 50..800, 50, formato = { "$it%" }) { fone.preferencias.muda { copy(escutaVolume = it) } }
    }
}

@Composable
private fun microfonesAgora(): List<Microfone> {
    val ctx = LocalContext.current
    var lista by remember { mutableStateOf(ctx.microfones()) }
    DisposableEffect(ctx) {
        val aviso = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(novos: Array<AudioDeviceInfo>) { lista = ctx.microfones() }
            override fun onAudioDevicesRemoved(saiu: Array<AudioDeviceInfo>) { lista = ctx.microfones() }
        }
        ctx.audio.registerAudioDeviceCallback(aviso, null)
        onDispose { ctx.audio.unregisterAudioDeviceCallback(aviso) }
    }
    return lista
}
