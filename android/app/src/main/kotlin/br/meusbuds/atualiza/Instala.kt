package br.meusbuds.atualiza

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import androidx.core.content.IntentCompat
import br.meusbuds.JanelaPrincipal
import br.meusbuds.servico.Notificacao
import br.meusbuds.visual.tr
import java.io.File

object Instala {
    fun entrega(ctx: Context, apk: File) {
        val instalador = ctx.packageManager.packageInstaller
        instalador.mySessions.forEach { runCatching { instalador.abandonSession(it.sessionId) } }
        val pedido = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(ctx.packageName)
            setSize(apk.length())
            setInstallReason(PackageManager.INSTALL_REASON_USER)
            setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = instalador.createSession(pedido)
        instalador.openSession(id).use { sessao ->
            sessao.openWrite("meus-buds.apk", 0, apk.length()).use { saida ->
                apk.inputStream().use { it.copyTo(saida) }
                sessao.fsync(saida)
            }
            val resposta = PendingIntent.getBroadcast(
                ctx, id, Intent(ctx, RecebeInstalacao::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            sessao.commit(resposta.intentSender)
        }
    }
}

class RecebeInstalacao : BroadcastReceiver() {
    override fun onReceive(ctx: Context, i: Intent) {
        val detalhe = i.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        when (val s = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> pergunta(ctx, IntentCompat.getParcelableExtra(i, Intent.EXTRA_INTENT, Intent::class.java) ?: return)
            PackageInstaller.STATUS_SUCCESS, PackageInstaller.STATUS_FAILURE_ABORTED -> Unit
            PackageInstaller.STATUS_FAILURE_BLOCKED -> Atualizador.naoInstalou(
                ctx, detalhe, tr("O aparelho bloqueou a instalação. Em aparelhos Samsung, desligue o Bloqueador automático e tente de novo."),
            )
            else -> Atualizador.naoInstalou(ctx, "$s $detalhe")
        }
    }

    private fun pergunta(ctx: Context, tela: Intent) {
        tela.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (JanelaPrincipal.naTela) return ctx.startActivity(tela)
        Notificacao(ctx).mostraTela(5, tr("Atualização do Meus Buds"), tr("Toque para instalar"), tela)
    }
}
