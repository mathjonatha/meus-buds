package br.meusbuds.nucleo

import kotlinx.serialization.Serializable

@Serializable
enum class NotificacaoFixa { Completa, Discreta, Nenhuma }

enum class Frente { Completa, Discreta, Espera, Solta }

const val PRAZO_DO_SISTEMA = 10_000L

fun NotificacaoFixa.frente(associado: Boolean, seguro: Boolean, ligadoHa: Long?) = when {
    this == NotificacaoFixa.Completa -> Frente.Completa
    this == NotificacaoFixa.Discreta || !associado -> Frente.Discreta
    seguro || ligadoHa == null -> Frente.Solta
    ligadoHa < PRAZO_DO_SISTEMA -> Frente.Espera
    else -> Frente.Discreta
}

fun Estado.naNotificacao() = listOf(esquerdo, direito, estojo, cor, ajustes.modo, multiponto?.aqui, outro)
