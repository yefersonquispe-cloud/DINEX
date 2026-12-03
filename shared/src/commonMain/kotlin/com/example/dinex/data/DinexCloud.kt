package com.example.dinex

import kotlin.time.Clock
import kotlin.time.ExperimentalTime

// ═══════════════════════════════════════════════════════════════════════════
// FIREBASE
// Cuentas con Firebase Authentication y copia de los datos en Cloud Firestore.
// La clave web de Firebase viene de FIREBASE_WEB_API_KEY en local.properties
// y se genera durante la compilación. La seguridad depende de Authentication
// y de las reglas de Firestore
// (cada persona solo puede leer y escribir su propio documento users/{uid}).
// ═══════════════════════════════════════════════════════════════════════════
internal object FirebaseConfig {
    const val API_KEY = FIREBASE_WEB_API_KEY
    const val PROJECT_ID = "dinex-63ed4"
    const val GOOGLE_WEB_CLIENT_ID = "928396674848-lp2kictn2l63pmvqj338cthttbu5p9h1.apps.googleusercontent.com"
}

internal class CloudResponse(val status: Int, val body: String)

/** Petición HTTPS de cada plataforma. Lanza una excepción solo si no hubo conexión. */
internal expect suspend fun cloudRequest(method: String, url: String, body: String?, bearer: String?): CloudResponse

@OptIn(ExperimentalTime::class)
internal fun epochMillis(): Long = Clock.System.now().toEpochMilliseconds()

/** Error devuelto por Firebase (contraseña incorrecta, correo repetido, etc.). */
internal class CloudAuthException(val code: String) : Exception(code)

internal data class CloudSession(
    val uid: String,
    val email: String,
    val idToken: String,
    val refreshToken: String,
    val expiresAt: Long,
) {
    fun fresh(now: Long = epochMillis()) = idToken.isNotBlank() && now < expiresAt - 60_000
}

internal data class CloudProfile(
    val name: String,
    val email: String,
    val profile: String,
    val updatedAt: Long,
    /** Constancia del consentimiento (Ley N.° 29733): versión aceptada y cuándo. */
    val terms: TermsConsent? = null,
)

internal data class TermsConsent(val version: String, val acceptedAt: Long)

/** Resultado de entrar con Google; [isNewUser] indica que Firebase acaba de crear la cuenta. */
internal data class GoogleSignIn(val session: CloudSession, val name: String, val isNewUser: Boolean)

/** Consultas a Dinex IA hechas en un día (día = días desde 1970, según el equipo). */
internal data class AiUsage(val day: Int, val count: Int)

/** Motivos para reportar una respuesta de Dinex IA. */
internal enum class AiReportReason(val code: String, val label: String) {
    OFFENSIVE("ofensiva", "Ofensiva o irrespetuosa"),
    DANGEROUS("peligrosa", "Peligrosa o dañina"),
    WRONG("incorrecta", "Información financiera incorrecta"),
    OTHER("otra", "Otro motivo"),
}

/** Reporte de una respuesta concreta de Dinex IA: incluye el texto exacto que se reporta. */
internal data class AiReport(
    val id: String,
    val reason: String,
    val comment: String,
    val answer: String,
    val question: String,
    val engine: String,
    val createdAt: Long,
)

/** Reportes de IA que se piden y borran por vuelta, y vueltas máximas (hasta 10 000 reportes). */
private const val AI_REPORT_PAGE = 200
private const val MAX_AI_REPORT_PAGES = 50

