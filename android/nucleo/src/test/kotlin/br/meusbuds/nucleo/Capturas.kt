package br.meusbuds.nucleo

const val STATUS = "FD410061040D1B64010021000000FF220000680168010300049900040410000000001102000000000000000000000000000000000101000000FF01010000010000011029DD"

fun bytes(s: String): ByteArray = s.filterNot { it.isWhitespace() }.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
fun ints(s: String) = bytes(s).map { it.toInt() and 0xFF }.toIntArray()
fun um(canal: Canal, s: String) = Leitor(canal).alimenta(bytes(s)).single()
fun estado() = Estado().recebe(um(Canal.Ajustes, STATUS)).first
