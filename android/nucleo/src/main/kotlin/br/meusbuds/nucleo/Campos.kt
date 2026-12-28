package br.meusbuds.nucleo

class Campo<T> internal constructor(
    val nome: String,
    val le: (Ajustes) -> T,
    val poe: Ajustes.(T) -> Ajustes,
    private val valido: (T) -> Boolean = { true },
    private val comandos: (Ajustes) -> List<Comando>,
) {
    fun muda(a: Ajustes, v: T): Pair<Ajustes, List<Comando>>? {
        if (!valido(v)) return null
        val novo = a.poe(v)
        return novo to comandos(novo)
    }

    fun volta(atual: Ajustes, antes: Ajustes) = atual.poe(le(antes))
}

fun Ajustes.comSemConfirmacao(alvo: Ajustes) =
    copy(eqBandas = alvo.eqBandas, eqAdaptativo = alvo.eqAdaptativo, acaoE = alvo.acaoE, acaoD = alvo.acaoD, bixbyIdioma = alvo.bixbyIdioma)

fun Ajustes.chegouA(alvo: Ajustes) = Campos.caminho(this, alvo.copy(modo = modo)).isEmpty()

object Campos {
    val todos: List<Campo<*>> get() = lista
    private val lista = mutableListOf<Campo<*>>()

    private fun <T> campo(
        nome: String, le: (Ajustes) -> T, poe: Ajustes.(T) -> Ajustes, valido: (T) -> Boolean = { true },
        comandos: (Ajustes) -> List<Comando>,
    ) = Campo(nome, le, poe, valido, comandos).also { lista += it }

    private fun <T> um(
        nome: String, le: (Ajustes) -> T, poe: Ajustes.(T) -> Ajustes, valido: (T) -> Boolean = { true }, c: (Ajustes) -> Comando,
    ) = campo(nome, le, poe, valido) { listOf(c(it)) }

    private fun ate(max: Int) = { v: Int -> v in 0..max }

    val modo = um("modo", { it.modo }, { copy(modo = it) }, ate(3)) { Comando.Modo(it.modo) }
    val nivelAnc = um("nivelAnc", { it.nivelAnc }, { copy(nivelAnc = it) }, ate(4)) { Comando.NivelAnc(it.nivelAnc) }
    val volumeAmbiente = um("volumeAmbiente", { it.volumeAmbiente }, { copy(volumeAmbiente = it) }, ate(4)) {
        Comando.VolumeAmbiente(it.volumeAmbiente)
    }

    private fun adaptativo(a: Ajustes) = listOfNotNull(a.nivelAdaptativo?.let { Comando.Adaptativo(it, a.sonsAltos) })
    val nivelAdaptativo = campo("nivelAdaptativo", { it.nivelAdaptativo }, { copy(nivelAdaptativo = it) }, { it in 0..4 }, ::adaptativo)
    val sonsAltos = campo("sonsAltos", { it.sonsAltos }, { copy(sonsAltos = it) }, comandos = ::adaptativo)

    val conversa = um("conversa", { it.conversa }, { copy(conversa = it) }) { Comando.Conversa(it.conversa) }
    val conversaTempo = um("conversaTempo", { it.conversaTempo }, { copy(conversaTempo = it) }, ate(2)) {
        Comando.ConversaTempo(it.conversaTempo)
    }
    val sirene = um("sirene", { it.sirene }, { copy(sirene = it) }) { Comando.Sirene(it.sirene) }
    val umFone = um("umFone", { it.umFone }, { copy(umFone = it) }) { Comando.UmFone(it.umFone) }
    val volumeAdaptativo = um("volumeAdaptativo", { it.volumeAdaptativo }, { copy(volumeAdaptativo = it) }) {
        Comando.VolumeAdaptativo(it.volumeAdaptativo)
    }
    val pausaAuto = um("pausaAuto", { it.pausaAuto }, { copy(pausaAuto = it) }) { Comando.PausaAuto(it.pausaAuto) }

    val ambLigado = um("ambLigado", { it.ambLigado }, { copy(ambLigado = it) }, c = Comando::Ambiente)
    val ambE = um("ambE", { it.ambE }, { copy(ambE = it) }, ate(4), Comando::Ambiente)
    val ambD = um("ambD", { it.ambD }, { copy(ambD = it) }, ate(4), Comando::Ambiente)
    val ambVoz = um("ambVoz", { it.ambVoz }, { copy(ambVoz = it) }, c = Comando::Ambiente)
    val ambReducao = um("ambReducao", { it.ambReducao }, { copy(ambReducao = it) }, ate(14), Comando::Ambiente)
    val ambExtra = um("ambExtra", { it.ambExtra }, { copy(ambExtra = it) }) { Comando.AmbienteExtra(it.ambExtra) }

