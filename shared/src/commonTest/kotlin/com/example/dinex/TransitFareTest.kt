package com.example.dinex

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class TransitFareTest {
    @Test fun cityDefaults() {
        assertEquals(
            listOf(
                TransitFareCity("Arequipa", 1.30, 0.50),
                TransitFareCity("Lima y Callao", 3.50, 1.60),
                TransitFareCity("Trujillo", 2.50, 2.20),
                TransitFareCity("Cusco", 1.30, 0.50),
                TransitFareCity("Juliaca", 1.50, 0.70),
            ), transitFareCities,
        )
    }

    @Test fun movementUsesSelectedFareAndTransport() {
        val config = TransitFareConfig("Arequipa", 1.30, 0.50, useHalf = true)
        val movement = config.movement(42)
        assertEquals(42, movement.id)
        assertEquals("Medio pasaje · Arequipa", movement.title)
        assertEquals("Transporte", movement.category)
        assertEquals(0.50, movement.amount)
        assertEquals("Efectivo", movement.method)
        assertFalse(movement.income)
        assertEquals(currentDayOfMonth(), movement.day)
        assertEquals(1.30, config.copy(useHalf = false).movement(43).amount)
    }

    @Test fun fareInputAcceptsEitherDecimalSeparator() {
        assertEquals(1.30, parseMoneyInput("1.30"))
        assertEquals(1.30, parseMoneyInput("1,30"))
        assertEquals(0.0, parseMoneyInput("0"))
        assertNull(parseMoneyInput("abc"))
    }

    @Test fun profileRoundTripAndOldProfile() {
        val config = TransitFareConfig("Lima y Callao", 3.50, 1.60, useHalf = true)
        val profile = FinancialData(transitFare = config)
        assertEquals(config, unpackProfile(packProfile(profile)).transitFare)
        val fields = unpackProfileV6AsFields(packProfile(profile))
        val oldProfile = fields.dropLast(1).toMutableList().also { it[0] = "5" }
            .joinToString("") { "${it.length}:$it" }
        assertNull(kotlin.test.assertNotNull(unpackProfileOrNull(oldProfile)).transitFare)
    }

    @Test fun profileWithoutFareStaysVersion5ForOlderApps() {
        val fields = unpackProfileV6AsFields(packProfile(FinancialData()))
        assertEquals("5", fields[0])
        assertEquals(15, fields.size)
    }

    private fun unpackProfileV6AsFields(raw: String): List<String> {
        val fields = mutableListOf<String>()
        var at = 0
        while (at < raw.length) {
            val colon = raw.indexOf(':', at)
            val length = raw.substring(at, colon).toInt()
            at = colon + 1
            fields += raw.substring(at, at + length)
            at += length
        }
        return fields
    }
}
