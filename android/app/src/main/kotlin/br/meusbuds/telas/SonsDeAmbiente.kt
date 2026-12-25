package br.meusbuds.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.meusbuds.config.Config
import br.meusbuds.nucleo.Mistura
import br.meusbuds.nucleo.NOME_DA_MISTURA
import br.meusbuds.nucleo.PERFIS_DE_SOM
import br.meusbuds.nucleo.SONS_JUNTOS
import br.meusbuds.nucleo.SonsDeAmbiente
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Ficha
import br.meusbuds.pecas.Fileira
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Secao
import br.meusbuds.som.ServicoDoAmbiente
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.TEMAS_DOS_SONS
import br.meusbuds.visual.duracoes
import br.meusbuds.visual.nomeDaMistura
import br.meusbuds.visual.situacaoDoSom
import br.meusbuds.visual.tr

private const val MINHA = "*"
private const val MEUS_PERFIS = -1

private fun Config.muda(como: SonsDeAmbiente.() -> SonsDeAmbiente) = copy(sons = sons.como())

@Composable
fun SomNoInicio() {
    val ctx = LocalContext.current
    val abre = LocalAbre.current
    val sons = preferencias().sons
    val s by ServicoDoAmbiente.situacao.collectAsState()
    val atual = if (!s.ligado) "" else sons.perfil?.nome ?: MINHA
    val opcoes = listOf("" to tr("Desligado")) + listOfNotNull((MINHA to tr("Minha seleção")).takeIf { atual == MINHA }) + sons.perfis.map { it.nome to nomeDaMistura(it.nome) }
    Escolha(tr("Som de ambiente"), opcoes, atual, descricao = situacaoDoSom(ctx, s).ifEmpty { null }) { nome ->
        if (nome.isEmpty()) ServicoDoAmbiente.desliga(ctx) else sons.perfis.firstOrNull { it.nome == nome }?.let { ServicoDoAmbiente.toca(ctx, it) }
    }
    TextButton({ abre(Pagina.Ambiente) }, Modifier.offset(x = (-12).dp)) { Text(tr("Escolher sons"), color = LocalCores.current.cor) }
}

@Composable
fun SonsDeAmbiente() {
    val sons = preferencias().sons
    var tema by rememberSaveable {
        mutableIntStateOf(if (sons.escolhidos.isEmpty() || sons.perfil != null) MEUS_PERFIS else TEMAS_DOS_SONS.indexOfFirst { t -> t.sons.any { it.first == sons.escolhidos[0] } })
    }
    Mesa(sons)
    Secao(tr("Sons")) {
        Fileira(Modifier.padding(top = 4.dp)) {
            Ficha(tr("Meus perfis"), tema == MEUS_PERFIS) { tema = MEUS_PERFIS }
            TEMAS_DOS_SONS.forEachIndexed { i, t -> Ficha(t.nome, tema == i) { tema = i } }
        }
        if (tema == MEUS_PERFIS) MeusPerfis(sons) else SonsDoTema(tema, sons)
    }
}

@Composable
private fun Mesa(sons: SonsDeAmbiente) {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val s by ServicoDoAmbiente.situacao.collectAsState()
    var salvando by rememberSaveable { mutableStateOf(false) }
    val perfil = sons.perfil
    val titulo = if (sons.escolhidos.isEmpty()) tr("Nenhum som escolhido") else perfil?.let { nomeDaMistura(it.nome) } ?: tr("Minha seleção")
    val nota = if (sons.escolhidos.isEmpty()) tr("Toque em um som para ouvir. Dá para juntar até {0}.", SONS_JUNTOS) else situacaoDoSom(ctx, s).ifEmpty { null }
    Linha(titulo, nota) {
        Botao(if (s.ligado) tr("Parar") else tr("Tocar"), cheio = true, ativo = sons.escolhidos.isNotEmpty()) {
            if (s.ligado) ServicoDoAmbiente.desliga(ctx) else ServicoDoAmbiente.liga(ctx)
        }
    }
    if (sons.escolhidos.isNotEmpty()) Fichas(sons.escolhidos.map { it to nomeDoSom(it) }, sons)
    if (sons.escolhidos.isNotEmpty() && perfil == null) TextButton({
        if (sons.perfis.size < PERFIS_DE_SOM) salvando = true else fone.avisa(tr("São até {0} perfis de som. Apague um para salvar outro.", PERFIS_DE_SOM))
    }, Modifier.offset(x = (-12).dp)) { Text(tr("Salvar como perfil"), color = LocalCores.current.cor) }
    Escolha(tr("Duração"), duracoes(sons.minutos), sons.minutos) { fone.preferencias.muda { muda { copy(minutos = it) } } }
    Nivel(tr("Volume"), sons.volume, 0..100, 5, formato = { "$it%" }) { fone.preferencias.muda { muda { copy(volume = it) } } }
    if (salvando) NovoPerfil(sons) { salvando = false }
}