internal class DinexCloud(
    private val apiKey: String = FirebaseConfig.API_KEY,
    private val projectId: String = FirebaseConfig.PROJECT_ID,
    private val http: suspend (String, String, String?, String?) -> CloudResponse = ::cloudRequest,
) {
    private val identity = "https://identitytoolkit.googleapis.com/v1/accounts"

    suspend fun signIn(email: String, password: String): CloudSession = authCall(
        "$identity:signInWithPassword?key=$apiKey",
        jsonObject("email" to email, "password" to password, "returnSecureToken" to true),
        email,
    )

    suspend fun signUp(email: String, password: String): CloudSession = authCall(
        "$identity:signUp?key=$apiKey",
        jsonObject("email" to email, "password" to password, "returnSecureToken" to true),
        email,
    )

    /** Cambia el token de Google por una sesión de Firebase y devuelve también el nombre de la cuenta. */
    suspend fun signInWithGoogle(token: GoogleIdentityToken): GoogleSignIn {
        val credential = if (token.isIdToken) "id_token" else "access_token"
        val body = jsonObject(
            "postBody" to "$credential=${token.value}&providerId=google.com",
            "requestUri" to "https://$projectId.firebaseapp.com",
            "returnSecureToken" to true,
            "returnIdpCredential" to true,
        )
        val json = parseObject(http("POST", "$identity:signInWithIdp?key=$apiKey", body, null))
        val name = json.text("displayName") ?: json.text("fullName") ?: ""
        return GoogleSignIn(sessionFrom(json, ""), name, json["isNewUser"] == true)
    }

    suspend fun refresh(session: CloudSession): CloudSession {
        val response = http("POST", "https://securetoken.googleapis.com/v1/token?key=$apiKey",
            jsonObject("grant_type" to "refresh_token", "refresh_token" to session.refreshToken), null)
        val json = parseObject(response)
        return session.copy(
            uid = json.text("user_id") ?: session.uid,
            idToken = json.text("id_token").orEmpty(),
            refreshToken = json.text("refresh_token") ?: session.refreshToken,
            expiresAt = epochMillis() + (json.text("expires_in")?.toLongOrNull() ?: 3600) * 1000,
        )
    }

    suspend fun sendEmailVerification(session: CloudSession) {
        parseObject(http("POST", "$identity:sendOobCode?key=$apiKey",
            jsonObject("requestType" to "VERIFY_EMAIL", "idToken" to session.idToken), null))
    }

    suspend fun sendPasswordReset(email: String) {
        parseObject(http("POST", "$identity:sendOobCode?key=$apiKey",
            jsonObject("requestType" to "PASSWORD_RESET", "email" to email), null))
    }

    suspend fun download(session: CloudSession): CloudProfile? {
        val response = http("GET", documentUrl(session.uid), null, session.idToken)
        if (response.status == 404) return null
        val fields = parseObject(response).obj("fields") ?: return null
        return CloudProfile(
            name = fields.obj("name")?.text("stringValue").orEmpty(),
            email = fields.obj("email")?.text("stringValue").orEmpty(),
            profile = fields.obj("profile")?.text("stringValue").orEmpty(),
            updatedAt = fields.obj("updatedAt")?.text("integerValue")?.toLongOrNull() ?: 0L,
            terms = fields.obj("termsVersion")?.text("stringValue")?.let { version ->
                TermsConsent(version, fields.obj("termsAcceptedAt")?.text("integerValue")?.toLongOrNull() ?: 0L)
            },
        )
    }

    /**
     * Sube el perfil. Con [mustExist] solo actualiza un documento que ya existe: así un equipo con
     * una sesión vieja no vuelve a crear los datos de una cuenta que se eliminó desde otro lugar.
     */
    suspend fun upload(session: CloudSession, profile: CloudProfile, mustExist: Boolean = false) {
        val body = "{\"fields\":{" +
            "\"name\":{\"stringValue\":${jsonString(profile.name)}}," +
            "\"email\":{\"stringValue\":${jsonString(profile.email)}}," +
            "\"profile\":{\"stringValue\":${jsonString(profile.profile)}}," +
            "\"updatedAt\":{\"integerValue\":\"${profile.updatedAt}\"}" +
            (profile.terms?.let { ",\"termsVersion\":{\"stringValue\":${jsonString(it.version)}},\"termsAcceptedAt\":{\"integerValue\":\"${it.acceptedAt}\"}" } ?: "") +
            "}}"
        // Solo se reemplazan estos campos; así no se borra el conteo de Dinex IA guardado aparte.
        val fields = listOf("name", "email", "profile", "updatedAt") + if (profile.terms != null) listOf("termsVersion", "termsAcceptedAt") else emptyList()
        val precondition = if (mustExist) "&currentDocument.exists=true" else ""
        parseObject(http("PATCH", documentUrl(session.uid) + updateMask(fields) + precondition, body, session.idToken))
    }

    /** Lee solo el conteo de Dinex IA (sin bajar todo el perfil). */
    suspend fun aiUsage(session: CloudSession): AiUsage? {
        val response = http("GET", documentUrl(session.uid) + "?mask.fieldPaths=aiDay&mask.fieldPaths=aiCount", null, session.idToken)
        if (response.status == 404) return null
        val fields = parseObject(response).obj("fields") ?: return null
        val day = fields.obj("aiDay")?.text("integerValue")?.toIntOrNull() ?: return null
        return AiUsage(day, fields.obj("aiCount")?.text("integerValue")?.toIntOrNull()?.coerceAtLeast(0) ?: 0)
    }

    /** Guarda el conteo de Dinex IA sin tocar el resto del documento. */
    suspend fun saveAiUsage(session: CloudSession, usage: AiUsage) {
        val body = "{\"fields\":{\"aiDay\":{\"integerValue\":\"${usage.day}\"},\"aiCount\":{\"integerValue\":\"${usage.count}\"}}}"
        parseObject(http("PATCH", documentUrl(session.uid) + updateMask(listOf("aiDay", "aiCount")), body, session.idToken))
    }

    private fun updateMask(fields: List<String>) = fields.joinToString("&", prefix = "?") { "updateMask.fieldPaths=$it" }

    /**
     * Reporte de una respuesta inapropiada de Dinex IA (política de contenido generado por IA de
     * Google Play). Se guarda en aiReports/{id}; la persona solo puede crearlo, nunca leer reportes.
     */
    suspend fun reportAiAnswer(session: CloudSession, report: AiReport) {
        val body = "{\"fields\":{" +
            "\"uid\":{\"stringValue\":${jsonString(session.uid)}}," +
            "\"reportId\":{\"stringValue\":${jsonString(report.id)}}," +
            "\"reason\":{\"stringValue\":${jsonString(report.reason)}}," +
            "\"comment\":{\"stringValue\":${jsonString(report.comment.take(500))}}," +
            "\"answer\":{\"stringValue\":${jsonString(report.answer.take(4_000))}}," +
            "\"question\":{\"stringValue\":${jsonString(report.question.take(500))}}," +
            "\"engine\":{\"stringValue\":${jsonString(report.engine)}}," +
            "\"createdAt\":{\"integerValue\":\"${report.createdAt}\"}" +
            "}}"
        val url = "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/aiReports?documentId=${report.id}"
        parseObject(http("POST", url, body, session.idToken))
    }

    /**
     * Derecho de cancelación. Primero se borra todo lo que necesita el UID (reportes de IA y el
     * documento users/{uid}) y solo al final la cuenta de Firebase Authentication: si algo falla
     * antes, la cuenta sigue existiendo y se puede volver a intentar sin dejar datos huérfanos.
     * [session] debe ser reciente (recién autenticada) para que Firebase acepte borrar la cuenta.
     */
    suspend fun deleteAccount(session: CloudSession) {
        deleteAiReports(session)
        deleteProfile(session)
        deleteAuthUser(session)
    }

    /** Borra el documento users/{uid}. Si ya no existe, no es un error. */
    suspend fun deleteProfile(session: CloudSession) {
        val removed = http("DELETE", documentUrl(session.uid), null, session.idToken)
        if (removed.status != 404) parseObject(removed)
    }

    /** Borra la cuenta de Firebase Authentication. Va siempre al final. */
    suspend fun deleteAuthUser(session: CloudSession) {
        parseObject(http("POST", "$identity:delete?key=$apiKey", jsonObject("idToken" to session.idToken), null))
    }

    /**
     * Borra los reportes de Dinex IA de esta cuenta. Las reglas solo dejan ver y borrar los
     * reportes cuyo campo uid es el de la persona, así que nunca toca los de otra cuenta.
     * Devuelve cuántos se borraron.
     */
    suspend fun deleteAiReports(session: CloudSession): Int {
        val prefix = "projects/$projectId/databases/(default)/documents/aiReports/"
        val query = "{\"structuredQuery\":{" +
            "\"from\":[{\"collectionId\":\"aiReports\"}]," +
            "\"where\":{\"fieldFilter\":{\"field\":{\"fieldPath\":\"uid\"},\"op\":\"EQUAL\",\"value\":{\"stringValue\":${jsonString(session.uid)}}}}," +
            "\"select\":{\"fields\":[{\"fieldPath\":\"__name__\"}]}," +
            "\"limit\":$AI_REPORT_PAGE}}"
        var deleted = 0
        repeat(MAX_AI_REPORT_PAGES) {
            val response = http("POST", "$documentsUrl:runQuery", query, session.idToken)
            if (response.status !in 200..299) parseObject(response)
            val rows = runCatching { parseJson(response.body) as? List<*> }.getOrNull()
                ?: throw CloudAuthException("INVALID_RESPONSE")
            val names = rows.mapNotNull { ((it as? Map<*, *>)?.get("document") as? Map<*, *>)?.get("name") as? String }
            names.forEach { name ->
                // Solo documentos de aiReports de este proyecto, nunca otra ruta.
                if (!name.startsWith(prefix) || '/' in name.removePrefix(prefix)) throw CloudAuthException("INVALID_RESPONSE")
                val removed = http("DELETE", "https://firestore.googleapis.com/v1/$name", null, session.idToken)
                if (removed.status != 404) parseObject(removed)
            }
            deleted += names.size
            if (names.size < AI_REPORT_PAGE) return deleted
        }
        throw CloudAuthException("TOO_MANY_REPORTS")
    }

    /** Métodos con los que la persona puede volver a confirmar su identidad ("password", "google.com"). */
    suspend fun signInMethods(session: CloudSession): Set<String> {
        val json = parseObject(http("POST", "$identity:lookup?key=$apiKey", jsonObject("idToken" to session.idToken), null))
        val user = (json["users"] as? List<*>)?.firstOrNull() as? Map<*, *> ?: throw CloudAuthException("USER_NOT_FOUND")
        val methods = (user["providerUserInfo"] as? List<*>).orEmpty()
            .mapNotNull { (it as? Map<*, *>)?.get("providerId") as? String }.toMutableSet()
        if (user["passwordHash"] != null) methods += "password"
        return methods
    }

    private val documentsUrl get() = "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents"

    private fun documentUrl(uid: String) =
        "https://firestore.googleapis.com/v1/projects/$projectId/databases/(default)/documents/users/$uid"

    private suspend fun authCall(url: String, body: String, email: String): CloudSession =
        sessionFrom(parseObject(http("POST", url, body, null)), email)

    private fun sessionFrom(json: Map<String, Any?>, email: String): CloudSession {
        return CloudSession(
            uid = json.text("localId").orEmpty(),
            email = json.text("email") ?: email,
            idToken = json.text("idToken").orEmpty(),
            refreshToken = json.text("refreshToken").orEmpty(),
            expiresAt = epochMillis() + (json.text("expiresIn")?.toLongOrNull() ?: 3600) * 1000,
        ).also { if (it.uid.isBlank() || it.idToken.isBlank()) throw CloudAuthException("INVALID_RESPONSE") }
    }

    private fun parseObject(response: CloudResponse): Map<String, Any?> {
        val json = runCatching { parseJson(response.body) as? Map<String, Any?> }.getOrNull() ?: emptyMap()
        if (response.status !in 200..299) {
            val error = json.obj("error")
            // securetoken devuelve "error" como texto; identitytoolkit y Firestore como objeto.
            // Firebase Auth manda un código ("INVALID_PASSWORD"); Firestore, una frase y el código en "status".
            val message = error?.text("message")?.substringBefore(" ")?.substringBefore(":")
            val firebaseCode = message?.takeIf { it.isNotBlank() && it.all { c -> c.isUpperCase() || c.isDigit() || c == '_' } }
            val code = firebaseCode ?: error?.text("status") ?: message ?: json.text("error") ?: "HTTP_${response.status}"
            throw CloudAuthException(code.substringBefore(" ").substringBefore(":"))
        }
        return json
    }
}

