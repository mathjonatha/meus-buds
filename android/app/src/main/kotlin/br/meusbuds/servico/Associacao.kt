package br.meusbuds.servico

import android.companion.AssociationRequest
import android.companion.BluetoothDeviceFilter
import android.companion.CompanionDeviceManager
import android.companion.ObservingDevicePresenceRequest
import android.content.Context
import android.content.IntentSender
import android.content.pm.PackageManager.FEATURE_COMPANION_DEVICE_SETUP
import android.os.Build
import br.meusbuds.fone
import br.meusbuds.fone.fonePareado

object Associacao {
    private fun Context.gerente() = getSystemService(CompanionDeviceManager::class.java).takeIf { packageManager.hasSystemFeature(FEATURE_COMPANION_DEVICE_SETUP) }

    @Suppress("DEPRECATION")
    private fun CompanionDeviceManager.enderecos() =
        if (Build.VERSION.SDK_INT >= 33) myAssociations.mapNotNull { it.deviceMacAddress?.toString() } else associations

    private fun enderecos(ctx: Context) = runCatching { ctx.gerente()?.enderecos() }.getOrNull().orEmpty()

    fun existe(ctx: Context) = enderecos(ctx).isNotEmpty()

    fun dosFones(ctx: Context): Boolean {
        val fones = ctx.fonePareado()?.address ?: return false
        return enderecos(ctx).any { it.equals(fones, ignoreCase = true) }
    }

    fun pede(ctx: Context, pergunta: (IntentSender) -> Unit, falhou: () -> Unit) {
        val gerente = ctx.gerente()
        val fones = ctx.fonePareado()?.address
        if (gerente == null || fones == null) return falhou()
        val pedido = AssociationRequest.Builder()
            .addDeviceFilter(BluetoothDeviceFilter.Builder().setAddress(fones).build())
            .setSingleDevice(true)
            .build()
        val resposta = object : CompanionDeviceManager.Callback() {
            @Deprecated("Deprecated in Java")
            override fun onDeviceFound(intentSender: IntentSender) = pergunta(intentSender)
            override fun onFailure(error: CharSequence?) = falhou()
        }
        runCatching { gerente.associate(pedido, resposta, null) }.onFailure { falhou() }
    }

    @Suppress("DEPRECATION")
    fun observa(ctx: Context, liga: Boolean) {
        val gerente = ctx.gerente() ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= 36) gerente.myAssociations.forEach {
                val pedido = ObservingDevicePresenceRequest.Builder().setAssociationId(it.id).build()
                if (liga) gerente.startObservingDevicePresence(pedido) else gerente.stopObservingDevicePresence(pedido)
            } else gerente.enderecos().forEach {
                if (liga) gerente.startObservingDevicePresence(it) else gerente.stopObservingDevicePresence(it)
            }
        }.onFailure { ctx.fone.diario.escreve("o sistema não aceitou acompanhar os fones: ${it.javaClass.simpleName}") }
    }
}
