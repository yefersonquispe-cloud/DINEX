package com.example.dinex

import com.example.dinex.ui.temporada.Temporada
import com.example.dinex.ui.temporada.temporadaPara
import com.example.dinex.ui.temporada.textoCuentaNavidad
import com.example.dinex.ui.temporada.textoCuentaSanValentin
import com.example.dinex.ui.temporada.textoCuentaHalloween
import com.example.dinex.ui.temporada.textoCuentaFiestasPatrias
import com.example.dinex.ui.temporada.textoCuentaVerano
import com.example.dinex.ui.temporada.diasDesdeEpoch
import com.example.dinex.ui.temporada.SelectorTemasState
import com.example.dinex.ui.temporada.TemaElegido
import com.example.dinex.ui.temporada.temaElegidoOFecha
import com.example.dinex.ui.temporada.edadEn
import com.example.dinex.ui.temporada.esCumpleanos
import com.example.dinex.ui.temporada.leerNacimiento
import com.example.dinex.ui.temporada.nacimientoValido
import com.example.dinex.ui.temporada.debeMostrarCumpleanos
import com.example.dinex.ui.temporada.debePreguntarCumpleanos
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TemporadaTest {
    @Test
    fun ventanasDeSieteDiasAntesYSieteDespues() {
        assertNull(temporadaPara(2027, 12, 17))
        assertEquals(Temporada.NAVIDAD, temporadaPara(2027, 12, 18))
        assertEquals(Temporada.NAVIDAD, temporadaPara(2027, 12, 25))
        assertEquals(Temporada.NAVIDAD, temporadaPara(2028, 1, 1))
        assertEquals(Temporada.VERANO, temporadaPara(2028, 1, 2))
        assertEquals(Temporada.VERANO, temporadaPara(2028, 1, 30))
        assertEquals(Temporada.VERANO, temporadaPara(2028, 1, 31))
        assertEquals(Temporada.VERANO, temporadaPara(2028, 2, 6))
        assertEquals(Temporada.SAN_VALENTIN, temporadaPara(2028, 2, 7))
        assertEquals(Temporada.SAN_VALENTIN, temporadaPara(2028, 2, 14))
        assertEquals(Temporada.SAN_VALENTIN, temporadaPara(2028, 2, 21))
        assertEquals(Temporada.VERANO, temporadaPara(2028, 2, 22))
        assertEquals(Temporada.VERANO, temporadaPara(2028, 3, 15))
        assertNull(temporadaPara(2028, 3, 16))
        assertNull(temporadaPara(2028, 11, 27))
        assertNull(temporadaPara(2028, 7, 20))
        assertEquals(Temporada.FIESTAS_PATRIAS, temporadaPara(2028, 7, 21))
        assertEquals(Temporada.FIESTAS_PATRIAS, temporadaPara(2028, 7, 28))
        assertEquals(Temporada.FIESTAS_PATRIAS, temporadaPara(2028, 8, 4))
        assertNull(temporadaPara(2028, 8, 5))
        assertEquals(Temporada.VERANO, temporadaPara(2028, 2, 29))
        assertNull(temporadaPara(2028, 10, 23))
        assertEquals(Temporada.HALLOWEEN, temporadaPara(2028, 10, 24))
        assertEquals(Temporada.HALLOWEEN, temporadaPara(2028, 10, 31))
        assertEquals(Temporada.HALLOWEEN, temporadaPara(2028, 11, 7))
        assertNull(temporadaPara(2028, 11, 8))
        assertEquals(0L, diasDesdeEpoch(1970, 1, 1))
        assertEquals(1L, diasDesdeEpoch(2028, 2, 29) - diasDesdeEpoch(2028, 2, 28))
        assertEquals(1L, diasDesdeEpoch(2028, 3, 1) - diasDesdeEpoch(2028, 2, 29))
    }

    @Test
    fun cuentaRegresivaYSaludosNavideños() {
        assertEquals("Faltan {0} días para Navidad" to 14, textoCuentaNavidad(2028, 12, 11))
        assertEquals("Faltan {0} días para Navidad" to 2, textoCuentaNavidad(2028, 12, 23))
        assertEquals("¡Hoy es Nochebuena!" to null, textoCuentaNavidad(2028, 12, 24))
        assertEquals("¡Feliz Navidad!" to null, textoCuentaNavidad(2028, 12, 25))
        assertEquals("¡Felices fiestas!" to null, textoCuentaNavidad(2028, 12, 26))
        assertEquals("¡Felices fiestas!" to null, textoCuentaNavidad(2029, 1, 1))
        assertEquals("Faltan {0} días para Navidad" to 357, textoCuentaNavidad(2029, 1, 2))
        assertEquals("Faltan {0} días para Navidad" to 158, textoCuentaNavidad(2028, 7, 20))
    }

    @Test
    fun cuentaRegresivaYSaludosDeSanValentin() {
        assertEquals("Faltan {0} días para San Valentín" to 14, textoCuentaSanValentin(2028, 1, 31))
        assertEquals("Faltan {0} días para San Valentín" to 2, textoCuentaSanValentin(2028, 2, 12))
        assertEquals("Falta 1 día para San Valentín" to null, textoCuentaSanValentin(2028, 2, 13))
        assertEquals("¡Feliz San Valentín!" to null, textoCuentaSanValentin(2028, 2, 14))
        assertEquals("¡Que el amor siga ahorrando!" to null, textoCuentaSanValentin(2028, 2, 15))
        assertEquals("¡Que el amor siga ahorrando!" to null, textoCuentaSanValentin(2028, 2, 21))
        assertEquals("Faltan {0} días para San Valentín" to 358, textoCuentaSanValentin(2028, 2, 22))
        assertEquals("Faltan {0} días para San Valentín" to 351, textoCuentaSanValentin(2028, 2, 29))
    }

    @Test
    fun cuentaRegresivaYSaludosDeHalloween() {
        assertEquals("Faltan {0} días para Halloween" to 14, textoCuentaHalloween(2028, 10, 17))
        assertEquals("Faltan {0} días para Halloween" to 2, textoCuentaHalloween(2028, 10, 29))
        assertEquals("Falta 1 día para Halloween" to null, textoCuentaHalloween(2028, 10, 30))
        assertEquals("¡Feliz Halloween y Día de la Canción Criolla!" to null, textoCuentaHalloween(2028, 10, 31))
        assertEquals("¡Sin sustos este mes!" to null, textoCuentaHalloween(2028, 11, 1))
        assertEquals("¡Sin sustos este mes!" to null, textoCuentaHalloween(2028, 11, 7))
        assertEquals("Faltan {0} días para Halloween" to 357, textoCuentaHalloween(2028, 11, 8))
    }

    @Test
    fun cuentaRegresivaYSaludosDeFiestasPatrias() {
        assertEquals("Faltan {0} días para Fiestas Patrias" to 14, textoCuentaFiestasPatrias(2028, 7, 14))
        assertEquals("Faltan {0} días para Fiestas Patrias" to 2, textoCuentaFiestasPatrias(2028, 7, 26))
        assertEquals("Falta 1 día para Fiestas Patrias" to null, textoCuentaFiestasPatrias(2028, 7, 27))
        assertEquals("¡Felices Fiestas Patrias!" to null, textoCuentaFiestasPatrias(2028, 7, 28))
        assertEquals("¡Viva el Perú!" to null, textoCuentaFiestasPatrias(2028, 7, 29))
        assertEquals("¡Sigue cuidando tu gratificación!" to null, textoCuentaFiestasPatrias(2028, 7, 30))
        assertEquals("¡Sigue cuidando tu gratificación!" to null, textoCuentaFiestasPatrias(2028, 8, 4))
        assertEquals("Faltan {0} días para Fiestas Patrias" to 357, textoCuentaFiestasPatrias(2028, 8, 5))
    }

    @Test
    fun cuentaRegresivaYSaludosDeVerano() {
        assertEquals("Quedan {0} días de verano" to 73, textoCuentaVerano(2028, 1, 2))
        assertEquals("Quedan {0} días de verano" to 22, textoCuentaVerano(2028, 2, 22))
        assertEquals("Queda 1 día de verano" to null, textoCuentaVerano(2028, 3, 14))
        assertEquals("¡Último día de verano!" to null, textoCuentaVerano(2028, 3, 15))
        assertEquals("Faltan {0} días para el verano" to 292, textoCuentaVerano(2028, 3, 16))
        assertEquals("Faltan {0} días para el verano" to 36, textoCuentaVerano(2028, 11, 27))
        assertEquals("Falta 1 día para el verano" to null, textoCuentaVerano(2029, 1, 1))
    }

    @Test
    fun selectorRecorreTodosLosTemas() {
        val orden = listOf(
            Triple(null, TemaElegido.NAVIDAD, Temporada.NAVIDAD),
            Triple(Temporada.NAVIDAD, TemaElegido.SAN_VALENTIN, Temporada.SAN_VALENTIN),
            Triple(Temporada.SAN_VALENTIN, TemaElegido.HALLOWEEN, Temporada.HALLOWEEN),
            Triple(Temporada.HALLOWEEN, TemaElegido.FIESTAS_PATRIAS, Temporada.FIESTAS_PATRIAS),
            Triple(Temporada.FIESTAS_PATRIAS, TemaElegido.VERANO, Temporada.VERANO),
            Triple(Temporada.VERANO, TemaElegido.CUMPLEANOS, Temporada.CUMPLEANOS),
            Triple(Temporada.CUMPLEANOS, TemaElegido.NORMAL, null),
        )
        orden.forEach { (actual, esperado, temporadaEsperada) ->
            SelectorTemasState.siguiente(actual)
            assertEquals(esperado, SelectorTemasState.elegido)
            assertEquals(temporadaEsperada, temaElegidoOFecha(SelectorTemasState.elegido, null))
        }
    }

    @Test
    fun cumpleanosEdadYBisiesto() {
        val nacimiento = leerNacimiento("2000-02-29")!!
        assertEquals(27, edadEn(nacimiento, DinexDate(2028, 2, 28)))
        assertEquals(28, edadEn(nacimiento, DinexDate(2028, 2, 29)))
        assertEquals(25, edadEn(nacimiento, DinexDate(2025, 2, 28)))
        assertEquals(true, esCumpleanos(nacimiento, DinexDate(2025, 2, 28)))
        assertEquals(false, esCumpleanos(nacimiento, DinexDate(2028, 2, 28)))
        assertEquals(Temporada.CUMPLEANOS, temporadaPara(2025, 2, 28, "2000-02-29"))
        assertEquals(Temporada.CUMPLEANOS, temporadaPara(2028, 2, 14, "2000-02-14"))
        assertNull(leerNacimiento("2001-02-29"))
        assertEquals(false, nacimientoValido(DinexDate(2010, 12, 1), DinexDate(2028, 11, 29)))
        assertEquals(true, nacimientoValido(DinexDate(2000, 2, 29), DinexDate(2028, 11, 29)))
        assertEquals(true, nacimientoValido(DinexDate(1918, 1, 1), DinexDate(2028, 11, 29)))
        assertEquals(false, nacimientoValido(DinexDate(1917, 1, 1), DinexDate(2028, 11, 29)))
    }

    @Test
    fun cumpleanosSoloUnaVezPorDiaYAplazamiento() {
        val hoy = diasDesdeEpoch(2028, 5, 9).toInt()
        assertEquals(true, debeMostrarCumpleanos("2000-05-09", null, hoy))
        assertEquals(false, debeMostrarCumpleanos("2000-05-09", hoy, hoy))
        assertEquals(false, debeMostrarCumpleanos("2000-05-09", null, hoy + 1))
        assertEquals(false, debePreguntarCumpleanos("", hoy - 29, hoy))
        assertEquals(true, debePreguntarCumpleanos("", hoy - 30, hoy))
    }

    @Test
    fun perfilCumpleanosCompatible() {
        val nuevo = FinancialData(birthDate = "2000-02-29")
        assertEquals(nuevo, unpackProfile(packProfile(nuevo)))
        assertEquals(FinancialData(), unpackProfile(packProfile(FinancialData())))
        val antiguo = packProfile(FinancialData()).removeSuffix("0:").replaceFirst("1:5", "1:4")
        assertEquals("", unpackProfile(antiguo).birthDate)
    }

}
