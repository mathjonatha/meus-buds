package br.meusbuds.fone

import android.bluetooth.BluetoothDevice
import android.content.Context
import android.os.Build
import android.os.SystemClock
import br.meusbuds.Diario
import br.meusbuds.config.Acao
import br.meusbuds.config.CONTA_PADRAO
import br.meusbuds.config.Config
import br.meusbuds.config.Preferencias
import br.meusbuds.nucleo.Ajustes
import br.meusbuds.nucleo.Aparelho
import br.meusbuds.nucleo.AvisoDeCarga
import br.meusbuds.nucleo.AvisoDoEstojo
import br.meusbuds.nucleo.Campo
import br.meusbuds.nucleo.Campos
import br.meusbuds.nucleo.Canal
import br.meusbuds.nucleo.Comando
import br.meusbuds.nucleo.Confirmacao
import br.meusbuds.nucleo.Consulta
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.JaAvisado
import br.meusbuds.nucleo.Lugar
import br.meusbuds.nucleo.Novidade
import br.meusbuds.nucleo.Quadro
import br.meusbuds.nucleo.chegouA
import br.meusbuds.nucleo.comSemConfirmacao
import br.meusbuds.nucleo.contaParaSeguir
import br.meusbuds.nucleo.ligados
import br.meusbuds.nucleo.menorCarga
import br.meusbuds.nucleo.outroAparelho
import br.meusbuds.nucleo.recebe
import br.meusbuds.visual.APARELHO
import br.meusbuds.visual.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

val TROCA_DO_SISTEMA = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

enum class Situacao { Desconectado, Chamando, Conectando, Ocupado, Conectado }

class Fone(private val ctx: Context) {
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    val diario = Diario(ctx)
    val preferencias = Preferencias(ctx, CoroutineScope(SupervisorJob() + Dispatchers.IO))
    private val config: Config get() = preferencias.config.value
    suspend fun <T> naVez(le: () -> T) = escopo.async { le() }.await()

    private val _estado = MutableStateFlow(Estado())
    val estado = _estado.asStateFlow()
    private val _situacao = MutableStateFlow(Situacao.Desconectado)
    val situacao = _situacao.asStateFlow()
    private val _avisos = MutableSharedFlow<Aviso>(extraBufferCapacity = 16)
    val avisos = _avisos.asSharedFlow()
    private val _buscando = MutableStateFlow(false)
    val buscando = _buscando.asStateFlow()
    private val _temOriginal = MutableStateFlow(false)
    val temOriginal = _temOriginal.asStateFlow()

    private val _demonstrando = MutableStateFlow(false)
    val demonstrando = _demonstrando.asStateFlow()

    fun demonstra(liga: Boolean) = escopo.launch {
        if (!liga) return@launch sairDaDemonstracao()
        envio.limpa()
        _demonstrando.value = true
        _estado.value = Demonstracao.estado
        _situacao.value = Situacao.Conectado
        _temOriginal.value = true
        confereSensor()
    }

    fun encena(c: Demonstracao.Cena) = escopo.launch { if (_demonstrando.value) muda { c.monta(copy(multiponto = Demonstracao.estado.multiponto)) } }

    private fun sairDaDemonstracao() {
        if (!_demonstrando.value) return
        troca.desliga()
        ajustes.desliga()
        _estado.value = Estado()
        _situacao.value = Situacao.Desconectado
        _demonstrando.value = false
        acorda()
        _temOriginal.value = original.ajustes != null
    }

    private val original = Original(ctx).also { _temOriginal.value = it.ajustes != null }
    private val movimento = Movimento(escopo, ::poe)
    private var sensorPedido = false
    private var poupando = false
    private val som = Som(ctx)

    private val marcado = MutableStateFlow(false)
    private var ajustesCaiu = 0L
    private var ultimaVolta = -VOLTA
    private var temOutro = false
    private var outroEntrou = -VOLTA
    private var endereco: String? = null
    private var bandasReenviadas = 0L
    val avisados = ctx.jaAvisados()
    private val estojoFraco = AvisoDoEstojo(avisados)
    private var carga = AvisoDeCarga()
    private var bandasEsperadas: Job? = null

