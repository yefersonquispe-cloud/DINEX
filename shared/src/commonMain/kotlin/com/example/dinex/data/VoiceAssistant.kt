package com.example.dinex

// ═══════════════════════════════════════════════════════════════════════════
// OYE DINEX · COMPRENSIÓN DE VOZ
// Convierte una frase natural en una intención: registrar un movimiento, crear un
// recordatorio, consultar tus finanzas, confirmar, cancelar o preguntar a Dinex IA.
// Las respuestas se calculan SOLO con los movimientos reales de la cuenta: nunca se
// inventan montos. Antes de guardar algo dudoso (monto alto, sin moneda, varios
// números, otra fecha o dólares) se pide confirmación.
// ═══════════════════════════════════════════════════════════════════════════

/** Prefijo con el que la burbuja de voz pide abrir Dinex IA con una pregunta. */
internal const val VOICE_AI_PREFIX = "dinex-ia::"

internal enum class VoicePeriod(val label: String) {
    TODAY("hoy"),
    YESTERDAY("ayer"),
    THIS_WEEK("esta semana"),
    LAST_WEEK("la semana pasada"),
    THIS_MONTH("este mes"),
    LAST_MONTH("el mes pasado"),
    ALL("en total"),
}

internal sealed interface VoiceQuery {
    data class Spent(val period: VoicePeriod, val category: String? = null) : VoiceQuery
    data class Earned(val period: VoicePeriod) : VoiceQuery
    data object Balance : VoiceQuery
    data class TopExpenses(val period: VoicePeriod) : VoiceQuery
    data class Saved(val period: VoicePeriod) : VoiceQuery
    data object Recent : VoiceQuery
}

/** Movimiento entendido por voz, listo para guardar o para confirmar. */
internal data class VoiceDraft(
    val movement: Movement,
    /** Motivos por los que conviene confirmar antes de guardar; vacío si es seguro. */
    val doubts: List<String> = emptyList(),
) {
    val needsConfirmation: Boolean get() = doubts.isNotEmpty()
}

internal sealed interface VoiceOutcome {
    /** Respuesta a una consulta, con filas opcionales para mostrar ordenadas. */
    data class Answer(val text: String, val items: List<String> = emptyList()) : VoiceOutcome
    /** Guardar sin preguntar (datos claros). */
    data class Save(val draft: VoiceDraft) : VoiceOutcome
    /** Pedir confirmación antes de guardar. */
    data class Confirm(val draft: VoiceDraft, val prompt: String) : VoiceOutcome
    data class SaveReminder(val reminder: PaymentReminder) : VoiceOutcome
    data class Cancelled(val text: String = "Listo, no guardé nada.") : VoiceOutcome
    /** No es un comando conocido: se puede preguntar a Dinex IA. */
    data class AskAi(val question: String) : VoiceOutcome
    data class Help(val text: String) : VoiceOutcome
}

/**
 * Conversación de voz con memoria corta: recuerda la última consulta (para "¿y en
 * transporte?") y un movimiento pendiente de confirmar (para "sí" o "no").
 */
internal class VoiceConversation(private val clock: () -> Long = ::epochMillis) {
    private var lastQuery: VoiceQuery? = null
    private var lastQueryAt = 0L
    var pending: VoiceDraft? = null
        private set
    private var answers = 0

    fun reset() { lastQuery = null; pending = null }

    fun interpret(text: String, data: FinancialData, today: Int = currentDayIndex()): VoiceOutcome {
        val normalized = normalizeVoice(text)
        if (normalized.isBlank()) return VoiceOutcome.Help("No escuché nada. Prueba: “¿cuánto gasté esta semana?”")

        pending?.let { draft ->
            when (voiceConfirmation(normalized)) {
                true -> { pending = null; return VoiceOutcome.Save(draft.copy(doubts = emptyList())) }
                false -> { pending = null; return VoiceOutcome.Cancelled() }
                null -> pending = null // Dijo otra cosa: se descarta lo pendiente y se atiende la nueva frase.
            }
        }
        if (isCancel(normalized)) return VoiceOutcome.Cancelled("Listo, cancelado.")
        if (isHelp(normalized)) return VoiceOutcome.Help(
            "Puedes decir: “registra 25 soles en comida”, “recibí 1500 soles”, “¿cuánto gasté esta semana?” o “muéstrame mis últimos movimientos”.",
        )

        parseVoiceReminder(text, (data.reminders.maxOfOrNull { it.id } ?: 0) + 1)?.let { return VoiceOutcome.SaveReminder(it) }
        val nextId = (data.movements.maxOfOrNull { it.id } ?: 0) + 1
        configuredFareDraft(normalized, data.transitFare, nextId, today)?.let { return VoiceOutcome.Save(it) }

        val query = parseVoiceQuery(normalized, followUpOf = lastQuery.takeIf { clock() - lastQueryAt < 120_000 })
        if (query != null) {
            lastQuery = query
            lastQueryAt = clock()
            val answer = answerVoiceQuery(data, query, today, variant = answers++)
            return answer
        }

        val draft = parseVoiceDraft(text, nextId, today)
        if (draft != null) {
            if (!draft.needsConfirmation) return VoiceOutcome.Save(draft)
            pending = draft
            return VoiceOutcome.Confirm(draft, confirmationPrompt(draft))
        }
        return VoiceOutcome.AskAi(text.trim())
    }
}

// ── Normalización ─────────────────────────────────────────────────────────────

