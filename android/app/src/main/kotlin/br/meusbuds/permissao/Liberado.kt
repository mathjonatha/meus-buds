package br.meusbuds.permissao

import android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.BLUETOOTH_CONNECT
import android.Manifest.permission.BLUETOOTH_SCAN
import android.Manifest.permission.POST_NOTIFICATIONS
import android.Manifest.permission.RECORD_AUDIO
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.net.toUri
import br.meusbuds.escuta.ServicoEscuta
import br.meusbuds.fone.podeUsarBluetooth
import br.meusbuds.lugar.VigiaDoLugar
import br.meusbuds.lugar.podeAnotarOLugar
import br.meusbuds.lugar.podeLerOLugarExato
import br.meusbuds.momento.AcessoAMusica
import br.meusbuds.nucleo.Etapa
import br.meusbuds.nucleo.Liberado
import br.meusbuds.popup.JanelaCartao
import br.meusbuds.servico.Perto
import br.meusbuds.servico.ServicoFone

private val XIAOMI = setOf("xiaomi", "redmi", "poco")
private val temInicioAutomatico get() = Build.MANUFACTURER.lowercase() in XIAOMI || Build.BRAND.lowercase() in XIAOMI

const val INSTALACAO = "instalacao"

val Context.instaladoEm get() = packageManager.getPackageInfo(packageName, 0).firstInstallTime

fun Context.tem(permissao: String) = checkSelfPermission(permissao) == PERMISSION_GRANTED

fun Context.liberado() = Liberado(
    bluetooth = podeUsarBluetooth && Perto.permitido(this),
    avisos = if (Build.VERSION.SDK_INT >= 33) tem(POST_NOTIFICATIONS) else null,
    cartao = JanelaCartao.podeMostrar(this),
    lugarNoUso = podeLerOLugarExato,
    lugarSempre = podeAnotarOLugar,
    semRestricao = getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName),
    inicioAutomatico = temInicioAutomatico,
    microfone = ServicoEscuta.permitida(this),
    instalar = packageManager.canRequestPackageInstalls(),
    musica = AcessoAMusica.confere(this),
)

fun permissoesDe(e: Etapa, l: Liberado): Array<String> = when (e) {
    Etapa.Bluetooth -> arrayOf(BLUETOOTH_CONNECT, BLUETOOTH_SCAN)
    Etapa.Avisos -> if (Build.VERSION.SDK_INT >= 33) arrayOf(POST_NOTIFICATIONS) else emptyArray()
    Etapa.Lugar -> if (l.lugarNoUso) arrayOf(ACCESS_BACKGROUND_LOCATION) else arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
    Etapa.Microfone -> arrayOf(RECORD_AUDIO)
    else -> emptyArray()
}

private val Context.pacote get() = "package:$packageName".toUri()

private fun Context.abre(tela: Intent) = runCatching { startActivity(tela) }.isSuccess

fun Context.abreDetalhes() = abre(detalhes())

private fun Context.detalhes() = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pacote)

fun Context.abreTela(e: Etapa) {
    val tela = when (e) {
        Etapa.Cartao -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pacote)
        Etapa.Sempre -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pacote)
        Etapa.Instalar -> Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, pacote)
        Etapa.Musica -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, AcessoAMusica.nome(this).flattenToString())
        Etapa.Avisos -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        else -> detalhes()
    }
    if (!abre(tela)) abre(detalhes())
}

fun Context.abreInicioAutomatico() {
    val daXiaomi = ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
    if (!abre(Intent().setComponent(daXiaomi))) abre(detalhes())
}

fun Context.comecaComOsFones() {
    if (!podeUsarBluetooth) return
    ServicoFone.liga(this)
    Perto.confere(this)
}

fun Context.chegou(e: Etapa) {
    when (e) {
        Etapa.Bluetooth -> comecaComOsFones()
        Etapa.Lugar -> VigiaDoLugar.confere()
        else -> Unit
    }
}
