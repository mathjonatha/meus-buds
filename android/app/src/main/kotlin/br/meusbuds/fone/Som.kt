package br.meusbuds.fone

import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.Context
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@SuppressLint("MissingPermission")
class Som(private val ctx: Context) {
    suspend fun ligadoA(d: BluetoothDevice) = com { it.getConnectionState(d) == BluetoothProfile.STATE_CONNECTED } ?: false

    suspend fun chama(d: BluetoothDevice) = com { p ->
        runCatching { BluetoothA2dp::class.java.getMethod("connect", BluetoothDevice::class.java).invoke(p, d) == true }
            .getOrDefault(false)
    } ?: false

    private suspend fun <T> com(faz: (BluetoothProfile) -> T): T? {
        val adaptador = ctx.adaptador?.takeIf { ctx.podeUsarBluetooth && it.isEnabled } ?: return null
        return withTimeoutOrNull(3000) {
            suspendCancellableCoroutine { c ->
                val ouvinte = object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(perfil: Int, p: BluetoothProfile) {
                        val r = faz(p)
                        adaptador.closeProfileProxy(perfil, p)
                        if (c.isActive) c.resume(r)
                    }

                    override fun onServiceDisconnected(perfil: Int) = Unit
                }
                if (!adaptador.getProfileProxy(ctx, ouvinte, BluetoothProfile.A2DP)) c.resume(null)
            }
        }
    }
}
