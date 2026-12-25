package br.meusbuds.telas

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.Economia
import br.meusbuds.nucleo.ItemDaEconomia
import br.meusbuds.pecas.Chave
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Marca
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Secao
import br.meusbuds.poeEDevolve
import br.meusbuds.servico.economizados
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.nome
import br.meusbuds.visual.tr

@Composable
fun BateriaEPausa() {
    EconomiaDeBateria()
    Secao(tr("Pausar a música")) { PausarAMusica() }
}

@Composable
private fun EconomiaDeBateria() {
    val fone = LocalFone.current
    val e = preferencias().economia
    fun muda(como: Economia.() -> Economia) { fone.preferencias.muda { copy(economia = economia.como()) } }
    Economizando()
    Chave(tr("Economizar bateria"), tr("Com pouca carga, desliga o que gasta mais. Tudo volta quando a carga sobe"), e.ligada) { muda { copy(ligada = it) } }
    Quando(e.ligada) {
        Nivel(tr("Economizar a partir de"), e.nivel, Economia.NIVEIS, 5, formato = { "$it%" }) { muda { copy(nivel = it) } }
        Text(tr("O que desligar"), Modifier.padding(top = 20.dp), LocalCores.current.apagado, style = Letra.nota)
        ItemDaEconomia.entries.forEach { i ->
            Marca(i.nome, tr("Por segurança, só desliga se você escolher").takeIf { i == ItemDaEconomia.Sirene }, i in e.itens) { sim ->
                muda { copy(itens = if (sim) itens + i else itens - i) }
            }
        }
    }
}

@Composable
fun Economizando() {
    val motor = LocalContext.current.poeEDevolve
    val pilha by motor.pilha.collectAsState()
    val economia by motor.economia.collectAsState()
    val config = preferencias()
    if (!economia.ativa || !estadoDoFone().sincronizado) return
    Linha(tr("Economizando bateria"), economizados(pilha, config).ifEmpty { null }?.let { tr("Desligado: {0}", it) }) {
        TextButton({ motor.adiaEconomia() }) { Text(tr("Desligar por agora"), color = LocalCores.current.cor) }
    }
}
