package br.meusbuds.nucleo

import org.junit.Assert.assertEquals
import org.junit.Test

class PerfilDoLugarTeste {
    private val casa = Onde.Em(1)
    private val trabalho = Onde.Em(2)
    private val praca = Onde.Em(3)
    private val salvos = listOf(LugarSalvo(1, "Casa", 0.0, 0.0), LugarSalvo(2, "Trabalho", 1.0, 0.0), LugarSalvo(3, "Praça", 2.0, 0.0))
    private val ligacoes = Ligacoes(mapOf(1L to "Calmo", 2L to "Foco"), "Rua")

    private var g = Guardado()
    private var ligadas = ligacoes

    private fun chega(onde: Onde): PeloLugar {
        val d = g.noLugar(onde, ligadas)
        g = g.copy(decidido = d.decidido)
        when (val faz = d.faz) {
            is PeloLugar.Usa -> g = g.copy(perfil = faz.perfil, quem = Quem.PorLugar)
            PeloLugar.Para -> g = g.copy(perfil = null, quem = Quem.PorLugar)
            PeloLugar.Nada -> Unit
        }
        return d.faz
    }

    private fun aMao(perfil: String?) {
        g = g.copy(perfil = perfil, quem = Quem.Mao)
    }

    private fun usa(perfil: String) = PeloLugar.Usa(perfil)

    @Test fun `nao sei nunca muda nada`() {
        assertEquals(PeloLugar.Nada, chega(Onde.NaoSei))
        assertEquals(Guardado(), g)
        chega(casa)
        val antes = g
        ligadas = Ligacoes()
        assertEquals(PeloLugar.Nada, chega(Onde.NaoSei))
        assertEquals(antes, g)
    }

    @Test fun `so decide quando o lugar muda`() {
        assertEquals(usa("Calmo"), chega(casa))
        aMao("Meu")
        assertEquals(PeloLugar.Nada, chega(casa))
        assertEquals("Meu", g.perfil)
    }

    @Test fun `reconectar no mesmo lugar nao desfaz o que a pessoa parou`() {
        chega(casa)
        aMao(null)
        chega(Onde.NaoSei)
        assertEquals(PeloLugar.Nada, chega(casa))
        assertEquals(null, g.perfil)
    }

    @Test fun `o ultimo lugar decidido sobrevive ao arquivo`() {
        chega(casa)
        aMao(null)
        g = Guardado.le(g.escrito())
        assertEquals(PeloLugar.Nada, chega(casa))
        chega(Onde.Fora)
        g = Guardado.le(g.escrito())
        assertEquals(Decidido(null, "Rua"), g.decidido)
        assertEquals(null, Guardado.le("""{"perfil":"Meu"}""").decidido)
    }

    @Test fun `lugar com perfil toma a vez ate do escolhido a mao`() {
        aMao("Meu")
        assertEquals(usa("Foco"), chega(trabalho))
        assertEquals(Quem.PorLugar, g.quem)
    }

    @Test fun `lugar sem perfil para o que entrou por lugar`() {
        chega(casa)
        assertEquals(PeloLugar.Para, chega(praca))
        assertEquals(null, g.perfil)
    }

    @Test fun `lugar sem perfil deixa o escolhido a mao`() {
        chega(casa)
        aMao("Meu")
        assertEquals(PeloLugar.Nada, chega(praca))
        assertEquals("Meu", g.perfil)
    }

    @Test fun `mudar a ligacao do lugar onde esta vale na hora`() {
        chega(praca)
        ligadas = ligacoes.liga("Calmo", setOf(praca))
        assertEquals(usa("Calmo"), chega(praca))
        ligadas = ligadas.liga("Foco", setOf(praca))
        assertEquals(usa("Foco"), chega(praca))
        ligadas = ligadas.semLugar(3)
        assertEquals(PeloLugar.Para, chega(praca))
    }

    @Test fun `mudar a ligacao de outro lugar nao mexe no daqui`() {
        chega(casa)
        aMao("Meu")
        ligadas = ligacoes.liga("Outro", setOf(trabalho, Onde.Fora))
        assertEquals(PeloLugar.Nada, chega(casa))
        assertEquals("Meu", g.perfil)
    }

