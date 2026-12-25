package br.meusbuds.momento

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import androidx.core.content.ContextCompat
import br.meusbuds.fone.Fone
import br.meusbuds.nucleo.Achado
import br.meusbuds.nucleo.Fonte
import br.meusbuds.nucleo.JOGO
import br.meusbuds.nucleo.Tocando
import br.meusbuds.poeEDevolve
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalTime

data class Ouvido(val tocando: Tocando? = null, val achado: Achado? = null, val procurando: Boolean = false, val jogo: Boolean = false) {
    val categoria get() = if (jogo && tocando == null) JOGO else achado?.categoria
}

@OptIn(ExperimentalCoroutinesApi::class)
class SomDoMomento(private val ctx: Context, private val fone: Fone) {
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private val pelaMusica = fone.preferencias.config.map { it.inteligente.pelaMusica }.distinctUntilChanged()

    fun observa(escopo: CoroutineScope) {
        AcessoAMusica.confere(ctx)
        escopo.launch {
            combine(pelaMusica, AcessoAMusica.permitido) { quer, pode -> quer && pode }.distinctUntilChanged()
                .flatMapLatest { if (it) oQueToca(ctx) else flowOf(null) }.distinctUntilChanged().collectLatest(::ouviu)
        }
        escopo.launch {
            pelaMusica.flatMapLatest { if (it) emJogo() else flowOf(false) }.distinctUntilChanged().collectLatest { sim ->
                if (!sim) delay(JOGO_PAROU)
                _ouvido.update { it.copy(jogo = sim) }
            }
        }
        escopo.launch {
            val escolhas = fone.preferencias.config.map { it.inteligente to it.curvas }.distinctUntilChanged()
            val fones = fone.estado.map {
                listOf(it.sincronizado, it.ajustes.eq, it.ajustes.eqBandas, it.ajustes.baixaLatencia, it.multiponto?.aqui, it.multiponto?.emChamada)
            }.distinctUntilChanged()
            val cenario = combine(fone.demonstrando, ctx.poeEDevolve.emUso, pulso()) { _, _, _ -> }
            combine(escolhas, fones, ouvido.map { it.categoria }.distinctUntilChanged(), cenario) { _, _, categoria, _ -> categoria }.collectLatest { categoria ->
                delay(FIRMEZA)
                ctx.poeEDevolve.doMomento(categoria)
            }
        }
    }

    private suspend fun ouviu(t: Tocando?) {
        if (t == null) {
            _ouvido.update { it.copy(tocando = null, procurando = false) }
            delay(PAUSADO)
            _ouvido.update { it.copy(achado = null) }
            return
        }
        val guardado = withContext(Dispatchers.IO) { guardados(ctx).acha(t.chave) }
        _ouvido.update { it.copy(tocando = t, achado = guardado ?: it.achado, procurando = guardado == null) }
        if (guardado != null) return
        delay(FIRMEZA)
        val a = withContext(Dispatchers.IO) { descobre(t) }
        fone.diario.escreve("conteúdo: ${a.categoria} por ${a.fonte}")
        _ouvido.update { it.copy(achado = a, procurando = false) }
        if (a.fonte != Fonte.Nada) withContext(Dispatchers.IO) { guardados(ctx).guarda(t.chave, a) }
    }

    private fun emJogo() = callbackFlow {
        fun List<AudioPlaybackConfiguration>.tem() = any { it.audioAttributes.usage == AudioAttributes.USAGE_GAME }
        val aviso = object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(l: List<AudioPlaybackConfiguration>) {
                trySend(l.tem())
            }
        }
        audio.registerAudioPlaybackCallback(aviso, null)
        trySend(audio.activePlaybackConfigurations.tem())
        awaitClose { audio.unregisterAudioPlaybackCallback(aviso) }
    }

    private fun pulso(): Flow<Unit> {
        val hora = fone.preferencias.config.map { it.inteligente.pelaHora }.distinctUntilChanged().flatMapLatest { if (it) naHora() else flowOf(Unit) }
        val volume = fone.preferencias.config.map { it.inteligente.peloVolume }.distinctUntilChanged().flatMapLatest { if (it) volumes() else flowOf(Unit) }
        return combine(hora, volume) { _, _ -> }
    }

    private fun naHora() = flow {
        while (true) {
            emit(Unit)
            val t = LocalTime.now()
            delay(((59 - t.minute) * 60L + 60 - t.second).coerceAtMost(CONFERE_A_HORA) * 1000)
        }
    }

    private fun volumes() = callbackFlow {
        val aviso = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) {
                trySend(Unit)
            }
        }
        ContextCompat.registerReceiver(ctx, aviso, IntentFilter("android.media.VOLUME_CHANGED_ACTION"), ContextCompat.RECEIVER_EXPORTED)
        awaitClose { ctx.unregisterReceiver(aviso) }
    }.onStart { emit(Unit) }

    companion object {
        private const val FIRMEZA = 2_000L
        private const val PAUSADO = 60_000L
        private const val JOGO_PAROU = 5_000L
        private const val CONFERE_A_HORA = 900L
        private val _ouvido = MutableStateFlow(Ouvido())
        val ouvido = _ouvido.asStateFlow()
        private var guardados: Reconhecidos? = null

        @Synchronized
        private fun guardados(ctx: Context) = guardados ?: Reconhecidos(ctx.applicationContext).also { guardados = it }

        suspend fun classifica(ctx: Context, categoria: String) {
            val t = _ouvido.value.tocando ?: return
            val a = Achado(categoria, fonte = Fonte.Voce)
            _ouvido.update { if (it.tocando?.chave == t.chave) it.copy(achado = a, procurando = false) else it }
            withContext(Dispatchers.IO) { guardados(ctx).guarda(t.chave, a) }
        }
    }
}
