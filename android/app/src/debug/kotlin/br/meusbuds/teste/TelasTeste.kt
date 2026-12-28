package br.meusbuds.teste

import android.graphics.Point
import android.graphics.Rect
import android.media.AudioManager
import android.os.Build
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.StaleObjectException
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import br.meusbuds.JanelaPrincipal
import br.meusbuds.config.Config
import br.meusbuds.config.Destaque
import br.meusbuds.config.Tema
import br.meusbuds.fone
import br.meusbuds.fone.Demonstracao
import br.meusbuds.lugar.LugaresSalvos
import br.meusbuds.nucleo.CATALOGO_DE_SONS
import br.meusbuds.nucleo.Campos
import br.meusbuds.nucleo.ESTILOS
import br.meusbuds.nucleo.Economia
import br.meusbuds.nucleo.ItemDaEconomia
import br.meusbuds.nucleo.ETAPAS_DO_COMECO
import br.meusbuds.nucleo.NotificacaoFixa
import br.meusbuds.nucleo.Perfil
import br.meusbuds.nucleo.SomInteligente
import br.meusbuds.nucleo.SonsDeAmbiente
import br.meusbuds.permissao.PrimeiroUso
import br.meusbuds.poeEDevolve
import br.meusbuds.servico.Mudo
import br.meusbuds.servico.PausaDaMusica
import br.meusbuds.som.ServicoDoAmbiente
import br.meusbuds.som.SomDoArquivo
import br.meusbuds.telas.Aba
import br.meusbuds.telas.Edicao
import br.meusbuds.visual.APARELHO
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeFalse
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.time.LocalTime
import java.util.regex.Pattern

class TelasTeste {
    private val instrumentos = InstrumentationRegistry.getInstrumentation()
    private val celular = UiDevice.getInstance(instrumentos)
    private val ctx = instrumentos.targetContext
    private val fone get() = ctx.fone

    @Before fun abre() {
        instrumentos.runOnMainSync {
            PrimeiroUso.dispensa(ctx)
            fone.demonstra(true)
        }
        celular.executeShellCommand("cmd statusbar collapse")
        celular.executeShellCommand("am start -W -f 0x10008000 -n ${ctx.packageName}/${JanelaPrincipal::class.java.name}")
        acha("Ajustes")
    }

    private val antes = fone.preferencias.config.value
    private val audio = ctx.getSystemService(AudioManager::class.java)

    @After fun sai() {
        audio.mode = AudioManager.MODE_NORMAL
        runBlocking { fone.preferencias.muda { antes }.join() }
        instrumentos.runOnMainSync {
            Edicao.fecha()
            fone.demonstra(false)
        }
    }

    private fun prefere(como: Config.() -> Config) = runBlocking { fone.preferencias.muda(como).join() }
    private val modo get() = fone.estado.value.ajustes.modo

    private fun acha(texto: String): UiObject2 {
        val procura = Until.findObject(By.pkg(ctx.packageName).text(texto))
        val o = celular.wait(procura, 6000) ?: releATela().let { celular.wait(procura, 6000) }
        assertNotNull("não apareceu: $texto", o)
        return o
    }

    private fun releATela() {
        if (Build.VERSION.SDK_INT >= 34) instrumentos.uiAutomation.clearCache()
    }

    private fun toca(texto: String) {
        repeat(5) {
            if (seExiste { acha(texto).click() } != null) return
            Thread.sleep(150)
        }
        acha(texto).click()
    }

    private fun procura(texto: String) {
        val campo = celular.wait(Until.findObject(By.pkg(ctx.packageName).clazz("android.widget.EditText")), 5000)
        assertNotNull("sem campo de busca", campo)
        campo.text = texto
    }

    private fun sobeALista(ate: String) = repeat(25) {
        if (celular.wait(Until.hasObject(By.pkg(ctx.packageName).text(ate)), 400)) return
        val meio = celular.displayWidth / 2
        celular.swipe(meio, (celular.displayHeight * .4).toInt(), meio, (celular.displayHeight * .8).toInt(), 60)
    }

    private fun vai(aba: String, pagina: String) {
        toca(aba)
        desceAte(pagina).click()
        assertNotNull("não abriu: $pagina", celular.wait(Until.findObject(By.pkg(ctx.packageName).desc("Voltar")), 5000))
    }

