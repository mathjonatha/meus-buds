package br.meusbuds.fone

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import androidx.core.content.IntentCompat
import br.meusbuds.nucleo.Canal

val Context.podeUsarBluetooth get() = checkSelfPermission(BLUETOOTH_CONNECT) == PERMISSION_GRANTED

val Context.adaptador get() = getSystemService(BluetoothManager::class.java)?.adapter

val Context.bluetoothLigado get() = adaptador?.isEnabled == true

@SuppressLint("MissingPermission")
fun Context.fonePareado(): BluetoothDevice? =
    if (!podeUsarBluetooth) null else adaptador?.bondedDevices?.firstOrNull(::ehOFone)

@SuppressLint("MissingPermission")
fun ehOFone(d: BluetoothDevice) = d.uuids?.any { it.uuid == Canal.Troca.uuid } == true && d.name?.contains("Buds") != false

val Intent.aparelho get() = IntentCompat.getParcelableExtra(this, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
