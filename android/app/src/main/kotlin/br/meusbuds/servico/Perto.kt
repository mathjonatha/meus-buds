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
import br.meusbuds.config.Acao
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import br.meusbuds.fone.adaptador
import br.meusbuds.fone.fonePareado
import br.meusbuds.nucleo.Anuncio
import br.meusbuds.popup.Cartao
import br.meusbuds.popup.JanelaCartao
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.tr

class Perto : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val config = ctx.fone.preferencias.config.value
        if (!config.proximidade || JanelaPrincipal.naTela || ctx.fone.situacao.value != Situacao.Desconectado) return
        val achados = IntentCompat.getParcelableArrayListExtra(i, BluetoothLeScanner.EXTRA_LIST_SCAN_RESULT, ScanResult::class.java) ?: return
        val pareado = ctx.fonePareado() != null
        val a = achados.filter { it.rssi >= if (pareado) ALCANCE else AO_LADO }.firstNotNullOfOrNull { r ->
            r.scanRecord?.bytes?.let(Anuncio::le)
        } ?: return
        if (!a.convida && !(a.emUso && config.avisarEmUso)) return
        val agora = System.currentTimeMillis()
        val sumiu = agora - ultimo > AUSENCIA
        ultimo = agora
        if (!sumiu) return
        val espera = goAsync()
        ctx.fone.seForaDaqui(depois = espera::finish) { convida(ctx, a, pareado) }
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
        private const val AUSENCIA = 3 * 60_000L
        private var ultimo = 0L

        fun permitido(ctx: Context) = ctx.checkSelfPermission(BLUETOOTH_SCAN) == PERMISSION_GRANTED

        @SuppressLint("MissingPermission")
        fun confere(ctx: Context) {
            val radio = ctx.adaptador?.bluetoothLeScanner?.takeIf { permitido(ctx) } ?: return
            val aviso = PendingIntent.getBroadcast(ctx, 0, Intent(ctx, Perto::class.java), PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            radio.stopScan(aviso)
            if (!ctx.fone.preferencias.config.value.proximidade) return
            val filtro = ScanFilter.Builder().setDeviceName(Anuncio.NOME).build()
            val modo = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_POWER).build()
            val r = radio.startScan(listOf(filtro), modo, aviso)
            if (r != 0) ctx.fone.diario.escreve("não foi possível escutar o fone por perto: $r")
        }
    }
}

class AoLigarCelular : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) = Perto.confere(ctx)
}
