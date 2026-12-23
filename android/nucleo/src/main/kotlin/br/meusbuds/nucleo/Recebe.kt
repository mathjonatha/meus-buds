package br.meusbuds.nucleo

fun Estado.recebe(q: Quadro): Pair<Estado, Novidade> {
    val p = q.dados
    val nada = this to Novidade.Nada
    if (q.fragmento) return nada
    return when (q.id) {
        0x60 -> if (p.size < 7) nada else {
            lados(p[1], p[2], p[5], p[6], p.getOrNull(7)) to Novidade.Mudou
        }
        0x61 -> if (p.size < 54) nada else statusCompleto(p) to Novidade.StatusCompleto
        0x42 -> if (p.isEmpty()) nada else confirmado(p[0], p.resto()) to Novidade.Confirmado(p[0])
        0x96 -> if (p.isEmpty()) nada else confirmado(0x96, p) to Novidade.Confirmado(0x96)
        0x9C -> if (p.isEmpty()) nada else confirmado(0x97, p) to Novidade.Confirmado(0x97)
        0x77 -> if (p.isEmpty() || p[0] > 3) nada else {
            copy(ajustes = ajustes.copy(modo = p[0])) to Novidade.ModoMudou
        }
        0x69 -> bandas(p)?.let { copy(ajustes = ajustes.copy(eqBandas = it)) to Novidade.BandasEq } ?: nada
        0x76 -> if (p.size < 5) nada else {
            val m = Multiponto(p[2] == 1, p[3] == 0, p[4] and 0b0101 != 0, p[4] and 0b1_0010 != 0)
            copy(multiponto = m, outro = Aparelho.de(p.getOrNull(5)).takeIf { !m.aqui } ?: outro) to Novidade.Mudou
        }
        0xA3 -> if (p.size < 2) nada else copy(mudoE = p[0] == 1, mudoD = p[1] == 1) to Novidade.Mudou
        0xA1 -> this to Novidade.BuscaParou
        0x9E -> if (p.size < 2) nada else this to Novidade.Encaixe(p[0], p[1])
        0xAB -> if (p.size < 4) nada else {
            this to Novidade.Autoteste((p[0] or (p[1] shl 8) or (p[2] shl 16) or (p[3] shl 24)) and 0x1FF_FFFF)
        }
        0x93 -> when (p.firstOrNull()) {
            5, 1 -> this to Novidade.AcaoDoApp(true)
            6, 0 -> this to Novidade.AcaoDoApp(false)
            else -> nada
        }
        0x9A -> if (p.isEmpty()) nada else this to Novidade.Bixby
        0xCA -> this to Novidade.Superaquecimento
        0xC2 -> cabeca(p)?.let { this to Novidade.Cabeca(it) } ?: nada
        else -> info.com(q.id, p)?.let { copy(info = it) to Novidade.Mudou } ?: nada
    }
}

private fun IntArray.resto() = if (isEmpty()) this else copyOfRange(1, size)

private fun carga(b: Int) = b.takeIf { it in 1..100 }

private fun Estado.lados(e: Int, d: Int, lugares: Int, estojo: Int, carrega: Int?): Estado {
    val (le, ld) = Lugar.de(lugares shr 4) to Lugar.de(lugares and 15)
    val c = carrega ?: 0
    val nivel = if (le.noEstojo || ld.noEstojo) carga(estojo) ?: this.estojo.bateria else this.estojo.bateria
    return copy(
        esquerdo = Lado(carga(e), le, c and 0x10 != 0),
        direito = Lado(carga(d), ld, c and 0x04 != 0),
        estojo = Lado(nivel, carregando = c and 0x01 != 0),
    )
}

