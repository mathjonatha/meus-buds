package br.meusbuds.telas

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.meusbuds.fone.Demonstracao
import br.meusbuds.nucleo.Rapido
import br.meusbuds.nucleo.Resultado
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Secao
import br.meusbuds.servico.SaudeDaBateria
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr

@Composable
fun Saude() {
    val ctx = LocalContext.current
    val demonstrando by LocalFone.current.demonstrando.collectAsState()
    val medido by SaudeDaBateria.atual.collectAsState()
    LaunchedEffect(Unit) { SaudeDaBateria.confere(ctx) }
    Secao(tr("Saúde da bateria")) {
        val r = if (demonstrando) Demonstracao.saude else medido
        if (r == null) Nota(tr("Juntando dados. Aparece depois de algumas horas de uso.")) else Duracao(r)
    }
}

@Composable
private fun Duracao(r: Resultado) {
    Nota(tr("Uma carga dura cerca de"))
    Linha(tr("Esquerdo")) { Text(tempo(r.e), color = LocalCores.current.apagado, style = Letra.nota) }
    Linha(tr("Direito")) { Text(tempo(r.d), color = LocalCores.current.apagado, style = Letra.nota) }
    val ritmo = when (r.rapido) {
        Rapido.Esquerdo -> tr("O esquerdo gasta mais rápido que o direito")
        Rapido.Direito -> tr("O direito gasta mais rápido que o esquerdo")
        null -> tr("Os dois gastam no mesmo ritmo")
    }
    Linha(ritmo, r.antes?.let { tr("Há {0} meses: esquerdo {1}, direito {2}", it.meses, tempo(it.e), tempo(it.d)) }) {}
    Nota(tr("É uma estimativa deste aparelho. Chamadas e modo de ruído mudam a duração."))
}

@Composable
private fun Nota(texto: String) = Text(texto, Modifier.padding(top = 12.dp), LocalCores.current.apagado, style = Letra.nota)

private fun tempo(minutos: Long) = tr("{0} h {1} min", minutos / 60, minutos % 60)
