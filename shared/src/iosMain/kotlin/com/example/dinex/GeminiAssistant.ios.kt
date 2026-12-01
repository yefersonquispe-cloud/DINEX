package com.example.dinex

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberGeminiAssistant(): GeminiAssistant = remember {
    val apiKey = readIosGeminiApiKey()
    object : GeminiAssistant {
        override val isConfigured = apiKey.isNotBlank() || dinexAiProxyEnabled
        override suspend fun ask(message: String, financialContext: String): GeminiReply {
            if (apiKey.isBlank()) return GeminiReply(
                "Configura GEMINI_API_KEY en el xcconfig de iOS para activar Dinex IA.",
                successful = false,
            )
            return runCatching {
                requestIosGemini(
                    apiKey = apiKey,
                    systemInstruction = dinexAiSystemInstruction(),
                    temperature = 0.4,
                    prompt = "Contexto actual de Dinex:\n$financialContext\n\nPregunta del usuario:\n$message",
                )
            }.fold(
                onSuccess = { GeminiReply(cleanAiText(it), successful = true) },
                onFailure = {
                    GeminiReply("No pude conectar con Gemini. Revisa tu internet e inténtalo otra vez.", successful = false)
                },
            )
        }
    }
}