    private val envio = Envio(
        escopo,
        escreve = { c ->
            val linha = if (c.canal == Canal.Troca) troca else ajustes
            linha.envia(c.quadro()).also { foi -> if (!foi) diario.escreve("não enviou %02X".format(c.id)) }
        },
        aceito = { campo, certeza -> avisa(Aviso.Aceito(campo.nome, certeza)) },
        falhou = { campo, antes ->
            muda { copy(ajustes = campo.volta(ajustes, antes)) }
            avisa(Aviso.Erro(tr("O fone não respondeu. O ajuste voltou ao que era."), campo.nome))
        },
    )

    private val ajustes: Linha = linha(Canal.Ajustes, { _situacao.value = Situacao.Conectado }, ::recebeu) {
        ajustesCaiu = agora()
        muda { copy(sincronizado = false) }
        envio.limpa()
        if (_situacao.value != Situacao.Desconectado && !_demonstrando.value) _situacao.value = Situacao.Ocupado
    }
    private val troca: Linha = linha(Canal.Troca, { poe(Comando.TrocaAutomatica(config.conta)); marcado.value = true }, ::recebeuTroca) { marcado.value = false }

    private fun linha(c: Canal, abriu: () -> Unit, recebeu: (Quadro) -> Unit, fechou: () -> Unit) = Linha(
        c, escopo,
        aoAbrir = { diario.escreve("canal $c aberto"); abriu() },
        aoReceber = recebeu,
        aoFechar = { diario.escreve("canal $c fechou: $it"); fechou() },
    )

    init {
        escopo.launch {
            preferencias.config.map { Triple(it.gestosCabeca, it.eixoSim, it.eixoNao) }.distinctUntilChanged().collect {
                movimento.calibra(config)
                confereSensor()
            }
        }
        escopo.launch { preferencias.config.map { it.postura }.distinctUntilChanged().collect { confereSensor() } }
    }

    fun avisa(a: Aviso) { _avisos.tryEmit(a) }

    fun avisa(texto: String) = avisa(Aviso.Erro(texto))
    private fun poe(c: Comando) = envio.poe(c)

    private fun envia(c: Comando) {
        if (!_demonstrando.value) poe(c)
    }
    private fun muda(como: Estado.() -> Estado) { _estado.value = _estado.value.como() }

    fun acorda() = escopo.launch {
        val d = ctx.fonePareado() ?: return@launch
        if (som.ligadoA(d)) ligou(d)
    }

    suspend fun foraDaqui() = ctx.fonePareado()?.let { !som.ligadoA(it) } ?: true

    fun conectou(d: BluetoothDevice) = escopo.launch { ligou(d) }

    private fun ligou(d: BluetoothDevice) {
        endereco = d.address
        if (_demonstrando.value) return
        if (_situacao.value != Situacao.Desconectado && _situacao.value != Situacao.Chamando) return
        diario.escreve("fone conectado")
        temOutro = false
        _situacao.value = Situacao.Conectando
        if (usaCanalDeTroca) troca.liga(d)
        ajustes.liga(d)
    }

    fun perdeuSom(d: BluetoothDevice) = escopo.launch {
        delay(2500)
        if (som.ligadoA(d)) return@launch
        if (foiDerrubado()) {
            ultimaVolta = agora()
            diario.escreve("o outro aparelho entrou e o fone cortou este: voltando")
            if (som.chama(d)) delay(8000)
            if (som.ligadoA(d)) return@launch
        }
        desconectou(d)
    }

    private val usaCanalDeTroca get() = !TROCA_DO_SISTEMA

    private fun pedeAudio() = poe(if (usaCanalDeTroca) Comando.TrazAudio else Comando.TrazAudioPelosAjustes)

    private fun foiDerrubado() = ajustes.aberta &&
        agora() - ajustesCaiu < 6000 && agora() - ultimaVolta >= VOLTA