    private fun desceAte(texto: String): UiObject2 {
        var antes = naTela()
        repeat(30) {
            parado(texto)?.let { o -> if (seExiste { o.visibleBounds.bottom < celular.displayHeight * .88 } == true) return o }
            val (de, ate) = listOf(.72, .38).map { Point(celular.displayWidth / 2, (celular.displayHeight * it).toInt()) }
            celular.swipe(arrayOf(de, ate, ate), 25)
            celular.waitForIdle(400)
            val agora = naTela()
            if (agora != null && agora == antes) return parado(texto) ?: acha(texto)
            antes = agora
        }
        return parado(texto) ?: acha(texto)
    }

    private fun <T> seExiste(le: () -> T): T? = try { le() } catch (_: StaleObjectException) { null }

    private fun naTela() = seExiste { celular.findObjects(By.pkg(ctx.packageName).text(Pattern.compile(".+"))).map { it.text to it.visibleBounds } }

    private fun parado(texto: String): UiObject2? {
        fun le() = celular.findObject(By.pkg(ctx.packageName).text(texto))
        fun lugar(o: UiObject2?) = if (o == null) Rect() else seExiste { o.visibleBounds }
        var antes = lugar(le())
        repeat(15) {
            Thread.sleep(200)
            val o = le()
            val agora = lugar(o)
            if (agora != null && agora == antes) return o
            antes = agora
        }
        return le()
    }

    private fun espera(o_que: String, prazo: Long = 3000, vale: () -> Boolean) {
        val fim = System.currentTimeMillis() + prazo
        while (!vale() && System.currentTimeMillis() < fim) Thread.sleep(50)
        assertTrue(o_que, vale())
    }

    @Test fun todasAsAbasAbrem() {
        listOf("Som" to "Troca entre aparelhos", "Ajustes" to "Toques na haste", "Início" to "Esquerdo")
            .forEach { (aba, conteudo) -> toca(aba); acha(conteudo) }
    }

    @Test fun todasAsPaginasAbremEVoltam() {
        Aba.entries.filter { it != Aba.Inicio }.forEach { a ->
            a.paginas.forEach { p ->
                vai(a.nome, p.nome)
                celular.pressBack()
                assertTrue("não voltou de ${p.nome}", celular.wait(Until.gone(By.pkg(ctx.packageName).desc("Voltar")), 5000))
            }
        }
    }

    @Test fun inicioMostraOndeTocaETrazDeVolta() {
        fone.encena(Demonstracao.Cena.OutroAparelho)
        desceAte("Trazer áudio para cá").click()
        espera("o som não voltou", 5000) { fone.estado.value.multiponto?.aqui == true }
        desceAte("Troca entre aparelhos").click()
        acha("Troca automática")
        celular.pressBack()
        acha("Esquerdo")
    }

    @Test fun perfilTrocaPeloInicio() {
        prefere { copy(daquiLigado = false, reuniao = false, perfis = listOf(Perfil(nome = "Casa", modo = 2))) }
        fone.ajusta(Campos.modo, 1)
        espera("começa em ANC") { modo == 1 }
        desceAte("Nenhum").click()
        toca("Casa")
        espera("o perfil não entrou", 6000) { modo == 2 }
        toca("Casa")
        toca("Nenhum")
        espera("não voltou ao que era", 6000) { modo == 1 }
    }

    @Test fun somDeAmbienteTocaPeloInicioEPara() {
        prefere { copy(sons = SonsDeAmbiente(volume = 0)) }
        desceAte("Escolher sons").click()
        toca("Ruídos"); toca("Ruído rosa")
        espera("não começou") { ServicoDoAmbiente.situacao.value.ligado }
        toca("Chuva"); toca("Chuva leve")
        espera("não juntou") { fone.preferencias.config.value.sons.escolhidos == listOf("rosa", "chuva_leve") }
        Thread.sleep(2000)
        assertTrue("parou sozinho", ServicoDoAmbiente.situacao.value.ligado)
        ServicoDoAmbiente.desliga(ctx)
        espera("não parou") { !ServicoDoAmbiente.situacao.value.ligado }
    }