/** Mensajes simples en español para los errores de Firebase. */
internal fun cloudErrorMessage(code: String): String = when (code) {
    "INVALID_LOGIN_CREDENTIALS", "INVALID_PASSWORD", "EMAIL_NOT_FOUND", "INVALID_EMAIL" -> "Correo o contraseña incorrectos."
    "EMAIL_EXISTS" -> "Ya existe una cuenta con este correo. Inicia sesión."
    "USER_DISABLED" -> "Esta cuenta fue desactivada."
    "TOO_MANY_ATTEMPTS_TRY_LATER" -> "Demasiados intentos. Espera unos minutos y vuelve a intentarlo."
    "WEAK_PASSWORD", "PASSWORD_DOES_NOT_MEET_REQUIREMENTS" -> "La contraseña no es segura. Revisa los requisitos."
    "OPERATION_NOT_ALLOWED", "CONFIGURATION_NOT_FOUND" -> "El inicio de sesión no está disponible por ahora."
    "GOOGLE_NOT_CONFIGURED" -> "Google no aceptó esta versión de DINEX. Entra con tu correo mientras lo solucionamos."
    "GOOGLE_NO_ACCOUNT" -> "No pudimos abrir Google en este momento. Inténtalo de nuevo o entra con tu correo."
    "GOOGLE_NOT_READY" -> "Google todavía está cargando. Espera unos segundos e inténtalo de nuevo."
    "GOOGLE_POPUP_ERROR" -> "No se pudo abrir la ventana de Google. Permite ventanas emergentes e inténtalo otra vez."
    "GOOGLE_CREDENTIAL_INVALID", "INVALID_IDP_RESPONSE", "INVALID_ID_TOKEN" -> "No pudimos verificar tu cuenta de Google. Inténtalo otra vez."
    "FEDERATED_USER_ID_ALREADY_LINKED", "NEED_CONFIRMATION" -> "Este correo ya tiene una cuenta. Inicia sesión con el método que usaste antes."
    "PERMISSION_DENIED" -> "Firebase no permitió borrar tus datos. Inténtalo más tarde o escribe a dinex401@gmail.com."
    "TOO_MANY_REPORTS" -> "No pudimos terminar de borrar tus reportes de Dinex IA. Escribe a dinex401@gmail.com."
    else -> "No pudimos conectar con tu cuenta. Inténtalo otra vez."
}