    fun desconectou(d: BluetoothDevice?) = escopo.launch {
        if (_demonstrando.value || _situacao.value == Situacao.Desconectado || d != null && d.address != endereco) return@launch
        diario.escreve("fone desconectado")
        val cortado = agora() - outroEntrou < 6000 && agora() - ultimaVolta >= VOLTA
        val tinhaSom = _estado.value.multiponto?.let { it.aqui && it.tocando } == true
        if (_situacao.value != Situacao.Chamando) avisa(Aviso.Desconectou)
        _situacao.value = Situacao.Desconectado
        troca.desliga()
        ajustes.desliga()
        marcado.value = false
        envio.limpa()
        movimento.esquece()
        avisados.outraConexao()
        carga = AvisoDeCarga()
        _buscando.value = false
        muda { desconectado() }
        if (cortado && d != null) volta(d, tinhaSom)
    }

    private fun volta(d: BluetoothDevice, comSom: Boolean) = escopo.launch {
        ultimaVolta = agora()
        delay(2500)
        if (som.ligadoA(d) || _situacao.value != Situacao.Desconectado) return@launch
        diario.escreve("o outro aparelho entrou e a conexão caiu: voltando")
        marcaAntes(d)
        if (!som.chama(d) || withTimeoutOrNull(12_000) { _situacao.first { it == Situacao.Conectado } } == null) return@launch naoVeio()
        withTimeoutOrNull(4000) { _estado.first { it.multiponto != null } }
        if (comSom && _estado.value.multiponto?.aqui == false) pedeAudio()
    }

    private fun recebeu(q: Quadro) {
        if (_demonstrando.value) return
        val antes = _estado.value
        val (novo, n) = antes.recebe(q)
        _estado.value = novo
        when (n) {
            Novidade.StatusCompleto -> if (!antes.sincronizado) primeiraSincronia()
            Novidade.BandasEq -> guardaOriginal()
            is Novidade.Confirmado -> {
                envio.confirmou(n.id)
                if (n.id == 0x78 && novo.ajustes.modo != antes.ajustes.modo) reenviaBandas()
            }
            Novidade.ModoMudou -> reenviaBandas()
            Novidade.BuscaParou -> _buscando.value = false
            is Novidade.Encaixe -> { poe(Comando.Encaixe(false)); avisa(Aviso.Encaixe(n.e, n.d)) }
            is Novidade.Autoteste -> avisa(Aviso.Autoteste(n.erros))
            is Novidade.AcaoDoApp -> age(if (n.esquerdo) config.segurarE else config.segurarD)
            is Novidade.Cabeca -> {
                movimento.chegou(n.q)?.let { avisa(Aviso.Cabeca(it)) }
                if (config.postura && movimento.curvado(config.posturaGraus, agora())) avisa(Aviso.Postura)
            }
            Novidade.Superaquecimento -> avisa(Aviso.Erro(tr("O fone está quente. Tire-o do ouvido por alguns minutos.")))
            Novidade.Mudou, Novidade.Bixby, Novidade.Nada -> Unit
        }
        if (novo.multiponto != antes.multiponto) diario.escreve("áudio: ${novo.multiponto}")
        if (antes.sincronizado && novo.ajustes.modo != antes.ajustes.modo) diario.escreve("modo de ruído: ${novo.ajustes.modo}, ${novo.noOuvido} no ouvido")
        if (antes.sincronizado) compara(antes, novo)
        if (estojoFraco.passo(novo, config.alertaBateria)) avisa(Aviso.EstojoBaixo)
        carga.passo(novo)?.let { avisa(Aviso.Carregado(it.esquerdo, it.direito)) }
    }

    private fun recebeuTroca(q: Quadro) {
        val ligados = q.ligados()
        if (ligados.isEmpty()) return
        diario.escreve("registro: ${ligados.map { Aparelho.de(it.tipo) }}")
        outroAparelho(ligados)?.let { muda { copy(outro = it) } }
        contaParaSeguir(ligados, config.conta, CONTA_PADRAO)?.let { c ->
            diario.escreve("conta do outro aparelho aprendida")
            preferencias.muda { copy(conta = c) }
            poe(Comando.TrocaAutomatica(c))
        }
        val outro = ligados.size > 1
        if (outro && !temOutro) outroEntrou = agora()
        temOutro = outro
    }

