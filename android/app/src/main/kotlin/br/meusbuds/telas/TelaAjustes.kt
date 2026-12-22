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
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.coresDe
import java.util.Locale

private const val PROJETO = "https://github.com/mathjonatha/meus-buds"
private val PORTUGUES = Locale.forLanguageTag("pt-BR")
private val TEMAS = listOf(Tema.Escuro to "Escuro", Tema.Claro to "Claro", Tema.Sistema to "Sistema")
private val DESTAQUES = listOf(
    Destaque.Pessego to "Pêssego", Destaque.Gelo to "Gelo", Destaque.Rosa to "Rosa", Destaque.Aco to "Aço", Destaque.Sistema to "Cores do $APARELHO",
)
private val CORES = listOf(CorDoFone.Auto to "Automática", CorDoFone.Preto to "Preto", CorDoFone.Branco to "Branco", CorDoFone.Pessego to "Pêssego")

@Composable
fun TelaAjustes() {
    val fone = LocalFone.current
    val config = preferencias()
    Secao("Aparência") {
        Segmento(TEMAS, config.tema, Modifier.padding(vertical = 8.dp)) { fone.preferencias.muda { copy(tema = it) } }
        Linha("Cor de destaque", DESTAQUES.first { it.first == config.destaque }.second) { Amostras(config.destaque) }
        Escolha("Cor do fone", CORES, config.corDoFone) { fone.preferencias.muda { copy(corDoFone = it) } }
    }
    Secao("Chamadas e áudio") {
        Chave(Campos.propriaVoz, "Ouvir minha voz em chamadas")
        Chave(Campos.caminhoChamada, "Passar a chamada para o fone ao colocar", "E de volta ao $APARELHO ao tirar")
        Chave(Campos.chamadaNitida, "Som de chamada mais nítido")
        Chave(Campos.baixaLatencia, "Baixa latência", "Menos atraso em jogos e vídeos")
        Chave(Campos.espacial, "Áudio 360", "Ativa no fone. O efeito completo depende de um aparelho Galaxy")
        Chave(Campos.falarSemParar, "Falar sem interrupção", "Recurso de voz da Samsung")
        Chave(Campos.comandosVoz, "Comandos de voz", "Reconhecidos pelo próprio fone, no idioma instalado nele")
    }
    Ferramentas()
    Sobre()
    Restaurar()
    Projeto()
}

@Composable
private fun Projeto() {
    val ctx = LocalContext.current
    val c = LocalCores.current
    Row(
        Modifier.fillMaxWidth().padding(top = 28.dp).clip(RoundedCornerShape(14.dp)).background(c.alto)
            .clickable(role = Role.Button) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, PROJETO.toUri())) } }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        Arrangement.spacedBy(16.dp), Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_github), null, Modifier.size(28.dp), c.tinta)
        Column {
            Text("Projeto de código aberto", color = c.tinta)
            Text("Conheça e acompanhe no GitHub", color = c.cor, style = Letra.nota)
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
    fun n(v: Double?, casas: Int, u: String) = v?.let { "%.${casas}f %s".format(PORTUGUES, it, u) }
    val linhas = listOf(
        "Modelo" to "Galaxy Buds4 Pro (SM-R640)", "Firmware esquerdo" to i.firmwareE, "Firmware direito" to i.firmwareD, "Hardware" to i.hardware,
        "Versão do estojo" to i.estojoVersao, "Série esquerdo" to i.serieE, "Série direito" to i.serieD,
        "Temperatura" to n(i.temperaturaE, 1, "°C")?.let { "$it / ${n(i.temperaturaD, 1, "°C")}" },
        "Ciclos de carga" to i.ciclosE?.let { "$it / ${i.ciclosD}" },
    )
    Secao("Sobre o fone") {
        linhas.forEach { (t, v) -> if (v != null) Linha(t) { Text(v, color = LocalCores.current.apagado, style = Letra.nota) } }
        Text(
            "Este app não atualiza o firmware. Modelo 3D: “SUMSUNG Buds 4 Pro”, de zhe_kan, CC BY-NC-SA 4.0. " +
                "Protocolo: GalaxyBudsClient, Pods4, BudsBar, buds-connect, BudsSwitch e galaxy-buds-multipoint.",
            Modifier.padding(top = 12.dp), LocalCores.current.apagado, style = Letra.nota,
        )
    }
}
