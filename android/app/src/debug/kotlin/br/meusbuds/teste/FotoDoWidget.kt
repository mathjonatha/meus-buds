package br.meusbuds.teste

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.datastore.preferences.core.emptyPreferences
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.compose
import br.meusbuds.nucleo.NoBotao
import br.meusbuds.nucleo.TipoDeWidget
import br.meusbuds.widget.comoEscolha
import br.meusbuds.widget.desenho
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
fun fotografaWidget(ctx: Context, pedido: Intent) = CoroutineScope(Dispatchers.Main).launch {
    val tipo = TipoDeWidget.entries.firstOrNull { it.name == pedido.getStringExtra("widget") } ?: TipoDeWidget.Completo
    val tamanho = DpSize(pedido.getIntExtra("largura", 330).dp, pedido.getIntExtra("altura", 138).dp)
    val estado = NoBotao.le(pedido.getStringExtra("escolha"))?.let(::comoEscolha) ?: emptyPreferences()
    val densidade = ctx.resources.displayMetrics.density
    val largura = (tamanho.width.value * densidade).toInt()
    val altura = (tamanho.height.value * densidade).toInt()
    val vista = tipo.desenho().compose(ctx, size = tamanho, state = estado)
    val moldura = FrameLayout(ctx)
    moldura.addView(vista.apply(ctx, moldura))
    delay(300)
    moldura.measure(View.MeasureSpec.makeMeasureSpec(largura, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(altura, View.MeasureSpec.EXACTLY))
    moldura.layout(0, 0, largura, altura)
    val imagem = createBitmap(largura, altura)
    moldura.draw(Canvas(imagem))
    File(ctx.filesDir, pedido.getStringExtra("arquivo")?.let { File(it).name } ?: "widget.png")
        .outputStream().use { imagem.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
