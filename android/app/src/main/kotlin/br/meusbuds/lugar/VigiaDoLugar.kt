package br.meusbuds.lugar

import android.content.Context
import br.meusbuds.fone.Fone
import br.meusbuds.fone.Situacao
import br.meusbuds.nucleo.Onde
import br.meusbuds.nucleo.OndeEstou
import br.meusbuds.nucleo.Posicao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

private val LIGADOS = setOf(Situacao.Conectando, Situacao.Ocupado, Situacao.Conectado)
private const val INSISTE = 3

object VigiaDoLugar {
    private val _onde = MutableStateFlow<Onde>(Onde.NaoSei)
    val onde = _onde.asStateFlow()
    private val revisa = MutableStateFlow(0)
    @Volatile private var vigiando = false
    val procurando get() = vigiando && _onde.value == Onde.NaoSei

    fun confere() {
        revisa.value++
    }

    fun observa(ctx: Context, fone: Fone, usaLugar: Flow<Boolean>, doServico: CoroutineScope) = doServico.launch {
        val app = ctx.applicationContext
        LugaresSalvos.confere(app)
        val conectado = combine(fone.situacao, fone.demonstrando) { s, demonstra -> !demonstra && s in LIGADOS }
        combine(conectado, usaLugar, app.localizacaoMudando(), LugaresSalvos.atual, revisa) { fones, usa, ligada, lugares, _ ->
            fones && usa && ligada && lugares.isNotEmpty() && app.podeAnotarOLugar
        }.distinctUntilChanged().collectLatest { if (it) vigia(app) }
    }

    private suspend fun vigia(app: Context) {
        val estou = OndeEstou()
        vigiando = true
        try {
            LugaresSalvos.atual.collectLatest { lugares ->
                estou.mudaram(lugares)
                _onde.value = estou.resposta
                fun chegou(p: Posicao) {
                    _onde.value = estou.chegou(p, lugares)
                }
                app.passosDoLugar().onStart { emit(app.leOLugar()) }.collectLatest { p ->
                    p?.let(::chegou)
                    repeat(INSISTE) {
                        if (!estou.duvida) return@collectLatest
                        delay(OndeEstou.FIRMEZA)
                        app.leOLugar()?.let(::chegou)
                    }
                }
            }
        } finally {
            vigiando = false
            _onde.value = Onde.NaoSei
        }
    }
}
