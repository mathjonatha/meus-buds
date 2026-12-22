package br.meusbuds.fone

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import br.meusbuds.nucleo.Canal
import br.meusbuds.nucleo.Leitor
import br.meusbuds.nucleo.Quadro
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

class Linha(
    private val canal: Canal,
    private val escopo: CoroutineScope,
    private val aoAbrir: () -> Unit,
    private val aoReceber: (Quadro) -> Unit,
    private val aoFechar: (String) -> Unit,
) {
    private var tomada: BluetoothSocket? = null
    private var trabalho: Job? = null
    var aberta = false
        private set

    fun liga(d: BluetoothDevice) {
        if (trabalho?.isActive == true) return
        trabalho = escopo.launch {
            for (espera in ESPERAS.asSequence() + generateSequence { ESPERAS.last() }) {
                conversa(d)
                delay(espera)
            }
        }
    }

    fun desliga() {
        trabalho?.cancel()
        trabalho = null
        fecha()
    }

    private fun fecha() {
        aberta = false
        tomada?.let { runCatching { it.close() } }
        tomada = null
    }

    @SuppressLint("MissingPermission")
    private suspend fun conversa(d: BluetoothDevice) {
        val motivo = try {
            val t = d.createRfcommSocketToServiceRecord(canal.uuid).also { tomada = it }
            withContext(Dispatchers.IO) { t.connect() }
            aberta = true
            aoAbrir()
            val leitor = Leitor(canal)
            val b = ByteArray(2048)
            while (true) {
                val n = withContext(Dispatchers.IO) { t.inputStream.read(b) }
                if (n < 0) break
                leitor.alimenta(b, n).forEach(aoReceber)
            }
            "fim"
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            e.message ?: "erro"
        } catch (e: SecurityException) {
            "sem permissão"
        }
        fecha()
        aoFechar(motivo)
    }

    suspend fun envia(quadro: ByteArray): Boolean = withContext(Dispatchers.IO) {
        runCatching { tomada!!.outputStream.write(quadro) }.isSuccess
    }

    private companion object {
        val ESPERAS = longArrayOf(1_000, 2_000, 4_000, 8_000, 15_000, 30_000).toList()
    }
}