private fun nomeDoSom(id: String) = ServicoDoAmbiente.nomesDosSons(listOf(id))

@Composable
private fun Fichas(l: List<Pair<String, String>>, sons: SonsDeAmbiente) {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    FlowRow(Modifier.fillMaxWidth().padding(top = 4.dp), Arrangement.spacedBy(6.dp)) {
        l.forEach { (id, nome) ->
            val dentro = id in sons.escolhidos
            Ficha(nome, dentro, varias = true) {
                if (!dentro && sons.escolhidos.size >= SONS_JUNTOS) fone.avisa(tr("São até {0} sons juntos. Tire um para pôr outro.", SONS_JUNTOS)) else ServicoDoAmbiente.escolhe(ctx, id)
            }
        }
    }
}

@Composable
private fun SonsDoTema(tema: Int, sons: SonsDeAmbiente) = Fichas(TEMAS_DOS_SONS[tema].sons.map { (id, nome) -> id to tr(nome) }, sons)

@Composable
private fun MeusPerfis(sons: SonsDeAmbiente) {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val s by ServicoDoAmbiente.situacao.collectAsState()
    if (sons.perfis.isEmpty()) Text(tr("Escolha sons nas categorias e salve a combinação aqui."), Modifier.padding(top = 12.dp), LocalCores.current.apagado, style = Letra.nota)
    sons.perfis.forEach { p ->
        val toca = s.ligado && sons.perfil == p
        Linha(nomeDaMistura(p.nome), ServicoDoAmbiente.nomesDosSons(p.sons)) {
            Row(Modifier, Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                TextButton({ fone.preferencias.muda { muda { copy(perfis = perfis - p) } } }) { Text(tr("Apagar"), color = LocalCores.current.apagado) }
                Botao(if (toca) tr("Parar") else tr("Tocar")) { if (toca) ServicoDoAmbiente.desliga(ctx) else ServicoDoAmbiente.toca(ctx, p) }
            }
        }
    }
}

@Composable
private fun NovoPerfil(sons: SonsDeAmbiente, fecha: () -> Unit) {
    val fone = LocalFone.current
    val c = LocalCores.current
    var nome by remember { mutableStateOf("") }
    val limpo = nome.trim()
    val existe = sons.perfis.any { p -> listOf(p.nome, nomeDaMistura(p.nome)).any { it.equals(limpo, true) } }
    AlertDialog(
        fecha, containerColor = c.alto,
        title = { Text(tr("Salvar como perfil")) },
        text = {
            Column {
                OutlinedTextField(nome, { nome = it.take(NOME_DA_MISTURA) }, label = { Text(tr("Nome do perfil")) }, singleLine = true)
                if (existe) Text(tr("Já existe um perfil com esse nome."), Modifier.padding(top = 8.dp), c.alerta, style = Letra.nota)
            }
        },
        confirmButton = {
            Botao(tr("Salvar"), cheio = true, ativo = limpo.isNotEmpty() && !existe) {
                fone.preferencias.muda { muda { copy(perfis = listOf(Mistura(limpo, escolhidos)) + perfis) } }
                fecha()
            }
        },
        dismissButton = { Botao(tr("Cancelar"), faz = fecha) },
    )
}