    private fun primeiraSincronia() {
        poe(Comando.Identifica)
        poe(Comando.LerEq)
        Consulta.entries.forEach { poe(Comando.Pergunta(it)) }
        bandasReenviadas = agora()
        confereSensor()
        bandasEsperadas?.cancel()
        bandasEsperadas = escopo.launch { delay(8000); guardaOriginal() }
        avisa(Aviso.Conectou)
    }

    private fun guardaOriginal() {
        if (!_estado.value.sincronizado) return
        original.guarda(_estado.value.ajustes)
        _temOriginal.value = original.ajustes != null
    }

    private fun reenviaBandas() {
        val a = _estado.value.ajustes
        val b = a.eqBandas ?: return
        if (a.eq != 7 || agora() - bandasReenviadas < 700) return
        bandasReenviadas = agora()
        poe(Comando.EqBandas(b))
        poe(Comando.Eq(7))
    }

    private fun compara(antes: Estado, e: Estado) {
        if ((antes.noOuvido > 0) != (e.noOuvido > 0)) confereSensor()
        if (antes.noOuvido > 0 && e.noOuvido == 0) avisa(Aviso.FonesTirados)
        if (e.noOuvido > antes.noOuvido) {
            avisa(Aviso.FoneColocado)
            if (_buscando.value) buscar(false)
        }
        val menor = e.menorCarga()
        if (menor != null && menor <= config.alertaBateria) {
            if (avisados.primeiraVez(JaAvisado.Bateria)) avisa(Aviso.BateriaBaixa)
        } else if (menor != null && menor > config.alertaBateria + 5) {
            avisados.libera(JaAvisado.Bateria)
        }
    }

    fun <T> ajusta(campo: Campo<T>, valor: T) = escopo.launch {
        val e = _estado.value
        if (!e.sincronizado) return@launch avisa(Aviso.Erro(tr("O fone não está conectado."), campo.nome))
        if (campo === Campos.modo && valor != 0 && e.noOuvido == 0) {
            return@launch avisa(Aviso.Erro(tr("O controle de ruído só liga com os fones no ouvido."), campo.nome))
        }
        if (campo === Campos.modo && !e.aceitaModo(valor as Int) && e.noOuvido == 1) {
            return@launch avisa(Aviso.Erro(tr("Com um fone só, este modo não liga. Coloque o outro, ou ligue “Controlar ruído com um fone só” em Som."), campo.nome))
        }
        if (_demonstrando.value) {
            val novo = campo.muda(e.ajustes, valor)?.first ?: return@launch
            muda { copy(ajustes = novo) }
            return@launch avisa(Aviso.Aceito(campo.nome, true))
        }
        guardaOriginal()
        val (novo, comandos) = campo.muda(e.ajustes, valor) ?: return@launch avisa(Aviso.Erro(tr("Este valor não vale para o fone."), campo.nome))
        if (comandos.isEmpty()) return@launch
        muda { copy(ajustes = novo) }
        envio.ajuste(campo, e.ajustes, comandos)
    }

    fun desfazTudo() = escopo.launch {
        if (_demonstrando.value) {
            muda { copy(ajustes = Demonstracao.ajustes) }
            return@launch avisa(Aviso.Aceito("desfazer", true))
        }
        val alvo = original.ajustes ?: return@launch
        if (!_estado.value.sincronizado) return@launch avisa(Aviso.Erro(tr("O fone não está conectado."), "desfazer"))
        val atual = _estado.value.ajustes
        val destino: Ajustes = alvo.copy(modo = atual.modo)
        val comandos = Campos.caminho(atual, destino)
        diario.escreve("desfazer tudo: ${comandos.size} comandos")
        muda { copy(ajustes = ajustes.comSemConfirmacao(destino)) }
        comandos.forEach(::poe)
        val fim = withTimeoutOrNull(DESFAZER + comandos.size * 120L) { _estado.first { !it.sincronizado || it.ajustes.chegouA(destino) } }
        if (fim?.sincronizado == true) return@launch avisa(Aviso.Aceito("desfazer", true))
        diario.escreve("desfazer tudo: faltaram ${Campos.caminho(_estado.value.ajustes, destino).size}")
        avisa(Aviso.Erro(tr("Parte dos ajustes não voltou. Tente de novo."), "desfazer"))
    }

