package br.meusbuds.telas

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import br.meusbuds.R
import br.meusbuds.config.CorDoFone
import br.meusbuds.config.Destaque
import br.meusbuds.config.Tema
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Chave
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Secao
import br.meusbuds.permissao.PrimeiroUso
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.Idioma
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.coresDe
import br.meusbuds.visual.tr

private val TEMAS get() = listOf(Tema.Escuro to tr("Escuro"), Tema.Claro to tr("Claro"), Tema.Sistema to tr("Sistema"))
private val DESTAQUES get() = listOf(
    Destaque.Pessego to tr("Pêssego"), Destaque.Gelo to tr("Gelo"), Destaque.Rosa to tr("Rosa"), Destaque.Aco to tr("Aço"), Destaque.Sistema to tr("Cores do {0}", APARELHO),
)
private val CORES get() = listOf(CorDoFone.Auto to tr("Automática"), CorDoFone.Preto to tr("Preto"), CorDoFone.Branco to tr("Branco"), CorDoFone.Pessego to tr("Pêssego"))

@Composable
fun Aplicativo() {
    val ctx = LocalContext.current
    val escuro = LocalCores.current.escuro
    val fone = LocalFone.current
    val config = preferencias()
    Escolha(tr("Tema"), TEMAS, config.tema) { fone.preferencias.muda { copy(tema = it) } }
    Escolha(tr("Cor de destaque"), DESTAQUES, config.destaque, amostra = { coresDe(ctx, it, escuro).cor }) { fone.preferencias.muda { copy(destaque = it) } }
    Escolha(tr("Cor do fone"), CORES, config.corDoFone) { fone.preferencias.muda { copy(corDoFone = it) } }
    Idiomas()
    Secao(tr("Permissões")) { Permissoes() }
    Secao(tr("Exportar e importar")) { PreferenciasEmArquivo() }
}

@Composable
fun Sobre() {
    SobreOFone()
    Saude()
    Secao(tr("Sobre o app")) { SobreOApp() }
}

@Composable
private fun SobreOApp() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val demonstrando by fone.demonstrando.collectAsState()
    Chave(tr("Modo demonstração"), tr("Mostra o app funcionando sem os fones. Nada é enviado a eles"), demonstrando) { fone.demonstra(it) }
    Botao(tr("Ver a apresentação de novo"), Modifier.fillMaxWidth().padding(vertical = 12.dp), linhas = 2) { PrimeiroUso.reabre(ctx) }
    ChaveLocal(tr("Atualizar sozinho"), tr("Baixa a versão nova do GitHub, só no Wi-Fi, e instala quando os fones não estiverem em uso"), { it.atualizarSozinho }) { copy(atualizarSozinho = it) }
    Text(
        tr("Este app não atualiza o firmware. Modelo 3D: “SUMSUNG Buds 4 Pro”, de zhe_kan, CC BY-NC-SA 4.0.") + " " +
            tr("Protocolo: GalaxyBudsClient, Pods4, BudsBar, buds-connect, BudsSwitch e galaxy-buds-multipoint."),
        Modifier.padding(top = 12.dp), LocalCores.current.apagado, style = Letra.nota,
    )
    Projeto()
    Versao()
}

@Composable
private fun Idiomas() {
    val ctx = LocalContext.current
    Escolha(tr("Idioma"), Idioma.OPCOES.map { it to it.nome }, Idioma.atual) { Idioma.troca(ctx, it) }
}

@Composable
private fun Projeto() {
    val ctx = LocalContext.current
    val c = LocalCores.current
    Row(
        Modifier.fillMaxWidth().padding(top = 16.dp).clip(RoundedCornerShape(14.dp)).background(c.alto)
            .clickable(role = Role.Button) { ctx.abrePagina(PROJETO) }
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
private fun SobreOFone() {
    val i = estadoDoFone().info
    fun n(v: Double?, casas: Int, u: String) = v?.let { "%.${casas}f %s".format(Idioma.local, it, u) }
    val linhas = listOf(
        tr("Modelo") to "Galaxy Buds4 Pro (SM-R640)", tr("Firmware esquerdo") to i.firmwareE, tr("Firmware direito") to i.firmwareD, "Hardware" to i.hardware,
        tr("Versão do estojo") to i.estojoVersao, tr("Série esquerdo") to i.serieE, tr("Série direito") to i.serieD,
        tr("Temperatura") to n(i.temperaturaE, 1, "°C")?.let { "$it / ${n(i.temperaturaD, 1, "°C")}" },
        tr("Ciclos de carga") to i.ciclosE?.let { "$it / ${i.ciclosD}" },
    )
    linhas.forEach { (t, v) -> if (v != null) Linha(t) { Text(v, color = LocalCores.current.apagado, style = Letra.nota) } }
}
