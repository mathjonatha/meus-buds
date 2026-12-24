package br.meusbuds.telas

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.CurvaPorLink
import br.meusbuds.nucleo.Onde
import br.meusbuds.nucleo.Perfil
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Ficha
import br.meusbuds.pecas.Fileira
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Rolavel
import br.meusbuds.pecas.Secao
import br.meusbuds.pecas.deCinco
import br.meusbuds.poeEDevolve
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.EQ
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.MODOS
import br.meusbuds.visual.tr

class Edicao(val antes: String?, inicial: Perfil) {
    var perfil by mutableStateOf(inicial)
    var entraEm by mutableStateOf<Set<Onde>?>(null)

    fun muda(como: Perfil.() -> Perfil) {
        perfil = perfil.como()
    }

    companion object {
        var atual by mutableStateOf<Edicao?>(null)
            private set

        fun abre(antes: String?, perfil: Perfil) {
            atual = Edicao(antes, perfil)
        }

        fun fecha() {
            atual = null
        }
    }
}

private val NOMES get() = listOf(tr("Casa"), tr("Trabalho"), tr("Rua"), tr("Academia"))
private val LIGA get() = listOf(null to tr("Não mudar"), true to tr("Ligar"), false to tr("Desligar"))

@Composable
fun EditaPerfil() {
    val edicao = Edicao.atual ?: return
    val c = LocalCores.current
    BackHandler { Edicao.fecha() }
    Surface(Modifier.fillMaxSize(), color = c.fundo, contentColor = c.tinta) {
        Box(Modifier.navigationBarsPadding().imePadding()) {
            Rolavel {
                Column(Modifier.statusBarsPadding().widthIn(max = 640.dp).padding(horizontal = 20.dp)) {
                    val titulo = if (edicao.antes == null) tr("Novo perfil") else tr("Editar perfil")
                    Text(titulo, Modifier.padding(top = 20.dp).semantics { heading() }, style = Letra.titulo)
                    val repetido = preferencias().perfis.any { it.nome != edicao.antes && it.nome == CurvaPorLink.limpaNome(edicao.perfil.nome) }
                    Nome(edicao, repetido)
                    PorLugar(edicao)
                    Spacer(Modifier.height(16.dp))
                    DosFones(edicao)
                    DoAparelho(edicao)
                    Fim(edicao, repetido)
                    Spacer(Modifier.height(32.dp))
                }
            }
        }
    }
}

@Composable
private fun Nome(edicao: Edicao, repetido: Boolean) {
    val c = LocalCores.current
    val nome = edicao.perfil.nome
    OutlinedTextField(
        nome, { edicao.muda { copy(nome = it.take(CurvaPorLink.NOME_MAXIMO)) } }, Modifier.fillMaxWidth().padding(top = 12.dp),
        label = { Text(tr("Nome")) }, singleLine = true, isError = repetido,
    )
    if (repetido) Text(tr("Já existe um perfil com esse nome"), Modifier.padding(top = 4.dp), c.alerta, style = Letra.nota)
    Fileira(Modifier.padding(top = 8.dp), segue = false) {
        NOMES.forEach { n -> Ficha(n, nome == n) { edicao.muda { copy(nome = n) } } }
    }
}

@Composable
private fun DosFones(edicao: Edicao) {
    val p = edicao.perfil
    val curvas = preferencias().curvas
    Escolha(tr("Modo de ruído"), listOf(null to tr("Não mudar")) + MODOS, p.modo) { v ->
        edicao.muda { copy(modo = v, nivel = nivel.takeIf { v == modo }) }
    }
    Quando(p.modo == 1 || p.modo == 2) {
        Nivel(
            if (p.modo == 2) tr("Volume do ambiente") else tr("Intensidade do ANC"), p.nivel ?: -1, -1..4,
            formato = { if (it < 0) tr("Não mudar") else deCinco(it, 0..4) },
        ) { v -> edicao.muda { copy(nivel = v.takeIf { it >= 0 }) } }
    }
    val soDele = p.curva?.takeIf { b -> curvas.none { it.bandas == b } }
    val equalizadores: List<Pair<Any?, String>> = listOf(null to tr("Não mudar")) + EQ.filter { it.first != 7 } +
        curvas.map { it.bandas to it.nome } + listOfNotNull(soDele?.let { it to tr("Meu") })
    Escolha(tr("Equalizador"), equalizadores, p.curva ?: p.eq) { v ->
        edicao.muda { copy(eq = v as? Int, curva = (v as? List<*>)?.filterIsInstance<Int>()) }
    }
    Escolha(tr("Detectar minha voz"), LIGA, p.conversa) { edicao.muda { copy(conversa = it) } }
    Escolha(tr("Ouvir minha voz em chamadas"), LIGA, p.propriaVoz) { edicao.muda { copy(propriaVoz = it) } }
    Escolha(tr("Detectar sirenes"), LIGA, p.sirene) { edicao.muda { copy(sirene = it) } }
    Escolha(tr("Volume adaptativo"), LIGA, p.volumeAdaptativo) { edicao.muda { copy(volumeAdaptativo = it) } }
    Escolha(tr("Baixa latência"), LIGA, p.baixaLatencia) { edicao.muda { copy(baixaLatencia = it) } }
}

