package br.meusbuds.lugar

import android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.core.content.ContextCompat
import br.meusbuds.fone
import br.meusbuds.nucleo.Posicao
import br.meusbuds.nucleo.ULTIMA_SERVE
import br.meusbuds.nucleo.ouMelhor
import br.meusbuds.nucleo.ultimaQueServe
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

private const val PRAZO = 20_000L
private const val DE_TANTO_EM_TANTO = 2 * 60_000L
private const val ANDOU = 50f
private val FONTES = listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)

private fun Context.tem(permissao: String) = checkSelfPermission(permissao) == PERMISSION_GRANTED

val Context.podeLerOLugarExato get() = tem(ACCESS_FINE_LOCATION)

val Context.podeAnotarOLugar get() = podeLerOLugarExato && tem(ACCESS_BACKGROUND_LOCATION)

val Context.localizacaoLigada get() = getSystemService(LocationManager::class.java)?.isLocationEnabled == true

@SuppressLint("MissingPermission")
suspend fun Context.leOLugar(prazo: Long = PRAZO, ultima: Long = ULTIMA_SERVE): Posicao? {
    if (!tem(ACCESS_COARSE_LOCATION) || !localizacaoLigada) return null
    val gerente = getSystemService(LocationManager::class.java) ?: return null
    val fonte = gerente.fonte() ?: return null
    val inicio = SystemClock.elapsedRealtime()
    val agora = atual(gerente, fonte, prazo)
    val achada = agora ?: FONTES.filter(gerente::hasProvider)
        .mapNotNull { runCatching { gerente.getLastKnownLocation(it)?.posicao() }.getOrNull() }
        .ultimaQueServe(System.currentTimeMillis(), ultima)
    val veio = if (agora != null) "de agora" else if (achada != null) "da última conhecida" else "sem resposta"
    fone.diario.escreve("leitura do lugar: $veio, em ${SystemClock.elapsedRealtime() - inicio} ms")
    return achada
}

@SuppressLint("MissingPermission")
fun Context.passosDoLugar() = callbackFlow<Posicao?> {
    val gerente = getSystemService(LocationManager::class.java)
    val ouve = LocationListener { l -> l.posicao()?.let(::trySend) }
    val pedido = LocationRequest.Builder(DE_TANTO_EM_TANTO).setMinUpdateIntervalMillis(DE_TANTO_EM_TANTO).setMinUpdateDistanceMeters(ANDOU)
        .setQuality(LocationRequest.QUALITY_BALANCED_POWER_ACCURACY).build()
    runCatching { gerente?.fonte()?.let { gerente.requestLocationUpdates(it, pedido, mainExecutor, ouve) } }
    awaitClose { gerente?.removeUpdates(ouve) }
}

fun Context.localizacaoMudando() = callbackFlow {
    val muda = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, i: Intent) {
            trySend(localizacaoLigada)
        }
    }
    ContextCompat.registerReceiver(this@localizacaoMudando, muda, IntentFilter(LocationManager.MODE_CHANGED_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
    trySend(localizacaoLigada)
    awaitClose { unregisterReceiver(muda) }
}

private fun LocationManager.fonte() = FONTES.firstOrNull(::hasProvider)

private fun Location.posicao() = takeIf { hasAccuracy() }?.let { Posicao(latitude, longitude, accuracy, System.currentTimeMillis() - idade()) }

private suspend fun Context.atual(gerente: LocationManager, fonte: String, prazo: Long): Posicao? {
    val rede = LocationManager.NETWORK_PROVIDER.takeIf(gerente::hasProvider) ?: fonte
    val pedidos = listOf(fonte to LocationRequest.QUALITY_HIGH_ACCURACY, rede to LocationRequest.QUALITY_BALANCED_POWER_ACCURACY)
    var melhor: Posicao? = null
    withTimeoutOrNull(prazo) {
        channelFlow {
            pedidos.forEach { (de, qualidade) -> launch { runCatching { pede(gerente, de, qualidade, prazo) }.getOrNull()?.posicao()?.let { send(it) } } }
        }.firstOrNull { nova -> melhor.ouMelhor(nova).also { melhor = it }.basta }
    }
    return melhor
}

@SuppressLint("MissingPermission")
private suspend fun Context.pede(gerente: LocationManager, fonte: String, qualidade: Int, prazo: Long) = suspendCancellableCoroutine<Location?> { espera ->
    val desiste = CancellationSignal()
    espera.invokeOnCancellation { desiste.cancel() }
    val pedido = LocationRequest.Builder(0).setDurationMillis(prazo).setQuality(qualidade).build()
    gerente.getCurrentLocation(fonte, pedido, desiste, mainExecutor) { espera.resume(it) }
}

private fun Location.idade() = (SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos) / 1_000_000
