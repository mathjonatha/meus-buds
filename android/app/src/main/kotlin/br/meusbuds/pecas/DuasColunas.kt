package br.meusbuds.pecas

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max

fun divide(alturas: List<Int>): Int {
    val total = alturas.sum()
    return (1..alturas.size).minByOrNull { abs(total - 2 * alturas.take(it).sum()) } ?: 0
}

private class Divisao(var itens: Int = -1, var corte: Int = 0)

@Composable
fun DuasColunas(modifier: Modifier = Modifier, vao: Dp = 48.dp, conteudo: @Composable () -> Unit) {
    val divisao = remember { Divisao() }
    Layout(conteudo, modifier) { itens, limites ->
        val entre = vao.roundToPx()
        val largura = (limites.maxWidth - entre) / 2
        val pecas = itens.map { it.measure(limites.copy(minWidth = largura, maxWidth = largura, minHeight = 0)) }
        if (divisao.itens != pecas.size) {
            divisao.itens = pecas.size
            divisao.corte = divide(pecas.map { it.height })
        }
        val colunas = listOf(pecas.take(divisao.corte), pecas.drop(divisao.corte))
        layout(limites.maxWidth, max(colunas[0].sumOf { it.height }, colunas[1].sumOf { it.height })) {
            colunas.forEachIndexed { n, coluna ->
                var y = 0
                coluna.forEach {
                    it.placeRelative(n * (largura + entre), y)
                    y += it.height
                }
            }
        }
    }
}