    @Test fun todosOsSonsAbremNoAparelho() {
        CATALOGO_DE_SONS.values.filter { it.bytes != null }.forEach { s ->
            val som = SomDoArquivo(ctx.assets.openFd("${s.id}.m4a"))
            repeat(2) {
                assertTrue(s.id, generateSequence { som.pedaco() }.take(40).any { p -> p.any { it.toInt() != 0 } })
                som.recomeca()
            }
            som.fecha()
        }
    }

    @Test fun somInteligenteEntraEDevolve() {
        val hora = LocalTime.now().hour
        prefere { copy(inteligente = SomInteligente(pelaHora = true, noiteDe = hora, noiteAte = (hora + 2) % 24)) }
        fone.ajusta(Campos.eq, 1)
        espera("a curva não entrou", 8000) { ctx.poeEDevolve.pilha.value.naCurva }
        prefere { copy(inteligente = SomInteligente()) }
        espera("não voltou ao que era", 8000) { fone.estado.value.ajustes.eq == 1 && !ctx.poeEDevolve.pilha.value.naCurva }
    }

    @Test fun imitarOutroFoneTemVolta() {
        prefere { copy(inteligente = SomInteligente()) }
        fone.ajusta(Campos.eq, 1)
        vai("Som", "Som inteligente")
        desceAte("Meu fone, sem imitar").click()
        procura("xm5")
        toca("Sony WF-1000XM5")
        espera("a curva não entrou") { fone.estado.value.ajustes.eqBandas == ESTILOS.first { it.id == "sony-xm5" }.curva }
        assertTrue("a lista não fechou", celular.wait(Until.gone(By.pkg(ctx.packageName).clazz("android.widget.EditText")), 5000))
        toca("Sony WF-1000XM5")
        sobeALista("Meu fone, sem imitar")
        toca("Meu fone, sem imitar")
        espera("não voltou ao que era") { fone.estado.value.ajustes.eq == 1 }
    }

    @Test fun modoMudaComONivelDele() {
        toca("Ambiente"); acha("Volume do ambiente")
        assertEquals(2, fone.estado.value.ajustes.modo)
        toca("Adaptativo"); acha("Resposta adaptativa")
        toca("ANC"); acha("Intensidade do ANC"); acha("5 de 5")
    }

    @Test fun chaveMudaOAjuste() {
        vai("Ajustes", "Toques na haste")
        val antes = fone.estado.value.ajustes.toqueUm
        desceAte("Apertar uma vez").click()
        espera("o ajuste não mudou") { fone.estado.value.ajustes.toqueUm != antes }
    }

    @Test fun demonstraCadaToque() {
        vai("Ajustes", "Toques na haste")
        toca("2×"); acha("Aperte as laterais duas vezes")
        toca("Deslizar"); acha("Deslize o dedo pela lateral")
    }

    @Test fun cenasMudamOInicio() {
        toca("Um no estojo"); acha("Carregando")
        desceAte("Este $APARELHO")
    }

    @Test fun sairDaDemonstracaoNaoGuardaABateriaDeMentira() {
        val arquivo = File(ctx.filesDir, "ultima_leitura.json")
        fun lida() = arquivo.takeIf { it.exists() }?.readText()
        val era = lida()
        repeat(25) {
            runBlocking {
                fone.demonstra(false).join()
                delay(40)
                fone.demonstra(true).join()
                delay(40)
            }
        }
        assertEquals(era, lida())
    }

    @Test fun perfilDeReuniaoEntraNaChamadaEVolta() {
        prefere { copy(daquiLigado = false, reuniao = true, reuniaoModo = 2) }
        fone.ajusta(Campos.modo, 1)
        espera("começa em ANC") { modo == 1 }
        audio.mode = AudioManager.MODE_IN_COMMUNICATION
        espera("não entrou no modo da chamada", 6000) { modo == 2 }
        audio.mode = AudioManager.MODE_NORMAL
        espera("não voltou ao que era", 8000) { modo == 1 }
    }

    @Test fun ajustesDaquiEntramQuandoOSomVolta() {
        prefere { copy(daquiLigado = true, daquiModo = 3, daquiEq = 4) }
        espera("escolher já vale na hora") { modo == 3 && fone.estado.value.ajustes.eq == 4 }
        fone.encena(Demonstracao.Cena.OutroAparelho)
        fone.ajusta(Campos.modo, 1)
        espera("o outro aparelho trocou o modo") { modo == 1 }
        Thread.sleep(2500)
        assertEquals("com o som no outro, nada muda", 1, modo)
        fone.trazAudio()
        espera("não usou os ajustes daqui", 5000) { modo == 3 }
    }

