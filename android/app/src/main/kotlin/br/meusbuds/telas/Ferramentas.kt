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
import br.meusbuds.visual.tr
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val ENCAIXE get() = listOf(tr("precisa ajustar"), tr("bom encaixe"), tr("não foi possível medir"))

@Composable
fun Ferramentas() {
    val fone = LocalFone.current
    val ligado = estadoDoFone().sincronizado
    val escopo = rememberCoroutineScope()
    var encaixe by remember { mutableStateOf(tr("Coloque os dois fones. Um som será reproduzido")) }
    var autoteste by remember { mutableStateOf(tr("O fone confere os próprios sensores")) }
    var ocupado by remember { mutableStateOf(false) }
    var parear by remember { mutableStateOf(false) }
    fun roda(faz: suspend () -> Unit) = escopo.launch {
        ocupado = true
        faz()
        ocupado = false
    }
    val demonstrando by fone.demonstrando.collectAsState()
    Secao(tr("Ferramentas")) {
        Linha(tr("Teste de encaixe"), encaixe, ativo = ligado) {
            Botao(tr("Testar"), ativo = ligado && !ocupado) {
                roda {
                    encaixe = tr("Testando. Fique parado e em silêncio…")
                    fone.testaEncaixe(true)
                    val r = withTimeoutOrNull(15_000) { fone.avisos.filterIsInstance<Aviso.Encaixe>().first() }
                    if (r == null) fone.testaEncaixe(false)
                    encaixe = r?.let { tr("Esquerdo: {0}. Direito: {1}.", ENCAIXE.getOrNull(it.e), ENCAIXE.getOrNull(it.d)) } ?: "O fone não respondeu."
                }
            }
        }
        Linha(tr("Autoteste"), autoteste, ativo = ligado) {
            Botao(tr("Conferir"), ativo = ligado && !ocupado) {
                roda {
                    autoteste = tr("Conferindo…")
                    fone.autoteste()
                    val r = withTimeoutOrNull(8_000) { fone.avisos.filterIsInstance<Aviso.Autoteste>().first() }
                    autoteste = when (r?.erros) {
                        null -> tr("O fone não respondeu.")
                        0 -> tr("Tudo certo com os sensores.")
                        else -> tr("Algum sensor não passou. Repita com os fones fora do estojo.")
                    }
                }
            }
        }
        Linha(tr("Modo de pareamento"), tr("Para conectar a um aparelho novo. O fone sai deste {0}", APARELHO), ativo = ligado) {
            Botao(tr("Iniciar"), ativo = ligado) { parear = true }
        }
        ChaveLocal(tr("Atualizar sozinho"), tr("Baixa a versão nova do GitHub, só no Wi-Fi, e instala quando os fones não estiverem em uso"), { it.atualizarSozinho }) { copy(atualizarSozinho = it) }
        PreferenciasEmArquivo()
        Chave(tr("Modo demonstração"), tr("Mostra o app funcionando sem os fones. Nada é enviado a eles"), demonstrando) { fone.demonstra(it) }
    }
    if (parear) AlertDialog(
        { parear = false }, containerColor = LocalCores.current.alto,
        title = { Text(tr("Iniciar o pareamento?")) }, text = { Text(tr("O fone vai sair deste {0} e esperar um aparelho novo.", APARELHO)) },
        confirmButton = { Botao(tr("Iniciar"), cheio = true) { fone.pareamento(); parear = false } },
        dismissButton = { Botao(tr("Cancelar")) { parear = false } },
    )
}