private val WakePrefix = Regex("^(?:(?:oye|hey|hola|ok|okey|okay|ey)\\s+)?(?:dinex|dines|dinnex|di nex|inex|dinez)\\b[\\s,.:]*")

/** Minúsculas, sin tildes, sin la frase de activación y con los números dictados en cifras. */
internal fun normalizeVoice(text: String): String {
    var value = text.lowercase()
        .map { char ->
            when (char) {
                'á', 'à', 'ä' -> 'a'; 'é', 'è', 'ë' -> 'e'; 'í', 'ì', 'ï' -> 'i'
                'ó', 'ò', 'ö' -> 'o'; 'ú', 'ù', 'ü' -> 'u'
                '¿', '?', '¡', '!', ';', '"', '“', '”', '«', '»' -> ' '
                else -> char
            }
        }.joinToString("")
        .replace(Regex("\\s+"), " ").trim()
    value = value.replace(WakePrefix, "").trim()
    // "1,500" y "1.500" son mil quinientos; "18,50" son dieciocho con cincuenta.
    value = Regex("\\b\\d{1,3}(?:[.,]\\d{3})+\\b").replace(value) { it.value.filter(Char::isDigit) }
    value = Regex("(\\d),(\\d{1,2})\\b").replace(value) { "${it.groupValues[1]}.${it.groupValues[2]}" }
    value = spokenNumbersToDigits(value)
    value = spokenDecimals(value)
    return value.replace(',', ' ').replace(Regex("\\s+"), " ").trim()
}

private fun cents(digits: String) = if (digits.length == 1) "${digits}0" else digits

/**
 * Céntimos dichos de varias formas, siempre con la moneda conservada:
 * "21 con 50", "21 soles con 50 céntimos", "21 punto 50", "21 coma 5", "21 soles 50",
 * "veintiuno cincuenta" (→ "21 50"), "20 y medio" y "50 céntimos".
 */
internal fun spokenDecimals(text: String): String {
    var value = text
    // "21 con 50", "21 soles con 50 centimos", "21 punto 5", "21 coma 50"
    value = Regex("(?<![\\d.])(\\d+)\\s+(soles?\\s+)?(?:con|punto|coma)\\s+(\\d{1,2})(?![\\d.])(?:\\s+centimos?)?")
        .replace(value) { "${it.groupValues[1]}.${cents(it.groupValues[3])} ${it.groupValues[2]}" }
    // "21 soles 50 centimos" o "21 soles 50" al final o antes de "en/de/para/por/hoy/ayer/con"
    value = Regex("(?<![\\d.])(\\d+)\\s+(soles?)\\s+(\\d{1,2})(?:\\s+centimos?(?=\\s|$)|(?=\\s+(?:en|de|para|por|hoy|ayer|con|del)\\b|\\s*$))")
        .replace(value) { "${it.groupValues[1]}.${cents(it.groupValues[3])} ${it.groupValues[2]}" }
    // "21 50 soles": un número seguido de dos cifras sueltas son soles con céntimos (no fechas: "el 15").
    value = Regex("(?<![\\d.])(?<!\\bel )(?<!\\bdia )(?<!\\blas )(\\d+)\\s+(\\d{2})(?![\\d.])")
        .replace(value) { "${it.groupValues[1]}.${it.groupValues[2]}" }
    // "20 y medio" → 20.50
    value = Regex("(?<![\\d.])(\\d+)\\s+(soles?\\s+)?y\\s+medio\\b").replace(value) { "${it.groupValues[1]}.50 ${it.groupValues[2]}" }
    // "50 centimos" sin soles → 0.50
    value = Regex("(?<![\\d.])(\\d{1,2})\\s+centimos?\\b").replace(value) { "0.${it.groupValues[1].padStart(2, '0')} soles" }
    return value.replace(Regex("\\s+"), " ").trim()
}

private val Units = mapOf(
    "cero" to 0, "uno" to 1, "un" to 1, "una" to 1, "dos" to 2, "tres" to 3, "cuatro" to 4, "cinco" to 5,
    "seis" to 6, "siete" to 7, "ocho" to 8, "nueve" to 9, "diez" to 10, "once" to 11, "doce" to 12,
    "trece" to 13, "catorce" to 14, "quince" to 15, "dieciseis" to 16, "diecisiete" to 17, "dieciocho" to 18,
    "diecinueve" to 19, "veinte" to 20, "veintiun" to 21, "veintiuno" to 21, "veintiuna" to 21, "veintidos" to 22,
    "veintitres" to 23, "veinticuatro" to 24, "veinticinco" to 25, "veintiseis" to 26, "veintisiete" to 27,
    "veintiocho" to 28, "veintinueve" to 29, "treinta" to 30, "cuarenta" to 40, "cincuenta" to 50,
    "sesenta" to 60, "setenta" to 70, "ochenta" to 80, "noventa" to 90,
    "cien" to 100, "ciento" to 100, "doscientos" to 200, "doscientas" to 200, "trescientos" to 300, "trescientas" to 300,
    "cuatrocientos" to 400, "cuatrocientas" to 400, "quinientos" to 500, "quinientas" to 500, "seiscientos" to 600,
    "seiscientas" to 600, "setecientos" to 700, "setecientas" to 700, "ochocientos" to 800, "ochocientas" to 800,
    "novecientos" to 900, "novecientas" to 900,
)
private val MoneyWords = setOf("sol", "soles", "lucas", "luca", "dolar", "dolares", "mil")