    @Test fun `o perfil certo ja em uso nao entra de novo`() {
        aMao("Calmo")
        assertEquals(PeloLugar.Nada, chega(casa))
        assertEquals(Quem.Mao, g.quem)
        ligadas = Ligacoes(mapOf(1L to "Calmo", 2L to "Calmo"))
        assertEquals(PeloLugar.Nada, chega(trabalho))
    }

    @Test fun `escolha a mao vale ate mudar de lugar`() {
        chega(casa)
        aMao("Meu")
        repeat(3) { assertEquals(PeloLugar.Nada, chega(casa)) }
        assertEquals(usa("Rua"), chega(Onde.Fora))
    }

    @Test fun `a escolha feita enquanto o lugar era procurado fica`() {
        chega(casa)
        aMao("Meu")
        val d = g.noLugar(trabalho, ligadas, escolheuNaBusca = true)
        assertEquals(Decisao(Decidido(2, "Foco"), PeloLugar.Nada), d)
        g = g.copy(decidido = d.decidido)
        assertEquals(PeloLugar.Nada, chega(trabalho))
        assertEquals("Meu", g.perfil)
        assertEquals(usa("Calmo"), chega(casa))
    }

    @Test fun `casa rua trabalho e casa com uma escolha a mao no meio`() {
        assertEquals(usa("Calmo"), chega(casa))
        assertEquals(usa("Rua"), chega(Onde.Fora))
        aMao("Meu")
        assertEquals(PeloLugar.Nada, chega(Onde.NaoSei))
        assertEquals(PeloLugar.Nada, chega(Onde.Fora))
        assertEquals("Meu", g.perfil)
        assertEquals(usa("Foco"), chega(trabalho))
        assertEquals(usa("Calmo"), chega(casa))
    }

    @Test fun `ligar um lugar de outro perfil passa para este`() {
        val novas = ligacoes.liga("Calmo", setOf(trabalho, Onde.Fora))
        assertEquals(Ligacoes(mapOf(2L to "Calmo"), "Calmo"), novas)
        assertEquals(listOf(trabalho, Onde.Fora), novas.ondeEntra("Calmo", salvos))
        assertEquals(emptyList<Onde>(), novas.ondeEntra("Rua", salvos))
        assertEquals(Ligacoes(), novas.liga("Calmo", emptySet()))
    }

    @Test fun `renomear leva a ligacao e apagar desfaz`() {
        val todas = ligacoes.liga("Calmo", setOf(casa, praca))
        assertEquals(Ligacoes(mapOf(1L to "Paz", 3L to "Paz", 2L to "Foco"), "Rua"), todas.renomeia("Calmo", "Paz"))
        assertEquals(Ligacoes(mapOf(1L to "Foco", 3L to "Foco"), "Rua"), todas.renomeia("Calmo", "Foco"))
        assertEquals(ligacoes, ligacoes.renomeia("Calmo", "Calmo"))
        assertEquals("Passeio", ligacoes.renomeia("Rua", "Passeio").fora)
        assertEquals(Ligacoes(mapOf(2L to "Foco"), "Rua"), todas.semPerfil("Calmo"))
        assertEquals(Decidido(1, "Paz"), Decidido(1, "Calmo").renomeia("Calmo", "Paz"))
        assertEquals(Decidido(1, "Foco"), Decidido(1, "Foco").renomeia("Calmo", "Paz"))
    }

    @Test fun `so vale ligacao de perfil e lugar que existem`() {
        assertEquals(Ligacoes(mapOf(1L to "Calmo")), ligacoes.validas(listOf("Calmo"), salvos))
        assertEquals(Ligacoes(mapOf(2L to "Foco"), "Rua"), ligacoes.validas(listOf("Calmo", "Foco", "Rua"), salvos.drop(1)))
        assertEquals(Ligacoes(), ligacoes.validas(listOf("Calmo", "Foco", "Rua"), emptyList()))
        assertEquals(emptyList<Onde>(), ligacoes.ondeEntra("Rua", emptyList()))
    }
}
