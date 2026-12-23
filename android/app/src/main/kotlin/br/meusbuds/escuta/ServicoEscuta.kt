package br.meusbuds.escuta

import android.Manifest.permission.RECORD_AUDIO
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.content.pm.ServiceInfo
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import br.meusbuds.fone
import br.meusbuds.servico.Notificacao
import br.meusbuds.visual.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ServicoEscuta : LifecycleService() {
    private var trabalho: Job? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == PARAR) {
            encerra()
        } else {
            startForeground(Notificacao.ESCUTA, Notificacao(this).daEscuta(pedido(this, PARAR)), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            if (trabalho?.isActive != true) trabalho = lifecycleScope.launch { escuta() }
        }
        return START_NOT_STICKY
    }

    private suspend fun escuta() = coroutineScope {
        _ouvindo.value = true
        launch {
            fone.estado.map { it.multiponto?.aqui }.dropWhile { it != true }.first { it == false }
            termina(Fim.SemFone)
        }
        fone.preferencias.config.map { it.escutaMicrofone }.distinctUntilChanged().collectLatest { escolhido ->
            capta(escolhido)?.let(::termina)
        }
    }

    private suspend fun capta(escolhido: String): Fim? = coroutineScope {
        val saida = saidaDoFone() ?: return@coroutineScope Fim.SemFone
        val todos = microfones()
        val mic = todos.firstOrNull { it.chave == escolhido } ?: todos.firstOrNull() ?: return@coroutineScope Fim.SemMicrofone
        fone.diario.escreve("ouvindo pelo microfone: ${mic.nome}")
        val fluxo = Fluxo(mic.aparelho, saida)
        val volume = launch { fone.preferencias.config.collect { fluxo.volume = it.escutaVolume / 100f } }
        val som = async(Dispatchers.IO) { fluxo.roda() }
        try {
            som.await()
        } finally {
            fluxo.para()
            volume.cancel()
        }
    }

    private fun termina(motivo: Fim) {
        fone.diario.escreve("a escuta terminou: $motivo")
        fone.avisa(motivo.texto)
        encerra()
    }

    private fun encerra() {
        trabalho?.cancel()
        _ouvindo.value = false
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        _ouvindo.value = false
        super.onDestroy()
    }

    companion object {
        private const val PARAR = "br.meusbuds.PARAR_ESCUTA"
        private val _ouvindo = MutableStateFlow(false)
        val ouvindo = _ouvindo.asStateFlow()

        fun permitida(ctx: Context) = ctx.checkSelfPermission(RECORD_AUDIO) == PERMISSION_GRANTED

        fun liga(ctx: Context) {
            runCatching { ContextCompat.startForegroundService(ctx, Intent(ctx, ServicoEscuta::class.java)) }
                .onFailure { ctx.fone.avisa(tr("Abra o app para ligar o microfone.")) }
        }

        fun desliga(ctx: Context) {
            if (_ouvindo.value) ctx.startService(Intent(ctx, ServicoEscuta::class.java).setAction(PARAR))
        }

        private fun pedido(ctx: Context, acao: String) =
            PendingIntent.getService(ctx, 0, Intent(ctx, ServicoEscuta::class.java).setAction(acao), PendingIntent.FLAG_IMMUTABLE)
    }
}
