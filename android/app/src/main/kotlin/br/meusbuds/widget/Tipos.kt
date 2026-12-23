package br.meusbuds.widget

import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.visual.tr

val TipoDeWidget.receptor
    get() = when (this) {
        TipoDeWidget.Completo -> RecebeWidget::class.java
        TipoDeWidget.Bateria -> RecebeWidgetBateria::class.java
        TipoDeWidget.Ruido -> RecebeWidgetRuido::class.java
        TipoDeWidget.Perfis -> RecebeWidgetPerfis::class.java
        TipoDeWidget.Musica -> RecebeWidgetMusica::class.java
        TipoDeWidget.Botao -> RecebeWidgetBotao::class.java
    }

fun TipoDeWidget.desenho(): WidgetDoFone = when (this) {
    TipoDeWidget.Completo -> WidgetFone()
    TipoDeWidget.Bateria -> WidgetBateria()
    TipoDeWidget.Ruido -> WidgetRuido()
    TipoDeWidget.Perfis -> WidgetPerfis()
    TipoDeWidget.Musica -> WidgetMusica()
    TipoDeWidget.Botao -> WidgetBotao()
}

val TipoDeWidget.nome
    get() = when (this) {
        TipoDeWidget.Completo -> tr("Completo")
        TipoDeWidget.Bateria -> tr("Bateria")
        TipoDeWidget.Ruido -> tr("Modo de ruído")
        TipoDeWidget.Perfis -> tr("Perfis")
        TipoDeWidget.Musica -> tr("Música e som")
        TipoDeWidget.Botao -> tr("Botão")
    }

val TipoDeWidget.frase
    get() = when (this) {
        TipoDeWidget.Completo -> tr("Bateria dos fones e controle de ruído")
        TipoDeWidget.Bateria -> tr("A carga dos fones e do estojo")
        TipoDeWidget.Ruido -> tr("Troque o modo com um toque")
        TipoDeWidget.Perfis -> tr("Use um perfil com um toque")
        TipoDeWidget.Musica -> tr("Controle a música e o equalizador")
        TipoDeWidget.Botao -> tr("Um toque para o que você escolher")
    }
