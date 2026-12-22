package br.meusbuds.teste

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.glance.appwidget.ExperimentalGlanceRemoteViewsApi
import androidx.glance.appwidget.compose
import br.meusbuds.widget.WidgetFone
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalGlanceRemoteViewsApi::class)
fun fotografaWidget(ctx: Context) = CoroutineScope(Dispatchers.Main).launch {
    val densidade = ctx.resources.displayMetrics.density
    val largura = (330 * densidade).toInt()
    val altura = (138 * densidade).toInt()
    val vista = WidgetFone().compose(ctx, size = DpSize(330.dp, 138.dp))
    val moldura = FrameLayout(ctx)
    moldura.addView(vista.apply(ctx, moldura))
    delay(300)
    moldura.measure(View.MeasureSpec.makeMeasureSpec(largura, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(altura, View.MeasureSpec.EXACTLY))
    moldura.layout(0, 0, largura, altura)
    val imagem = createBitmap(largura, altura)
    moldura.draw(Canvas(imagem))
    File(ctx.filesDir, "widget.png").outputStream().use { imagem.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