/** "mil quinientos soles" → "1500 soles"; "veinticinco" → "25". "un gasto" se deja igual. */
internal fun spokenNumbersToDigits(text: String): String {
    val tokens = text.split(' ')
    val out = mutableListOf<String>()
    var index = 0
    while (index < tokens.size) {
        val token = tokens[index]
        val next = tokens.getOrNull(index + 1)
        val isArticle = token in setOf("un", "una", "uno")
        val startsNumber = (token in Units && (!isArticle || next in MoneyWords)) || (token == "mil" && next != null)
        if (!startsNumber) { out += token; index++; continue }
        var total = 0
        var current = 0
        var consumed = false
        while (index < tokens.size) {
            val word = tokens[index]
            when {
                // "veintiuno cincuenta" son dos números (21 y 50), no 71: solo se suma lo que completa
                // el número ("ciento" + "veinte", "treinta" + "cinco").
                word in Units && consumed && !fitsAfter(current, Units.getValue(word)) -> break
                word in Units -> { current += Units.getValue(word); consumed = true; index++ }
                word == "mil" -> { current = (if (current == 0) 1 else current) * 1000; total += current; current = 0; consumed = true; index++ }
                word == "y" && consumed && tokens.getOrNull(index + 1) in Units && tokens[index + 1] !in setOf("un", "una", "uno") -> index++
                else -> break
            }
        }
        out += (total + current).toString()
    }
    return out.joinToString(" ")
}

/** true si [next] completa [current]: 100 + 20, 120 + 5, 30 + 5; no 21 + 50 ni 20 + 50. */
private fun fitsAfter(current: Int, next: Int): Boolean {
    val rest = current % 1000
    return when {
        rest == 0 -> true
        rest % 100 == 0 -> next < 100
        rest % 10 == 0 && rest > 20 -> next < 10
        else -> false
    }
}

// ── Detección de intenciones ─────────────────────────────────────────────────

private fun String.hasAny(vararg words: String) = words.any { word -> Regex("\\b${Regex.escape(word)}\\b").containsMatchIn(this) }

private fun isCancel(text: String) = text in setOf("no", "nada", "para", "basta", "detente") ||
    text.hasAny("cancela", "cancelar", "cancelalo", "olvidalo", "no importa", "dejalo")

private fun isHelp(text: String) = text in setOf("ayuda", "ayudame") || text.hasAny("que puedes hacer", "como te uso", "que sabes hacer")

/** Respuesta a "¿guardo esto?": true = sí, false = no, null = dijo otra cosa. */
internal fun voiceConfirmation(text: String): Boolean? {
    val clean = normalizeVoice(text)
    return when {
        clean.hasAny("no", "cancela", "cancelar", "mejor no", "incorrecto", "esta mal", "olvidalo") -> false
        clean.hasAny("si", "claro", "correcto", "dale", "ok", "okey", "confirmo", "confirma", "guarda", "guardalo", "exacto", "afirmativo", "listo") -> true
        else -> null
    }
}

private fun periodOf(text: String): VoicePeriod? = when {
    text.hasAny("anteayer") -> null
    text.hasAny("hoy", "en el dia") -> VoicePeriod.TODAY
    text.hasAny("ayer") -> VoicePeriod.YESTERDAY
    text.hasAny("semana pasada", "la otra semana", "ultima semana") -> VoicePeriod.LAST_WEEK
    text.hasAny("esta semana", "la semana", "semana") -> VoicePeriod.THIS_WEEK
    text.hasAny("mes pasado", "el otro mes", "ultimo mes") -> VoicePeriod.LAST_MONTH
    text.hasAny("este mes", "el mes", "mes", "mensual") -> VoicePeriod.THIS_MONTH
    text.hasAny("en total", "siempre", "historial completo", "todo el tiempo") -> VoicePeriod.ALL
    else -> null
}

/**
 * Vocabulario de cada categoría, sin tildes y en minúsculas (como queda la frase normalizada).
 * [names] es el nombre de la categoría dicho tal cual ("en comida"): manda sobre todo lo demás.
 * [words] son pistas (verbos, comidas, lugares, marcas) que se cuentan para elegir la categoría.
 */
private class CategoryVocabulary(val category: String, val names: List<String>, val words: List<String>)

