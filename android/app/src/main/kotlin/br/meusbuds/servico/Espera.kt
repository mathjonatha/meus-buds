package br.meusbuds.servico

import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onSubscription
import kotlinx.coroutines.withTimeoutOrNull

const val PRAZO_DA_RESPOSTA = 5_000L

suspend fun <T> SharedFlow<T>.respostaDe(pede: () -> Unit, minha: (T) -> Boolean, prazo: Long = PRAZO_DA_RESPOSTA) =
    withTimeoutOrNull(prazo) { onSubscription { pede() }.first { minha(it) } }

suspend fun <T> StateFlow<T>.chegaA(vale: (T) -> Boolean, prazo: Long = PRAZO_DA_RESPOSTA) =
    withTimeoutOrNull(prazo) { first { vale(it) } } != null
