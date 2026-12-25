package br.meusbuds.servico

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import br.meusbuds.fone.aparelho
import br.meusbuds.fone.ehOFone
import br.meusbuds.fone.podeUsarBluetooth

class AoConectar : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        if (i.action != BluetoothDevice.ACTION_ACL_CONNECTED || !ctx.podeUsarBluetooth) return
        val d = i.aparelho ?: return
        if (!ehOFone(d)) return
        val baixaEnergia = i.getIntExtra(BluetoothDevice.EXTRA_TRANSPORT, BluetoothDevice.TRANSPORT_AUTO) == BluetoothDevice.TRANSPORT_LE
        if (!baixaEnergia && ctx.fone.situacao.value != Situacao.Conectado) ctx.fone.avisados.outraConexao()
        ServicoFone.liga(ctx)
    }
}