private val CategoryVocabularies = listOf(
    CategoryVocabulary(
        "Comida",
        names = listOf("comida", "comidas", "alimentacion", "alimento", "alimentos"),
        words = listOf(
            // Verbos y momentos del día
            "comer", "comi", "comimos", "comiendo", "como algo", "almuerzo", "almorzar", "almorce", "almorzamos", "almorzando",
            "cena", "cenar", "cene", "cenamos", "desayuno", "desayunar", "desayune", "desayunamos", "lonche", "lonchera",
            "merienda", "refrigerio", "piqueo", "antojo", "bocadito", "tentempie",
            // Platos y productos
            "menu", "pollo", "pollo a la brasa", "broaster", "chifa", "ceviche", "cevicheria", "polleria", "anticucho", "salchipapa",
            "hamburguesa", "pizza", "sanguche", "sandwich", "empanada", "tamal", "tamales", "lomo saltado", "arroz con pollo",
            "sopa", "caldo", "parrilla", "parrillada", "sushi", "tacos", "hot dog", "papas fritas", "postre", "helado", "torta", "keke",
            "pastel", "galleta", "galletas", "golosina", "golosinas", "dulce", "dulces", "chocolate", "caramelos", "snack",
            "pan", "panaderia", "pasteleria", "cafe", "cafeteria", "jugo", "jugos", "gaseosa", "refresco", "bebida",
            "agua mineral", "leche", "yogurt", "queso", "huevos", "arroz", "fideos", "carne", "pescado", "fruta", "frutas",
            "verdura", "verduras", "abarrotes", "viveres", "despensa", "canasta",
            // Lugares, tiendas y apps
            "restaurante", "restaurant", "comedor", "fonda", "food court", "patio de comidas", "mercado", "supermercado", "super",
            "bodega", "minimarket", "tienda de abarrotes", "tottus", "metro", "plaza vea", "wong", "vivanda", "makro", "mass",
            "tambo", "oxxo", "mia market", "kfc", "bembos", "mcdonalds", "mc donalds", "burger king", "popeyes", "pizza hut",
            "papa johns", "dominos", "little caesars", "starbucks", "norkys", "rokys", "pardos", "la lucha", "dunkin",
            "delivery", "rappi", "pedidosya", "pedidos ya", "uber eats", "didi food",
        ),
    ),
    CategoryVocabulary(
        "Transporte",
        names = listOf("transporte", "transportes", "movilidad"),
        words = listOf(
            "pasaje", "pasajes", "taxi", "uber", "didi", "indrive", "cabify", "beat", "mototaxi", "moto taxi", "bus", "buses",
            "micro", "combi", "colectivo", "custer", "carro", "auto", "metropolitano", "corredor", "corredor rojo", "corredor azul",
            "tren", "tren electrico", "linea 1", "linea 2", "metro de lima", "pasaje del metro", "tarjeta del metro",
            "gasolina", "combustible", "grifo", "petroleo", "diesel", "gnv", "glp", "gas del carro", "peaje", "peajes",
            "estacionamiento", "parqueo", "cochera", "playa de estacionamiento", "mecanico", "taller mecanico", "llanta", "llantas",
            "cambio de aceite", "lavado de carro", "soat", "revision tecnica", "brevete", "papeleta", "bicicleta", "scooter",
            "moto", "vuelo", "avion", "pasaje aereo", "boleto de bus", "terminal", "aeropuerto", "viaje en bus", "recarga del metropolitano",
        ),
    ),
    CategoryVocabulary(
        "Estudios",
        names = listOf("estudios", "estudio", "educacion"),
        words = listOf(
            "libro", "libros", "libreria", "cuaderno", "cuadernos", "utiles", "utiles escolares", "lapicero", "lapiceros",
            "lapiz", "plumones", "resaltador", "mochila", "folder", "archivador", "calculadora", "regla",
            "curso", "cursos", "clase", "clases", "taller", "diplomado", "maestria", "certificado", "certificacion", "seminario",
            "examen", "examenes", "pension", "matricula", "mensualidad del instituto", "cuota de la universidad", "universidad",
            "instituto", "tecsup", "colegio", "academia", "preu", "pre universitaria", "escuela", "facultad",
            "copia", "copias", "fotocopia", "fotocopias", "impresion", "impresiones", "imprimir", "anillado", "empastado",
            "tesis", "separata", "separatas", "monografia", "proyecto del curso", "tarea", "tareas", "uniforme",
            "udemy", "platzi", "coursera", "duolingo", "idiomas", "clases de ingles",
        ),
    ),
    CategoryVocabulary(
        "Entretenimiento",
        names = listOf("entretenimiento", "diversion", "ocio"),
        words = listOf(
            "cine", "cinema", "cineplanet", "cinemark", "uvk", "pelicula", "peliculas", "canchita", "juego", "juegos",
            "videojuego", "videojuegos", "play", "playstation", "xbox", "nintendo", "steam", "free fire", "fortnite", "roblox",
            "fiesta", "fiestas", "discoteca", "disco", "bar", "cerveza", "cervezas", "chela", "chelas", "trago", "tragos",
            "karaoke", "concierto", "conciertos", "entradas", "teatro", "museo", "parque de diversiones", "zoologico",
            "netflix", "spotify", "disney", "disney plus", "hbo", "prime video", "amazon prime", "youtube", "youtube premium",
            "crunchyroll", "twitch", "paseo", "paseos", "vacaciones", "viaje", "excursion", "playa", "piscina", "bowling",
            "boliche", "billar", "futbol", "pichanga", "partido", "estadio", "juguete", "juguetes", "salida con amigos",
            "cumpleanos", "hobby",
        ),
    ),
    CategoryVocabulary(
        "Otros",
        names = listOf("otros", "varios", "miscelaneos"),
        words = listOf(
            "salud", "farmacia", "botica", "inkafarma", "mifarma", "medicina", "medicinas", "medicamento", "medicamentos",
            "pastillas", "doctor", "medico", "clinica", "hospital", "dentista", "lentes", "optica",
            "ropa", "zapatillas", "zapatos", "polo", "polos", "casaca", "pantalon", "camisa", "vestido", "zara", "saga",
            "ripley", "oechsle", "peluqueria", "corte de pelo", "barberia", "maquillaje", "perfume",
            "luz", "recibo de luz", "recibo de agua", "internet", "cable", "telefono", "celular", "recarga", "recargas",
            "alquiler", "renta", "servicios", "gas", "balon de gas", "regalo", "regalos", "donacion", "ofrenda",
            "mascota", "veterinaria", "veterinario", "gimnasio", "gym", "limpieza", "detergente", "aseo", "shampoo", "jabon",
            "papel higienico", "ferreteria", "deuda", "prestamo", "cuota del banco", "comision bancaria",
        ),
    ),
)

