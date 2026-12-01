package com.example.dinex

// Dinex IA en la web: consulta Gemini por HTTPS con una clave propia de la web
// (GEMINI_WEB_API_KEY en local.properties). Restringe esa clave en Google Cloud
// para que solo funcione desde dinex.tecsup20.site.

/** Modelos en orden de preferencia; si uno está saturado o no existe, se prueba el siguiente. */
private val webGeminiEndpoints = listOf(
    "v1/models/gemini-3.8-flash",
    "v1beta/models/gemini-3-flash-preview",
    "v1/models/gemini-3.7-flash",
    "v1/models/gemini-flash-latest",
    "v1beta/models/gemini-3.5-flash",
)

internal suspend fun askWebGemini(apiKey: String, message: String, financialContext: String): GeminiReply {
    val body = "{\"systemInstruction\":{\"parts\":[{\"text\":${jsonString(dinexAiSystemInstruction())}}]}," +
        "\"contents\":[{\"role\":\"user\",\"parts\":[{\"text\":${jsonString("Contexto actual de Dinex:\n$financialContext\n\nPregunta del usuario:\n$message")}}]}]," +
        "\"generationConfig\":{\"temperature\":0.35,\"maxOutputTokens\":900}}"
    var lastProblem = "No pude conectar con Gemini. Revisa tu internet e inténtalo otra vez."
    for (endpoint in webGeminiEndpoints) {
        val response = runCatching {
            cloudRequest("POST", "https://generativelanguage.googleapis.com/$endpoint:generateContent", body, "x-goog-api-key:$apiKey")
        }.getOrElse { continue }
        val json = runCatching { parseJson(response.body) as? Map<*, *> }.getOrNull()
        if (response.status in 200..299) {
            val parts = ((json?.get("candidates") as? List<*>)?.firstOrNull() as? Map<*, *>)
                ?.let { (it["content"] as? Map<*, *>)?.get("parts") as? List<*> }.orEmpty()
            val text = parts.mapNotNull { part -> (part as? Map<*, *>)?.takeIf { it["thought"] != true }?.get("text") as? String }
                .joinToString("\n").let(::cleanAiText)
            if (text.isNotBlank()) return GeminiReply(text, engine = GeminiEngine.CLOUD)
            continue
        }
        val detail = ((json?.get("error") as? Map<*, *>)?.get("message") as? String).orEmpty()
        lastProblem = when {
            response.status == 400 && detail.contains("API key", true) || response.status == 401 || response.status == 403 ->
                return GeminiReply("La clave de Dinex IA para la web no es válida o no tiene permiso para este sitio.", successful = false, engine = GeminiEngine.NONE)
            response.status == 429 -> "Gemini alcanzó su límite temporal. Espera un momento y vuelve a intentarlo."
            else -> "Gemini está muy ocupado en este momento. Inténtalo otra vez en unos segundos."
        }
    }
    return GeminiReply(lastProblem, successful = false, engine = GeminiEngine.NONE)
}
