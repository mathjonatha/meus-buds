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
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.SEGURAR_D
import br.meusbuds.visual.SEGURAR_E
import br.meusbuds.visual.tr

@Composable
fun ToquesNaHaste() {
    Demonstracao()
    Chave(Campos.toqueUm, tr("Apertar uma vez"), tr("Tocar ou pausar"))
    Chave(Campos.toqueDois, tr("Apertar duas vezes"), tr("Próxima faixa"))
    Chave(Campos.toqueTres, tr("Apertar três vezes"), tr("Faixa anterior"))
    ApertarESegurar()
    Chave(Campos.toqueDeslizar, tr("Deslizar na haste"), tr("Para cima e para baixo, muda o volume"))
    Chave(Campos.toqueDoisChamada, tr("Apertar duas vezes em chamadas"), tr("Atender ou encerrar"))
    Chave(Campos.toqueSegurarChamada, tr("Segurar em chamadas"), tr("Recusar"))
}

@Composable
private fun ApertarESegurar() {
    val a = estadoDoFone().ajustes
    Chave(Campos.toqueSegurar, tr("Apertar e segurar"))
    Quando(a.toqueSegurar) {
        Escolha(Campos.acaoE, tr("Lado esquerdo"), SEGURAR_E)
        Quando(a.acaoE == 2) { Ciclo(Campos.cicloE) }
        Quando(a.acaoE == 5) { EscolhaAcao(tr("Ação do lado esquerdo"), { it.segurarE }) { copy(segurarE = it) } }
        Escolha(Campos.acaoD, tr("Lado direito"), SEGURAR_D)
        Quando(a.acaoD == 2) { Ciclo(Campos.cicloD) }
        Quando(a.acaoD == 6) { EscolhaAcao(tr("Ação do lado direito"), { it.segurarD }) { copy(segurarD = it) } }
    }
}

@Composable
fun ComandosDeVoz() {
    Chave(Campos.comandosVoz, tr("Comandos de voz"), tr("Reconhecidos pelo próprio fone, no idioma instalado nele"))
    Chave(Campos.falarSemParar, tr("Falar sem interrupção"), tr("Recurso de voz da Samsung"))
}

@Composable
private fun Ciclo(campo: Campo<Int>) {
    val fone = LocalFone.current
    val e = estadoDoFone()
    val v = campo.le(e.ajustes)
    Column(Modifier.padding(bottom = 8.dp)) {
        Text(tr("Alternar entre"), color = LocalCores.current.apagado, style = Letra.nota)
        Fileira(segue = false) {
            listOf(8 to "ANC", 1 to tr("Ambiente"), 2 to tr("Adaptativo"), 4 to tr("Desligado")).forEach { (bit, nome) ->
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
