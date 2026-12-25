package br.meusbuds.nucleo

enum class JaAvisado { Conexao, Bateria, Estojo }

class JaAvisados(guardados: Set<String> = emptySet(), private val guarda: (Set<String>) -> Unit = {}) {
    private val feitos = JaAvisado.entries.filterTo(mutableSetOf()) { it.name in guardados }

    @Synchronized
    fun primeiraVez(a: JaAvisado) = feitos.add(a).also { if (it) grava() }

    @Synchronized
    fun libera(vararg quais: JaAvisado) {
        if (feitos.removeAll(quais.toSet())) grava()
    }

    fun outraConexao() = libera(JaAvisado.Conexao, JaAvisado.Bateria)

    private fun grava() = guarda(feitos.mapTo(mutableSetOf()) { it.name })
}
