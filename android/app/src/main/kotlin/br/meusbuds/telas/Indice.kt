package br.meusbuds.telas

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.meusbuds.pecas.Cabecalho
import br.meusbuds.pecas.DuasColunas
import br.meusbuds.pecas.Entrada
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Grupo
import br.meusbuds.pecas.Rolavel
import br.meusbuds.pecas.Titulo
import br.meusbuds.visual.Idioma
import br.meusbuds.visual.Largura
import br.meusbuds.visual.LocalLargura
import br.meusbuds.visual.tr

val LocalAbre = staticCompositionLocalOf<(Pagina) -> Unit> { {} }

@Composable
fun Indice(aba: Aba) = Rolavel {
    val conteudo = @Composable {
        val abre = LocalAbre.current
        aba.categorias.forEach { c ->
            Grupo(c.nome) { c.paginas.forEach { p -> Entrada(p.nome, resumoDa(p)) { abre(p) } } }
        }
    }
    val dupla = LocalLargura.current == Largura.Dupla
    val largura = if (dupla) Modifier.widthIn(max = 1160.dp).padding(horizontal = 32.dp) else Modifier.widthIn(max = 640.dp).padding(horizontal = 20.dp)
    Column(Modifier.statusBarsPadding().then(largura)) {
        Titulo(aba.nome, Modifier.padding(top = 20.dp))
        if (dupla) DuasColunas(conteudo = conteudo) else conteudo()
        if (aba == Aba.Ajustes) Idiomas()
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun Idiomas() {
    val ctx = LocalContext.current
    Box(Modifier.widthIn(max = 640.dp).padding(top = 28.dp)) {
        Escolha(tr("Idioma"), Idioma.OPCOES.map { it to it.nome }, Idioma.atual) { Idioma.troca(ctx, it) }
    }
}

@Composable
fun Subtela(p: Pagina, volta: () -> Unit) = Rolavel {
    Column(Modifier.statusBarsPadding().widthIn(max = 640.dp).padding(horizontal = 20.dp)) {
        Cabecalho(p.nome, volta)
        Miolo(p)
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun Miolo(p: Pagina) = when (p) {
    Pagina.Equalizador -> AjustaEqualizador()
    Pagina.Inteligente -> SomInteligente()
    Pagina.Ambiente -> SonsDeAmbiente()
    Pagina.Ruido -> Ruido()
    Pagina.Chamadas -> Chamadas()
    Pagina.Pausa -> PausarAMusica()
    Pagina.Escuta -> OuvirMicrofone()
    Pagina.Haste -> ToquesNaHaste()
    Pagina.Cabeca -> Cabeca()
    Pagina.Troca -> Troca()
    Pagina.Perfis -> PerfisDeAjustes()
    Pagina.Avisos -> AvisosEWidgets()
    Pagina.Widgets -> GaleriaDosWidgets()
    Pagina.Aplicativo -> Aplicativo()
    Pagina.Cuidados -> {
        Ferramentas()
        Restaurar()
    }
    Pagina.Sobre -> Sobre()
}