    fun trazAudio() = escopo.launch {
        if (_demonstrando.value) return@launch muda { copy(multiponto = Demonstracao.estado.multiponto) }
        val d = ctx.fonePareado() ?: return@launch avisa(Aviso.Erro(tr("Pareie o fone nas configurações de Bluetooth.")))
        if (som.ligadoA(d)) return@launch pedeAudio()
        marcaAntes(d)
        val foi = som.chama(d)
        diario.escreve("chamando o fone: ${if (foi) "o sistema aceitou" else "o sistema recusou"}")
        if (!foi) {
            naoVeio()
            return@launch avisa(Aviso.PrecisaDoSistema)
        }
        if (_situacao.value == Situacao.Desconectado) _situacao.value = Situacao.Chamando
        if (withTimeoutOrNull(12_000) { _situacao.first { it == Situacao.Conectado } } == null) {
            naoVeio()
            return@launch avisa(Aviso.Erro(tr("Os fones não responderam. Abra o estojo perto do {0} e tente de novo.", APARELHO)))
        }
        withTimeoutOrNull(4000) { _estado.first { it.multiponto != null } }
        if (_estado.value.multiponto?.aqui == false) pedeAudio()
    }

    private suspend fun marcaAntes(d: BluetoothDevice) {
        if (!usaCanalDeTroca || _situacao.value != Situacao.Desconectado) return
        _situacao.value = Situacao.Chamando
        troca.liga(d)
        withTimeoutOrNull(6000) { marcado.first { it } }
        delay(300)
    }

    private fun naoVeio() {
        if (_situacao.value != Situacao.Chamando) return
        troca.desliga()
        marcado.value = false
        _situacao.value = Situacao.Desconectado
    }

    fun buscar(liga: Boolean) = escopo.launch {
        val e = _estado.value
        val seguro = listOf(e.esquerdo, e.direito).none { it.lugar == Lugar.NoOuvido || it.lugar == Lugar.Desconhecido }
        if (liga && !seguro) return@launch avisa(Aviso.Erro(tr("Tire os dois fones do ouvido antes de tocar o som.")))
        _buscando.value = liga
        if (_demonstrando.value) return@launch
        poe(if (liga) Comando.BuscaInicia else Comando.BuscaPara)
    }

    fun testaEncaixe(liga: Boolean) = escopo.launch { envia(Comando.Encaixe(liga)) }
    fun autoteste() = escopo.launch { envia(Comando.Autoteste) }
    fun pareamento() = escopo.launch { envia(Comando.Pareamento) }
    fun restauraFabrica(c: Confirmacao) = escopo.launch { envia(Comando.RestauraFabrica(c)) }

    fun sensor(liga: Boolean) = escopo.launch { sensorPedido = liga; confereSensor() }
    fun poupaSensor(sim: Boolean) = escopo.launch {
        if (poupando == sim) return@launch
        poupando = sim
        confereSensor()
    }
    suspend fun aprendeMovimento() = movimento.aprende()
    fun centraliza() = escopo.launch { movimento.centraliza() }

    private fun confereSensor() {
        if (_demonstrando.value) return movimento.esquece()
        val e = _estado.value
        if (e.sincronizado) movimento.liga(e.noOuvido > 0 && (sensorPedido || !poupando && (config.gestosCabeca || config.postura)))
    }

    fun age(a: Acao) = escopo.launch { Acoes(ctx, this@Fone).faz(a) }

    private fun agora() = SystemClock.elapsedRealtime()

    private companion object {
        const val VOLTA = 60_000L
        const val DESFAZER = 3_000L
    }
}
