package br.meusbuds.telas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import br.meusbuds.config.Config
import br.meusbuds.fone.Fone
import br.meusbuds.nucleo.Campo
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.Estilo
import br.meusbuds.nucleo.Item
import br.meusbuds.nucleo.estilo
import br.meusbuds.nucleo.valores
import br.meusbuds.pecas.Chave
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.deCinco
import br.meusbuds.poeEDevolve
import br.meusbuds.visual.EQ
import br.meusbuds.visual.tr

val LocalFone = staticCompositionLocalOf<Fone> { error("sem fone") }

@Composable
fun estadoDoFone(): Estado {
    val e by LocalFone.current.estado.collectAsState()
    return e
}

@Composable
fun equalizadores(): List<Pair<Int, String>> {
    val automatica by LocalContext.current.poeEDevolve.automatica.collectAsState()
    val eq = estadoDoFone().ajustes.valores().getValue(Item.Equalizador)
    val dono = if (automatica.naCurva) tr("Automático") else if (eq.estilo() != null) tr("Imitação") else return EQ
    return EQ.map { (n, nome) -> n to if (n == 7) dono else nome }
}

@Composable
fun estiloDeAgora(): Estilo? {
    val automatica by LocalContext.current.poeEDevolve.automatica.collectAsState()
    return automatica.base(estadoDoFone().ajustes.valores().getValue(Item.Equalizador)).estilo()
}

@Composable
fun preferencias(): Config {
    val c by LocalFone.current.preferencias.config.collectAsState()
    return c
}

@Composable
fun Chave(campo: Campo<Boolean>, titulo: String, descricao: String? = null) {
    val fone = LocalFone.current
    val e = estadoDoFone()
    Chave(titulo, descricao, campo.le(e.ajustes), e.sincronizado) { fone.ajusta(campo, it) }
}

@Composable
fun Nivel(campo: Campo<Int>, titulo: String, faixa: IntRange = 0..4, doMeio: Boolean = false, formato: (Int) -> String = { deCinco(it, faixa) }) {
    val fone = LocalFone.current
    val e = estadoDoFone()
    Nivel(titulo, campo.le(e.ajustes), faixa, ativo = e.sincronizado, doMeio = doMeio, formato = formato) { fone.ajusta(campo, it) }
}

@Composable
fun <T> Escolha(campo: Campo<T>, titulo: String, opcoes: List<Pair<T, String>>) {
    val fone = LocalFone.current
    val e = estadoDoFone()
    Escolha(titulo, opcoes, campo.le(e.ajustes), e.sincronizado) { fone.ajusta(campo, it) }
}

@Composable
fun ChaveLocal(titulo: String, descricao: String? = null, le: (Config) -> Boolean, poe: Config.(Boolean) -> Config) {
    val fone = LocalFone.current
    Chave(titulo, descricao, le(preferencias())) { v -> fone.preferencias.muda { poe(v) } }
}