    @Test fun perfilDeConfiguracoesEntraEDevolve() {
        prefere { copy(daquiLigado = false, reuniao = false, perfis = emptyList()) }
        vai("Som", "Perfis e lugares")
        desceAte("Criar do jeito que está agora").click()
        toca("Casa")
        desceAte("Salvar").click()
        espera("não guardou o perfil") { fone.preferencias.config.value.perfis.singleOrNull()?.let { it.nome == "Casa" && it.modo == 1 } == true }
        fone.ajusta(Campos.modo, 2)
        espera("não mudou à mão") { modo == 2 }
        desceAte("Usar agora").click()
        espera("o perfil não entrou", 6000) { modo == 1 }
        toca("Parar de usar")
        espera("não voltou ao que era", 6000) { modo == 2 }
    }

    @Test fun microfoneSilenciaEVolta() {
        assertTrue(Mudo.alterna(ctx))
        assertTrue(audio.isMicrophoneMute)
        assertTrue(Mudo.alterna(ctx))
        assertTrue(!audio.isMicrophoneMute)
        Mudo.alterna(ctx)
        Mudo.solta(ctx)
        assertTrue("o app não deixa ninguém mudo ao sair", !audio.isMicrophoneMute)
    }

    @Test fun trocaManualDeixaSoOBotao() {
        prefere { copy(trocaAutomatica = true, chamarAoTocar = true) }
        vai("Som", "Troca entre aparelhos")
        desceAte("Chamar os fones mesmo desconectados")
        prefere { copy(trocaAutomatica = false) }
        assertTrue(celular.wait(Until.gone(By.text("Chamar os fones mesmo desconectados")), 3000))
        fone.encena(Demonstracao.Cena.OutroAparelho)
        acha("Trazer áudio para cá")
        toca("Início")
        desceAte("Conectados nos dois. Toque em “Trazer áudio para cá” para ouvir aqui")
    }

    @Test fun pausaPorTempoLigaEDesliga() {
        vai("Som", "Bateria e pausa")
        desceAte("Desligado").click()
        toca("30 min")
        espera("a contagem não ligou") { PausaDaMusica.minutos.value == 30 && PausaDaMusica.fim.value != null }
        toca("30 min")
        toca("Desligado")
        espera("a contagem não parou") { PausaDaMusica.fim.value == null }
    }

    @Test fun economiaDesligaOQueGastaEDevolve() {
        fone.ajusta(Campos.modo, 1)
        prefere { copy(economia = Economia(ligada = true, nivel = 20)) }
        fone.encena(Demonstracao.Cena.PoucaCarga)
        espera("a economia não entrou", 20_000) { modo == 0 && !fone.estado.value.ajustes.conversa }
        toca("Início")
        desceAte("Desligar por agora").click()
        espera("não voltou ao que era", 8000) { modo == 1 && fone.estado.value.ajustes.conversa }
        fone.encena(Demonstracao.Cena.NoOuvido)
        vai("Som", "Bateria e pausa")
        desceAte("Detectar sirenes").click()
        espera("não guardou o item") { ItemDaEconomia.Sirene in fone.preferencias.config.value.economia.itens }
    }

    @Test fun avisoDeModoLigaEDesliga() {
        prefere { copy(avisoDeModo = true) }
        vai("Ajustes", "Avisos e widgets")
        desceAte("Aviso ao trocar o modo de ruído").click()
        espera("a chave não desligou") { !fone.preferencias.config.value.avisoDeModo }
    }

    @Test fun avisoDoMicrofoneLigaEDesliga() {
        prefere { copy(avisoDoMicrofone = true) }
        vai("Ajustes", "Avisos e widgets")
        desceAte("Aviso ao silenciar o microfone").click()
        espera("a chave não desligou") { !fone.preferencias.config.value.avisoDoMicrofone }
    }

    @Test fun guardarOLugarComecaDesligado() {
        assumeFalse(antes.guardarLugar)
        vai("Som", "Perfis e lugares")
        desceAte("Guardar o último lugar")
        assertTrue(celular.findObjects(By.text("Permitir a localização")).isEmpty())
    }

