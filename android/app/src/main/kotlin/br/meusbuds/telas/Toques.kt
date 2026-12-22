package br.meusbuds.telas

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.meusbuds.config.Acao
import br.meusbuds.config.Config
import br.meusbuds.nucleo.Campo
import br.meusbuds.nucleo.Campos
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Ficha
import br.meusbuds.pecas.Fileira
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Secao
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.SEGURAR_D
import br.meusbuds.visual.SEGURAR_E

@Composable
fun Toques() {
    val a = estadoDoFone().ajustes
    Demonstracao()
    Secao("Toques na haste") {
        Chave(Campos.toqueUm, "Apertar uma vez", "Tocar ou pausar")
        Chave(Campos.toqueDois, "Apertar duas vezes", "Próxima faixa")
        Chave(Campos.toqueTres, "Apertar três vezes", "Faixa anterior")
        Chave(Campos.toqueDeslizar, "Deslizar na haste", "Para cima e para baixo, muda o volume")
        Chave(Campos.toqueDoisChamada, "Apertar duas vezes em chamadas", "Atender ou encerrar")
        Chave(Campos.toqueSegurarChamada, "Segurar em chamadas", "Recusar")
    }
    Secao("Apertar e segurar") {
        Chave(Campos.toqueSegurar, "Apertar e segurar")
        Quando(a.toqueSegurar) {
            Escolha(Campos.acaoE, "Lado esquerdo", SEGURAR_E)
            Quando(a.acaoE == 2) { Ciclo(Campos.cicloE) }
            Quando(a.acaoE == 5) { EscolhaAcao("Ação do lado esquerdo", { it.segurarE }) { copy(segurarE = it) } }
            Escolha(Campos.acaoD, "Lado direito", SEGURAR_D)
            Quando(a.acaoD == 2) { Ciclo(Campos.cicloD) }
            Quando(a.acaoD == 6) { EscolhaAcao("Ação do lado direito", { it.segurarD }) { copy(segurarD = it) } }
        }
    }
    Cabeca()
}

@Composable
private fun Ciclo(campo: Campo<Int>) {
    val fone = LocalFone.current
    val e = estadoDoFone()
    val v = campo.le(e.ajustes)
    Column(Modifier.padding(bottom = 8.dp)) {
        Text("Alternar entre", color = LocalCores.current.apagado, style = Letra.nota)
        Fileira(segue = false) {
            listOf(8 to "ANC", 1 to "Ambiente", 2 to "Adaptativo", 4 to "Desligado").forEach { (bit, nome) ->
                val dentro = v and bit != 0
                val pode = e.sincronizado && (!dentro || v.countOneBits() > 2)
                Ficha(nome, dentro, ativo = pode) { fone.ajusta(campo, v xor bit) }
            }
        }
    }
}

@Composable
fun EscolhaAcao(titulo: String, le: (Config) -> Acao, poe: Config.(Acao) -> Config) {
    val fone = LocalFone.current
    Escolha(titulo, Acao.entries.map { it to it.texto }, le(preferencias())) { v -> fone.preferencias.muda { poe(v) } }
}
