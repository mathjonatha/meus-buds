package br.meusbuds.visual

import android.content.Context
import android.text.format.DateFormat
import java.text.SimpleDateFormat
import java.util.Date

private fun escreve(campos: String, quando: Long) =
    SimpleDateFormat(DateFormat.getBestDateTimePattern(Idioma.local, campos), Idioma.local).format(Date(quando))

fun hora(ctx: Context, quando: Long) = escreve(if (DateFormat.is24HourFormat(ctx)) "Hm" else "hm", quando)

fun dia(quando: Long) = escreve("dMMMM", quando)
