package com.example.dinex.ui.temporada

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.dinex.civilDateFromEpochDays

enum class Temporada { NAVIDAD, SAN_VALENTIN, HALLOWEEN, FIESTAS_PATRIAS, VERANO, CUMPLEANOS }

private data class Evento(val temporada: Temporada, val mes: Int, val dia: Int)

private val eventos = listOf(
    Evento(Temporada.NAVIDAD, 12, 25),
    Evento(Temporada.SAN_VALENTIN, 2, 14),
    Evento(Temporada.HALLOWEEN, 10, 31),
    Evento(Temporada.FIESTAS_PATRIAS, 7, 28),
)

// Inversa de civilDateFromEpochDays; usa días enteros para cruzar años y bisiestos.
internal fun diasDesdeEpoch(anio: Int, mes: Int, dia: Int): Long {
    val y = anio.toLong() - if (mes <= 2) 1L else 0L
    val era = if (y >= 0L) y / 400L else (y - 399L) / 400L
    val yoe = y - era * 400L
    val mp = mes + if (mes > 2) -3 else 9
    val doy = (153L * mp + 2L) / 5L + dia - 1L
    val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
    return era * 146097L + doe - 719468L
}

fun temporadaPara(anio: Int, mes: Int, dia: Int): Temporada? {
    val hoy = diasDesdeEpoch(anio, mes, dia)
    return eventos.firstOrNull { evento ->
        (anio - 1..anio + 1).any { anioEvento ->
            val diferencia = hoy - diasDesdeEpoch(anioEvento, evento.mes, evento.dia)
            // Cada evento dura dos semanas: 7 días antes y 7 días después.
            diferencia in -7L..7L
        }
    }?.temporada ?: if (esVerano(mes, dia)) Temporada.VERANO else null
}

fun temporadaPara(anio: Int, mes: Int, dia: Int, nacimiento: String): Temporada? =
    if (esCumpleanos(leerNacimiento(nacimiento), com.example.dinex.DinexDate(anio, mes, dia))) Temporada.CUMPLEANOS
    else temporadaPara(anio, mes, dia)

// El verano es una estación (2 de enero al 15 de marzo); los eventos le ganan.
internal fun esVerano(mes: Int, dia: Int): Boolean =
    (mes == 1 && dia >= 2) || mes == 2 || (mes == 3 && dia <= 15)

internal fun diasHastaProximoEvento(temporada: Temporada, anio: Int, mes: Int, dia: Int): Int {
    val evento = eventos.firstOrNull { it.temporada == temporada } ?: return 0
    val hoy = diasDesdeEpoch(anio, mes, dia)
    val esteAnio = diasDesdeEpoch(anio, evento.mes, evento.dia)
    val proximo = if (hoy <= esteAnio) esteAnio else diasDesdeEpoch(anio + 1, evento.mes, evento.dia)
    return (proximo - hoy).toInt()
}

fun temporadaActual(): Temporada? {
    val hoy = civilDateFromEpochDays()
    return temporadaPara(hoy.year, hoy.month, hoy.day)
}

val LocalDinexTemporada = staticCompositionLocalOf<Temporada?> { null }
