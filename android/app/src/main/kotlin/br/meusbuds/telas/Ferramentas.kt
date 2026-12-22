package br.meusbuds.telas

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import br.meusbuds.fone.Aviso
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Chave
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Secao
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.LocalCores
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val ENCAIXE = listOf("precisa ajustar", "bom encaixe", "não foi possível medir")

@Composable
fun Ferramentas() {
    val fone = LocalFone.current
    val ligado = estadoDoFone().sincronizado
    val escopo = rememberCoroutineScope()
    var encaixe by remember { mutableStateOf("Coloque os dois fones. Um som será reproduzido") }
    var autoteste by remember { mutableStateOf("O fone confere os próprios sensores") }
    var ocupado by remember { mutableStateOf(false) }
    var parear by remember { mutableStateOf(false) }
    fun roda(faz: suspend () -> Unit) = escopo.launch {
        ocupado = true
        faz()
        ocupado = false
    }
    val demonstrando by fone.demonstrando.collectAsState()
    Secao("Ferramentas") {
        Linha("Teste de encaixe", encaixe, ativo = ligado) {
            Botao("Testar", ativo = ligado && !ocupado) {
                roda {
                    encaixe = "Testando. Fique parado e em silêncio…"
                    fone.testaEncaixe(true)
                    val r = withTimeoutOrNull(15_000) { fone.avisos.filterIsInstance<Aviso.Encaixe>().first() }
                    if (r == null) fone.testaEncaixe(false)
                    encaixe = r?.let { "Esquerdo: ${ENCAIXE.getOrNull(it.e)}. Direito: ${ENCAIXE.getOrNull(it.d)}." } ?: "O fone não respondeu."
                }
            }
        }
        Linha("Autoteste", autoteste, ativo = ligado) {
            Botao("Conferir", ativo = ligado && !ocupado) {
                roda {
                    autoteste = "Conferindo…"
                    fone.autoteste()
                    val r = withTimeoutOrNull(8_000) { fone.avisos.filterIsInstance<Aviso.Autoteste>().first() }
                    autoteste = when (r?.erros) {
                        null -> "O fone não respondeu."
                        0 -> "Tudo certo com os sensores."
                        else -> "Algum sensor não passou. Repita com os fones fora do estojo."
                    }
                }
            }
        }
        Linha("Modo de pareamento", "Para conectar a um aparelho novo. O fone sai deste $APARELHO", ativo = ligado) {
            Botao("Iniciar", ativo = ligado) { parear = true }
        }
        Chave("Modo demonstração", "Mostra o app funcionando sem os fones. Nada é enviado a eles", demonstrando) { fone.demonstra(it) }
    }
    if (parear) AlertDialog(
        { parear = false }, containerColor = LocalCores.current.alto,
        title = { Text("Iniciar o pareamento?") }, text = { Text("O fone vai sair deste $APARELHO e esperar um aparelho novo.") },
        confirmButton = { Botao("Iniciar", cheio = true) { fone.pareamento(); parear = false } },
        dismissButton = { Botao("Cancelar") { parear = false } },
    )
}
