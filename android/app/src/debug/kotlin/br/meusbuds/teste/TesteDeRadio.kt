package br.meusbuds.teste

import android.annotation.SuppressLint
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import br.meusbuds.fone
import br.meusbuds.fone.adaptador
import br.meusbuds.nucleo.Anuncio
import java.io.File

class TesteDeRadio : BroadcastReceiver() {
    @SuppressLint("MissingPermission")
    override fun onReceive(ctx: Context, i: Intent) {
        val radio = ctx.adaptador?.bluetoothLeScanner ?: return
        val minutos = i.getIntExtra("minutos", 0)
        if (minutos > 0 && i.hasExtra("sinal")) return mede(ctx, radio, minutos)
        if (minutos > 0) return escuta(ctx, radio, minutos)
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

    @SuppressLint("MissingPermission")
    private fun mede(ctx: Context, radio: BluetoothLeScanner, minutos: Int) {
        val arquivo = File(ctx.filesDir, "sinal.csv").apply { writeText("segundo,leituras,mais_forte,media,em_uso,situacao,esquerdo,direito,tela\n") }
        val lidos = mutableListOf<Int>()
        var emUso: Boolean? = null
        val cb = object : ScanCallback() {
            override fun onScanResult(tipo: Int, r: ScanResult) {
                val a = r.scanRecord?.bytes?.let(Anuncio::le) ?: return
                emUso = a.emUso
                lidos += r.rssi
            }
        }
        val filtro = ScanFilter.Builder().setDeviceName(Anuncio.NOME).build()
        radio.startScan(listOf(filtro), ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build(), cb)
        val tela = ctx.getSystemService(PowerManager::class.java)
        val vez = Handler(Looper.getMainLooper())
        repeat(minutos * 60) { n ->
            vez.postDelayed({
                val e = ctx.fone.estado.value
                val media = if (lidos.isEmpty()) "" else lidos.average().toInt().toString()
                val linha = listOf(n + 1, lidos.size, lidos.maxOrNull() ?: "", media, emUso ?: "", ctx.fone.situacao.value, e.esquerdo.lugar, e.direito.lugar, tela.isInteractive)
                arquivo.appendText(linha.joinToString(",") + "\n")
                lidos.clear()
                emUso = null
                if (n == minutos * 60 - 1) radio.stopScan(cb)
            }, (n + 1) * 1000L)
        }
        ctx.fone.diario.escreve("medindo o sinal por $minutos min")
    }

    @SuppressLint("MissingPermission")
    private fun escuta(ctx: Context, radio: BluetoothLeScanner, minutos: Int) {
        val vistos = sortedMapOf<String, Pair<Int, Int>>()
        val cb = object : ScanCallback() {
            override fun onScanResult(tipo: Int, r: ScanResult) {
                val d = r.scanRecord?.getManufacturerSpecificData(SAMSUNG) ?: return
                if (r.rssi < POR_PERTO) return
                val chave = "${r.device.address.takeLast(5)} ${d.joinToString("") { "%02X".format(it) }}"
                val (vezes, forte) = vistos[chave] ?: (0 to r.rssi)
                vistos[chave] = vezes + 1 to maxOf(forte, r.rssi)
            }

            override fun onScanFailed(erro: Int) = ctx.fone.diario.escreve("escuta falhou: $erro")
        }
        val modo = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).setLegacy(false).build()
        radio.startScan(listOf(ScanFilter.Builder().build()), modo, cb)
        val vez = Handler(Looper.getMainLooper())
        repeat(minutos * 2) { n ->
            vez.postDelayed({
                ctx.fone.diario.escreve("escuta ${(n + 1) * 30} s: ${vistos.size} anúncios")
                vistos.forEach { (k, v) -> ctx.fone.diario.escreve("  $k vezes ${v.first} sinal ${v.second}") }
                vistos.clear()
                if (n == minutos * 2 - 1) radio.stopScan(cb)
            }, (n + 1) * 30_000L)
        }
    }

    private companion object {
        const val POR_PERTO = -75
        const val SAMSUNG = 0x0075
    }
}
