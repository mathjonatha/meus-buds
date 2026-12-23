package br.meusbuds.teste

import android.media.AudioManager
import br.meusbuds.JanelaPrincipal
import br.meusbuds.config.Config
import br.meusbuds.fone
import br.meusbuds.fone.Demonstracao
import br.meusbuds.nucleo.Campos
import br.meusbuds.servico.Mudo
import kotlinx.coroutines.runBlocking
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class TelasTeste {
    private val instrumentos = InstrumentationRegistry.getInstrumentation()
    private val celular = UiDevice.getInstance(instrumentos)
    private val ctx = instrumentos.targetContext
    private val fone get() = ctx.fone

    @Before fun abre() {
        instrumentos.runOnMainSync { fone.demonstra(true) }
        celular.executeShellCommand("cmd statusbar collapse")
        celular.executeShellCommand("am start -W -f 0x10008000 -n ${ctx.packageName}/${JanelaPrincipal::class.java.name}")
        acha("Aparelhos")
    }

    private val antes = fone.preferencias.config.value
    private val audio = ctx.getSystemService(AudioManager::class.java)

    @After fun sai() {
        audio.mode = AudioManager.MODE_NORMAL
        runBlocking { fone.preferencias.muda { antes }.join() }
        instrumentos.runOnMainSync { fone.demonstra(false) }
    }

    private fun prefere(como: Config.() -> Config) = runBlocking { fone.preferencias.muda(como).join() }
    private val modo get() = fone.estado.value.ajustes.modo

    private fun acha(texto: String): UiObject2 {
        val o = celular.wait(Until.findObject(By.pkg(ctx.packageName).text(texto)), 12_000)
        assertNotNull("não apareceu: $texto", o)
        return o
    }

    private fun toca(texto: String) = acha(texto).click()

    private fun desceAte(texto: String): UiObject2 {
        repeat(8) {
            celular.findObject(By.pkg(ctx.packageName).text(texto))?.let { o -> if (o.visibleBounds.bottom < celular.displayHeight * .88) return o }
            celular.swipe(celular.displayWidth / 2, (celular.displayHeight * .72).toInt(), celular.displayWidth / 2, (celular.displayHeight * .38).toInt(), 18)
            celular.waitForIdle(400)
        }
        return acha(texto)
    }

    private fun espera(o_que: String, prazo: Long = 3000, vale: () -> Boolean) {
        val fim = System.currentTimeMillis() + prazo
        while (!vale() && System.currentTimeMillis() < fim) Thread.sleep(50)
        assertTrue(o_que, vale())
    }

    @Test fun todasAsAbasAbrem() {
        listOf("Som" to "Equalizador", "Toques" to "Demonstrar todos", "Aparelhos" to "Áudio entre aparelhos", "Ajustes" to "Aparência", "Início" to "Esquerdo")
            .forEach { (aba, conteudo) -> toca(aba); acha(conteudo) }
    }

    @Test fun modoMudaComONivelDele() {
        toca("Ambiente"); acha("Volume do ambiente")
        assertEquals(2, fone.estado.value.ajustes.modo)
        toca("Adaptativo"); acha("Resposta adaptativa")
        toca("ANC"); acha("Intensidade do ANC"); acha("5 de 5")
    }

    @Test fun chaveMudaOAjuste() {
        toca("Toques")
        val antes = fone.estado.value.ajustes.toqueUm
        desceAte("Apertar uma vez").click()
        espera("o ajuste não mudou") { fone.estado.value.ajustes.toqueUm != antes }
    }

    @Test fun demonstraCadaToque() {
        toca("Toques")
        toca("2×"); acha("Aperte as laterais duas vezes")
        toca("Deslizar"); acha("Deslize o dedo pela lateral")
    }

    @Test fun cenasMudamOInicio() {
        toca("Um no estojo"); acha("Carregando")
        toca("Aparelhos"); acha("Este celular")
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
        toca("Aparelhos")
        desceAte("Chamar os fones mesmo desconectados")
        prefere { copy(trocaAutomatica = false) }
        assertTrue(celular.wait(Until.gone(By.text("Chamar os fones mesmo desconectados")), 3000))
        fone.encena(Demonstracao.Cena.OutroAparelho)
        acha("Trazer áudio para cá")
        toca("Início")
        acha("Conectados nos dois. Toque em “Trazer para cá” para ouvir aqui")
    }

    @Test fun curvaPorLinkAbreEGuarda() {
        prefere { copy(curvas = emptyList()) }
        celular.executeShellCommand("am start -a android.intent.action.VIEW -d meusbuds:curva=ahkmoomku&nome=Festa ${ctx.packageName}")
        acha("Adicionar curva")
        toca("Salvar")
        espera("não guardou") { fone.preferencias.config.value.curvas.singleOrNull()?.let { it.nome == "Festa" && it.bandas.first() == -10 } == true }
    }
}
