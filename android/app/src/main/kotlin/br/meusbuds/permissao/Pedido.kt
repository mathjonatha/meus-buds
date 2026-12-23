package br.meusbuds.permissao

import android.content.Context
import android.os.SystemClock
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import br.meusbuds.nucleo.Etapa
import br.meusbuds.nucleo.Liberado
import br.meusbuds.nucleo.negadaDeVez

class Pedido(val liberado: Liberado, val deVez: Boolean, val pede: () -> Unit)

private const val NEGOU = "negou:"
private const val DE_VEZ = "devez:"

private fun Context.recusas() = getSharedPreferences("recusas", Context.MODE_PRIVATE).also {
    if (it.getLong(INSTALACAO, 0) != instaladoEm) it.edit().clear().putLong(INSTALACAO, instaladoEm).apply()
}

private fun Context.anota(chave: String) = recusas().edit().putBoolean(chave, true).apply()

private fun Context.esqueceAsPermitidas() {
    val m = recusas()
    val permitidas = m.all.keys.filter { it != INSTALACAO && tem(it.substringAfter(':')) }
    if (permitidas.isNotEmpty()) m.edit().apply { permitidas.forEach(::remove) }.apply()
}

@Composable
fun liberadoAgora(): Liberado {
    val ctx = LocalContext.current
    var liberado by remember { mutableStateOf(ctx.liberado()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { liberado = ctx.liberado() }
    return liberado
}

@Composable
fun pedido(e: Etapa, fingido: Liberado? = null): Pedido {
    val ctx = LocalContext.current
    val tela = LocalActivity.current
    var real by remember { mutableStateOf(ctx.liberado()) }
    var deVez by remember { mutableStateOf(false) }
    var pedida by rememberSaveable { mutableStateOf("") }
    var explicava by rememberSaveable { mutableStateOf(false) }
    var saiu by rememberSaveable { mutableStateOf(false) }
    var quando by rememberSaveable { mutableLongStateOf(0L) }
    fun explica(permissao: String) = tela?.shouldShowRequestPermissionRationale(permissao) == true
    fun confere() {
        val agora = ctx.liberado()
        if (real.falta(e) && !agora.falta(e)) ctx.chegou(e)
        real = agora
        ctx.esqueceAsPermitidas()
        val principal = permissoesDe(e, agora).firstOrNull()
        deVez = principal != null && agora.falta(e) && ctx.recusas().getBoolean(DE_VEZ + principal, false) && !explica(principal)
    }
    val lancador = rememberLauncherForActivityResult(RequestMultiplePermissions()) { resposta ->
        if (resposta.isNotEmpty() && !ctx.tem(pedida)) {
            val explica = explica(pedida)
            val jaNegou = ctx.recusas().getBoolean(NEGOU + pedida, false)
            if (explica) ctx.anota(NEGOU + pedida)
            if (negadaDeVez(explicava, explica, jaNegou, saiu, SystemClock.elapsedRealtime() - quando)) ctx.anota(DE_VEZ + pedida)
        }
        confere()
    }
    LaunchedEffect(Unit) { confere() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { confere() }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { saiu = true }
    fun pede() {
        val lista = permissoesDe(e, real)
        if (lista.isEmpty() || deVez) return ctx.abreTela(e)
        pedida = lista.first()
        explicava = explica(pedida)
        if (explicava) ctx.anota(NEGOU + pedida)
        saiu = false
        quando = SystemClock.elapsedRealtime()
        lancador.launch(lista)
    }
    return Pedido(fingido ?: real, fingido == null && deVez, ::pede)
}
