package br.meusbuds.servico

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import br.meusbuds.fone.fonePareado
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val MUSICA = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build()
private val SEM_FIO = setOf(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET)
private val COM_FIO = setOf(AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET)

fun AudioManager.saidas() = callbackFlow {
    val aviso = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(d: Array<out AudioDeviceInfo>) { trySend(Unit) }
        override fun onAudioDevicesRemoved(d: Array<out AudioDeviceInfo>) { trySend(Unit) }
    }
    registerAudioDeviceCallback(aviso, Handler(Looper.getMainLooper()))
    awaitClose { unregisterAudioDeviceCallback(aviso) }
}

fun AudioManager.emChamada() = callbackFlow {
    val aviso = AudioManager.OnModeChangedListener { trySend(it) }
    addOnModeChangedListener(Dispatchers.Default.asExecutor(), aviso)
    trySend(mode)
    awaitClose { removeOnModeChangedListener(aviso) }
}.map { it == AudioManager.MODE_IN_CALL || it == AudioManager.MODE_IN_COMMUNICATION }.distinctUntilChanged()

fun AudioManager.saiPelosFones(ctx: Context): Boolean {
    val endereco = ctx.fonePareado()?.address ?: return false
    if (Build.VERSION.SDK_INT >= 33) {
        return getAudioDevicesForAttributes(MUSICA).any { it.type in SEM_FIO && it.address.equals(endereco, true) }
    }
    val saidas = getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    return saidas.none { it.type in COM_FIO } && saidas.any { it.type in SEM_FIO && it.address.equals(endereco, true) }
}
