package br.meusbuds.servico

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.compose.ui.graphics.toArgb
import br.meusbuds.JanelaPrincipal
import br.meusbuds.R
import br.meusbuds.config.Acao
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.Frente
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.coresDe
import br.meusbuds.som.SituacaoDoSom
import br.meusbuds.visual.situacaoDoSom
import br.meusbuds.visual.tr

class Notificacao(private val ctx: Context) {
    private val central = ctx.getSystemService(NotificationManager::class.java)

    init {
        preparaCanais()
    }

    fun preparaCanais() {
        central.createNotificationChannels(
            listOf(
                NotificationChannel(FONE, tr("Fone conectado"), NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
                NotificationChannel(DISCRETA, tr("Notificação discreta"), NotificationManager.IMPORTANCE_MIN).apply { setShowBadge(false) },
                NotificationChannel(AVISOS, tr("Avisos do fone"), NotificationManager.IMPORTANCE_HIGH),
            ),
        )
    }

    private val quadro = QuadroDaNotificacao(ctx)

    fun doFone(s: Situacao, e: Estado, frente: Frente): Notification {
        val c = ctx.fone.preferencias.config.value
        val inteira = frente == Frente.Completa
        val naHora = s == Situacao.Conectado && (inteira || frente == Frente.Discreta)
        val b = Notification.Builder(ctx, if (inteira) FONE else DISCRETA)
            .setSmallIcon(R.drawable.ic_fone)
            .setColor(coresDe(ctx, c.destaque, escuro = true).cor.toArgb())
            .setContentIntent(abre()).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false)
            .setCategory(Notification.CATEGORY_STATUS).setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(if (naHora) Notification.FOREGROUND_SERVICE_IMMEDIATE else Notification.FOREGROUND_SERVICE_DEFERRED)
        if (!inteira) return b.setContentTitle(quadro.resumo(s, e)).build()
        return b.setContentTitle(quadro.titulo(s, e)).setContentText(quadro.resumo(s, e))
            .setSubText(if (s == Situacao.Conectado) "Buds4 Pro" else null)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(quadro.pequeno(s, e)).setCustomBigContentView(quadro.grande(s, e))
            .build()
    }

    fun daEscuta(parar: PendingIntent): Notification = Notification.Builder(ctx, FONE)
        .setSmallIcon(R.drawable.ic_microfone).setContentTitle(tr("Ouvindo pelo microfone")).setContentText(tr("O som em volta do {0} está indo para o fone", APARELHO))
        .setContentIntent(abre()).setOngoing(true).setShowWhen(false)
        .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        .addAction(Notification.Action.Builder(Icon.createWithResource(ctx, R.drawable.ic_microfone), tr("Parar"), parar).build())
        .build()

    fun mostra(id: Int, titulo: String, texto: String, acao: Pair<String, Acao>? = null, calada: Boolean = false) {
        val b = Notification.Builder(ctx, if (calada) FONE else AVISOS).setSmallIcon(R.drawable.ic_fone).setContentTitle(titulo).setContentText(texto)
            .setContentIntent(abre()).setAutoCancel(true)
        acao?.let { (t, a) -> b.addAction(botao(t, a)) }
        central.notify(id, b.build())
    }

    fun mostraTela(id: Int, titulo: String, texto: String, tela: Intent) {
        val abre = PendingIntent.getActivity(ctx, id, tela, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        central.notify(id, Notification.Builder(ctx, AVISOS).setSmallIcon(R.drawable.ic_versao).setContentTitle(titulo).setContentText(texto).setContentIntent(abre).setAutoCancel(true).build())
    }

    fun doAmbiente(sons: String, s: SituacaoDoSom, parar: PendingIntent): Notification = Notification.Builder(ctx, FONE)
        .setSmallIcon(R.drawable.ic_som).setContentTitle(sons).setContentText(situacaoDoSom(ctx, s))
        .setContentIntent(abre()).setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setVisibility(Notification.VISIBILITY_PUBLIC)
        .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        .addAction(Notification.Action.Builder(Icon.createWithResource(ctx, R.drawable.ic_som), tr("Parar"), parar).build())
        .build()

    fun atualiza(n: Notification, id: Int = FIXA) = central.notify(id, n)

    private fun abre() = PendingIntent.getActivity(ctx, 0, Intent(ctx, JanelaPrincipal::class.java), PendingIntent.FLAG_IMMUTABLE)

    private fun botao(texto: String, a: Acao) =
        Notification.Action.Builder(Icon.createWithResource(ctx, R.drawable.ic_fone), texto, ServicoFone.pede(ctx, a)).build()

    companion object {
        const val FIXA = 1
        const val ESCUTA = 4
        const val AMBIENTE = 5
        private const val FONE = "fone"
        private const val DISCRETA = "discreta"
        private const val AVISOS = "avisos"
    }
}