    @Test fun lugaresSalvosTemANotaEOBotao() {
        vai("Som", "Perfis e lugares")
        desceAte("Um perfil pode entrar sozinho em cada lugar. Tudo fica só neste $APARELHO")
        desceAte("Salvar este lugar")
    }

    @Test fun perfilSemLugarSalvoExplicaComoEntrarSozinho() {
        runBlocking { LugaresSalvos.confere(ctx).join() }
        assumeTrue(LugaresSalvos.atual.value.isEmpty())
        vai("Som", "Perfis e lugares")
        desceAte("Novo perfil").click()
        desceAte("Usar sozinho em")
        desceAte("Salve um lugar em Som, em Perfis e lugares, para o perfil entrar sozinho")
    }

    @Test fun lembreteDePosturaMostraONivel() {
        prefere { copy(postura = false) }
        vai("Ajustes", "Avisos e widgets")
        desceAte("Lembrete de postura").click()
        espera("a chave não ligou") { fone.preferencias.config.value.postura }
        desceAte("Inclinação para avisar")
    }

    @Test fun temaECorSaoEscolhidosEmLista() {
        prefere { copy(tema = Tema.Escuro, destaque = Destaque.Gelo) }
        vai("Ajustes", "Aplicativo")
        toca("Escuro")
        toca("Claro")
        espera("o tema não mudou") { fone.preferencias.config.value.tema == Tema.Claro }
        toca("Gelo")
        toca("Rosa")
        espera("a cor não mudou") { fone.preferencias.config.value.destaque == Destaque.Rosa }
    }

    @Test fun ajustesMostraOsWidgets() {
        vai("Ajustes", "Avisos e widgets")
        desceAte("Widgets").click()
        acha("Completo")
        listOf("Completo", "Bateria", "Modo de ruído", "Perfis", "Música e som", "Botão").forEach { desceAte(it) }
    }

    @Test fun ajustesTemExportarEImportar() {
        vai("Ajustes", "Aplicativo")
        desceAte("Exportar preferências")
        desceAte("Importar preferências")
    }

    @Test fun ajustesMostraASaudeDaBateria() {
        vai("Ajustes", "Sobre")
        desceAte("Saúde da bateria")
        desceAte("O direito gasta mais rápido que o esquerdo")
    }

    @Test fun notificacaoFixaTemAsTresOpcoesEADiscretaVaiEVolta() {
        prefere { copy(notificacaoFixa = NotificacaoFixa.Completa) }
        vai("Ajustes", "Avisos e widgets")
        desceAte("Bateria, modos e “Trazer para cá” na notificação")
        toca("Completa")
        acha("Nenhuma")
        toca("Discreta")
        espera("não ficou discreta") { fone.preferencias.config.value.notificacaoFixa == NotificacaoFixa.Discreta }
        acha("Só uma linha, sem som")
        toca("Discreta")
        toca("Completa")
        espera("não voltou à completa") { fone.preferencias.config.value.notificacaoFixa == NotificacaoFixa.Completa }
    }

    @Test fun apresentacaoAbreDeNovoPorAjustesEVoltaAoFim() {
        vai("Ajustes", "Sobre")
        desceAte("Ver a apresentação de novo").click()
        toca("Começar")
        repeat(ETAPAS_DO_COMECO.size) {
            val o = celular.wait(Until.findObject(By.pkg(ctx.packageName).text(Pattern.compile("Agora não|Continuar|Tudo pronto"))), 5000)
            assertNotNull("o passo não apareceu", o)
            if (o.text != "Tudo pronto") o.click()
            celular.waitForIdle(600)
        }
        acha("Tudo pronto")
        toca("Começar")
        desceAte("Ver a apresentação de novo")
    }

    @Test fun curvaPorLinkAbreEGuarda() {
        prefere { copy(curvas = emptyList()) }
        celular.executeShellCommand("am start -a android.intent.action.VIEW -d meusbuds:curva=ahkmoomku&nome=Festa ${ctx.packageName}")
        acha("Adicionar curva")
        toca("Salvar")
        espera("não guardou") { fone.preferencias.config.value.curvas.singleOrNull()?.let { it.nome == "Festa" && it.bandas.first() == -10 } == true }
    }
}
