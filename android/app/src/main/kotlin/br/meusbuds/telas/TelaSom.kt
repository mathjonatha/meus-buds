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

@Composable
fun TelaSom() {
    val fone = LocalFone.current
    val e = estadoDoFone()
    val a = e.ajustes
    Secao("Equalizador") {
        Fileira(Modifier.padding(top = 4.dp)) {
            EQ.forEach { (v, t) -> Ficha(t, a.eq == v, ativo = e.sincronizado) { fone.ajusta(Campos.eq, v) } }
        }
        Equalizador(bandasDe(a), Modifier.padding(top = 8.dp), e.sincronizado) { fone.ajusta(Campos.eqBandas, it) }
        Nivel(Campos.balanco, "Balanço", 0..32, doMeio = true) {
            if (it == 16) "Centro" else if (it < 16) "Esquerda ${16 - it}" else "Direita ${it - 16}"
        }
        Chave(Campos.eqAdaptativo, "Equalizador adaptativo", "Corrige o som conforme o encaixe no seu ouvido")
    }
    Secao("Ruído") {
        Segmento(MODOS, a.modo.takeIf { e.sincronizado }, ativo = e.sincronizado) { fone.ajusta(Campos.modo, it) }
        Nivel(Campos.nivelAnc, "Intensidade do ANC")
        a.nivelAdaptativo?.let { nivel ->
            Nivel("Resposta adaptativa", nivel, ativo = e.sincronizado) { fone.ajusta(Campos.nivelAdaptativo, it) }
        }
        Chave(Campos.volumeAdaptativo, "Volume adaptativo", "Ajusta o volume ao barulho em volta")
        Chave(Campos.conversa, "Detectar minha voz", "Abre o som ambiente quando você fala")
        Quando(a.conversa) {
            Text("Voltar depois de", Modifier.padding(vertical = 8.dp))
            Segmento(TEMPOS, a.conversaTempo, ativo = e.sincronizado) { fone.ajusta(Campos.conversaTempo, it) }
        }
        Chave(Campos.sirene, "Detectar sirenes", "Deixa passar alarmes e sirenes")
        Chave(Campos.sonsAltos, "Reduzir sons altos", "Protege de barulhos repentinos")
        Chave(Campos.umFone, "Controlar ruído com um fone só")
    }
    Secao("Som ambiente") {
        Nivel(Campos.volumeAmbiente, "Volume do ambiente")
        Chave(Campos.ambExtra, "Volume extra", "Amplifica além do normal")
        Chave(Campos.ambLigado, "Personalizar", "Ajusta cada lado em separado")
        Quando(a.ambLigado) {
            Nivel(Campos.ambE, "Lado esquerdo")
            Nivel(Campos.ambD, "Lado direito")
            Chave(Campos.ambVoz, "Realçar conversas", "Destaca vozes à sua frente")
            Quando(a.ambVoz) { Nivel(Campos.ambReducao, "Reduzir ruído de fundo", 0..14) { "$it" } }
        }
    }
    OuvirMicrofone()
}
