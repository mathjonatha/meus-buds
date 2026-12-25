package br.meusbuds.telas

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.Etapa
import br.meusbuds.nucleo.Liberado
import br.meusbuds.pecas.Botao
import br.meusbuds.permissao.Pedido
import br.meusbuds.permissao.abreDetalhes
import br.meusbuds.permissao.abreInicioAutomatico
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr

fun nomeDaEtapa(e: Etapa) = when (e) {
    Etapa.Bluetooth -> tr("Dispositivos por perto")
    Etapa.Avisos -> tr("Avisos")
    Etapa.Cartao -> tr("Aparecer sobre outros apps")
    Etapa.Lugar -> tr("Localização")
    Etapa.Sempre -> tr("Sem restrição de bateria")
    Etapa.Microfone -> tr("Microfone")
    Etapa.Musica -> tr("Saber o que toca")
    Etapa.Instalar -> tr("Instalar atualizações")
    Etapa.Comeco, Etapa.Fim -> ""
}

private fun dizeres(e: Etapa, l: Liberado) = when (e) {
    Etapa.Bluetooth -> tr("Dispositivos por perto") to tr("É assim que o app conversa com os fones. Sem isso, só dá para ver a demonstração")
    Etapa.Avisos -> tr("Avisos") to tr("Para avisar de bateria acabando, carga completa e versão nova")
    Etapa.Cartao -> tr("Cartão animado") to tr("Mostra os fones ao conectar e o modo ao trocar, por cima de outros apps")
    Etapa.Lugar -> when {
        l.lugarSempre -> tr("Localização") to tr("Permitido. O lugar fica só neste {0}", APARELHO)
        l.lugarNoUso -> tr("Permitir o tempo todo") to tr("Escolha “Permitir o tempo todo”. Os fones desconectam com o app fechado, e sem isso o Android não informa o lugar")
        else -> tr("Localização") to tr("Para achar os fones se perder e trocar o perfil sozinho em casa, no trabalho ou na rua. O lugar fica só neste {0}", APARELHO)
    }
    Etapa.Sempre -> tr("Sempre pronto") to tr("Sem restrição de bateria, o app acorda quando os fones conectam")
    Etapa.Microfone -> tr("Microfone") to tr("Sem a permissão de microfone, não há o que ouvir.")
    Etapa.Musica -> tr("Saber o que toca") to tr("Para ver título e artista, o Android exige o acesso às notificações. O Meus Buds não recebe nem lê nenhuma delas")
    Etapa.Instalar -> tr("Instalar atualizações") to tr("Permita que o Meus Buds instale a própria atualização.")
    Etapa.Comeco, Etapa.Fim -> "" to ""
}

@Composable
fun PecaDoPasso(
    titulo: String, frase: String, cheia: Boolean, desenho: @Composable () -> Unit,
    extra: @Composable ColumnScope.() -> Unit = {}, botoes: @Composable ColumnScope.() -> Unit,
) = BoxWithConstraints(if (cheia) Modifier.fillMaxSize() else Modifier.fillMaxWidth(), Alignment.TopCenter) {
    val c = LocalCores.current
    val textos: @Composable ColumnScope.() -> Unit = {
        Text(titulo, Modifier.semantics { heading() }, style = Letra.titulo, textAlign = TextAlign.Center)
        Text(frase, Modifier.padding(top = 8.dp), c.apagado, textAlign = TextAlign.Center)
        extra()
    }
    val fim: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(vertical = 16.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally, botoes)
    }
    if (maxWidth > maxHeight) {
        Row(Modifier.widthIn(max = 900.dp).padding(horizontal = 24.dp), Arrangement.spacedBy(32.dp), Alignment.CenterVertically) {
            Box(Modifier.weight(1f), Alignment.Center) { desenho() }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Rola(cheia, textos)
                fim()
            }
        }
    } else Column(Modifier.widthIn(max = 480.dp).padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Rola(cheia) {
            desenho()
            Spacer(Modifier.height(24.dp))
            textos()
        }
        fim()
    }
}

@Composable
private fun ColumnScope.Rola(cheia: Boolean, conteudo: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.weight(1f, cheia).fillMaxWidth().verticalScroll(rememberScrollState()), Arrangement.Center, Alignment.CenterHorizontally, conteudo,
)

@Composable
fun PassoDePermissao(e: Etapa, pedido: Pedido, cheia: Boolean, adiante: () -> Unit, extra: @Composable ColumnScope.() -> Unit = {}) {
    val ctx = LocalContext.current
    val c = LocalCores.current
    val l = pedido.liberado
    val falta = l.falta(e)
    val inicio = e == Etapa.Sempre && l.inicioAutomatico
    val (titulo, frase) = dizeres(e, l)
    val largo = Modifier.fillMaxWidth()
    PecaDoPasso(titulo, frase, cheia, { DesenhoDaEtapa(e) }, {
        if (inicio) Text(tr("Neste {0}, ligue também o início automático", APARELHO), Modifier.padding(top = 12.dp), c.apagado, textAlign = TextAlign.Center)
        if (e == Etapa.Musica && falta && Build.VERSION.SDK_INT >= 33) {
            Text(tr("Se o Android disser que é uma configuração restrita: abra os detalhes do app, toque nos três pontos e em “Permitir configurações restritas”"), Modifier.padding(top = 12.dp), c.apagado, textAlign = TextAlign.Center)
        }
        extra()
    }) {
        if (falta) Botao(if (pedido.deVez) tr("Abrir configurações") else tr("Permitir"), largo, cheio = true, linhas = 2, faz = pedido.pede)
        if (e == Etapa.Musica && falta && Build.VERSION.SDK_INT >= 33) Botao(tr("Abrir detalhes do app"), largo, linhas = 2) { ctx.abreDetalhes() }
        if (inicio) Botao(tr("Abrir início automático"), largo, cheio = !falta, linhas = 2) { ctx.abreInicioAutomatico() }
        Botao(if (falta) tr("Agora não") else tr("Continuar"), largo, cheio = !falta && !inicio, linhas = 2, faz = adiante)
    }
}
