package br.meusbuds.teste

import br.meusbuds.JanelaPrincipal
import br.meusbuds.fone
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

    @After fun sai() = instrumentos.runOnMainSync { fone.demonstra(false) }

    private fun acha(texto: String): UiObject2 {
        val o = celular.wait(Until.findObject(By.pkg(ctx.packageName).text(texto)), 5000)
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

    private fun espera(o_que: String, vale: () -> Boolean) {
        val fim = System.currentTimeMillis() + 3000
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
}
