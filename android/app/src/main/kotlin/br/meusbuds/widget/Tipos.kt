package br.meusbuds.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import br.meusbuds.nucleo.Medida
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

val TipoDeWidget.vitrine
    get() = when (this) {
        TipoDeWidget.Completo -> Medida(300, 118)
        TipoDeWidget.Bateria, TipoDeWidget.Ruido -> Medida(160, 64)
        TipoDeWidget.Perfis -> Medida(200, 118)
        TipoDeWidget.Musica -> Medida(300, 64)
        TipoDeWidget.Botao -> Medida(72, 72)
    }

fun Context.naTelaInicial(t: TipoDeWidget): Set<Int> =
    AppWidgetManager.getInstance(this).getAppWidgetIds(ComponentName(this, t.receptor)).toSet()

fun Context.vaiParaATelaInicial() =
    startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
