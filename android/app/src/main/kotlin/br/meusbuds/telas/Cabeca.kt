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
    var texto by remember { mutableStateOf("Teste sem executar nada") }
    var ocupado by remember { mutableStateOf(false) }
    fun roteiro(faz: suspend () -> Unit) = escopo.launch {
        ocupado = true
        fone.sensor(true)
        try { faz() } finally { fone.sensor(false); ocupado = false }
    }
    Secao("Gestos de cabeça") {
        ChaveLocal("Usar sim e não", "Liga o sensor de movimento, que gasta um pouco mais de bateria", { it.gestosCabeca }) { copy(gestosCabeca = it) }
        EscolhaAcao("Ao dizer sim", { it.gestoSim }) { copy(gestoSim = it) }
        EscolhaAcao("Ao dizer não", { it.gestoNao }) { copy(gestoNao = it) }
        Text(texto, Modifier.padding(top = 12.dp), LocalCores.current.apagado)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), Arrangement.spacedBy(10.dp)) {
            Botao("Testar gestos", ativo = ligado && !ocupado) {
                roteiro {
                    texto = "Faça sim ou não com a cabeça…"
                    val g = withTimeoutOrNull(10_000) { fone.avisos.filterIsInstance<Aviso.Cabeca>().first().gesto }
                    texto = when (g) {
                        Gesto.Sim -> "Reconheci um sim"
                        Gesto.Nao -> "Reconheci um não"
                        null -> "Nenhum gesto reconhecido. Tente mais amplo."
                    }
                }
            }
            Botao("Ensinar", ativo = ligado && !ocupado) { roteiro { ensina(fone) { texto = it } } }
        }
        if (config.eixoSim != null) {
            Linha("Usando os movimentos que você ensinou") {
                TextButton({ fone.preferencias.muda { copy(eixoSim = null, eixoNao = null) } }) { Text("Esquecer", color = LocalCores.current.cor) }
            }
        }
    }
}

private suspend fun ensina(fone: Fone, diz: (String) -> Unit) {
    suspend fun mede(nome: String): Eixo? {
        diz("Prepare-se para dizer $nome…")
        delay(1500)
        diz("Diga $nome com a cabeça, sem parar")
        return fone.aprendeMovimento()
    }
    val sim = mede("sim") ?: return diz("Não entendi o sim. Tente de novo, mais amplo.")
    val nao = mede("não") ?: return diz("Não entendi o não. Tente de novo, mais amplo.")
    if (abs(sim escalar nao) > .7) return diz("Os dois movimentos ficaram parecidos. Tente de novo.")
    fone.preferencias.muda { copy(eixoSim = sim.lista, eixoNao = nao.lista) }
    diz("Pronto, aprendi seus movimentos.")
}

private val Eixo.lista get() = listOf(x, y, z)
