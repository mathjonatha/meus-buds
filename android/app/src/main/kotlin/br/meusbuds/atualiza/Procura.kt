package br.meusbuds.atualiza

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import br.meusbuds.fone
import java.util.concurrent.TimeUnit

class Procura(private val ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result {
        Atualizador.procura(ctx, naMao = false)
        return Result.success()
    }

    companion object {
        private const val NOME = "procura-atualizacao"

        fun agenda(ctx: Context) {
            val central = WorkManager.getInstance(ctx)
            if (!ctx.fone.preferencias.config.value.atualizarSozinho) {
                central.cancelUniqueWork(NOME)
                return
            }
            val rede = Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).setRequiresBatteryNotLow(true).build()
            val pedido = PeriodicWorkRequestBuilder<Procura>(1, TimeUnit.DAYS).setConstraints(rede).setInitialDelay(1, TimeUnit.HOURS).build()
            central.enqueueUniquePeriodicWork(NOME, ExistingPeriodicWorkPolicy.KEEP, pedido)
        }

        fun redeLivre(ctx: Context): Boolean {
            val c = ctx.getSystemService(ConnectivityManager::class.java)
            return c.getNetworkCapabilities(c.activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) == true
        }
    }
}
