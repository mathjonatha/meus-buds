package br.meusbuds.telas

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import br.meusbuds.nucleo.Campos
import br.meusbuds.pecas.Equalizador
import br.meusbuds.pecas.Ficha
import br.meusbuds.pecas.Fileira
import br.meusbuds.pecas.Nivel
import br.meusbuds.pecas.Quando
import br.meusbuds.pecas.Secao
import br.meusbuds.pecas.Segmento
import br.meusbuds.pecas.bandasDe
import br.meusbuds.visual.EQ
import br.meusbuds.visual.MODOS
import br.meusbuds.visual.TEMPOS
import br.meusbuds.visual.tr

@Composable
fun TelaSom() {
    val fone = LocalFone.current
    val e = estadoDoFone()
    val a = e.ajustes
    Secao(tr("Equalizador")) {
        Fileira(Modifier.padding(top = 4.dp)) {
            EQ.forEach { (v, t) -> Ficha(t, a.eq == v, ativo = e.sincronizado) { fone.ajusta(Campos.eq, v) } }
        }
        Equalizador(bandasDe(a), Modifier.padding(top = 8.dp), e.sincronizado) { fone.ajusta(Campos.eqBandas, it) }
        Curvas()
        Nivel(Campos.balanco, tr("Balanço"), 0..32, doMeio = true) {
            if (it == 16) tr("Centro") else if (it < 16) "Esquerda ${16 - it}" else "Direita ${it - 16}"
        }
        Chave(Campos.eqAdaptativo, tr("Equalizador adaptativo"), tr("Corrige o som conforme o encaixe no seu ouvido"))
    }
    PausarAMusica()
    Secao(tr("Ruído")) {
        Segmento(MODOS, a.modo.takeIf { e.sincronizado }, ativo = e.sincronizado) { fone.ajusta(Campos.modo, it) }
        Nivel(Campos.nivelAnc, tr("Intensidade do ANC"))
        a.nivelAdaptativo?.let { nivel ->
            Nivel(tr("Resposta adaptativa"), nivel, ativo = e.sincronizado) { fone.ajusta(Campos.nivelAdaptativo, it) }
        }
        Chave(Campos.volumeAdaptativo, tr("Volume adaptativo"), tr("Ajusta o volume ao barulho em volta"))
        Chave(Campos.conversa, tr("Detectar minha voz"), tr("Abre o som ambiente quando você fala"))
        Quando(a.conversa) {
            Text(tr("Voltar depois de"), Modifier.padding(vertical = 8.dp))
            Segmento(TEMPOS, a.conversaTempo, ativo = e.sincronizado) { fone.ajusta(Campos.conversaTempo, it) }
        }
        Chave(Campos.sirene, tr("Detectar sirenes"), tr("Deixa passar alarmes e sirenes"))
        Chave(Campos.sonsAltos, tr("Reduzir sons altos"), tr("Protege de barulhos repentinos"))
        Chave(Campos.umFone, tr("Controlar ruído com um fone só"))
    }
    Secao(tr("Som ambiente")) {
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
    OuvirMicrofone()
}
