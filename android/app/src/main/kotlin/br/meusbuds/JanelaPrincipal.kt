package br.meusbuds

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.Manifest.permission.BLUETOOTH_SCAN
import android.Manifest.permission.POST_NOTIFICATIONS
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import br.meusbuds.fone.podeUsarBluetooth
import br.meusbuds.servico.Perto
import br.meusbuds.servico.ServicoFone
import br.meusbuds.telas.Casa
import br.meusbuds.visual.Estilo
import br.meusbuds.visual.Idioma

class JanelaPrincipal : ComponentActivity() {
    private val pede = registerForActivityResult(RequestMultiplePermissions()) { comeca() }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Idioma.le(this)
        setContent { Estilo { Casa() } }
        val avisos = if (Build.VERSION.SDK_INT >= 33) arrayOf(POST_NOTIFICATIONS) else emptyArray()
        if (savedInstanceState == null) pede.launch(arrayOf(BLUETOOTH_CONNECT, BLUETOOTH_SCAN) + avisos) else comeca()
    }

    override fun onStart() {
        super.onStart()
        naTela = true
    }

    override fun onStop() {
        naTela = false
        super.onStop()
    }

    private fun comeca() {
        if (!podeUsarBluetooth) return
        ServicoFone.liga(this)
        Perto.confere(this)
    }

    companion object {
        var naTela = false
            private set
    }
}
