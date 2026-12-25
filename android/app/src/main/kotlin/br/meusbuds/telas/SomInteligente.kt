package br.meusbuds.telas

import android.content.Context
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import br.meusbuds.config.Config
import br.meusbuds.momento.Ouvido
import br.meusbuds.momento.SomDoMomento
import br.meusbuds.nucleo.CATEGORIAS
import br.meusbuds.nucleo.ESTILOS
import br.meusbuds.nucleo.Etapa
import br.meusbuds.nucleo.Fonte
import br.meusbuds.nucleo.OUTRO
import br.meusbuds.nucleo.SomInteligente
import br.meusbuds.pecas.Botao
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.EscolhaComBusca
import br.meusbuds.pecas.Linha
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Secao
import br.meusbuds.pecas.bandasDe
import br.meusbuds.permissao.liberadoAgora
import br.meusbuds.poeEDevolve
import br.meusbuds.visual.EQ
import br.meusbuds.visual.Letra
import br.meusbuds.visual.LocalCores
import br.meusbuds.visual.hora
import br.meusbuds.visual.marca
import br.meusbuds.visual.tr
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

private val TIPOS = listOf(
    "rock" to marca("Rock e metal"), "eletronica" to marca("Eletrônica"), "urbana" to marca("Funk, rap e hip hop"), "pop" to marca("Pop"),
    "brasileira" to marca("Sertanejo, samba e MPB"), "classica" to marca("Clássica"), "jazz" to marca("Jazz e blues"), "filme" to marca("Filme e série"),
    "voz" to marca("Podcast e aula"), "jogo" to marca("Jogo"), OUTRO to marca("Outro"),
)

private fun Config.muda(como: SomInteligente.() -> SomInteligente) = copy(inteligente = inteligente.como())

private fun horaCheia(ctx: Context, h: Int) = hora(ctx, LocalDate.now().atTime(h, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())

@Composable
fun SomInteligente() {
    val i = preferencias().inteligente
    ChaveComPermissao(
        Etapa.Musica, tr("Mudar a curva pela música"), tr("Procura título e artista no catálogo da Apple, pela internet. Não precisa de IA"), { it.inteligente.pelaMusica },
    ) { v -> muda { copy(pelaMusica = v) } }
    Quando(i.pelaMusica) { PelaMusica(i) }
    Secao(tr("Volume e hora")) { VolumeEHora(i) }
    Secao(tr("Imitar outro fone")) { ImitarOutroFone() }
    Text(tr("Perfis e chamadas valem mais. Se você mudar o equalizador à mão, ele fica até o tipo de som mudar."), Modifier.padding(top = 20.dp), LocalCores.current.apagado, style = Letra.nota)
}

@Composable
private fun PelaMusica(i: SomInteligente) {
    val fone = LocalFone.current
    if (liberadoAgora().falta(Etapa.Musica)) FaltaPermitir(Etapa.Musica, tr("Saber o que toca"), tr("Sem isso, a curva não acompanha a música"))
    else OQueToca()
    val curvas = preferencias().curvas
    val opcoes = listOf("" to tr("A que eu estiver usando")) + EQ.filter { it.first != 7 }.map { (n, nome) -> "eq:$n" to nome } + curvas.map { "curva:${it.nome}" to it.nome }
    val atual = i.reserva.takeIf { r -> opcoes.any { it.first == r } }.orEmpty()
    Escolha(tr("Curva reserva"), opcoes, atual, descricao = tr("Usada quando nada é reconhecido")) { fone.preferencias.muda { muda { copy(reserva = it) } } }
    ChaveLocal(tr("Só mudar com música"), tr("Filme, jogo e podcast usam a curva reserva. Desligado, cada um tem a sua"), { it.inteligente.soMusica }) { v -> muda { copy(soMusica = v) } }
}

private fun comoSoube(o: Ouvido): String {
    val a = o.achado
    return when {
        o.procurando -> tr("Reconhecendo…")
        a == null || a.fonte == Fonte.Nada -> tr("Não reconheci. Escolha o tipo ao lado")
        else -> listOf(
            a.genero,
            when (a.fonte) {
                Fonte.Arquivo -> tr("pelo arquivo")
                Fonte.Regra -> tr("pelo título")
                Fonte.Catalogo -> tr("pelo catálogo")
                Fonte.Voce, Fonte.Nada -> tr("por você")
            },
        ).filter { it.isNotEmpty() }.joinToString(" · ")
    }
}

@Composable
private fun OQueToca() {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    val e = estadoDoFone()
    val escopo = rememberCoroutineScope()
    val o by SomDoMomento.ouvido.collectAsState()
    val t = o.tocando
    if (t == null) return Linha(if (o.jogo) tr("Jogando") else tr("Nada tocando agora"), if (o.jogo) null else tr("Dê play em algo para ver o tipo reconhecido")) {}
    val tipo = o.achado?.categoria?.takeIf { !o.procurando } ?: OUTRO
    Escolha(t.titulo, TIPOS.map { (id, nome) -> id to tr(nome) }, tipo, descricao = comoSoube(o)) { escopo.launch { SomDoMomento.classifica(ctx, it) } }
    if (tipo in CATEGORIAS && e.sincronizado) Linha(tr("Usar minha curva de agora para este tipo"), tr("Ajuste em Equalizador e guarde aqui")) {
        Botao(tr("Guardar")) {
            fone.preferencias.muda { muda { copy(tabela = tabela + (tipo to bandasDe(e.ajustes))) } }
            fone.avisa(tr("Curva guardada para este tipo"))
        }
    }
}

@Composable
private fun ImitarOutroFone() {
    val poeEDevolve = LocalContext.current.poeEDevolve
    EscolhaComBusca(
        tr("Soar parecido com"), tr("Procurar fone"), tr("Meu fone, sem imitar"), ESTILOS.map { it to it.nome }, estiloDeAgora(), estadoDoFone().sincronizado,
        tr("Aproximação feita com medições públicas de DHRME, no mesmo aparelho em que o Buds4 Pro foi medido"),
    ) { poeEDevolve.imita(it) }
}

@Composable
private fun VolumeEHora(i: SomInteligente) {
    val ctx = LocalContext.current
    val fone = LocalFone.current
    ChaveLocal(tr("Pelo volume"), tr("Com o volume baixo, reforça graves e agudos"), { it.inteligente.peloVolume }) { v -> muda { copy(peloVolume = v) } }
    ChaveLocal(tr("Pela hora"), tr("Som mais suave à noite"), { it.inteligente.pelaHora }) { v -> muda { copy(pelaHora = v) } }
    Quando(i.pelaHora) {
        val horas = (0..23).map { it to horaCheia(ctx, it) }
        Escolha(tr("A noite começa"), horas, i.noiteDe) { fone.preferencias.muda { muda { copy(noiteDe = it) } } }
        Escolha(tr("A noite termina"), horas, i.noiteAte) { fone.preferencias.muda { muda { copy(noiteAte = it) } } }
    }
}
