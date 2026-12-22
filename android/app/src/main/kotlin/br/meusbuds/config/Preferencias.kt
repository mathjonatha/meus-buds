package br.meusbuds.config

import android.content.Context
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.dataStoreFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class Preferencias(ctx: Context, private val escopo: CoroutineScope) {
    private val arquivo = DataStoreFactory.create(
        ConfigEmArquivo, ReplaceFileCorruptionHandler { Config() }, scope = escopo,
    ) { ctx.dataStoreFile("config.json") }

    val config: StateFlow<Config> = arquivo.data.stateIn(escopo, SharingStarted.Eagerly, runBlocking { arquivo.data.first() })

    fun muda(como: Config.() -> Config) = escopo.launch { arquivo.updateData { it.como() } }
}