/** Errores que significan que la sesión guardada ya no sirve y hay que volver a entrar. */
internal fun sessionRevoked(code: String) = code in setOf(
    "TOKEN_EXPIRED", "USER_DISABLED", "USER_NOT_FOUND", "INVALID_REFRESH_TOKEN", "INVALID_ID_TOKEN", "PROJECT_NUMBER_MISMATCH",
)

// ── JSON (el lector está en MarketData.kt) ───────────────────────────────────
@Suppress("UNCHECKED_CAST")
private fun Map<String, Any?>.obj(key: String) = this[key] as? Map<String, Any?>
private fun Map<String, Any?>.text(key: String) = when (val value = this[key]) {
    is String -> value
    is Number, is Boolean -> value.toString()
    else -> null
}

internal fun jsonString(value: String): String = buildString {
    append('"')
    value.forEach { char ->
        when {
            char == '"' -> append("\\\"")
            char == '\\' -> append("\\\\")
            char == '\n' -> append("\\n")
            char == '\r' -> append("\\r")
            char == '\t' -> append("\\t")
            char < ' ' -> append("\\u").append(char.code.toString(16).padStart(4, '0'))
            else -> append(char)
        }
    }
    append('"')
}

private fun jsonObject(vararg pairs: Pair<String, Any>): String = pairs.joinToString(",", "{", "}") { (key, value) ->
    jsonString(key) + ":" + if (value is String) jsonString(value) else value.toString()
}
