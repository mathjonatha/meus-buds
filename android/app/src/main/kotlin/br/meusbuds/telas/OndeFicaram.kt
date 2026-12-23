package br.meusbuds.telas

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import br.meusbuds.lugar.UltimoLugar
import br.meusbuds.lugar.localizacaoLigada
import br.meusbuds.nucleo.Etapa
import br.meusbuds.nucleo.Posicao
import br.meusbuds.nucleo.onde
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Secao
import br.meusbuds.permissao.liberadoAgora
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.dia
import br.meusbuds.visual.hora
import br.meusbuds.visual.tr
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun OndeFicaram() {
    val ctx = LocalContext.current
    val c = LocalCores.current
    val config = preferencias()
    val lugar = lugarGuardado()
    Secao(tr("Onde os fones ficaram")) {
        ChaveComPermissao(Etapa.Lugar, tr("Guardar o último lugar"), tr("Anota onde os fones estavam ao desconectar. Fica só neste {0}", APARELHO), { it.guardarLugar }) { copy(guardarLugar = it) }
        Quando(config.guardarLugar) {
            if (liberadoAgora().falta(Etapa.Lugar)) FaltaPermitirOLugar()
            LocalizacaoDesligada()
            if (lugar == null) {
                Text(tr("Nenhum lugar anotado ainda"), Modifier.padding(top = 12.dp), c.apagado, style = Letra.nota)
            } else {
                VistosPorUltimo(lugar)
                TextButton({ UltimoLugar.esquece(ctx) }, contentPadding = PaddingValues(0.dp)) { Text(tr("Esquecer este lugar"), color = c.cor) }
            }
        }
    }
}

@Composable
fun lugarGuardado(): Posicao? {
    val ctx = LocalContext.current
    val lugar by UltimoLugar.atual.collectAsState()
    LaunchedEffect(Unit) { UltimoLugar.confere(ctx) }
    return lugar.takeIf { preferencias().guardarLugar }
}

@Composable
fun VistosPorUltimo(p: Posicao) {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val nome = lugaresSalvos().onde(p)?.nome
    val margem = tr("Margem de {0} m", p.margem.roundToInt())
    Linha(tr("Vistos por último em {0}, às {1}", dia(p.hora), hora(ctx, p.hora)), if (nome == null) margem else "$nome · $margem") {
        Botao(tr("Ver no mapa")) { if (!ctx.abreNoMapa(p)) fone.avisa(tr("Nenhum app de mapa encontrado.")) }
    }
}

private fun Context.abreNoMapa(p: Posicao): Boolean {
    val ponto = "%.6f,%.6f".format(Locale.ROOT, p.latitude, p.longitude)
    val endereco = "geo:$ponto?q=$ponto(${Uri.encode(tr("Buds4 Pro"))})"
    return runCatching { startActivity(Intent(Intent.ACTION_VIEW, endereco.toUri())) }.isSuccess
}

@Composable
fun FaltaPermitirOLugar() = FaltaPermitir(
    Etapa.Lugar, tr("Permitir a localização"),
    tr("Escolha “Permitir o tempo todo”. Os fones desconectam com o app fechado, e sem isso o Android não informa o lugar"),
)

@Composable
fun LocalizacaoDesligada() {
    val ctx = LocalContext.current
    var ligada by remember { mutableStateOf(ctx.localizacaoLigada) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { ligada = ctx.localizacaoLigada }
    if (ligada) return
    Linha(tr("A localização está desligada"), tr("Ligue nas configurações do {0} para anotar o lugar", APARELHO)) {
        Botao(tr("Abrir configurações")) { ctx.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
    }
}