private data class CategoryHit(val category: String, val position: Int, val length: Int)

private fun String.wordHits(category: String, words: List<String>): List<CategoryHit> = words.mapNotNull { word ->
    Regex("\\b${Regex.escape(word)}(?:s|es)?\\b").find(this)?.let { CategoryHit(category, it.range.first, word.length) }
}

/**
 * Categoría de la frase, o null si no hay ninguna pista.
 * 1. Si se dice el nombre de una categoría ("en comida", "en transporte"), se usa esa.
 * 2. Si no, gana la categoría con más pistas; si empatan, la que se dijo primero
 *    ("taxi al mercado" es transporte) y luego la pista más larga ("uber eats" es comida).
 */
internal fun voiceCategory(normalized: String): String? {
    val byName = CategoryVocabularies.flatMap { normalized.wordHits(it.category, it.names) }
    // "Otros" solo manda si no se nombró otra categoría: "registra otros 20 soles en comida" es comida.
    if (byName.isNotEmpty()) return byName.minWith(
        compareBy<CategoryHit> { it.category == "Otros" }.thenBy { it.position }.thenByDescending { it.length },
    ).category
    val hits = CategoryVocabularies.flatMap { normalized.wordHits(it.category, it.words) }
    if (hits.isEmpty()) return null
    return hits.groupBy { it.category }.entries.minWith(
        compareByDescending<Map.Entry<String, List<CategoryHit>>> { it.value.size }
            .thenBy { entry -> entry.value.minOf { it.position } }
            .thenByDescending { entry -> entry.value.maxOf { it.length } },
    ).key
}

private val QueryWords = arrayOf("cuanto", "cuanta", "cuantos", "cuales", "cual", "en que", "donde", "muestrame", "muestra", "dime", "ensename", "como voy", "quiero ver", "ver mis", "saldo", "disponible", "resumen")
private val RecordCommands = arrayOf("registra", "registrar", "anota", "anotar", "agrega", "agregar", "apunta", "guarda", "anade", "pon")

/** Usa la tarifa guardada solo cuando el pasaje se dicta sin un monto. */
private fun configuredFareDraft(normalized: String, config: TransitFareConfig?, nextId: Int, today: Int): VoiceDraft? {
    if (config == null || normalized.any(Char::isDigit) || !normalized.hasAny("pasaje", "pasajes") ||
        movementKind(normalized).isIncome ||
        normalized.hasAny(*QueryWords) || normalized.hasAny("que", "precio", "cuesta", "vale")
    ) return null
    val useHalf = when {
        normalized.hasAny("medio pasaje", "medio pasajes") -> true
        normalized.hasAny("pasaje completo", "pasajes completos") -> false
        else -> config.useHalf
    }
    val date = civilDateFromEpochDays(today)
    return VoiceDraft(config.copy(useHalf = useHalf).movement(nextId).copy(day = date.day, month = date.month, year = date.year))
}

/** Consulta financiera, o null si la frase no es una pregunta. */
internal fun parseVoiceQuery(text: String, followUpOf: VoiceQuery? = null): VoiceQuery? {
    val asks = text.hasAny(*QueryWords)
    val commands = text.hasAny(*RecordCommands)
    val period = periodOf(text)
    val category = voiceCategory(text)
    // Seguimiento corto: "¿y en transporte?", "¿y ayer?", "¿y la semana pasada?".
    if (followUpOf != null && !commands && text.split(' ').size <= 6 && (text.startsWith("y ") || !asks) &&
        !Regex("\\d").containsMatchIn(text) && (period != null || category != null)
    ) {
        return when (followUpOf) {
            is VoiceQuery.Spent -> VoiceQuery.Spent(period ?: followUpOf.period, category ?: followUpOf.category.takeIf { period != null })
            is VoiceQuery.Earned -> VoiceQuery.Earned(period ?: followUpOf.period)
            is VoiceQuery.TopExpenses -> if (category != null) VoiceQuery.Spent(period ?: followUpOf.period, category) else VoiceQuery.TopExpenses(period ?: followUpOf.period)
            is VoiceQuery.Saved -> VoiceQuery.Saved(period ?: followUpOf.period)
            VoiceQuery.Balance, VoiceQuery.Recent -> VoiceQuery.Spent(period ?: VoicePeriod.THIS_MONTH, category)
        }
    }
    if (commands || (!asks && Regex("\\d").containsMatchIn(text))) return null
    val recent = text.hasAny("ultimos movimientos", "movimientos", "historial", "ultimas compras", "ultimos gastos", "lo ultimo que")
    return when {
        text.hasAny("mayores gastos", "mayor gasto", "gaste mas", "mas gaste", "mas gasto", "se me va", "se va mi dinero", "gastos mas grandes") ->
            VoiceQuery.TopExpenses(period ?: VoicePeriod.THIS_MONTH)
        recent && !text.hasAny("cuanto") -> VoiceQuery.Recent
        text.hasAny("ahorre", "ahorro", "ahorrado", "he ahorrado", "ahorros", "me quedo", "me sobro") ->
            VoiceQuery.Saved(period ?: VoicePeriod.THIS_MONTH)
        text.hasAny("disponible", "saldo", "cuanto tengo", "cuanto dinero tengo", "cuanta plata tengo", "cuanto me queda", "plata tengo", "dinero tengo") ->
            VoiceQuery.Balance
        text.hasAny("ingrese", "gane", "recibi", "ingresos", "ingreso", "cobre", "me pagaron", "me entro", "entro") ->
            VoiceQuery.Earned(period ?: VoicePeriod.THIS_MONTH)
        text.hasAny("gaste", "gastos", "gasto", "gastado", "pague", "consumi", "se fue") ->
            VoiceQuery.Spent(period ?: VoicePeriod.THIS_MONTH, category)
        asks && category != null -> VoiceQuery.Spent(period ?: VoicePeriod.THIS_MONTH, category)
        else -> null
    }
}

