package br.meusbuds.teste

import android.annotation.SuppressLint
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import br.meusbuds.fone
import br.meusbuds.fone.adaptador
import br.meusbuds.nucleo.Anuncio

class TesteDeRadio : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(ctx: Context, i: Intent) {
        val radio = ctx.adaptador?.bluetoothLeScanner ?: return
        val nome = ScanFilter.Builder().setDeviceName(Anuncio.NOME).build()
        val marca = ScanFilter.Builder().setManufacturerData(SAMSUNG, byteArrayOf()).build()
        val vazio = ScanFilter.Builder().build()
        val espera = goAsync()
        val testes = listOf(
            Triple("filtro pelo nome", nome, true), Triple("filtro só da marca", marca, true),
            Triple("sem filtro", vazio, true), Triple("sem filtro, estendido", vazio, false),
        ).map { (titulo, filtro, antigo) ->
            val ouvidos = mutableMapOf<String, Int>()
            val cb = object : ScanCallback() {
                override fun onScanResult(tipo: Int, r: ScanResult) {
                    val d = r.scanRecord?.getManufacturerSpecificData(SAMSUNG)
                    val chave = if (d == null) "outros" else "Samsung antigo=${r.isLegacy} ${r.device.address.takeLast(5)} ${r.scanRecord!!.bytes.dropLastWhile { it == 0.toByte() }.joinToString("") { "%02X".format(it) }}"
                    ouvidos.merge(chave, 1, Int::plus)
                }

                override fun onScanFailed(erro: Int) { ouvidos["falhou $erro"] = 1 }
            }
            radio.startScan(listOf(filtro), ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).setLegacy(antigo).build(), cb)
            Triple(titulo, cb, ouvidos)
        }
        Handler(Looper.getMainLooper()).postDelayed({
            testes.forEach { (titulo, cb, ouvidos) ->
                radio.stopScan(cb)
                ctx.fone.diario.escreve("rádio, $titulo: ${ouvidos.entries.sortedBy { it.key == "outros" }.take(6)}")
            }
            espera.finish()
        }, 8000)
    }

    private companion object {
        const val SAMSUNG = 0x0075
    }
}
