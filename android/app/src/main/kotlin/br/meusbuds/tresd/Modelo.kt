package br.meusbuds.tresd

import android.content.Context
import java.nio.ByteBuffer
import java.nio.ByteOrder

internal object Modelo {
    private var lido: ByteBuffer? = null

    @Synchronized
    fun adianta(ctx: Context) {
        if (lido == null) lido = le(ctx)
    }

    @Synchronized
    fun pega(ctx: Context): ByteBuffer = (lido ?: le(ctx)).also { lido = null }

    private fun le(ctx: Context) = ctx.assets.open("buds4pro.glb").use {
        val b = it.readBytes()
        ByteBuffer.allocateDirect(b.size).order(ByteOrder.nativeOrder()).put(b).also { d -> d.rewind() }
    }
}