// ── Registro de movimientos ───────────────────────────────────────────────────

/**
 * Formas de decir que entró dinero. Incluye conjugaciones que da el dictado ("ingresé", "me pagó",
 * "me yapeó") y palabras de ingresos comunes en Perú (quincena, gratificación, CTS, propina…).
 */
private val IncomeWords = arrayOf(
    "ingreso", "ingresos", "ingrese", "ingresa", "ingresar", "ingresaron", "ingresando", "entrada de dinero", "entrada de plata",
    "recibi", "recibo", "recibir", "recibido", "recibimos", "gane", "gano", "ganar", "ganamos", "ganancia", "ganancias",
    "cobre", "cobrar", "cobramos", "le cobre", "les cobre",
    "me pagaron", "me pago", "me pagan", "me paga", "me depositaron", "me deposito", "me abonaron", "me abono",
    "me yapearon", "me yapeo", "me yapean", "me plinearon", "me plineo", "me transfirieron", "me transfirio",
    "me mandaron", "me mando", "me enviaron", "me envio", "me dieron", "me dio", "me regalaron", "me regalo",
    "me prestaron", "me presto", "me devolvieron", "me devolvio", "me llego", "me llegaron", "me entro", "me entraron",
    "me cayo", "me cayeron", "sueldo", "salario", "quincena", "remuneracion", "propina", "propinas", "vendi", "vendimos",
    "venta", "ventas", "abono", "bono", "bonificacion", "aguinaldo", "gratificacion", "cts", "mesada", "comision", "utilidades",
)

/** Formas de decir que salió dinero. "me cobraron" es un gasto aunque contenga "cobr…". */
private val ExpenseWords = arrayOf(
    "gasto", "gastos", "gaste", "gastar", "gastamos", "egreso", "salida de dinero", "pague", "pagar", "pagamos", "le pague", "les pague",
    "compre", "comprar", "compramos", "compra", "yapee", "le yapee", "plinee", "le plinee", "transferi", "le transferi", "consumi",
    "me cobraron", "me cobro", "me cobran", "invite", "preste", "le preste", "recargue", "recarga",
)

/** Palabras que dicen el tipo sin dudas ("registra un ingreso", "anota un gasto"): pesan más que las demás. */
private val IncomeTypeWords = arrayOf("ingreso", "ingresos", "ingrese", "ingresa", "ingresar")
private val ExpenseTypeWords = arrayOf("gasto", "gastos", "gaste", "egreso")

internal data class MovementKind(val income: Int, val expense: Int, val isIncome: Boolean)

/** Cuenta las señales de ingreso y de gasto; si empatan, gana la que se dijo primero. */
internal fun movementKind(normalized: String): MovementKind {
    fun positions(words: Array<String>) = words.flatMap { word -> Regex("\\b${Regex.escape(word)}\\b").findAll(normalized).map { it.range.first }.toList() }
    val incomeAt = positions(IncomeWords)
    // "me cobraron" no debe contar también como "cobr…" de ingreso: ya no hay "cobraron" en la lista de ingresos.
    val expenseAt = positions(ExpenseWords)
    val income = incomeAt.size + 2 * IncomeTypeWords.count { normalized.hasAny(it) }
    val expense = expenseAt.size + 2 * ExpenseTypeWords.count { normalized.hasAny(it) }
    val isIncome = when {
        income == 0 -> false
        expense == 0 -> true
        income != expense -> income > expense
        else -> (incomeAt.minOrNull() ?: Int.MAX_VALUE) < (expenseAt.minOrNull() ?: Int.MAX_VALUE)
    }
    return MovementKind(income, expense, isIncome)
}

private val AmountWithCurrency = Regex(
    "(?:s/\\.?|soles?|sol|pen|lucas?|dolares?|usd|\\$)\\s*(\\d+(?:\\.\\d{1,2})?)|(\\d+(?:\\.\\d{1,2})?)\\s*(s/|soles?|sol|pen|lucas?|dolares?|usd|\\$)",
)

