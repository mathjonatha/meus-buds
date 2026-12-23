package br.meusbuds.telas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.meusbuds.fone.Aviso
import br.meusbuds.fone.Fone
import br.meusbuds.nucleo.Eixo
import br.meusbuds.nucleo.Gesto
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Secao
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs

@Composable
fun Cabeca() {
    val fone = LocalFone.current
    val config = preferencias()
    val ligado = estadoDoFone().sincronizado
    val escopo = rememberCoroutineScope()
    var texto by remember { mutableStateOf(tr("Teste sem executar nada")) }
    var ocupado by remember { mutableStateOf(false) }
    fun roteiro(faz: suspend () -> Unit) = escopo.launch {
        ocupado = true
        fone.sensor(true)
        try { faz() } finally { fone.sensor(false); ocupado = false }
    }
    Secao(tr("Gestos de cabeça")) {
        ChaveLocal(tr("Usar sim e não"), tr("Liga o sensor de movimento, que gasta um pouco mais de bateria"), { it.gestosCabeca }) { copy(gestosCabeca = it) }
        EscolhaAcao(tr("Ao dizer sim"), { it.gestoSim }) { copy(gestoSim = it) }
        EscolhaAcao(tr("Ao dizer não"), { it.gestoNao }) { copy(gestoNao = it) }
        Text(texto, Modifier.padding(top = 12.dp), LocalCores.current.apagado)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(10.dp)) {
            Botao(tr("Testar gestos"), ativo = ligado && !ocupado) {
                roteiro {
                    texto = tr("Faça sim ou não com a cabeça…")
                    val g = withTimeoutOrNull(10_000) { fone.avisos.filterIsInstance<Aviso.Cabeca>().first().gesto }
                    texto = when (g) {
                        Gesto.Sim -> tr("Reconheci um sim")
                        Gesto.Nao -> tr("Reconheci um não")
                        null -> tr("Nenhum gesto reconhecido. Tente mais amplo.")
                    }
                }
            }
            Botao(tr("Ensinar"), ativo = ligado && !ocupado) { roteiro { ensina(fone) { texto = it } } }
        }
        if (config.eixoSim != null) {
            Linha(tr("Usando os movimentos que você ensinou")) {
                TextButton({ fone.preferencias.muda { copy(eixoSim = null, eixoNao = null) } }) { Text(tr("Esquecer"), color = LocalCores.current.cor) }
            }
        }
    }
}

private suspend fun ensina(fone: Fone, diz: (String) -> Unit) {
    suspend fun mede(nome: String): Eixo? {
        diz(tr("Prepare-se para dizer {0}…", nome))
        delay(1500)
        diz(tr("Diga {0} com a cabeça, sem parar", nome))
        return fone.aprendeMovimento()
    }
    val sim = mede(tr("sim")) ?: return diz(tr("Não entendi o sim. Tente de novo, mais amplo."))
    val nao = mede(tr("não")) ?: return diz(tr("Não entendi o não. Tente de novo, mais amplo."))
    if (abs(sim escalar nao) > .7) return diz(tr("Os dois movimentos ficaram parecidos. Tente de novo."))
    fone.preferencias.muda { copy(eixoSim = sim.lista, eixoNao = nao.lista) }
    diz(tr("Pronto, aprendi seus movimentos."))
}

private val Eixo.lista get() = listOf(x, y, z)
