package br.meusbuds.servico

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.meusbuds.fone.aparelho
import br.meusbuds.fone.ehOFone
import br.meusbuds.fone.podeUsarBluetooth

class AoConectar : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        if (i.action != BluetoothDevice.ACTION_ACL_CONNECTED || !ctx.podeUsarBluetooth) return
        val d = i.aparelho ?: return
        if (ehOFone(d)) ServicoFone.liga(ctx)
    }
}
