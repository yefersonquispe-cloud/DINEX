package com.example.dinex.ui.temporada

import com.example.dinex.DinexDate

internal fun esBisiesto(anio: Int): Boolean = anio % 4 == 0 && (anio % 100 != 0 || anio % 400 == 0)

internal fun fechaReal(anio: Int, mes: Int, dia: Int): Boolean {
    if (anio !in 1900..9999 || mes !in 1..12) return false
    val maximo = when (mes) {
        2 -> if (esBisiesto(anio)) 29 else 28
        4, 6, 9, 11 -> 30
        else -> 31
    }
    return dia in 1..maximo
}

internal fun leerNacimiento(texto: String): DinexDate? {
    val partes = texto.split('-')
    if (partes.size != 3 || partes[0].length != 4 || partes[1].length != 2 || partes[2].length != 2) return null
    val anio = partes[0].toIntOrNull() ?: return null
    val mes = partes[1].toIntOrNull() ?: return null
    val dia = partes[2].toIntOrNull() ?: return null
    return if (fechaReal(anio, mes, dia)) DinexDate(anio, mes, dia) else null
}

internal fun fechaNacimiento(fecha: DinexDate): String =
    "${fecha.year.toString().padStart(4, '0')}-${fecha.month.toString().padStart(2, '0')}-${fecha.day.toString().padStart(2, '0')}"

internal fun diaCelebracion(nacimiento: DinexDate, anio: Int): Int =
    if (nacimiento.month == 2 && nacimiento.day == 29 && !esBisiesto(anio)) 28 else nacimiento.day

internal fun esCumpleanos(nacimiento: DinexDate?, hoy: DinexDate): Boolean =
    nacimiento != null && hoy.year > nacimiento.year && hoy.month == nacimiento.month && hoy.day == diaCelebracion(nacimiento, hoy.year)

internal fun edadEn(nacimiento: DinexDate, hoy: DinexDate): Int =
    hoy.year - nacimiento.year - if (hoy.month < nacimiento.month ||
        (hoy.month == nacimiento.month && hoy.day < diaCelebracion(nacimiento, hoy.year))) 1 else 0

internal fun nacimientoValido(nacimiento: DinexDate, hoy: DinexDate): Boolean =
    fechaReal(nacimiento.year, nacimiento.month, nacimiento.day) &&
        diasDesdeEpoch(nacimiento.year, nacimiento.month, nacimiento.day) < diasDesdeEpoch(hoy.year, hoy.month, hoy.day) &&
        edadEn(nacimiento, hoy) in 18..110

internal fun debePreguntarCumpleanos(nacimiento: String, ultimoAplazamiento: Int?, hoy: Int): Boolean =
    nacimiento.isBlank() && (ultimoAplazamiento == null || hoy - ultimoAplazamiento >= 30)

internal fun debeMostrarCumpleanos(nacimiento: String, ultimoMostrado: Int?, hoy: Int): Boolean =
    esCumpleanos(leerNacimiento(nacimiento), com.example.dinex.civilDateFromEpochDays(hoy)) && ultimoMostrado != hoy
