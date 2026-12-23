package br.meusbuds.servico

import android.app.PendingIntent
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import androidx.core.content.ContextCompat
import androidx.compose.runtime.snapshotFlow
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import br.meusbuds.atualiza.Atualizador
import br.meusbuds.config.Acao
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import br.meusbuds.fone.aparelho
import br.meusbuds.fone.ehOFone
import br.meusbuds.nucleo.Estado
import br.meusbuds.widget.WidgetFone
import br.meusbuds.visual.Idioma
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ServicoFone : LifecycleService() {
    private val notificacao by lazy { Notificacao(this) }
    private val mudo by lazy { Mudo(this) }
    private var naFrente = false
    private var visivel = false
    private var despedida: Job? = null

    private val eventos = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, i: Intent) {
            when (i.action) {
                BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                    val d = i.aparelho?.takeIf(::ehOFone) ?: return
                    when (i.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)) {
                        BluetoothProfile.STATE_CONNECTED -> fone.conectou(d)
                        BluetoothProfile.STATE_DISCONNECTED -> fone.perdeuSom(d)
                    }
                }
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> i.aparelho?.let(fone::desconectou)
                BluetoothAdapter.ACTION_STATE_CHANGED ->
                    if (i.getIntExtra(BluetoothAdapter.EXTRA_STATE, 0) != BluetoothAdapter.STATE_ON) fone.desconectou(null)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val f = IntentFilter().apply {
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        ContextCompat.registerReceiver(this, eventos, f, ContextCompat.RECEIVER_EXPORTED)
        ReageAMusica(this, fone).observa(lifecycleScope)
        ReageAoFone(this, fone, notificacao).observa(lifecycleScope)
        AjustesDoMomento(this, fone).observa(lifecycleScope)
        mudo.observa()
        Perto.confere(this)
        Atualizador.confereTroca(this)
        lifecycleScope.launch {
            combine(fone.situacao, fone.estado) { s, e -> s to e }.distinctUntilChanged().collectLatest { (s, e) ->
                delay(300)
                mostra(s, e)
                WidgetFone().updateAll(this@ServicoFone)
            }
        }
        lifecycleScope.launch {
            val aparencia = fone.preferencias.config.map { listOf(it.tema, it.destaque, it.alertaBateria, it.corDoFone) }
            combine(aparencia, snapshotFlow { Idioma.atual }) { a, i -> a to i }.distinctUntilChanged().collectLatest {
                notificacao.preparaCanais()
                mostra(fone.situacao.value, fone.estado.value)
                WidgetFone().updateAll(this@ServicoFone)
            }
        }
        lifecycleScope.launch {
            fone.situacao.drop(1).collect { if (it == Situacao.Desconectado) { recolheEm(FONE_SAIU); Mudo.solta(this@ServicoFone) } }
        }
        fone.acorda()
    }

    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        super.onStartCommand(i, flags, id)
        vaiParaFrente()
        recolheEm(ESPERA_O_FONE)
        i?.getStringExtra(ACAO)?.let { nome -> Acao.entries.firstOrNull { it.name == nome } }?.let(fone::age)
        return START_STICKY
    }

    private fun vaiParaFrente() {
        naFrente = runCatching {
            startForeground(
                Notificacao.FIXA, notificacao.doFone(fone.situacao.value, fone.estado.value), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
            )
        }.onFailure { fone.diario.escreve("a notificação não pôde aparecer: ${it.message}") }.isSuccess
    }

    private fun mostra(s: Situacao, e: Estado) {
        if (s != Situacao.Conectado) return
        if (visivel) return notificacao.atualiza(notificacao.doFone(s, e))
        vaiParaFrente()
        visivel = naFrente
    }

    private fun recolheEm(tempo: Long) {
        despedida?.cancel()
        despedida = lifecycleScope.launch {
            delay(tempo)
            if (fone.situacao.value != Situacao.Desconectado) return@launch
            naFrente = false
            visivel = false
            stopForeground(STOP_FOREGROUND_REMOVE)
            delay(DESPEDIDA)
            stopSelf()
        }
    }

    override fun onDestroy() {
        unregisterReceiver(eventos)
        mudo.para()
        super.onDestroy()
    }

    companion object {
        private const val ACAO = "acao"
        private const val FONE_SAIU = 5_000L
        private const val ESPERA_O_FONE = 15_000L
        private const val DESPEDIDA = 10 * 60_000L

        fun liga(ctx: Context, a: Acao? = null) {
            runCatching { ContextCompat.startForegroundService(ctx, pedido(ctx, a)) }
                .onFailure { ctx.fone.diario.escreve("o serviço não pôde iniciar: ${it.message}") }
        }

        fun pede(ctx: Context, a: Acao): PendingIntent =
            PendingIntent.getForegroundService(ctx, a.ordinal, pedido(ctx, a), PendingIntent.FLAG_IMMUTABLE)

        fun pedido(ctx: Context, a: Acao?) = Intent(ctx, ServicoFone::class.java).putExtra(ACAO, a?.name)
    }
}
