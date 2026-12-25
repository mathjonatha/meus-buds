package br.meusbuds.atualiza

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import br.meusbuds.R
import br.meusbuds.nucleo.VersaoPublicada
import br.meusbuds.nucleo.casaConfiavel
import br.meusbuds.leAte
import br.meusbuds.nucleo.leVersao
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class Recusada(motivo: String) : Exception(motivo)

class Baixa(private val ctx: Context) {
    private val origem = URL(ctx.getString(R.string.endereco_das_versoes))
    val arquivo = File(ctx.cacheDir, "atualizacao/meus-buds.apk")

    fun procura(): VersaoPublicada? {
        val c = abre(origem)
        return try {
            leVersao(c.inputStream.use { it.leAte(LIMITE_DA_LISTA) }.decodeToString())
        } finally {
            c.disconnect()
        }
    }

    fun baixa(v: VersaoPublicada, anda: (Int) -> Unit) {
        val novo = File(arquivo.path + ".novo").also { it.parentFile?.mkdirs() }
        val soma = MessageDigest.getInstance("SHA-256")
        var total = 0L
        val c = abre(URL(v.url))
        try {
            c.inputStream.use { entra ->
                novo.outputStream().use { sai ->
                    val b = ByteArray(64 * 1024)
                    var antes = -1
                    while (true) {
                        val n = entra.read(b)
                        if (n < 0) break
                        total += n
                        if (total > v.tamanho) throw Recusada("maior que o anunciado")
                        soma.update(b, 0, n)
                        sai.write(b, 0, n)
                        val p = (total * 100 / v.tamanho).toInt()
                        if (p != antes) anda(p.also { antes = it })
                    }
                }
            }
            if (total < v.tamanho) throw IOException("o arquivo veio incompleto")
            val hash = soma.digest().joinToString("") { "%02x".format(it) }
            if (!hash.equals(v.sha256, ignoreCase = true)) throw Recusada("a soma não confere")
            if (codigoDe(novo) != v.codigo) throw Recusada("o arquivo não é o anunciado")
            if (!novo.renameTo(arquivo)) throw IOException("não deu para guardar o arquivo")
        } finally {
            c.disconnect()
            novo.delete()
        }
    }

    fun guardada(): PackageInfo? = informacoes(arquivo)?.takeIf { it.longVersionCode > atual().longVersionCode && assinada(it) }

    fun apaga() {
        arquivo.delete()
    }

    fun atual(): PackageInfo = ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_SIGNING_CERTIFICATES)

    private fun informacoes(f: File) = ctx.packageManager.getPackageArchiveInfo(f.path, PackageManager.GET_SIGNING_CERTIFICATES)

    private fun codigoDe(f: File): Long? {
        val i = informacoes(f) ?: return null
        if (!assinada(i)) throw Recusada("a assinatura não é a deste app")
        return i.longVersionCode
    }

    private fun assinada(i: PackageInfo): Boolean {
        fun donos(p: PackageInfo) = p.signingInfo?.apkContentsSigners?.toSet().orEmpty()
        return i.packageName == ctx.packageName && donos(i).isNotEmpty() && donos(i) == donos(atual())
    }

    private fun abre(inicio: URL): HttpURLConnection {
        var u = inicio
        repeat(DESVIOS) {
            if (!casaConfiavel(u.protocol, u.host) && (u.host != origem.host || u.protocol != origem.protocol)) throw Recusada("endereço de fora: ${u.host}")
            val c = u.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = ESPERA
            c.readTimeout = ESPERA
            when (c.responseCode) {
                200 -> return c
                301, 302, 303, 307, 308 -> u = URL(u, c.getHeaderField("Location") ?: throw IOException("desvio sem endereço"))
                else -> throw IOException("resposta ${c.responseCode}")
            }
            c.disconnect()
        }
        throw IOException("desvios demais")
    }

    private companion object {
        const val DESVIOS = 5
        const val ESPERA = 20_000
        const val LIMITE_DA_LISTA = 256 * 1024
    }
}