/** Movimiento a partir de una frase como "registra un gasto de 25 soles en comida con Yape". */
internal fun parseVoiceDraft(text: String, nextId: Int, today: Int = currentDayIndex()): VoiceDraft? {
    val normalized = normalizeVoice(text)
    val withCurrency = AmountWithCurrency.find(normalized)
    // Números que no son fechas ("el 15", "día 3") ni horas.
    val numbers = Regex("(?<![\\w.])(\\d+(?:\\.\\d{1,2})?)(?![\\w.])").findAll(normalized)
        .filterNot { match ->
            val before = normalized.substring(0, match.range.first).trimEnd()
            before.endsWith(" el") || before.endsWith(" dia") || before == "el" || before.endsWith(" las")
        }
        .map { it.groupValues[1] }.distinct().toList()
    val amountText = withCurrency?.let { it.groupValues[1].ifBlank { it.groupValues[2] } } ?: numbers.lastOrNull() ?: return null
    val amount = amountText.toDoubleOrNull()?.takeIf { it > 0 && it.isFinite() } ?: return null

    val kind = movementKind(normalized)
    val incomeHint = kind.income > 0
    val expenseHint = kind.expense > 0
    val income = kind.isIncome
    val category = if (income) "Ingreso" else voiceCategory(normalized) ?: "Otros"
    val method = when {
        normalized.hasAny("yape", "yapee", "yapeo", "yapearon") -> "Yape"
        normalized.hasAny("plin", "plinee", "plinearon") -> "Plin"
        normalized.hasAny("efectivo", "cash", "en mano") -> "Efectivo"
        normalized.hasAny("tarjeta", "debito", "credito", "visa", "mastercard") -> "Tarjeta"
        normalized.hasAny("transferencia", "transferi", "transfirieron", "deposito") -> "Transferencia"
        else -> "Voz"
    }
    val dayOffset = when {
        normalized.hasAny("anteayer") -> 2
        normalized.hasAny("ayer") -> 1
        else -> 0
    }
    val date = civilDateFromEpochDays(today - dayOffset)
    val currency = withCurrency?.value?.let { if (Regex("dolar|usd|\\$").containsMatchIn(it)) "USD" else "PEN" } ?: "PEN"

    val doubts = buildList {
        if (withCurrency == null) add("No escuché la moneda")
        if (currency == "USD") add("Dijiste dólares; Dinex guarda en soles")
        if (numbers.size > 1) add("Escuché varios números")
        if (amount >= 500) add("Es un monto alto")
        if (dayOffset > 0) add("La fecha no es hoy")
        if (incomeHint && expenseHint) add("No quedó claro si es gasto o ingreso")
    }
    val movement = Movement(
        id = nextId,
        title = voiceTitle(text, income, category),
        category = category,
        amount = amount,
        income = income,
        day = date.day,
        method = method,
        month = date.month,
        year = date.year,
    )
    return VoiceDraft(movement, doubts)
}

