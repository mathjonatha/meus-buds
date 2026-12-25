package br.meusbuds.telas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import br.meusbuds.atualiza.Atualizacao
import br.meusbuds.atualiza.Atualizador
import br.meusbuds.atualiza.versaoDoApp
import br.meusbuds.config.Config
import br.meusbuds.escuta.ServicoEscuta
import br.meusbuds.nucleo.ETAPAS_DO_COMECO
import br.meusbuds.permissao.liberadoAgora
import br.meusbuds.poeEDevolve
import br.meusbuds.servico.PausaDaMusica
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.MODOS
import br.meusbuds.visual.hora
import br.meusbuds.visual.nome
import br.meusbuds.visual.tr

private fun junta(vararg partes: String?) = partes.filterNot { it.isNullOrEmpty() }.joinToString(" · ")

@Composable
fun resumoDa(p: Pagina): String {
    val config = preferencias()
    val e = estadoDoFone()
    val a = e.ajustes
    val pronto = e.sincronizado
    return when (p) {
        Pagina.Equalizador -> junta(equalizadores().nome(a.eq).takeIf { pronto }, tr("Curvas e balanço"))
        Pagina.Ruido -> junta(MODOS.nome(a.modo).takeIf { pronto }, tr("Voz, sirenes e sons altos"))
        Pagina.Inteligente -> if (config.inteligente.pelaMusica) tr("Muda com a música") else tr("Pela música, hora e volume")
        Pagina.Ambiente -> tr("Escolher sons")
        Pagina.Chamadas -> tr("Minha voz, reunião e baixa latência")
        Pagina.Pausa -> resumoDaPausa()
        Pagina.Escuta -> if (ServicoEscuta.ouvindo.collectAsState().value) tr("Ligado") else tr("Ouça de longe o que o {0} capta", APARELHO)
        Pagina.Haste -> tr("Apertar, segurar e deslizar")
        Pagina.Cabeca -> tr("Gestos de sim e não, comandos de voz")
        Pagina.Troca -> if (config.trocaAutomatica) tr("Automática") else tr("Só pelo botão")
        Pagina.Perfis -> resumoDosPerfis(config)
        Pagina.Avisos -> tr("Notificação, cartão e bateria")
        Pagina.Widgets -> resumoDosWidgets()
        Pagina.Aplicativo -> resumoDoAplicativo()
        Pagina.Cuidados -> tr("Encaixe, sensores, pareamento e fábrica")
        Pagina.Sobre -> resumoDaVersao()
    }
}

@Composable
private fun resumoDaVersao(): String {
    val s by Atualizador.situacao.collectAsState()
    return (s as? Atualizacao.Pronta)?.let { tr("Atualizar para {0}", it.versao) } ?: junta("Buds4 Pro", tr("Versão {0}", LocalContext.current.versaoDoApp))
}

@Composable
private fun resumoDaPausa(): String {
    val fim by PausaDaMusica.fim.collectAsState()
    val economia by LocalContext.current.poeEDevolve.economia.collectAsState()
    return fim?.let { tr("Pausa às {0}", hora(LocalContext.current, it)) } ?: if (economia.ativa) tr("Economizando bateria") else tr("Economia e pausar a música")
}

@Composable
private fun resumoDosPerfis(config: Config): String {
    val emUso by LocalContext.current.poeEDevolve.emUso.collectAsState()
    return emUso?.let { tr("Usando {0}", it) } ?: config.perfis.joinToString { it.nome }.ifEmpty { tr("Mudam vários ajustes de uma vez") }
}

@Composable
private fun resumoDoAplicativo(): String {
    val l = liberadoAgora()
    val faltam = ETAPAS_DO_COMECO.filter { l.falta(it) }
    return if (faltam.isEmpty()) tr("Aparência, permissões e cópia") else tr("Falta permitir: {0}", faltam.joinToString { nomeDaEtapa(it) })
}
