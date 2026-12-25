package br.meusbuds.servico

import android.content.Context
import android.media.AudioManager
import android.util.AtomicFile
import br.meusbuds.JanelaPrincipal
import br.meusbuds.config.Config
import br.meusbuds.fone.Aviso
import br.meusbuds.fone.Fone
import br.meusbuds.fone.Situacao
import br.meusbuds.lugar.LigacoesSalvas
import br.meusbuds.lugar.LugaresSalvos
import br.meusbuds.lugar.VigiaDoLugar
import br.meusbuds.nucleo.Agora
import br.meusbuds.nucleo.Alvo
import br.meusbuds.nucleo.Camada
import br.meusbuds.nucleo.Camadas
import br.meusbuds.nucleo.Campo
import br.meusbuds.nucleo.Campos
import br.meusbuds.nucleo.Estado
import br.meusbuds.nucleo.Estilo
import br.meusbuds.nucleo.Guardado
import br.meusbuds.nucleo.Item
import br.meusbuds.nucleo.Momento
import br.meusbuds.nucleo.Onde
import br.meusbuds.nucleo.Passo
import br.meusbuds.nucleo.PeloLugar
import br.meusbuds.nucleo.Perfil
import br.meusbuds.nucleo.Quem
import br.meusbuds.nucleo.bandas
import br.meusbuds.nucleo.cabe
import br.meusbuds.nucleo.depois
import br.meusbuds.nucleo.emJson
import br.meusbuds.nucleo.estilo
import br.meusbuds.nucleo.noLugar
import br.meusbuds.nucleo.valores
import br.meusbuds.nucleo.volumeBaixo
import br.meusbuds.popup.JanelaLetreiro
import br.meusbuds.visual.resumo
import br.meusbuds.widget.renomeiaNosBotoes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.time.LocalTime

private const val ASSENTA = 1_500L

private class NoFone<T>(val campo: Campo<T>, private val valor: T) {
    fun manda(fone: Fone) {
        fone.ajusta(campo, valor)
    }
}

private fun noFone(item: Item, v: JsonElement): NoFone<*> = when (item) {
    Item.Modo -> NoFone(Campos.modo, v.jsonPrimitive.int)
    Item.NivelAnc -> NoFone(Campos.nivelAnc, v.jsonPrimitive.int)
    Item.NivelAmbiente -> NoFone(Campos.volumeAmbiente, v.jsonPrimitive.int)
    Item.Equalizador ->
        if (v is JsonArray) NoFone(Campos.eqBandas, v.map { it.jsonPrimitive.int }) else NoFone(Campos.eq, v.jsonPrimitive.int)
    Item.Conversa -> NoFone(Campos.conversa, v.jsonPrimitive.boolean)
    Item.PropriaVoz -> NoFone(Campos.propriaVoz, v.jsonPrimitive.boolean)
    Item.Sirene -> NoFone(Campos.sirene, v.jsonPrimitive.boolean)
    Item.VolumeAdaptativo -> NoFone(Campos.volumeAdaptativo, v.jsonPrimitive.boolean)
    Item.BaixaLatencia -> NoFone(Campos.baixaLatencia, v.jsonPrimitive.boolean)
    Item.VolumeMusica, Item.TrocaAutomatica, Item.PausaAoTirar -> error("não é do fone: $item")
}

private fun Aviso.sobre(campo: String) = this is Aviso.Aceito && this.campo == campo || this is Aviso.Erro && this.campo == campo

