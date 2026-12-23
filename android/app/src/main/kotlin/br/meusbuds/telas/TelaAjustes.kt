package br.meusbuds.telas

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import br.meusbuds.R
import br.meusbuds.config.CorDoFone
import br.meusbuds.config.Destaque
import br.meusbuds.config.Tema
import br.meusbuds.nucleo.Campos
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Secao
import br.meusbuds.pecas.Segmento
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.Idioma
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.coresDe
import br.meusbuds.visual.tr

private const val PROJETO = "https://github.com/mathjonatha/meus-buds"
private val TEMAS get() = listOf(Tema.Escuro to tr("Escuro"), Tema.Claro to tr("Claro"), Tema.Sistema to tr("Sistema"))
private val DESTAQUES get() = listOf(
    Destaque.Pessego to tr("Pêssego"), Destaque.Gelo to tr("Gelo"), Destaque.Rosa to tr("Rosa"), Destaque.Aco to tr("Aço"), Destaque.Sistema to tr("Cores do {0}", APARELHO),
)
private val CORES get() = listOf(CorDoFone.Auto to tr("Automática"), CorDoFone.Preto to tr("Preto"), CorDoFone.Branco to tr("Branco"), CorDoFone.Pessego to tr("Pêssego"))

@Composable
fun TelaAjustes() {
    val fone = LocalFone.current
    val config = preferencias()
    Secao(tr("Aparência")) {
        Segmento(TEMAS, config.tema, Modifier.padding(vertical = 8.dp)) { fone.preferencias.muda { copy(tema = it) } }
        Linha(tr("Cor de destaque"), DESTAQUES.first { it.first == config.destaque }.second) { Amostras(config.destaque) }
        Escolha(tr("Cor do fone"), CORES, config.corDoFone) { fone.preferencias.muda { copy(corDoFone = it) } }
    }
    Secao(tr("Chamadas e áudio")) {
        Chave(Campos.propriaVoz, tr("Ouvir minha voz em chamadas"))
        Chave(Campos.caminhoChamada, tr("Passar a chamada para o fone ao colocar"), tr("E de volta ao {0} ao tirar", APARELHO))
        Chave(Campos.chamadaNitida, tr("Som de chamada mais nítido"))
        Chave(Campos.baixaLatencia, tr("Baixa latência"), tr("Menos atraso em jogos e vídeos"))
        Chave(Campos.espacial, tr("Áudio 360"), tr("Ativa no fone. O efeito completo depende de um aparelho Galaxy"))
        Chave(Campos.falarSemParar, tr("Falar sem interrupção"), tr("Recurso de voz da Samsung"))
        Chave(Campos.comandosVoz, tr("Comandos de voz"), tr("Reconhecidos pelo próprio fone, no idioma instalado nele"))
    }
    Ferramentas()
    Sobre()
    Restaurar()
    Idiomas()
    Projeto()
}

@Composable
private fun Idiomas() {
    val ctx = LocalContext.current
    val c = LocalCores.current
    Row(Modifier.padding(top = 28.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Icon(painterResource(R.drawable.ic_idioma), null, Modifier.size(24.dp), c.apagado)
        Box(Modifier.weight(1f)) { Escolha(tr("Idioma"), Idioma.OPCOES.map { it to it.nome }, Idioma.atual) { Idioma.troca(ctx, it) } }
    }
}

@Composable
private fun Projeto() {
    val ctx = LocalContext.current
    val c = LocalCores.current
    Row(
        Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(14.dp)).background(c.alto)
            .clickable(role = Role.Button) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, PROJETO.toUri())) } }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_github), null, Modifier.size(28.dp), c.tinta)
        Column {
            Text(tr("Projeto de código aberto"), color = c.tinta)
            Text(tr("Conheça e acompanhe no GitHub"), color = c.cor, style = Letra.nota)
        }
    }
}

@Composable
private fun Amostras(atual: Destaque) {
    val fone = LocalFone.current
    val ctx = LocalContext.current
    val c = LocalCores.current
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        DESTAQUES.forEach { (d, nome) ->
            val dele = coresDe(ctx, d, c.escuro).cor
            Box(
                Modifier.size(36.dp).clip(CircleShape).border(2.dp, if (d == atual) c.tinta else c.alto.copy(0f), CircleShape).padding(5.dp)
                    .clip(CircleShape).background(dele).semantics { contentDescription = nome }
                    .selectable(d == atual, role = Role.RadioButton) { fone.preferencias.muda { copy(destaque = d) } },
            )
        }
    }
}

@Composable
private fun Sobre() {
    val i = estadoDoFone().info
    fun n(v: Double?, casas: Int, u: String) = v?.let { "%.${casas}f %s".format(Idioma.local, it, u) }
    val linhas = listOf(
        tr("Modelo") to "Galaxy Buds4 Pro (SM-R640)", tr("Firmware esquerdo") to i.firmwareE, tr("Firmware direito") to i.firmwareD, "Hardware" to i.hardware,
        tr("Versão do estojo") to i.estojoVersao, tr("Série esquerdo") to i.serieE, tr("Série direito") to i.serieD,
        tr("Temperatura") to n(i.temperaturaE, 1, "°C")?.let { "$it / ${n(i.temperaturaD, 1, "°C")}" },
        tr("Ciclos de carga") to i.ciclosE?.let { "$it / ${i.ciclosD}" },
    )
    Secao(tr("Sobre o fone")) {
        linhas.forEach { (t, v) -> if (v != null) Linha(t) { Text(v, color = LocalCores.current.apagado, style = Letra.nota) } }
        Text(
            tr("Este app não atualiza o firmware. Modelo 3D: “SUMSUNG Buds 4 Pro”, de zhe_kan, CC BY-NC-SA 4.0.") + " " +
                tr("Protocolo: GalaxyBudsClient, Pods4, BudsBar, buds-connect, BudsSwitch e galaxy-buds-multipoint."),
            Modifier.padding(top = 12.dp), LocalCores.current.apagado, style = Letra.nota,
        )
    }
}
