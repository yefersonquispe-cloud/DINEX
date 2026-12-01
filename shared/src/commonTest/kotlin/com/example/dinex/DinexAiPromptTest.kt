package com.example.dinex

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DinexAiPromptTest {
    @Test
    fun cleansBulletsSeparatorsAndHeadings() {
        val input = """
            ### Resumen
            ---
            * Comida: S/ 1,200.50
            - Transporte: S/ 30
            ***
            1. ### Ahorra S/ 20
            ___
        """.trimIndent()
        assertEquals("Resumen\n• Comida: S/ 1,200.50\n• Transporte: S/ 30\n1. Ahorra S/ 20", cleanAiText(input))
    }

    @Test
    fun cleansEmphasisAndExtraBlankLinesWithoutChangingAmounts() {
        val input = "**Saldo**: `S/ 1,200.50` y *ahorro* _seguro_ 😊\n\n\n\n1. Guarda S/ 50"
        assertEquals("Saldo: S/ 1,200.50 y ahorro seguro 😊\n\n1. Guarda S/ 50", cleanAiText(input))
    }

    @Test
    fun instructionUsesSelectedAppLanguage() {
        assertTrue(dinexAiSystemInstruction(DinexLanguage.ES).contains("Responde siempre en español"))
        assertTrue(dinexAiSystemInstruction(DinexLanguage.EN).contains("Always answer in English"))
        assertTrue(dinexAiSystemInstruction(DinexLanguage.QU).contains("Responde siempre en quechua"))
    }
}
