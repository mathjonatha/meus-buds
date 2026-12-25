package br.meusbuds.som

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import br.meusbuds.fone
import br.meusbuds.nucleo.ContagemDoSom
import br.meusbuds.nucleo.Mistura
import br.meusbuds.nucleo.SonsDeAmbiente
import br.meusbuds.servico.Notificacao
import br.meusbuds.servico.emChamada
import br.meusbuds.servico.saiPelosFones
import br.meusbuds.servico.saidas
import br.meusbuds.visual.NOMES_DOS_SONS
import br.meusbuds.visual.nomeDaMistura
import br.meusbuds.visual.tr
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

data class SituacaoDoSom(val ligado: Boolean = false, val esperando: Boolean = false, val fim: Long? = null)

@OptIn(ExperimentalCoroutinesApi::class)
class ServicoDoAmbiente : LifecycleService() {
    private val audio by lazy { getSystemService(AudioManager::class.java) }
    private val acordado by lazy { getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MeusBuds:ambiente").apply { setReferenceCounted(false) } }
    private val contagem = ContagemDoSom()
    private val sons get() = fone.preferencias.config.value.sons
    private var tocador: Tocador? = null
    private var prazo: Job? = null
    private var vigilia: Job? = null
    private var despedida: Job? = null
    private var observando = false
    private var noFone = false
    private var saindoNele = false
    private var semOuvido = false
    private var chamada = false
    private val impedido get() = chamada || noFone && (!saindoNele || semOuvido)
    private var cortado = false

    private val tirouDaSaida = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (tocador == null) return
            if (!noFone) return desliga()
            cortado = true
            pausa()
            lifecycleScope.launch {
                delay(CONFERE_A_SAIDA)
                cortado = false
                confere()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(this, tirouDaSaida, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY), ContextCompat.RECEIVER_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        if (intent?.action == PARAR) desliga() else liga()
        return START_NOT_STICKY
    }

    private fun liga() {
        val naFrente = runCatching { startForeground(Notificacao.AMBIENTE, aviso(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK) }
            .onFailure { fone.diario.escreve("o som de ambiente não pôde iniciar: ${it.message}") }.isSuccess
        if (!naFrente || sons.escolhidos.isEmpty()) return desliga()
        despedida?.cancel()
        if (!situacao.value.ligado) noFone = false
        _situacao.value = SituacaoDoSom(ligado = true)
        marca()
        if (chamada) pausa() else if (tocador == null) toca()
        if (!observando) observa()
        fone.diario.escreve("som de ambiente: ${sons.escolhidos.joinToString()}")
    }

    private fun observa() {
        observando = true
        lifecycleScope.launch {
            var antes = sons
            fone.preferencias.config.map { it.sons }.distinctUntilChanged().collect { agora ->
                if (situacao.value.ligado && agora != antes) mudou(antes, agora)
                antes = agora
            }
        }
        lifecycleScope.launch {
            val saida = audio.saidas().map { audio.saiPelosFones(this@ServicoDoAmbiente) }.onStart { emit(audio.saiPelosFones(this@ServicoDoAmbiente)) }.distinctUntilChanged()
            val fora = fone.estado.map { it.sincronizado && it.noOuvido == 0 }.distinctUntilChanged().transformLatest {
                if (it) delay(FORA_DO_OUVIDO)
                emit(it)
            }.onStart { emit(false) }
            combine(saida, fora, audio.emChamada(), ::Triple).collect { (nele, fora, fala) ->
                saindoNele = nele
                semOuvido = fora
                chamada = fala
                if (nele) noFone = true
                confere()
            }
        }
    }

    private fun confere() {
        if (!situacao.value.ligado || cortado) return
        if (impedido) pausa() else if (tocador == null) toca()
    }

    private fun mudou(antes: SonsDeAmbiente, agora: SonsDeAmbiente) {
        if (agora.escolhidos.isEmpty()) return desliga()
        tocador?.let {
            it.sons = agora.escolhidos
            it.volume = agora.volume
        }
        if (agora.minutos != antes.minutos) marca()
        mostra()
    }

    private fun marca() {
        contagem.marca(sons.minutos, agora())
        tocador?.continua()
        _situacao.value = _situacao.value.copy(fim = contagem.resta(agora())?.let { System.currentTimeMillis() + it })
        prazo?.cancel()
        prazo = lifecycleScope.launch {
            delay(contagem.desceEm(agora()) ?: return@launch)
            contagem.resta(agora())?.let { tocador?.desceEm(it) }
            delay(contagem.resta(agora()) ?: 0)
            desliga()
        }
        mostra()
    }

    private fun toca() {
        if (contagem.resta(agora()) == 0L) return desliga()
        noFone = audio.saiPelosFones(this)
        _situacao.value = _situacao.value.copy(esperando = false)
        val novo = Tocador(applicationContext, sons.escolhidos, sons.volume, ::falhou, ::caiu)
        tocador = novo
        if (contagem.desceEm(agora()) == 0L) contagem.resta(agora())?.let(novo::desceEm)
        vigilia?.cancel()
        vigilia = lifecycleScope.launch {
            while (true) {
                acordado.acquire(VIGILIA * 2)
                delay(VIGILIA)
            }
        }
        mostra()
    }

    private fun pausa() {
        tocador?.corta()
        tocador = null
        vigilia?.cancel()
        acordado.release()
        if (_situacao.value.esperando) return
        _situacao.value = _situacao.value.copy(esperando = true)
        fone.diario.escreve("som de ambiente: esperando")
        mostra()
        vigilia = lifecycleScope.launch {
            delay(ESPERA_NO_MAXIMO)
            desliga()
        }
    }

    private fun falhou(id: String) {
        fone.avisa(tr("Não deu para tocar: {0}", NOMES_DOS_SONS[id]?.let { tr(it) } ?: id))
    }

    private fun caiu(qual: Tocador) {
        lifecycleScope.launch { if (tocador === qual) desliga() }
    }

    private fun desliga() {
        val tocava = tocador != null
        tocador?.para()
        tocador = null
        prazo?.cancel()
        vigilia?.cancel()
        _situacao.value = SituacaoDoSom()
        despedida?.cancel()
        despedida = lifecycleScope.launch {
            if (tocava) delay(DESPEDIDA)
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun aviso() = Notificacao(this).doAmbiente(sons.perfil?.let { nomeDaMistura(it.nome) } ?: nomesDosSons(sons.escolhidos), situacao.value, pedido(this))

    private fun mostra() {
        if (situacao.value.ligado) Notificacao(this).atualiza(aviso(), Notificacao.AMBIENTE)
    }

    private fun agora() = SystemClock.elapsedRealtime()

    override fun onDestroy() {
        unregisterReceiver(tirouDaSaida)
        tocador?.corta()
        acordado.release()
        _situacao.value = SituacaoDoSom()
        super.onDestroy()
    }

    companion object {
        private const val PARAR = "br.meusbuds.PARAR_AMBIENTE"
        private const val FORA_DO_OUVIDO = 20_000L
        private const val CONFERE_A_SAIDA = 3_000L
        private const val ESPERA_NO_MAXIMO = 30 * 60_000L
        private const val VIGILIA = 30 * 60_000L
        private const val DESPEDIDA = 2_500L
        private val _situacao = MutableStateFlow(SituacaoDoSom())
        val situacao = _situacao.asStateFlow()

        fun nomesDosSons(l: List<String>) = l.mapNotNull { NOMES_DOS_SONS[it] }.joinToString { tr(it) }

        fun liga(ctx: Context) {
            runCatching { ContextCompat.startForegroundService(ctx, Intent(ctx, ServicoDoAmbiente::class.java)) }
                .onFailure { ctx.fone.diario.escreve("o som de ambiente não pôde iniciar: ${it.message}") }
        }

        fun desliga(ctx: Context) {
            if (situacao.value.ligado) ctx.startService(Intent(ctx, ServicoDoAmbiente::class.java).setAction(PARAR))
        }

        fun toca(ctx: Context, m: Mistura) = muda(ctx, true) { copy(escolhidos = m.sons) }

        fun escolhe(ctx: Context, id: String) {
            val entra = id !in ctx.fone.preferencias.config.value.sons.escolhidos
            muda(ctx, entra) { troca(id) }
        }

        private fun muda(ctx: Context, comeca: Boolean, como: SonsDeAmbiente.() -> SonsDeAmbiente) {
            MainScope().launch {
                ctx.fone.preferencias.muda { copy(sons = sons.como()) }.join()
                if (comeca && !situacao.value.ligado) liga(ctx)
            }
        }

        private fun pedido(ctx: Context) =
            PendingIntent.getService(ctx, 0, Intent(ctx, ServicoDoAmbiente::class.java).setAction(PARAR), PendingIntent.FLAG_IMMUTABLE)
    }
}