private fun Estado.statusCompleto(p: IntArray): Estado {
    fun liga(i: Int) = p.getOrNull(i) == 1
    fun bit(b: Int) = p[10] and b != 0
    return lados(p[2], p[3], p[6], p[7], p[43]).copy(
        cor = p[14] or (p[15] shl 8),
        sincronizado = true,
        ajustes = Ajustes(
            modo = p[12].coerceAtMost(3),
            nivelAnc = p[24].coerceAtMost(4),
            volumeAmbiente = p[23].coerceAtMost(4),
            nivelAdaptativo = p.getOrNull(61),
            sonsAltos = p.size >= 62 && liga(60),
            conversa = liga(26),
            conversaTempo = p[27].coerceAtMost(2),
            sirene = liga(52),
            umFone = liga(28),
            volumeAdaptativo = liga(50),
            pausaAuto = liga(46),
            ambLigado = liga(29),
            ambE = p[30] shr 4,
            ambD = p[30] and 15,
            ambFeixe = p[36],
            ambVoz = liga(40),
            ambReducao = p[37],
            ambExtra = liga(45),
            eq = p[9],
            eqBandas = ajustes.eqBandas,
            eqAdaptativo = liga(49),
            balanco = p[25].coerceAtMost(32),
            toqueSegurar = bit(1),
            toqueTres = bit(2),
            toqueDois = bit(4),
            toqueUm = bit(8),
            toqueDoisChamada = bit(16),
            toqueSegurarChamada = bit(32),
            toqueDeslizar = bit(64),
            acaoE = p[11] shr 4,
            acaoD = p[11] and 15,
            cicloE = p[21] shr 4,
            cicloD = p[21] and 15,
            conexaoContinua = p[19] == 0,
            propriaVoz = liga(33),
            caminhoChamada = p[34] == 0,
            chamadaNitida = liga(44),
            baixaLatencia = liga(8),
            falarSemParar = liga(22),
            comandosVoz = liga(47),
            bixby = liga(13),
            bixbyIdioma = p[18],
            espacial = liga(35),
            rastreio = liga(42),
        ),
    )
}

private fun Estado.confirmado(id: Int, v: IntArray): Estado {
    val b = v.firstOrNull() ?: return this
    val sim = b == 1
    val a = ajustes
    if (id == 0xA2 && v.size >= 2) return copy(mudoE = sim, mudoD = v[1] == 1)
    val novo = when (id) {
        0x78 -> if (b <= 3) a.copy(modo = b) else a
        0x83 -> if (b <= 4) a.copy(nivelAnc = b) else a
        0x84 -> if (b <= 4) a.copy(volumeAmbiente = b) else a
        0x49 -> if (v.size >= 2) a.copy(nivelAdaptativo = b, sonsAltos = v[1] == 1) else a
        0x7A -> a.copy(conversa = sim)
        0x7B -> a.copy(conversaTempo = b.coerceAtMost(2))
        0xDE -> a.copy(sirene = sim)
        0x6F -> a.copy(umFone = sim)
        0xD9 -> a.copy(volumeAdaptativo = sim)
        0xDA -> a.copy(eqAdaptativo = sim)
        0x6C -> a.copy(pausaAuto = sim)
        0x82 -> if (v.size >= 6) {
            a.copy(ambLigado = sim, ambE = v[1], ambD = v[2], ambFeixe = v[3], ambVoz = v[4] == 1, ambReducao = v[5])
        } else a
        0x96 -> a.copy(ambExtra = sim)
        0x86 -> a.copy(eq = b)
        0x8B -> a.copy(propriaVoz = sim)
        0x6E -> a.copy(caminhoChamada = b == 0)
        0xAF -> a.copy(conexaoContinua = b == 0)
        0x48 -> a.copy(chamadaNitida = sim)
        0x85 -> a.copy(baixaLatencia = sim)
        0x7D -> a.copy(falarSemParar = sim)
        0x8F -> a.copy(balanco = b.coerceAtMost(32))
        0x90 -> if (v.size >= 8) {
            a.copy(
                toqueUm = v[1] == 1, toqueDois = v[2] == 1, toqueTres = v[3] == 1, toqueSegurar = v[4] == 1,
                toqueDoisChamada = v[5] == 1, toqueSegurarChamada = v[6] == 1, toqueDeslizar = v[7] == 1,
            )
        } else a
        0x7C -> if (v.size >= 2) a.copy(espacial = sim, rastreio = v[1] == 1) else a
        0x64 -> if (v.size >= 2 && sim) a.copy(comandosVoz = v[1] == 1) else a
        0x97 -> a.copy(bixby = sim)
        0x79 -> if (v.size >= 2) a.copy(cicloE = b, cicloD = v[1]) else a
        0x92 -> if (v.size >= 2) a.copy(acaoE = b, acaoD = v[1]) else a
        else -> a
    }
    return copy(ajustes = novo)
}

private fun bandas(p: IntArray): List<Int>? {
    if (p.size < 2 || p[0] < 1 || p[1] != 9) return null
    val ini = 2 + (p[0] - 1) * 9
    if (p.size < ini + 9) return null
    return (ini until ini + 9).map { p[it].toByte().toInt() }.takeIf { l -> l.all { it in -10..10 } }
}
