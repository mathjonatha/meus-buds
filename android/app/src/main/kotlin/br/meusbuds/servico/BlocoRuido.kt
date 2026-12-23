package br.meusbuds.servico

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import br.meusbuds.config.Acao
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import br.meusbuds.visual.MODOS
import br.meusbuds.visual.nome
import br.meusbuds.visual.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class BlocoRuido : TileService() {
    private var escopo: CoroutineScope? = null

    override fun onStartListening() {
        escopo = MainScope().also { e ->
            e.launch {
                combine(fone.situacao, fone.estado) { s, f -> (s == Situacao.Conectado) to f.ajustes.modo }.collect { (ligado, modo) ->
                    qsTile?.run {
                        state = if (!ligado) Tile.STATE_UNAVAILABLE else if (modo == 0) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
                        subtitle = if (ligado) MODOS.nome(modo) else tr("Desconectado")
                        updateTile()
                    }
                }
            }
        }
    }

    override fun onStopListening() {
        escopo?.cancel()
    }

    override fun onClick() {
        fone.age(Acao.Ruido)
    }
}
