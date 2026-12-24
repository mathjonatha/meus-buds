package br.meusbuds.telas

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.Campos
import br.meusbuds.pecas.Equalizador
import br.meusbuds.pecas.Escolha
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Secao
import br.meusbuds.pecas.Segmento
import br.meusbuds.pecas.bandasDe
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.EQ
import br.meusbuds.visual.MODOS
import br.meusbuds.visual.TEMPOS
import br.meusbuds.visual.tr

@Composable
fun AjustaEqualizador() {
    val fone = LocalFone.current
    val e = estadoDoFone()
    val a = e.ajustes
    Escolha(Campos.eq, tr("Curva"), EQ)
    Equalizador(bandasDe(a), Modifier.padding(top = 8.dp), e.sincronizado) { fone.ajusta(Campos.eqBandas, it) }
    Curvas()
    Nivel(Campos.balanco, tr("Balanço"), 0..32, doMeio = true) {
        if (it == 16) tr("Centro") else if (it < 16) tr("Esquerda {0}", 16 - it) else tr("Direita {0}", it - 16)
    }
    Chave(Campos.eqAdaptativo, tr("Equalizador adaptativo"), tr("Corrige o som conforme o encaixe no seu ouvido"))
}

@Composable
fun Ruido() {
    val fone = LocalFone.current
    val e = estadoDoFone()
    val a = e.ajustes
    Segmento(MODOS, a.modo.takeIf { e.sincronizado }, ativo = e.sincronizado) { fone.ajusta(Campos.modo, it) }
    Nivel(Campos.nivelAnc, tr("Intensidade do ANC"))
    a.nivelAdaptativo?.let { nivel ->
        Nivel(tr("Resposta adaptativa"), nivel, ativo = e.sincronizado) { fone.ajusta(Campos.nivelAdaptativo, it) }
    }
    Chave(Campos.volumeAdaptativo, tr("Volume adaptativo"), tr("Ajusta o volume ao barulho em volta"))
    Chave(Campos.sonsAltos, tr("Reduzir sons altos"), tr("Protege de barulhos repentinos"))
    Chave(Campos.umFone, tr("Controlar ruído com um fone só"))
    Secao(tr("Som ambiente")) { SomAmbiente() }
    Secao(tr("Ouvir o que importa")) {
        Chave(Campos.conversa, tr("Detectar minha voz"), tr("Abre o som ambiente quando você fala"))
        Quando(a.conversa) {
            Escolha(Campos.conversaTempo, tr("Voltar depois de"), TEMPOS)
        }
        Chave(Campos.sirene, tr("Detectar sirenes"), tr("Deixa passar alarmes e sirenes"))
    }
}

@Composable
private fun SomAmbiente() {
    val a = estadoDoFone().ajustes
    Nivel(Campos.volumeAmbiente, tr("Volume do ambiente"))
    Chave(Campos.ambExtra, tr("Volume extra"), tr("Amplifica além do normal"))
    Chave(Campos.ambLigado, tr("Personalizar"), tr("Ajusta cada lado em separado"))
    Quando(a.ambLigado) {
        Nivel(Campos.ambE, tr("Lado esquerdo"))
        Nivel(Campos.ambD, tr("Lado direito"))
        Chave(Campos.ambVoz, tr("Realçar conversas"), tr("Destaca vozes à sua frente"))
        Quando(a.ambVoz) { Nivel(Campos.ambReducao, tr("Reduzir ruído de fundo"), 0..14) { "$it" } }
    }
}

@Composable
fun Chamadas() {
    val fone = LocalFone.current
    val config = preferencias()
    Chave(Campos.propriaVoz, tr("Ouvir minha voz em chamadas"))
    Chave(Campos.caminhoChamada, tr("Passar a chamada para o fone ao colocar"), tr("E de volta ao {0} ao tirar", APARELHO))
    Chave(Campos.chamadaNitida, tr("Som de chamada mais nítido"))
    ChaveLocal(tr("Perfil de reunião"), tr("Em chamadas, inclusive no Meet e no WhatsApp, troca o modo e deixa você ouvir a própria voz. Depois volta ao que era"), { it.reuniao }) { copy(reuniao = it) }
    Quando(config.reuniao) { Escolha(tr("Modo na chamada"), MODOS, config.reuniaoModo) { fone.preferencias.muda { copy(reuniaoModo = it) } } }
    Secao(tr("Jogos e vídeos")) { JogosEVideos() }
}

@Composable
private fun JogosEVideos() {
    Chave(Campos.baixaLatencia, tr("Baixa latência"), tr("Menos atraso em jogos e vídeos"))
    Chave(Campos.espacial, tr("Áudio 360"), tr("Ativa no fone. O efeito completo depende de um aparelho Galaxy"))
}
