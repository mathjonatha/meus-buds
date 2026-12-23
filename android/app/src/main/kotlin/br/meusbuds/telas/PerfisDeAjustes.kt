package br.meusbuds.telas

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import br.meusbuds.config.PERFIS_NO_MAXIMO
import br.meusbuds.nucleo.Onde
import br.meusbuds.nucleo.Perfil
import br.meusbuds.nucleo.Quem
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Secao
import br.meusbuds.poeEDevolve
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.resumo
import br.meusbuds.visual.tr

@Composable
fun PerfisDeAjustes() {
    val motor = LocalContext.current.poeEDevolve
    val c = LocalCores.current
    val config = preferencias()
    val emUso by motor.emUso.collectAsState()
    val ligado = estadoDoFone().sincronizado
    val lugares = lugaresSalvos()
    val ligacoes = ligacoesSalvas()
    val cabe = config.perfis.size < PERFIS_NO_MAXIMO
    Secao(tr("Perfis de configurações")) {
        Text(tr("Mudam vários ajustes de uma vez. Ao parar de usar, tudo volta ao que era"), color = c.apagado, style = Letra.nota)
        if (config.perfis.isEmpty()) Text(tr("Nenhum perfil. Crie um para mudar vários ajustes de uma vez."), Modifier.padding(top = 12.dp), c.apagado)
        config.perfis.forEach { p ->
            val usando = p.nome == emUso
            val edita = Modifier.clickable(onClickLabel = tr("Editar perfil"), role = Role.Button) { Edicao.abre(p.nome, p) }
            val entra = ligacoes.ondeEntra(p.nome, lugares).joinToString { o -> lugares.firstOrNull { o == Onde.Em(it.id) }?.nome ?: tr("outro lugar") }
            val sozinho = entra.takeIf { it.isNotEmpty() }?.let { tr("Entra sozinho em {0}", it) }
            val toque: @Composable () -> Unit = {
                TextButton({ Edicao.abre(p.nome, p) }, contentPadding = PaddingValues(0.dp)) { Text(tr("Editar perfil"), color = c.cor) }
            }
            Linha(p.nome, listOfNotNull(resumo(p, config.curvas), sozinho).joinToString(" · "), edita, abaixo = toque) {
                Botao(if (usando) tr("Parar de usar") else tr("Usar agora"), cheio = usando) { motor.usa(p.takeUnless { usando }, Quem.Mao) }
            }
        }
        Column(Modifier.padding(top = 12.dp), Arrangement.spacedBy(8.dp)) {
            Botao(tr("Novo perfil"), Modifier.fillMaxWidth(), ativo = cabe) { Edicao.abre(null, Perfil()) }
            Botao(tr("Criar do jeito que está agora"), Modifier.fillMaxWidth(), ativo = cabe && ligado) { Edicao.abre(null, motor.doJeitoQueEsta("")) }
        }
    }
}
