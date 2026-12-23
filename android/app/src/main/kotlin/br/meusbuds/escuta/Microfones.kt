package br.meusbuds.escuta

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.marca
import br.meusbuds.visual.tr

data class Microfone(val chave: String, val nome: String, val aparelho: AudioDeviceInfo)

private val DESTE get() = APARELHO.replaceFirstChar(Char::uppercase)
private val DO_CELULAR = setOf(AudioDeviceInfo.TYPE_BUILTIN_MIC)
private val EXTERNOS = mapOf(
    AudioDeviceInfo.TYPE_USB_DEVICE to "USB", AudioDeviceInfo.TYPE_USB_HEADSET to "USB", AudioDeviceInfo.TYPE_USB_ACCESSORY to "USB",
    AudioDeviceInfo.TYPE_WIRED_HEADSET to marca("com fio"), AudioDeviceInfo.TYPE_LINE_ANALOG to marca("com fio"),
)

fun Context.microfones(): List<Microfone> = audio.getDevices(AudioManager.GET_DEVICES_INPUTS).mapNotNull { d ->
    when (d.type) {
        in DO_CELULAR -> Microfone("celular${d.address}", if (d.address == "back") tr("{0}, atrás", DESTE) else DESTE, d)
        in EXTERNOS -> Microfone("externo${d.type}${d.productName}", "${d.productName} (${tr(EXTERNOS.getValue(d.type))})", d)
        else -> null
    }
}.distinctBy { it.chave }

fun Context.saidaDoFone(): AudioDeviceInfo? =
    audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS).firstOrNull { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP }

val Context.audio: AudioManager get() = getSystemService(AudioManager::class.java)
