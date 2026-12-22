package br.meusbuds.telas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import br.meusbuds.config.Config
import br.meusbuds.fone.Fone
import br.meusbuds.nucleo.Campo
import br.meusbuds.nucleo.Estado
import br.meusbuds.pecas.Chave
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.deCinco

val LocalFone = staticCompositionLocalOf<Fone> { error("sem fone") }

@Composable
fun estadoDoFone(): Estado {
    val e by LocalFone.current.estado.collectAsState()
    return e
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