    private fun equalizador(a: Ajustes) =
        listOfNotNull(a.eqBandas?.takeIf { a.eq == 7 }?.let(Comando::EqBandas), Comando.Eq(a.eq))
    val eq = campo("eq", { it.eq }, { copy(eq = it) }, { it in 0..5 || it == 7 }, ::equalizador)
    val eqBandas = campo("eqBandas", { it.eqBandas }, { copy(eqBandas = it, eq = 7) }, { l -> l?.size == 9 && l.all { it in -10..10 } }, ::equalizador)
    val eqAdaptativo = um("eqAdaptativo", { it.eqAdaptativo }, { copy(eqAdaptativo = it) }) { Comando.EqAdaptativo(it.eqAdaptativo) }
    val balanco = um("balanco", { it.balanco }, { copy(balanco = it) }, ate(32)) { Comando.Balanco(it.balanco) }

    val toqueUm = um("toqueUm", { it.toqueUm }, { copy(toqueUm = it) }, c = Comando::Toques)
    val toqueDois = um("toqueDois", { it.toqueDois }, { copy(toqueDois = it) }, c = Comando::Toques)
    val toqueTres = um("toqueTres", { it.toqueTres }, { copy(toqueTres = it) }, c = Comando::Toques)
    val toqueSegurar = um("toqueSegurar", { it.toqueSegurar }, { copy(toqueSegurar = it) }, c = Comando::Toques)
    val toqueDeslizar = um("toqueDeslizar", { it.toqueDeslizar }, { copy(toqueDeslizar = it) }, c = Comando::Toques)
    val toqueDoisChamada = um("toqueDoisChamada", { it.toqueDoisChamada }, { copy(toqueDoisChamada = it) }, c = Comando::Toques)
    val toqueSegurarChamada = um("toqueSegurarChamada", { it.toqueSegurarChamada }, { copy(toqueSegurarChamada = it) }, c = Comando::Toques)

    private fun segurar(a: Ajustes) = Comando.AcaoSegurar(a.acaoE, a.acaoD)
    val acaoE = um("acaoE", { it.acaoE }, { copy(acaoE = it) }, { it in 1..5 }, ::segurar)
    val acaoD = um("acaoD", { it.acaoD }, { copy(acaoD = it) }, { it in 1..4 || it == 6 }, ::segurar)

    private fun ciclo(v: Int) = v in 0..15 && v.countOneBits() >= 2
    val cicloE = um("cicloE", { it.cicloE }, { copy(cicloE = it) }, ::ciclo) { Comando.Ciclo(it.cicloE, it.cicloD) }
    val cicloD = um("cicloD", { it.cicloD }, { copy(cicloD = it) }, ::ciclo) { Comando.Ciclo(it.cicloE, it.cicloD) }

    val conexaoContinua = um("conexaoContinua", { it.conexaoContinua }, { copy(conexaoContinua = it) }) { Comando.ConexaoContinua(it.conexaoContinua) }
    val propriaVoz = um("propriaVoz", { it.propriaVoz }, { copy(propriaVoz = it) }) { Comando.PropriaVoz(it.propriaVoz) }
    val caminhoChamada = um("caminhoChamada", { it.caminhoChamada }, { copy(caminhoChamada = it) }) { Comando.CaminhoChamada(it.caminhoChamada) }
    val chamadaNitida = um("chamadaNitida", { it.chamadaNitida }, { copy(chamadaNitida = it) }) { Comando.ChamadaNitida(it.chamadaNitida) }
    val baixaLatencia = um("baixaLatencia", { it.baixaLatencia }, { copy(baixaLatencia = it) }) { Comando.BaixaLatencia(it.baixaLatencia) }
    val falarSemParar = um("falarSemParar", { it.falarSemParar }, { copy(falarSemParar = it) }) { Comando.FalarSemParar(it.falarSemParar) }
    val comandosVoz = um("comandosVoz", { it.comandosVoz }, { copy(comandosVoz = it) }) { Comando.ComandosVoz(it.comandosVoz) }
    val bixby = um("bixby", { it.bixby }, { copy(bixby = it) }) { Comando.Bixby(it.bixby) }
    val bixbyIdioma = um("bixbyIdioma", { it.bixbyIdioma }, { copy(bixbyIdioma = it) }, ate(9)) { Comando.BixbyIdioma(it.bixbyIdioma) }
    val espacial = um("espacial", { it.espacial }, { copy(espacial = it) }) { Comando.Espacial(it.espacial, it.rastreio) }
    val rastreio = um("rastreio", { it.rastreio }, { copy(rastreio = it) }) { Comando.Espacial(it.espacial, it.rastreio) }

    private val porUltimo = listOf<Campo<*>>(modo, eqBandas, eq)
    private val naOrdem get() = lista - porUltimo.toSet() + porUltimo

    fun caminho(atual: Ajustes, alvo: Ajustes): List<Comando> {
        val perdeBandas = alvo.eq == 7 && alvo.modo != atual.modo
        return naOrdem.filter { it.le(alvo) != it.le(atual) || (perdeBandas && it === eqBandas) }
            .flatMap { it.envia(alvo) }
            .fold(emptyList()) { l, c -> l.filterNot { it.corpo.contentEquals(c.corpo) } + c }
    }

    private fun <T> Campo<T>.envia(alvo: Ajustes) = muda(alvo, le(alvo))?.let { (_, c) ->
        if (this === eqBandas) listOfNotNull(alvo.eqBandas?.let(Comando::EqBandas), Comando.Eq(alvo.eq)) else c
    }.orEmpty()
}