/** Descripción breve: lo que va después de "en", "por" o "para" ("almuerzo", "trabajo"). */
private fun voiceTitle(text: String, income: Boolean, category: String): String {
    // Sin banderas en línea ni \p{L}: así la expresión también funciona en la web (JavaScript).
    val ignore = RegexOption.IGNORE_CASE
    val clean = text.trim().replace(Regex("^(?:(?:oye|hey|hola|ok)\\s+)?dinex[\\s,.:]*", ignore), "")
    val sentence = clean.replace(Regex("[¿?¡!,]"), " ").replace(Regex("\\.(?!\\d)"), " ").trim()
    // Lo que sigue a la ÚLTIMA preposición: "un gasto de 25 soles en comida" → "comida".
    val tail = Regex("\\b(?:en|para|por|de)\\s+", ignore).findAll(sentence).lastOrNull()
        ?.let { sentence.substring(it.range.last + 1) }.orEmpty()
    val stripped = tail
        .replace(Regex("\\b(con|por|en)\\s+(yape|plin|efectivo|tarjeta|transferencia)\\b.*", ignore), "")
        .replace(Regex("\\b(yape|plin|efectivo|tarjeta|transferencia|hoy|ayer|anteayer|soles?|sol|lucas?|d[oó]lares?)\\b", ignore), "")
        .replace(Regex("^\\s*(un|una|el|la|los|las|mi|mis)\\s+", ignore), "")
        .replace(Regex("\\d+(?:[.,]\\d+)?"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
    val generic = setOf("gasto", "ingreso", "comida", "gastos", "ingresos")
    return when {
        stripped.length >= 2 && stripped.lowercase() !in generic -> stripped.replaceFirstChar { it.uppercase() }.take(60)
        income -> "Ingreso por voz"
        category != "Otros" -> category
        else -> "Gasto por voz"
    }
}

private fun confirmationPrompt(draft: VoiceDraft): String {
    val item = draft.movement
    val type = if (item.income) "un ingreso" else "un gasto"
    val where = if (item.income) "" else " en ${item.category}"
    val day = if (item.day == civilDateFromEpochDays().day && item.month == civilDateFromEpochDays().month) "" else " del ${item.day}/${item.month}"
    return "¿Guardo $type de ${moneyPlain(item.amount)}$where$day? ${draft.doubts.first()}."
}

internal fun voiceSavedMessage(item: Movement): String =
    if (item.income) "Listo: ingreso de ${moneyPlain(item.amount)} guardado."
    else "Listo: gasto de ${moneyPlain(item.amount)} en ${item.category} guardado."

// ── Respuestas con datos reales ───────────────────────────────────────────────

private fun Movement.epochDay() = epochDaysOf(year, month, day)

/** Lunes = 0 … domingo = 6 (el 1 de enero de 1970 fue jueves). */
private fun weekday(epochDay: Int) = ((epochDay + 3) % 7 + 7) % 7

internal fun FinancialData.movementsIn(period: VoicePeriod, today: Int = currentDayIndex()): List<Movement> {
    val now = civilDateFromEpochDays(today)
    val monday = today - weekday(today)
    val lastMonth = if (now.month == 1) 12 to now.year - 1 else now.month - 1 to now.year
    return movements.filter { item ->
        when (period) {
            VoicePeriod.TODAY -> item.epochDay() == today
            VoicePeriod.YESTERDAY -> item.epochDay() == today - 1
            VoicePeriod.THIS_WEEK -> item.epochDay() in monday..today
            VoicePeriod.LAST_WEEK -> item.epochDay() in (monday - 7) until monday
            VoicePeriod.THIS_MONTH -> item.month == now.month && item.year == now.year
            VoicePeriod.LAST_MONTH -> item.month == lastMonth.first && item.year == lastMonth.second
            VoicePeriod.ALL -> true
        }
    }
}

private fun VoicePeriod.sentenceStart() = when (this) {
    VoicePeriod.ALL -> "En total"
    else -> label.replaceFirstChar { it.uppercase() }
}

internal fun answerVoiceQuery(data: FinancialData, query: VoiceQuery, today: Int = currentDayIndex(), variant: Int = 0): VoiceOutcome.Answer {
    return when (query) {
        is VoiceQuery.Spent -> {
            val items = data.movementsIn(query.period, today).filterNot { it.income }
                .filter { query.category == null || it.budgetCategory() == query.category }
            val total = items.sumOf { it.amount }
            when {
                query.category != null && total <= 0 -> VoiceOutcome.Answer("No tienes gastos en ${query.category} ${query.period.label}.")
                query.category != null -> VoiceOutcome.Answer("${query.period.sentenceStart()} gastaste ${moneyPlain(total)} en ${query.category}.")
                total <= 0 -> VoiceOutcome.Answer("No registraste gastos ${query.period.label}.")
                else -> {
                    val top = items.groupBy { it.budgetCategory() }.mapValues { (_, list) -> list.sumOf { it.amount } }.maxByOrNull { it.value }
                    val detail = top?.let { (name, value) ->
                        if (variant % 2 == 0) " Tu categoría con mayor gasto fue $name: ${moneyPlain(value)}." else " Donde más gastaste fue en $name (${moneyPlain(value)})."
                    }.orEmpty()
                    VoiceOutcome.Answer("${query.period.sentenceStart()} gastaste ${moneyPlain(total)}.$detail")
                }
            }
        }
        is VoiceQuery.Earned -> {
            val total = data.movementsIn(query.period, today).filter { it.income }.sumOf { it.amount }
            if (total <= 0) VoiceOutcome.Answer("No registraste ingresos ${query.period.label}.")
            else VoiceOutcome.Answer("${query.period.sentenceStart()} ingresaste ${moneyPlain(total)}.")
        }
        VoiceQuery.Balance -> {
            val balance = data.availableBalance()
            val goals = if (data.savings > 0) " Además, tienes ${moneyPlain(data.savings)} separados en tus metas." else ""
            if (data.movements.isEmpty()) VoiceOutcome.Answer("Aún no tienes movimientos registrados. Tu saldo disponible es ${moneyPlain(0.0)}.")
            else VoiceOutcome.Answer("Tienes ${moneyPlain(balance)} disponibles.$goals")
        }
        is VoiceQuery.TopExpenses -> {
            val top = data.movementsIn(query.period, today).filterNot { it.income }.sortedByDescending { it.amount }.take(3)
            if (top.isEmpty()) VoiceOutcome.Answer("No tienes gastos ${query.period.label}.")
            else VoiceOutcome.Answer(
                "Tus mayores gastos ${query.period.label}: " + top.joinToString(", ", limit = 3) { "${it.title} ${moneyPlain(it.amount)}" } + ".",
                top.map { "${it.title} · ${it.budgetCategory()} · ${moneyPlain(it.amount)}" },
            )
        }
        is VoiceQuery.Saved -> {
            val items = data.movementsIn(query.period, today)
            val income = items.filter { it.income }.sumOf { it.amount }
            val spent = items.filterNot { it.income }.sumOf { it.amount }
            val net = income - spent
            val goals = if (data.savings > 0) " En tus metas tienes ${moneyPlain(data.savings)} ahorrados en total." else ""
            when {
                income <= 0 && spent <= 0 -> VoiceOutcome.Answer("No tienes movimientos ${query.period.label}.$goals")
                net >= 0 -> VoiceOutcome.Answer("${query.period.sentenceStart()} ingresaste ${moneyPlain(income)} y gastaste ${moneyPlain(spent)}: te quedaron ${moneyPlain(net)}.$goals")
                else -> VoiceOutcome.Answer("${query.period.sentenceStart()} gastaste ${moneyPlain(-net)} más de lo que ingresaste.$goals")
            }
        }
        VoiceQuery.Recent -> {
            val recent = data.movements.sortedWith(compareByDescending<Movement> { it.epochDay() }.thenByDescending { it.id }).take(5)
            if (recent.isEmpty()) VoiceOutcome.Answer("Aún no tienes movimientos registrados.")
            else VoiceOutcome.Answer(
                "Estos son tus últimos ${recent.size} movimientos.",
                recent.map { item ->
                    val day = when (item.epochDay()) { today -> "Hoy"; today - 1 -> "Ayer"; else -> "${item.day}/${item.month}" }
                    "$day · ${item.title} · ${if (item.income) "+" else "−"}${moneyPlain(item.amount)}"
                },
            )
        }
    }
}