@Composable
private fun DoAparelho(edicao: Edicao) {
    val p = edicao.perfil
    Secao(tr("Este {0}", APARELHO)) {
        Nivel(tr("Volume da música"), p.volume ?: -1, -1..100, formato = { if (it < 0) tr("Não mudar") else "$it%" }) { v ->
            edicao.muda { copy(volume = v.takeIf { it >= 0 }) }
        }
        Escolha(tr("Troca automática"), LIGA, p.trocaAutomatica) { edicao.muda { copy(trocaAutomatica = it) } }
        Escolha(tr("Pausar ao tirar os dois"), LIGA, p.pausaAoTirar) { edicao.muda { copy(pausaAoTirar = it) } }
    }
}

@Composable
private fun PorLugar(edicao: Edicao) {
    val c = LocalCores.current
    val salvos = lugaresSalvos()
    val ligacoes = ligacoesSalvas()
    val ligados = edicao.entraEm ?: ligacoes.ondeEntra(edicao.antes ?: CurvaPorLink.limpaNome(edicao.perfil.nome), salvos).toSet()
    Secao(tr("Usar sozinho em")) {
        if (salvos.isEmpty()) {
            Text(tr("Salve um lugar em Som, em Perfis e lugares, para o perfil entrar sozinho"), color = c.apagado, style = Letra.nota)
        } else Fileira(segue = false) {
            (salvos.map { Onde.Em(it.id) to it.nome } + (Onde.Fora to tr("Em outro lugar"))).forEach { (onde, nome) ->
                Ficha(nome, onde in ligados) { edicao.entraEm = if (onde in ligados) ligados - onde else ligados + onde }
            }
        }
    }
}

@Composable
private fun Fim(edicao: Edicao, repetido: Boolean) {
    val fone = LocalFone.current
    val motor = LocalContext.current.poeEDevolve
    val antes = edicao.antes
    val novo = edicao.perfil.confere()
    var apagando by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().padding(top = 24.dp), Arrangement.spacedBy(10.dp)) {
        Botao(tr("Cancelar"), Modifier.weight(1f)) { Edicao.fecha() }
        Botao(tr("Salvar"), Modifier.weight(1f), cheio = true, ativo = novo != null && !repetido) {
            val pronto = novo ?: return@Botao
            fone.preferencias.muda {
                copy(perfis = if (perfis.none { it.nome == antes }) perfis + pronto else perfis.map { if (it.nome == antes) pronto else it })
            }
            motor.editou(antes, pronto, edicao.entraEm)
            Edicao.fecha()
        }
    }
    if (antes == null) return
    Botao(tr("Apagar perfil"), Modifier.fillMaxWidth().padding(top = 8.dp), perigo = true) { apagando = true }
    if (apagando) AlertDialog(
        { apagando = false }, containerColor = LocalCores.current.alto,
        title = { Text(tr("Apagar {0}", antes)) },
        text = { Text(tr("Se estiver em uso, tudo volta ao que era")) },
        confirmButton = {
            Botao(tr("Apagar perfil"), perigo = true) {
                val ficam = fone.preferencias.config.value.perfis.filterNot { it.nome == antes }
                fone.preferencias.muda { copy(perfis = perfis.filterNot { it.nome == antes }) }
                motor.apagou(antes, ficam)
                Edicao.fecha()
            }
        },
        dismissButton = { Botao(tr("Cancelar")) { apagando = false } },
    )
}
