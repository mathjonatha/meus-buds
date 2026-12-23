package br.meusbuds.servico

import android.companion.CompanionDeviceService
import android.companion.DevicePresenceEvent
import android.content.ComponentName
import android.content.ServiceConnection
import android.os.Build
import android.os.IBinder
import br.meusbuds.fone.podeUsarBluetooth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class Companhia : CompanionDeviceService() {
    private val amarra = object : ServiceConnection {
        override fun onServiceConnected(nome: ComponentName, servico: IBinder) = Unit
        override fun onServiceDisconnected(nome: ComponentName) = Unit
    }

    override fun onCreate() {
        super.onCreate()
        _segura.value = true
        bindService(ServicoFone.pedido(this, null), amarra, BIND_AUTO_CREATE)
        liga()
    }

    @Deprecated("Deprecated in Java")
    override fun onDeviceAppeared(address: String) {
        if (Build.VERSION.SDK_INT < 36) liga()
    }

    @Deprecated("Deprecated in Java")
    override fun onDeviceDisappeared(address: String) = Unit

    override fun onDevicePresenceEvent(event: DevicePresenceEvent) {
        if (event.event == DevicePresenceEvent.EVENT_BT_CONNECTED) liga()
    }

    override fun onDestroy() {
        _segura.value = false
        unbindService(amarra)
        super.onDestroy()
    }

    private fun liga() {
        if (podeUsarBluetooth) ServicoFone.liga(this)
    }

    companion object {
        private val _segura = MutableStateFlow(false)
        val segura = _segura.asStateFlow()
    }
}
