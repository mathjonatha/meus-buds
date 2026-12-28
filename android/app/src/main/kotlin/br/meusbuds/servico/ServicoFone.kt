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
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import br.meusbuds.atualiza.Atualizador
import br.meusbuds.config.Acao
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import br.meusbuds.fone.aparelho
import br.meusbuds.fone.ehOFone
import br.meusbuds.lugar.UltimoLugar
import br.meusbuds.momento.SomDoMomento
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.Frente
import br.meusbuds.nucleo.NotificacaoFixa
import br.meusbuds.nucleo.PRAZO_DO_SISTEMA
import br.meusbuds.nucleo.frente
import br.meusbuds.nucleo.naNotificacao
import br.meusbuds.widget.PedidoDoWidget
import br.meusbuds.visual.Idioma
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

class ServicoFone : LifecycleService() {
    private val notificacao by lazy { Notificacao(this) }
    private val mudo by lazy { Mudo(this) }
    private var naFrente = false
    private var visivel = false
    private var frente = Frente.Completa
    private var despedida: Job? = null
    private var segurando = 0
    private var soltaAdiada = false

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
                    if (i.getIntExtra(BluetoothAdapter.EXTRA_STATE, 0) == BluetoothAdapter.STATE_ON) Perto.confere(ctx) else fone.desconectou(null)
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
        val economizador = Economizador(this, fone)
        economizador.observa(lifecycleScope)
        ReageAoFone(this, fone, notificacao, economizador).observa(lifecycleScope)
        AjustesDoMomento(this, fone).observa(lifecycleScope)
        SomDoMomento(this, fone).observa(lifecycleScope)
        AvisoDeModo(this, fone).observa(lifecycleScope)
        SaudeDaBateria.observa(this, fone, lifecycleScope)
        UltimoLugar.observa(this, fone, lifecycleScope, ::segura)
        PerfilPorLugar.observa(this, fone, lifecycleScope)
        mudo.observa()
        Perto.confere(this)
        Atualizador.confereTroca(this)
        frente = decide(null)
        observaFrente()
        lifecycleScope.launch {
            combine(fone.situacao, fone.estado) { s, e -> s to e }.distinctUntilChangedBy { (s, e) -> s to e.naNotificacao() }.collectLatest { (s, e) ->
                delay(300)
                mostra(s, e)
            }
        }
        lifecycleScope.launch {
            val aparencia = fone.preferencias.config.map { listOf(it.tema, it.destaque, it.alertaBateria, it.corDoFone) }
            combine(aparencia, snapshotFlow { Idioma.atual }) { a, i -> a to i }.distinctUntilChanged().collectLatest {
                notificacao.preparaCanais()
                mostra(fone.situacao.value, fone.estado.value)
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
        if (frente == Frente.Solta) solta()
        recolheEm(ESPERA_O_FONE)
        i?.getStringExtra(ACAO)?.let { nome -> Acao.entries.firstOrNull { it.name == nome } }?.let(fone::age)
        i?.let { lifecycleScope.launch { PedidoDoWidget.atende(this@ServicoFone, it) } }
        return START_STICKY
    }

    private fun decide(ligadoHa: Long?) =
        fone.preferencias.config.value.notificacaoFixa.frente(Associacao.existe(this), Companhia.segura.value, ligadoHa)

    private fun observaFrente() = lifecycleScope.launch {
        val ligados = combine(fone.situacao, fone.demonstrando) { s, demonstra -> !demonstra && s != Situacao.Desconectado && s != Situacao.Chamando }
        val escolha = fone.preferencias.config.map { it.notificacaoFixa }.distinctUntilChanged()
            .onEach { Associacao.observa(this@ServicoFone, it == NotificacaoFixa.Nenhuma) }
        combine(ligados.distinctUntilChanged(), escolha, Companhia.segura) { ligado, _, _ -> ligado }.collectLatest { ligado ->
            frente = decide(0L.takeIf { ligado })
            mostra(fone.situacao.value, fone.estado.value)
            if (frente != Frente.Espera) return@collectLatest
            delay(PRAZO_DO_SISTEMA)
            fone.diario.escreve("o sistema não ligou o app: notificação discreta nesta conexão")
            frente = decide(PRAZO_DO_SISTEMA)
            mostra(fone.situacao.value, fone.estado.value)
        }
    }

    private fun vaiParaFrente(como: Frente = frente) {
        naFrente = runCatching {
            startForeground(
                Notificacao.FIXA, notificacao.doFone(fone.situacao.value, fone.estado.value, como), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE,
            )
        }.onFailure { fone.diario.escreve("a notificação não pôde aparecer: ${it.message}") }.isSuccess
    }

    private fun mostra(s: Situacao, e: Estado) {
        if (frente == Frente.Solta) return solta()
        if (frente == Frente.Espera) {
            if (!naFrente) vaiParaFrente()
            return
        }
        if (s != Situacao.Conectado) return
        if (visivel) return notificacao.atualiza(notificacao.doFone(s, e, frente))
        vaiParaFrente()
        visivel = naFrente
    }

    private fun segura(leitura: Job) {
        segurando++
        if (!naFrente) vaiParaFrente(Frente.Espera)
        lifecycleScope.launch {
            withTimeoutOrNull(SEGURA_NO_MAXIMO) { leitura.join() }
            if (--segurando == 0) devolve()
        }
    }

    private fun devolve() {
        val adiada = soltaAdiada
        soltaAdiada = false
        val s = fone.situacao.value
        if (s == Situacao.Desconectado && (adiada || !visivel)) solta() else mostra(s, fone.estado.value)
    }

    private fun solta() {
        if (segurando > 0) {
            soltaAdiada = true
            return
        }
        naFrente = false
        visivel = false
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun recolheEm(tempo: Long) {
        despedida?.cancel()
        despedida = lifecycleScope.launch {
            delay(tempo)
            if (fone.situacao.value != Situacao.Desconectado) return@launch
            solta()
            delay(DESPEDIDA)
            if (fone.situacao.value == Situacao.Desconectado) stopSelf()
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
        private const val SEGURA_NO_MAXIMO = 9_000L

        fun liga(ctx: Context, a: Acao? = null) {
            runCatching { ContextCompat.startForegroundService(ctx, pedido(ctx, a)) }
                .onFailure { ctx.fone.diario.escreve("o serviço não pôde iniciar: ${it.message}") }
        }

        fun pede(ctx: Context, a: Acao): PendingIntent =
            PendingIntent.getForegroundService(ctx, a.ordinal, pedido(ctx, a), PendingIntent.FLAG_IMMUTABLE)

        fun pedido(ctx: Context, a: Acao?) = Intent(ctx, ServicoFone::class.java).putExtra(ACAO, a?.name)
    }
}