class PoeEDevolve(private val ctx: Context, private val fone: Fone) {
    private class Cena(val demo: Boolean, val estado: Estado)

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Default.limitedParallelism(1))
    private val audio = ctx.getSystemService(AudioManager::class.java)
    private val arquivo = AtomicFile(File(ctx.filesDir, "perfil_em_uso.json"))
    private val fila = Mutex()
    private val config: Config get() = fone.preferencias.config.value
    private var real = le()
    private var ensaio = Guardado()
    private var escolheuNaBusca = false
    @Volatile private var doEnsaio: Map<Item, JsonElement>? = null
    private val _emUso = MutableStateFlow(real.perfil)
    val emUso = _emUso.asStateFlow()

    private var baixo = false
    private var regras = config.inteligente
    private val _automatica = MutableStateFlow(real.automatico)
    val automatica = _automatica.asStateFlow()

    init {
        escopo.launch {
            fone.situacao.filter { it == Situacao.Desconectado }.collect {
                naVez {
                    escolheuNaBusca = false
                    guarda(false, real.copy(camadas = real.camadas.desligou()))
                }
            }
        }
        escopo.launch {
            fone.demonstrando.collect { demo ->
                naVez {
                    if (!demo) {
                        ensaio = Guardado()
                        doEnsaio = null
                    }
                    publica()
                }
                if (!demo) confere(config.perfis)
            }
        }
        escopo.launch {
            val fones = fone.estado.map { Triple(it.sincronizado, it.esquerdo.lugar to it.direito.lugar, it.ajustes) }.distinctUntilChanged()
            combine(fones, audio.saidas(), fone.demonstrando) { _, _, _ -> }.collectLatest {
                delay(ASSENTA)
                naVez {
                    if (guardado(fone.demonstrando.value).perfil != null) automatico(cena(), null)
                    passo { camadas, agora -> camadas.passa(agora) }
                }
            }
        }
    }

    fun usa(perfil: Perfil?, quem: Quem) = if (quem == Quem.Mao) aMao { troca(perfil, quem) } else naVez { troca(perfil, quem) }

    fun proximo() = aMao {
        if (config.perfis.isNotEmpty()) troca(config.perfis.depois(guardado(fone.demonstrando.value).perfil), Quem.Mao)
    }

    fun confere(perfis: List<Perfil>) = naVez { tira(perfis) }

    fun porLugar(onde: Onde) = naVez { decide(onde) }

    fun editou(antes: String?, novo: Perfil, entraEm: Set<Onde>?) {
        val aqui = VigiaDoLugar.onde.value
        naVez {
            fone.preferencias.config.chegaA({ novo in it.perfis })
            if (antes != null && antes != novo.nome) {
                guarda(false, real.copy(decidido = real.decidido?.renomeia(antes, novo.nome)))
                LigacoesSalvas.muda(ctx) { renomeia(antes, novo.nome) }.join()
                renomeiaNosBotoes(ctx, antes, novo.nome)
            }
            if (entraEm != null) LigacoesSalvas.muda(ctx) { liga(novo.nome, entraEm) }.join()
            val g = guardado(fone.demonstrando.value)
            if (antes != null && g.perfil == antes) troca(novo, g.quem)
            decide(aqui)
        }
    }

    fun apagou(nome: String, ficam: List<Perfil>) {
        val aqui = VigiaDoLugar.onde.value
        naVez {
            fone.preferencias.config.chegaA({ c -> c.perfis.none { it.nome == nome } })
            LigacoesSalvas.muda(ctx) { semPerfil(nome) }.join()
            tira(ficam)
            decide(aqui)
        }
    }

    fun apagouLugar(id: Long) {
        val aqui = VigiaDoLugar.onde.value
        val apagado = LugaresSalvos.apaga(ctx, id)
        naVez {
            apagado.join()
            LigacoesSalvas.muda(ctx) { semLugar(id) }.join()
            decide(aqui)
        }
    }

    fun reuniao(modo: Int?) = naVez {
        val pedido = modo?.let { mapOf(Item.Modo to JsonPrimitive(it), Item.PropriaVoz to JsonPrimitive(true)) }.orEmpty()
        passo { camadas, agora -> camadas.poe(Camada.Chamada, pedido, agora) }
    }

    fun doAparelho(pedido: Map<Item, JsonElement>) = naVez {
        val demo = fone.demonstrando.value
        val (novo, resto) = guardado(demo).automatico.porBaixo(pedido)
        guarda(demo, guardado(demo).copy(automatico = novo))
        passo { camadas, agora -> camadas.doAparelho(resto, agora) }
    }

    fun imita(estilo: Estilo?) = naVez {
        val cena = cena()
        if (!cena.estado.sincronizado) return@naVez
        val eq = agora(cena).valores.getValue(Item.Equalizador)
        val g = guardado(cena.demo)
        val base = g.automatico.base(eq)
        if (estilo != null) {
            if (base.estilo() == null) guarda(cena.demo, g.copy(semEstilo = base))
            escreve(Item.Equalizador, estilo.curva.emJson(), cena.demo)
        } else if (base.estilo() != null) {
            val antes = g.semEstilo ?: JsonPrimitive(0)
            val porBaixo = base != eq
            guarda(cena.demo, g.copy(semEstilo = null, automatico = if (porBaixo) g.automatico.porBaixo(mapOf(Item.Equalizador to antes)).first else g.automatico))
            if (!porBaixo) escreve(Item.Equalizador, antes, cena.demo)
        }
    }

    fun doMomento(categoria: String?) = naVez {
        val cena = cena()
        val e = cena.estado
        val c = config
        if (c.inteligente != regras) {
            regras = c.inteligente
            guarda(cena.demo, guardado(cena.demo).let { it.copy(automatico = it.automatico.copy(solta = null)) })
        }
        val g = guardado(cena.demo)
        if (!e.sincronizado || e.multiponto?.emChamada == true || !c.inteligente.ligado && g.automatico.postas.isEmpty()) return@naVez
        baixo = volumeNosFones()?.let { volumeBaixo(it, baixo) } ?: false
        val livre = g.perfil == null && e.multiponto?.aqui != false
        val eq = agora(cena).valores.getValue(Item.Equalizador)
        val momento = Momento(categoria, LocalTime.now().hour, baixo, g.automatico.base(eq).bandas())
        automatico(cena, if (livre) c.inteligente.alvo(momento, c.curvas.associate { it.nome to it.bandas }) else null)
    }

    fun doJeitoQueEsta(nome: String): Perfil {
        val meus = if (fone.demonstrando.value) ensaiados() else daqui()
        val volume = meus[Item.VolumeMusica]?.jsonPrimitive?.int
        return Perfil.doJeitoQueEsta(
            nome, fone.estado.value.ajustes, volume ?: 0, if (volume == null) 0 else degraus(),
            meus.getValue(Item.TrocaAutomatica).jsonPrimitive.boolean, meus.getValue(Item.PausaAoTirar).jsonPrimitive.boolean,
        )
    }

    private fun naVez(faz: suspend () -> Unit) = escopo.launch { fila.withLock { faz() } }

    private fun aMao(faz: suspend () -> Unit): Job {
        val naBusca = VigiaDoLugar.procurando
        return naVez {
            if (naBusca) escolheuNaBusca = true
            faz()
        }
    }

    private suspend fun tira(ficam: List<Perfil>) {
        val g = guardado(fone.demonstrando.value)
        if (g.perfil != null && ficam.none { it.nome == g.perfil }) troca(null, g.quem)
    }

    private suspend fun decide(onde: Onde) {
        val cena = cena()
        if (cena.demo) return
        val perfis = config.perfis
        val d = real.noLugar(onde, LigacoesSalvas.atual.value.validas(perfis.map { it.nome }, LugaresSalvos.atual.value), escolheuNaBusca)
        if (onde != Onde.NaoSei) escolheuNaBusca = false
        guarda(false, real.copy(decidido = d.decidido))
        when (val faz = d.faz) {
            is PeloLugar.Usa -> troca(perfis.first { it.nome == faz.perfil }, Quem.PorLugar, cena)
            PeloLugar.Para -> troca(null, Quem.PorLugar, cena)
            PeloLugar.Nada -> Unit
        }
    }

    private suspend fun troca(perfil: Perfil?, quem: Quem, dada: Cena? = null) {
        var cena = dada ?: cena()
        val como = if (quem == Quem.PorLugar) "por lugar" else "à mão"
        fone.diario.escreve(if (perfil == null) "um perfil saiu, $como" else "um perfil entrou, $como")
        if (perfil != null) anuncia(perfil, cena.estado.ajustes.modo)
        if (perfil != null && automatico(cena, null)) cena = cena()
        passo(cena, { it.copy(perfil = perfil?.nome, quem = quem) }) { camadas, agora ->
            camadas.poe(Camada.Perfil, perfil?.itens(degraus()).orEmpty(), agora)
        }
    }

    private suspend fun passo(dada: Cena? = null, anota: (Guardado) -> Guardado = { it }, faz: (Camadas, Agora) -> Passo) {
        val cena = dada ?: cena()
        val antes = guardado(cena.demo)
        val p = faz(antes.camadas, agora(cena))
        val novo = anota(antes).copy(camadas = p.camadas)
        guarda(cena.demo, novo)
        if (p.escreve.isEmpty()) return
        val confirmados = p.escreve.filter { (item, v) -> escreve(item, v, cena.demo) }
        val depois = cena()
        if (depois.demo != cena.demo) return
        val lidos = agora(depois)
        guarda(cena.demo, novo.copy(camadas = p.camadas.ficou(antes.camadas, p.escreve, Agora(lidos.valores + confirmados, lidos.cabe))))
    }

    private suspend fun automatico(cena: Cena, alvo: Alvo?): Boolean {
        val g = guardado(cena.demo)
        val antes = g.automatico
        val p = antes.passa(alvo, agora(cena))
        guarda(cena.demo, g.copy(automatico = p.automatico))
        if (p.automatico.nome != antes.nome) fone.diario.escreve("som do momento: ${p.automatico.nome ?: "nenhum"}")
        if (p.escreve.isEmpty()) return false
        val aceitos = p.escreve.filter { (item, v) -> escreve(item, v, cena.demo) }
        fone.estado.chegaA({ e -> e.ajustes.valores().let { lidos -> aceitos.all { (i, v) -> lidos[i] == v } } })
        if (fone.demonstrando.value == cena.demo) guarda(cena.demo, guardado(cena.demo).copy(automatico = p.automatico.ficou(antes, p.escreve, aceitos.keys)))
        return true
    }

    private fun volumeNosFones() = if (audio.saiPelosFones(ctx)) audio.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / degraus().coerceAtLeast(1) else null

    private suspend fun escreve(item: Item, v: JsonElement, demo: Boolean): Boolean {
        if (item == Item.VolumeMusica || !item.pedeFones) {
            if (demo) doEnsaio = ensaiados() + (item to v) else noAparelho(item, v)
            return false
        }
        val pedido = noFone(item, v)
        return fone.avisos.respostaDe({ pedido.manda(fone) }, { it.sobre(pedido.campo.nome) }) is Aviso.Aceito
    }

    private suspend fun noAparelho(item: Item, v: JsonElement) {
        if (item == Item.VolumeMusica) {
            runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, v.jsonPrimitive.int, 0) }
                .onFailure { fone.diario.escreve("o volume não mudou: ${it.message}") }
            return
        }
        val sim = v.jsonPrimitive.boolean
        if (item == Item.TrocaAutomatica) {
            fone.preferencias.muda { copy(trocaAutomatica = sim) }
            fone.preferencias.config.chegaA({ it.trocaAutomatica == sim })
            Perto.confere(ctx)
        } else {
            fone.preferencias.muda { copy(tirarPausa = sim) }
            fone.preferencias.config.chegaA({ it.tirarPausa == sim })
        }
    }

    private suspend fun anuncia(p: Perfil, modo: Int) {
        if (!config.avisoDeModo) return
        val detalhe = resumo(p, config.curvas)
        withContext(Dispatchers.Main) {
            if (!JanelaPrincipal.naTela) JanelaLetreiro.mostraPerfil(ctx, p.nome, detalhe, modo, p.modo ?: modo)
        }
    }

    private suspend fun cena() = fone.naVez { Cena(fone.demonstrando.value, fone.estado.value) }

    private fun agora(c: Cena): Agora {
        val dosFones = if (c.estado.sincronizado) c.estado.ajustes.valores() else emptyMap()
        return Agora(dosFones + if (c.demo) ensaiados() else daqui(), c.estado::cabe)
    }

    private fun daqui() = buildMap<Item, JsonElement> {
        if (audio.saiPelosFones(ctx)) put(Item.VolumeMusica, JsonPrimitive(audio.getStreamVolume(AudioManager.STREAM_MUSIC)))
        put(Item.TrocaAutomatica, JsonPrimitive(config.trocaAutomatica))
        put(Item.PausaAoTirar, JsonPrimitive(config.tirarPausa))
    }

    private fun ensaiados() = doEnsaio ?: (daqui() + (Item.VolumeMusica to JsonPrimitive(degraus() / 2))).also { doEnsaio = it }

    private fun degraus() = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)

    private fun guardado(demo: Boolean) = if (demo) ensaio else real

    private fun publica() {
        val g = guardado(fone.demonstrando.value)
        _emUso.value = g.perfil
        _automatica.value = g.automatico
    }

    private fun guarda(demo: Boolean, g: Guardado) {
        if (demo) ensaio = g else if (g != real) {
            real = g
            grava(g)
        }
        publica()
    }

    private fun le(): Guardado {
        val g = runCatching { Guardado.le(arquivo.readFully().decodeToString()) }.getOrDefault(Guardado())
        return g.copy(camadas = g.camadas.aoAbrir())
    }

    private fun grava(g: Guardado) {
        runCatching {
            val saida = arquivo.startWrite()
            runCatching { saida.write(g.escrito().encodeToByteArray()) }
                .onSuccess { arquivo.finishWrite(saida) }.onFailure { arquivo.failWrite(saida) }
        }.onFailure { fone.diario.escreve("o perfil em uso não foi guardado: ${it.message}") }
    }
}
