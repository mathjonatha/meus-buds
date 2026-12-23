package br.meusbuds.telas

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import br.meusbuds.lugar.LigacoesSalvas
import br.meusbuds.lugar.LugaresSalvos
import br.meusbuds.lugar.VigiaDoLugar
import br.meusbuds.lugar.leOLugar
import br.meusbuds.lugar.localizacaoLigada
import br.meusbuds.lugar.podeAnotarOLugar
import br.meusbuds.nucleo.CurvaPorLink
import br.meusbuds.nucleo.Etapa
import br.meusbuds.nucleo.LUGARES_NO_MAXIMO
import br.meusbuds.nucleo.Ligacoes
import br.meusbuds.nucleo.LugarSalvo
import br.meusbuds.nucleo.Onde
import br.meusbuds.nucleo.PASSO_DO_RAIO
import br.meusbuds.nucleo.RAIOS
import br.meusbuds.nucleo.repete
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Ficha
import br.meusbuds.pecas.Fileira
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Secao
import br.meusbuds.permissao.liberadoAgora
import br.meusbuds.poeEDevolve
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.tr
import kotlinx.coroutines.launch

private val NOMES_PRONTOS get() = listOf(tr("Casa"), tr("Trabalho"), tr("Academia"))

@Composable
fun lugaresSalvos(): List<LugarSalvo> {
    val ctx = LocalContext.current
    val lugares by LugaresSalvos.atual.collectAsState()
    LaunchedEffect(Unit) { LugaresSalvos.confere(ctx) }
    return lugares
}

@Composable
fun ligacoesSalvas(): Ligacoes {
    val ctx = LocalContext.current
    val ligacoes by LigacoesSalvas.atual.collectAsState()
    LaunchedEffect(Unit) { LigacoesSalvas.confere(ctx) }
    return ligacoes
}

private suspend fun Context.achaOLugar() = leOLugar(ultima = 2 * 60_000L)?.takeIf { it.serveDeLugar }

@Composable
fun Lugares() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val c = LocalCores.current
    val lugares = lugaresSalvos()
    val onde by VigiaDoLugar.onde.collectAsState()
    val demonstra by fone.demonstrando.collectAsState()
    val escopo = rememberCoroutineScope()
    var pedindo by rememberSaveable { mutableStateOf(false) }
    var semLocalizacao by rememberSaveable { mutableStateOf(false) }
    var procurando by remember { mutableStateOf(false) }
    var aberto by remember { mutableStateOf<LugarSalvo?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { VigiaDoLugar.confere() }
    fun salvaAqui() {
        pedindo = !ctx.podeAnotarOLugar
        semLocalizacao = !ctx.localizacaoLigada
        if (pedindo || semLocalizacao) return
        procurando = true
        escopo.launch {
            val p = ctx.achaOLugar()
            procurando = false
            if (p == null) fone.avisa(tr("Não deu para achar o lugar. Tente perto de uma janela."))
            else aberto = LugarSalvo(System.currentTimeMillis(), "", p.latitude, p.longitude)
        }
    }
    Secao(tr("Lugares salvos")) {
        Text(tr("Um perfil pode entrar sozinho em cada lugar. Tudo fica só neste {0}", APARELHO), Modifier.padding(bottom = 4.dp), c.apagado, style = Letra.nota)
        lugares.forEach { l ->
            Linha(l.nome, tr("{0} m em volta", l.raio), Modifier.clickable(role = Role.Button) { aberto = l }) {
                if (onde == Onde.Em(l.id)) Text(tr("Você está aqui"), color = c.cor, style = Letra.nota)
            }
        }
        val soDoPerfil = lugares.isNotEmpty() && !preferencias().guardarLugar
        if (soDoPerfil && liberadoAgora().falta(Etapa.Lugar)) FaltaPermitirOLugar()
        if (semLocalizacao || soDoPerfil) LocalizacaoDesligada()
        Botao(
            if (procurando) tr("Procurando o lugar…") else tr("Salvar este lugar"), Modifier.fillMaxWidth().padding(top = 12.dp),
            ativo = !demonstra && !procurando && lugares.size < LUGARES_NO_MAXIMO, faz = ::salvaAqui,
        )
    }
    if (pedindo) FolhaDePermissao(Etapa.Lugar, { salvaAqui() }) { pedindo = false }
    aberto?.let { DialogoDoLugar(it) { aberto = null } }
}

@Composable
private fun DialogoDoLugar(lugar: LugarSalvo, fecha: () -> Unit) {
    val ctx = LocalContext.current
    val c = LocalCores.current
    val demonstra by LocalFone.current.demonstrando.collectAsState()
    val escopo = rememberCoroutineScope()
    val lugares = lugaresSalvos()
    val novo = lugares.none { it.id == lugar.id }
    var rascunho by remember(lugar) { mutableStateOf(lugar) }
    var procurando by remember { mutableStateOf(false) }
    var falhou by remember { mutableStateOf(false) }
    val repetido = lugares.repete(rascunho.nome, rascunho.id)
    AlertDialog(
        fecha, containerColor = c.alto,
        title = { Text(if (novo) tr("Salvar este lugar") else tr("Editar lugar")) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (novo) Fileira(Modifier.padding(bottom = 8.dp), segue = false) {
                    NOMES_PRONTOS.forEach { n -> Ficha(n, rascunho.nome == n, ativo = !lugares.repete(n, rascunho.id)) { rascunho = rascunho.copy(nome = n) } }
                }
                OutlinedTextField(rascunho.nome, { rascunho = rascunho.copy(nome = it.take(CurvaPorLink.NOME_MAXIMO)) }, label = { Text(tr("Nome do lugar")) }, singleLine = true)
                if (repetido) Text(tr("Já existe um lugar com esse nome"), Modifier.padding(top = 8.dp), c.alerta, style = Letra.nota)
                Nivel(tr("Tamanho do lugar"), rascunho.raio, RAIOS, PASSO_DO_RAIO, formato = { tr("{0} m em volta", it) }) { rascunho = rascunho.copy(raio = it) }
                if (!novo) {
                    val trocou = rascunho.latitude != lugar.latitude || rascunho.longitude != lugar.longitude
                    val livre = !demonstra && !procurando && !trocou
                    TextButton({
                        procurando = true
                        falhou = false
                        escopo.launch {
                            val p = ctx.achaOLugar()
                            procurando = false
                            falhou = p == null
                            if (p != null) rascunho = rascunho.copy(latitude = p.latitude, longitude = p.longitude)
                        }
                    }, enabled = livre, contentPadding = PaddingValues(0.dp)) {
                        Text(if (procurando) tr("Procurando o lugar…") else tr("Usar a posição de agora"), color = if (livre) c.cor else c.apagado)
                    }
                    if (falhou) Text(tr("Não deu para achar o lugar. Tente perto de uma janela."), color = c.alerta, style = Letra.nota)
                    TextButton({ ctx.poeEDevolve.apagouLugar(lugar.id); fecha() }, contentPadding = PaddingValues(0.dp)) { Text(tr("Apagar lugar"), color = c.alerta) }
                }
            }
        },
        confirmButton = {
            Botao(tr("Salvar"), cheio = true, ativo = !repetido && rascunho.confere() != null) { LugaresSalvos.poe(ctx, rascunho); fecha() }
        },
        dismissButton = { Botao(tr("Cancelar"), faz = fecha) },
    )
}
