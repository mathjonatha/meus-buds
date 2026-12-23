package br.meusbuds.servico

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration.UI_MODE_NIGHT_MASK
import android.content.res.Configuration.UI_MODE_NIGHT_YES
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.LayoutRes
import androidx.compose.ui.graphics.toArgb
import br.meusbuds.R
import br.meusbuds.config.Acao
import br.meusbuds.config.CorDoFone
import br.meusbuds.fone
import br.meusbuds.fone.Situacao
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.Lado
import br.meusbuds.tresd.corReal
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.Cores
import br.meusbuds.visual.MODOS
import br.meusbuds.visual.coresDe
import br.meusbuds.visual.nome
import br.meusbuds.visual.porcento
import br.meusbuds.visual.somNoOutro
import br.meusbuds.visual.tr
import br.meusbuds.widget.DesenhoDaCarga

class QuadroDaNotificacao(private val ctx: Context) {
    private val config get() = ctx.fone.preferencias.config.value

    private fun cores(): Cores {
        val escuro = ctx.resources.configuration.uiMode and UI_MODE_NIGHT_MASK == UI_MODE_NIGHT_YES
        return coresDe(ctx, config.destaque, escuro)
    }

    fun titulo(s: Situacao, e: Estado) = when {
        s != Situacao.Conectado -> tr("Buds4 Pro por perto")
        e.multiponto?.aqui == false -> somNoOutro(e)
        else -> tr("Som neste {0}", APARELHO)
    }

    fun resumo(s: Situacao, e: Estado) = if (s != Situacao.Conectado) tr("Toque para conectar") else
        "${if (e.ajustes.modo == 0) tr("Sem ANC") else MODOS.nome(e.ajustes.modo)}  ${tr("E {0}  D {1}", porcento(e.esquerdo.bateria), porcento(e.direito.bateria))}"

    fun pequeno(s: Situacao, e: Estado) = quadro(R.layout.notificacao_pequena, s, e).apply {
        setTextViewText(R.id.resumo, resumo(s, e))
        setTextColor(R.id.resumo, cores().apagado.toArgb())
    }

    fun grande(s: Situacao, e: Estado) = quadro(R.layout.notificacao_grande, s, e).apply {
        val c = cores()
        val ligado = s == Situacao.Conectado
        carga(R.id.carga_e, R.id.numero_e, R.id.nome_e, tr("Esquerdo"), e.esquerdo, c)
        carga(R.id.carga_c, R.id.numero_c, R.id.nome_c, tr("Estojo"), e.estojo, c)
        carga(R.id.carga_d, R.id.numero_d, R.id.nome_d, tr("Direito"), e.direito, c)
        ONDAS.forEachIndexed { m, id ->
            mostra(id, if (ligado) m == e.ajustes.modo else m == 0)
            setColorStateList(id, "setIndeterminateTintList", ColorStateList.valueOf((if (m == 0 || !ligado) c.apagado else c.cor).toArgb()))
        }
        mostra(R.id.modos, ligado)
        fundo(R.id.modos, c.toque)
        MODOS_ID.forEachIndexed { m, id ->
            val aceso = m == e.ajustes.modo
            setTextViewText(id, MODOS.nome(m))
            fundo(id, if (aceso) c.cor else c.toque)
            setTextColor(id, (if (aceso) c.sobreCor else c.tinta).toArgb())
            setOnClickPendingIntent(id, ServicoFone.pede(ctx, ACOES[m]))
        }
        mostra(R.id.trazer, !ligado || e.multiponto?.aqui == false)
        fundo(R.id.trazer, c.cor)
        setTextColor(R.id.trazer, c.sobreCor.toArgb())
        setTextViewText(R.id.trazer, if (ligado) tr("Trazer para cá") else tr("Conectar"))
        setOnClickPendingIntent(R.id.trazer, ServicoFone.pede(ctx, Acao.Trazer))
    }

    private fun quadro(@LayoutRes desenho: Int, s: Situacao, e: Estado) = RemoteViews(ctx.packageName, desenho).apply {
        val cor = corReal(config.corDoFone, e.cor)
        val guardados = s == Situacao.Conectado && e.esquerdo.lugar.noEstojo && e.direito.lugar.noEstojo
        setTextViewText(R.id.titulo, titulo(s, e))
        setTextColor(R.id.titulo, cores().tinta.toArgb())
        mostra(R.id.fone_preto, !guardados && cor == CorDoFone.Preto)
        mostra(R.id.fone_branco, !guardados && cor == CorDoFone.Branco)
        mostra(R.id.fone_pessego, !guardados && cor == CorDoFone.Pessego)
        mostra(R.id.estojo, guardados)
        setImageViewResource(
            R.id.estojo,
            when (cor) { CorDoFone.Branco -> R.drawable.estojo_branco; CorDoFone.Pessego -> R.drawable.estojo_pessego; else -> R.drawable.estojo_preto },
        )
    }

    private fun RemoteViews.carga(imagem: Int, numero: Int, nome: Int, texto: String, l: Lado, c: Cores) {
        val baixa = l.bateria?.let { it <= config.alertaBateria && !l.carregando } == true
        setImageViewBitmap(imagem, DesenhoDaCarga.faz(l.bateria, baixa, c, ctx.resources.displayMetrics.density))
        setTextViewText(numero, porcento(l.bateria))
        setTextColor(numero, (if (baixa) c.alerta else c.tinta).toArgb())
        setTextViewText(nome, texto)
        setTextColor(nome, c.apagado.toArgb())
    }

    private fun RemoteViews.mostra(id: Int, sim: Boolean) = setViewVisibility(id, if (sim) View.VISIBLE else View.GONE)

    private fun RemoteViews.fundo(id: Int, cor: androidx.compose.ui.graphics.Color) =
        setColorStateList(id, "setBackgroundTintList", ColorStateList.valueOf(cor.toArgb()))

    private companion object {
        val ONDAS = listOf(R.id.ondas_0, R.id.ondas_1, R.id.ondas_2, R.id.ondas_3)
        val MODOS_ID = listOf(R.id.modo_0, R.id.modo_1, R.id.modo_2, R.id.modo_3)
        val ACOES = listOf(Acao.Desligado, Acao.Anc, Acao.Ambiente, Acao.Adaptativo)
    }
}
