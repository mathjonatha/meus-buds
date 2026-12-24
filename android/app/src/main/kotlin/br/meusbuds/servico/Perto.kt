package br.meusbuds.servico

import android.Manifest.permission.BLUETOOTH_SCAN
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import androidx.core.content.IntentCompat
import br.meusbuds.JanelaPrincipal
import br.meusbuds.atualiza.Atualizador
import br.meusbuds.atualiza.Procura
import br.meusbuds.config.Acao
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import br.meusbuds.fone.adaptador
import br.meusbuds.fone.bluetoothLigado
import br.meusbuds.fone.fonePareado
import br.meusbuds.fone.podeUsarBluetooth
import br.meusbuds.nucleo.Anuncio
import br.meusbuds.popup.Cartao
import br.meusbuds.popup.JanelaCartao
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class Perto : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val config = ctx.fone.preferencias.config.value
        if (!config.escutaPorPerto || ctx.fone.situacao.value != Situacao.Desconectado) return
        val achados = IntentCompat.getParcelableArrayListExtra(i, BluetoothLeScanner.EXTRA_LIST_SCAN_RESULT, ScanResult::class.java) ?: return
        val pareado = ctx.fonePareado() != null
        val (sinal, a) = achados.sortedByDescending { it.rssi }.firstNotNullOfOrNull { r -> r.scanRecord?.bytes?.let(Anuncio::le)?.let { r.rssi to it } } ?: return
        val aoLado = sinal >= if (pareado) ALCANCE else AO_LADO
        val espera = goAsync()
        escopo.launch {
            try {
                if (pareado && sinal >= ALCANCE_DO_PLAY) {
                    ChamaAoTocar.ouviu(sinal)
                    if (ChamaAoTocar.tenta(ctx)) return@launch
                }
                val oferece = aoLado && config.proximidade && !JanelaPrincipal.naTela && (a.convida || a.emUso && config.avisarEmUso)
                if (oferece && apareceuAgora() && ctx.fone.foraDaqui()) convida(ctx, a, pareado)
            } finally {
                espera.finish()
            }
        }
    }

    private fun apareceuAgora(): Boolean {
        val agora = System.currentTimeMillis()
        return (agora - ultimo > AUSENCIA).also { ultimo = agora }
    }

    private fun convida(ctx: Context, a: Anuncio, pareado: Boolean) {
        ctx.fone.diario.escreve("fone por perto: em uso ${a.emUso}")
        val cartao = if (!pareado) Cartao.SemPar else if (a.emUso) Cartao.PertoEmUso else Cartao.PertoLivre
        if (!JanelaCartao.mostra(ctx, cartao)) {
            Notificacao(ctx).mostra(2, tr("Seus Buds4 Pro estão por perto"), tr("Toque para trazer para este {0}", APARELHO), tr("Trazer para cá") to Acao.Trazer)
        }
    }

    companion object {
        private const val ALCANCE = -72
        private const val AO_LADO = -62
        private const val ALCANCE_DO_PLAY = -90
        private const val AUSENCIA = 3 * 60_000L
        private var ultimo = 0L
        private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Main)

        fun permitido(ctx: Context) = ctx.checkSelfPermission(BLUETOOTH_SCAN) == PERMISSION_GRANTED

        fun confere(ctx: Context) {
            if (!permitido(ctx) || !ctx.bluetoothLigado) return
            runCatching { escuta(ctx) }.onFailure { ctx.fone.diario.escreve("a escuta por perto falhou: ${it.message}") }
        }

        @SuppressLint("MissingPermission")
        private fun escuta(ctx: Context) {
            val radio = ctx.adaptador?.bluetoothLeScanner ?: return
            val aviso = PendingIntent.getBroadcast(ctx, 0, Intent(ctx, Perto::class.java), PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            radio.stopScan(aviso)
            if (!ctx.fone.preferencias.config.value.escutaPorPerto) return
            val filtro = ScanFilter.Builder().setDeviceName(Anuncio.NOME).build()
            val modo = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_POWER).build()
            val r = radio.startScan(listOf(filtro), modo, aviso)
            if (r != 0) ctx.fone.diario.escreve("não foi possível escutar o fone por perto: $r")
        }
    }
}

class AoLigarCelular : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        Perto.confere(ctx)
        Procura.agenda(ctx)
        if (i.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        Atualizador.confereTroca(ctx)
        if (ctx.podeUsarBluetooth) ServicoFone.liga(ctx)
    }
}
