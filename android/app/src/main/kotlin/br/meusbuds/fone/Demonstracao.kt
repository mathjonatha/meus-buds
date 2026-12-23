package br.meusbuds.fone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.meusbuds.nucleo.Ajustes
import br.meusbuds.nucleo.Antes
import br.meusbuds.nucleo.Aparelho
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.Informacoes
import br.meusbuds.nucleo.Lado
import br.meusbuds.nucleo.Lugar
import br.meusbuds.nucleo.Multiponto
import br.meusbuds.nucleo.Rapido
import br.meusbuds.nucleo.Resultado
import br.meusbuds.visual.marca
import br.meusbuds.visual.tr

object Demonstracao {
    var discreta by mutableStateOf(false)

    val ajustes = Ajustes(
        modo = 1, nivelAnc = 4, volumeAmbiente = 2, nivelAdaptativo = 2, conversa = true, conversaTempo = 1, sirene = true, pausaAuto = true,
        ambLigado = true, ambE = 2, ambD = 3, ambVoz = true, ambReducao = 6, eq = 7, eqBandas = listOf(4, 5, 2, -1, 0, 2, 3, 2, 4),
        eqAdaptativo = true, toqueUm = true, toqueDois = true, toqueTres = true, toqueSegurar = true, toqueDeslizar = true,
        toqueDoisChamada = true, toqueSegurarChamada = true, acaoE = 2, acaoD = 6, cicloE = 9, cicloD = 11, conexaoContinua = true,
        propriaVoz = true, caminhoChamada = true, espacial = true,
    )

    val estado = Estado(
        esquerdo = Lado(82, Lugar.NoOuvido), direito = Lado(79, Lugar.NoOuvido), estojo = Lado(64), cor = 0x0167, ajustes = ajustes,
        info = Informacoes(
            firmwareE = "R640XXU0AZD2", firmwareD = "R640XXU0AZD2", hardware = "rev1.0", serieE = "EXEMPLO0001", serieD = "EXEMPLO0002",
            temperaturaE = 33.4, temperaturaD = 33.1, ciclosE = 41, ciclosD = 40,
        ),
        multiponto = Multiponto(doisAparelhos = true, aqui = true, tocando = true, emChamada = false), outro = Aparelho.Computador, sincronizado = true,
    )

    val saude = Resultado(380, 300, Rapido.Direito, Antes(8, 430, 410))

    enum class Cena(private val frase: String, val monta: (Estado) -> Estado) {
        NoOuvido(marca("No ouvido"), { it.copy(esquerdo = estado.esquerdo, direito = estado.direito, estojo = estado.estojo) }),
        UmNoEstojo(marca("Um no estojo"), { it.copy(esquerdo = Lado(82, Lugar.NoEstojo, carregando = true), direito = estado.direito, estojo = Lado(64)) }),
        NoEstojo(marca("No estojo"), {
            it.copy(esquerdo = Lado(82, Lugar.NoEstojo, true), direito = Lado(79, Lugar.NoEstojo, true), estojo = Lado(64, carregando = true))
        }),
        PoucaCarga(marca("Pouca carga"), { it.copy(esquerdo = Lado(9, Lugar.NoOuvido), direito = Lado(12, Lugar.NoOuvido), estojo = Lado(5)) }),
        OutroAparelho(marca("Outro aparelho"), { it.copy(multiponto = Multiponto(true, aqui = false, tocando = true, emChamada = false)) });

        val nome get() = tr(frase)
    }
}
