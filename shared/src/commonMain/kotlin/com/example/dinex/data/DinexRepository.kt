package com.example.dinex

import kotlin.math.roundToLong

internal interface DinexStore {
    fun get(key: String): String?
    fun put(key: String, value: String?)
}

internal object PlatformDinexStore : DinexStore {
    override fun get(key: String) = readLocalValue(key)
    override fun put(key: String, value: String?) = writeLocalValue(key, value)
}

internal data class FinancialData(
    val movements: List<Movement> = emptyList(),
    val reminders: List<PaymentReminder> = emptyList(),
    val savings: Double = 0.0,
    val streak: Int = 0,
    val streakDay: Int? = null,
    val goalName: String = "",
    val goalTarget: Double = 0.0,
    val dailyLimit: Float = 45f,
    val onboardingCompleted: Boolean = false,
    val categoryBudgets: Map<String, Double> = emptyMap(),
    val goalArtwork: String = "",
    val goals: List<SavingsGoal> = emptyList(),
    val nextGoalId: Int = 1,
    val yupay: YupaySettings = YupaySettings(),
    val birthDate: String = "",
    val transitFare: TransitFareConfig? = null,
)

internal fun FinancialData.isEssentiallyEmpty(): Boolean = movements.isEmpty() && goals.isEmpty() &&
    reminders.isEmpty() && savings == 0.0 && categoryBudgets.isEmpty() && goalTarget == 0.0

internal data class SavingsGoal(val id: Int, val name: String, val target: Double, val saved: Double = 0.0, val artwork: String = "")

/** Legacy accounts retain their original reserved money until their first goal action. */
internal fun FinancialData.savingGoals(): List<SavingsGoal> = goals.ifEmpty {
    if (savings > 0 || goalName.isNotBlank()) listOf(SavingsGoal(1, goalName.ifBlank { "Mi ahorro" }, goalTarget, savings, goalArtwork)) else emptyList()
}

/** The stored streak only lives while the last saving was today or yesterday; after a missed day it is 0. */
internal fun FinancialData.activeStreak(today: Int = currentDayIndex()): Int =
    if (streakDay == today || streakDay == today - 1) streak else 0

/** Lo que la alcancía Yupay aportó a las metas que siguen existiendo (nunca más de lo que tiene cada meta). */
internal fun FinancialData.yupaySavedTotal(): Double =
    savingGoals().sumOf { goal -> minOf((yupay.saved[goal.id] ?: 0L) / 100.0, goal.saved).coerceAtLeast(0.0) }

/** Las monedas de la alcancía no salen del saldo: solo se descuenta lo que la persona separó desde Dinex. */
internal fun FinancialData.availableBalance(): Double =
    movements.sumOf { if (it.income) it.amount else -it.amount } - (savings - yupaySavedTotal())

/**
 * Versiones anteriores registraban las monedas de la alcancía como ingresos ("yupay:<id>").
 * Se quitan de los movimientos y su monto pasa a contarse como aporte de la alcancía a las metas,
 * así el saldo disponible y el avance de cada meta no cambian.
 */
internal fun FinancialData.withoutYupayMovements(): FinancialData {
    val old = movements.filter { it.income && it.method == "Alcancía Yupay" && it.location.startsWith("yupay:") }
    if (old.isEmpty()) return this
    var pending = (old.sumOf { it.amount } * 100).roundToLong()
    val saved = yupay.saved.toMutableMap()
    val goals = savingGoals()
    for (goal in goals.sortedBy { if (it.id == yupay.goalId) 0 else 1 }) {
        if (pending <= 0) break
        val room = (goal.saved * 100).roundToLong() - (saved[goal.id] ?: 0L)
        val add = minOf(pending, room).coerceAtLeast(0L)
        if (add > 0) { saved[goal.id] = (saved[goal.id] ?: 0L) + add; pending -= add }
    }
    return copy(movements = movements - old.toSet(), yupay = yupay.copy(saved = saved))
}

/** Each profile is one atomic SQLite row, preventing partial saves and account mixing. */
internal class DinexRepository(
    private val store: DinexStore = PlatformDinexStore,
    migrateLegacy: Boolean = true,
) {
    init {
        if (migrateLegacy && store.get("migration_v2") == null) {
            val accounts = decodeAccounts(loadSavedAccounts())
            saveAccounts(accounts)
            val email = loadSavedEmail()
            store.put("session", email.orEmpty())
            if (email != null && store.get(profileKey(email)) == null) {
                saveProfile(email, FinancialData(
                    movements = decodeMovements(loadSavedMovements()),
                    reminders = decodeReminders(loadSavedReminders()),
                    savings = loadSavedSavings() ?: 0.0,
                    streak = loadSavedStreak() ?: 0,
                    streakDay = loadSavedStreakDay(),
                    goalName = loadSavedGoalName().orEmpty(),
                    goalTarget = loadSavedGoalTarget() ?: 0.0,
                    onboardingCompleted = loadSavedOnboardingCompleted(),
                ))
            }
            store.put("migration_v2", "complete")
        }
    }

    fun accounts(): List<UserAccount> = decodeAccounts(store.get("accounts_v2"))
    fun saveAccounts(accounts: List<UserAccount>) = store.put("accounts_v2", encodeAccounts(accounts))
    fun session(): String? = store.get("session")?.takeIf { it.isNotBlank() }
    fun setSession(email: String?) = store.put("session", email.orEmpty())
    fun profile(email: String): FinancialData = unpackProfile(store.get(profileKey(email)))
    fun profileOrNull(email: String): FinancialData? = unpackProfileOrNull(store.get(profileKey(email)))
    fun profileReadable(email: String): Boolean = store.get(profileKey(email))?.let { unpackProfileOrNull(it) != null } ?: true
    fun lastProfileBackup(email: String): String? = store.get(backupKey(email))
    fun saveProfile(email: String, data: FinancialData, updatedAt: Long = epochMillis()) {
        val previous = store.get(profileKey(email))
        val oldData = unpackProfileOrNull(previous)
        // Guarda el texto anterior si no se puede leer o si desaparecen muchos movimientos.
        if (previous != null && (oldData == null || oldData.movements.isNotEmpty() &&
                    (data.movements.isEmpty() || oldData.movements.size - data.movements.size > 3))) {
            val backup = unpackProfileOrNull(store.get(backupKey(email)))
            if (backup == null || (oldData != null && oldData.movements.size >= backup.movements.size))
                store.put(backupKey(email), previous)
        }
        store.put(profileKey(email), packProfile(data))
        store.put("profile_at:" + email.trim().lowercase(), updatedAt.toString())
    }
    /** Momento del último cambio local; 0 si el perfil nunca se guardó en este equipo. */
    fun profileUpdatedAt(email: String): Long = store.get("profile_at:" + email.trim().lowercase())?.toLongOrNull()
        ?: if (store.get(profileKey(email)) != null) 1L else 0L
    fun termsConsent(email: String): TermsConsent? = store.get("terms:" + email.trim().lowercase())
        ?.split('|')?.takeIf { it.size == 2 }?.let { TermsConsent(it[0], it[1].toLongOrNull() ?: 0L) }
    fun setTermsConsent(email: String, consent: TermsConsent?) =
        store.put("terms:" + email.trim().lowercase(), consent?.let { "${it.version}|${it.acceptedAt}" })
    /** Consultas a Dinex IA que esta cuenta hizo hoy. Al cambiar el día vuelve a 0. */
    fun aiQueriesToday(email: String, today: Int = currentDayIndex()): Int =
        store.get("ai_usage:" + email.trim().lowercase())?.split('|')
            ?.takeIf { it.size == 2 && it[0].toIntOrNull() == today }?.get(1)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
    fun recordAiQuery(email: String, today: Int = currentDayIndex()) =
        store.put("ai_usage:" + email.trim().lowercase(), "$today|${aiQueriesToday(email, today) + 1}")
    /** Día y cantidad guardados en este equipo, o null si nunca usó Dinex IA. */
    fun aiUsage(email: String): AiUsage? = store.get("ai_usage:" + email.trim().lowercase())?.split('|')
        ?.takeIf { it.size == 2 }?.let { parts -> parts[0].toIntOrNull()?.let { AiUsage(it, parts[1].toIntOrNull()?.coerceAtLeast(0) ?: 0) } }
    /** Combina con el conteo de la nube: gana el día más reciente y, si es el mismo día, la cantidad mayor. */
    fun mergeAiUsage(email: String, remote: AiUsage) {
        val local = aiUsage(email)
        val merged = when {
            local == null || remote.day > local.day -> remote
            remote.day == local.day -> AiUsage(local.day, maxOf(local.count, remote.count))
            else -> return
        }
        store.put("ai_usage:" + email.trim().lowercase(), "${merged.day}|${merged.count}")
    }
    /** Borra todo lo que este equipo guarda de una cuenta. */
    fun forgetAccount(email: String) {
        val key = email.trim().lowercase()
        listOf(profileKey(email), backupKey(email), "profile_at:$key", "avatar:$key", "terms:$key", "ai_usage:$key").forEach { store.put(it, null) }
        saveAccounts(accounts().filterNot { it.email == key })
    }
    /** Sesión de Firebase (uid, correo y token de renovación). Nunca se guarda la contraseña. */
    fun cloudSession(): CloudSession? {
        val fields = store.get("cloud_session")?.split('|')?.takeIf { it.size == 3 && it.none(String::isBlank) } ?: return null
        return CloudSession(uid = fields[0], email = fields[1], idToken = "", refreshToken = fields[2], expiresAt = 0)
    }
    fun setCloudSession(session: CloudSession?) =
        store.put("cloud_session", session?.let { "${it.uid}|${it.email}|${it.refreshToken}" })
    // Clave nueva: la anterior podía quedar activada sin querer desde el botón de la entrada.
    fun reduceMotion(): Boolean = store.get("reduce_motion_v2") == "true"
    fun setReduceMotion(value: Boolean) = store.put("reduce_motion_v2", value.toString())
    fun largeText(): Boolean = store.get("large_text") == "true"
    fun setLargeText(value: Boolean) = store.put("large_text", value.toString())
    fun budgetAlertsEnabled(): Boolean = store.get("alert_budget") != "false"
    fun setBudgetAlertsEnabled(value: Boolean) = store.put("alert_budget", value.toString())
    fun saveReminderEnabled(): Boolean = store.get("save_reminder") != "false"
    fun setSaveReminderEnabled(value: Boolean) = store.put("save_reminder", value.toString())
    fun saveReminderHour(): Int = store.get("save_reminder_hour")?.toIntOrNull()?.takeIf { it in 0..23 } ?: 20
    fun setSaveReminderHour(hour: Int) = store.put("save_reminder_hour", hour.coerceIn(0, 23).toString())
    fun darkMode(): Boolean = store.get("theme_dark") == "true"
    fun setDarkMode(value: Boolean) = store.put("theme_dark", value.toString())
    /** Idioma elegido en el perfil (es, en o qu). */
    fun language(): String? = store.get("language_v1")
    fun setLanguage(code: String) = store.put("language_v1", code)
    fun widgetPrivate(): Boolean = store.get("widget_private") == "true"
    fun setWidgetPrivate(value: Boolean) = store.put("widget_private", value.toString())
    fun profilePhoto(email: String): String = store.get("avatar:${email.trim().lowercase()}").orEmpty()
    fun setProfilePhoto(email: String, encoded: String?) = store.put("avatar:${email.trim().lowercase()}", encoded)
    fun birthdayDeferredDay(email: String): Int? = store.get("birthday_deferred:${email.trim().lowercase()}")?.toIntOrNull()
    fun deferBirthday(email: String, day: Int = currentDayIndex()) = store.put("birthday_deferred:${email.trim().lowercase()}", day.toString())
    fun birthdayShownDay(email: String): Int? = store.get("birthday_shown:${email.trim().lowercase()}")?.toIntOrNull()
    fun markBirthdayShown(email: String, day: Int = currentDayIndex()) = store.put("birthday_shown:${email.trim().lowercase()}", day.toString())
    fun challengeClosedDay(email: String, theme: String): Int? = store.get("challenge_closed:${email.trim().lowercase()}:$theme")?.toIntOrNull()
    fun closeChallenge(email: String, theme: String, day: Int = currentDayIndex()) = store.put("challenge_closed:${email.trim().lowercase()}:$theme", day.toString())

    private fun profileKey(email: String) = "profile:" + email.trim().lowercase()
    private fun backupKey(email: String) = "profile_backup:" + email.trim().lowercase()
}

private fun packFields(fields: List<String>): String = fields.joinToString("") { "${it.length}:$it" }

/** Campo final del bloque de presupuestos: el lector anterior ignora el elemento suelto. */
private fun packYupay(settings: YupaySettings): List<String> =
    if (!settings.linked && settings.goal == null && settings.goalId == null && settings.lastCoinId < 0 && settings.saved.isEmpty()) emptyList()
    else listOf("yupay:v2:" + packFields(listOf(
        settings.linked.toString(), settings.goal?.name.orEmpty(), settings.goal?.targetCents?.toString().orEmpty(),
        settings.goalId?.toString().orEmpty(), settings.lastCoinId.toString(),
    ) + if (settings.saved.isEmpty()) emptyList() else listOf(packFields(settings.saved.entries.flatMap { listOf(it.key.toString(), it.value.toString()) }))))

private fun unpackYupay(raw: String?): YupaySettings {
    val fields = unpackFields(raw).orEmpty()
    val last = fields.lastOrNull().orEmpty()
    if (fields.size % 2 != 1 || !(last.startsWith("yupay:v1:") || last.startsWith("yupay:v2:"))) return YupaySettings()
    val values = unpackFields(last.drop(9)) ?: return YupaySettings()
    if (values.size != 3 && values.size != 5 && values.size != 6) return YupaySettings()
    val goal = values[2].toIntOrNull()?.takeIf { it > 0 }?.let { target ->
        values[1].takeIf { it.isNotBlank() && it.length <= 40 }?.let { YupayGoal(it, target) }
    }
    return YupaySettings(
        linked = values[0] == "true", goal = goal,
        goalId = values.getOrNull(3)?.toIntOrNull()?.takeIf { it > 0 },
        lastCoinId = values.getOrNull(4)?.toIntOrNull()?.coerceAtLeast(-1) ?: -1,
        saved = unpackFields(values.getOrNull(5)).orEmpty().chunked(2).mapNotNull { pair ->
            val id = pair[0].toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
            val cents = pair.getOrNull(1)?.toLongOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
            id to cents
        }.toMap(),
    )
}

private fun unpackFields(raw: String?): List<String>? {
    if (raw == null) return null
    val result = mutableListOf<String>()
    var cursor = 0
    while (cursor < raw.length) {
        val end = raw.indexOf(':', cursor)
        if (end < 0) return null
        val length = raw.substring(cursor, end).toIntOrNull() ?: return null
        if (length < 0 || length > raw.length - end - 1) return null
        cursor = end + 1
        result.add(raw.substring(cursor, cursor + length))
        cursor += length
    }
    return result
}

// Sin pasaje se sigue escribiendo la versión 5, así las versiones anteriores de la app
// (web publicada, compilaciones ya instaladas) pueden leer el perfil sin descartarlo.
internal fun packProfile(data: FinancialData): String = packFields(listOf(
    if (data.transitFare == null) "5" else "6", encodeMovements(data.movements), encodeReminders(data.reminders),
    data.savings.toString(), data.streak.toString(), data.streakDay?.toString().orEmpty(),
    data.goalName, data.goalTarget.toString(), data.dailyLimit.toString(),
    data.onboardingCompleted.toString(),
    packFields(data.categoryBudgets.entries.flatMap { listOf(it.key, it.value.toString()) } + packYupay(data.yupay)), data.goalArtwork,
    packFields(data.goals.map { packFields(listOf(it.id.toString(), it.name, it.target.toString(), it.saved.toString(), it.artwork)) }),
    data.nextGoalId.toString(), data.birthDate,
) + listOfNotNull(data.transitFare?.let { packFields(listOf(it.city, it.fare.toString(), it.halfFare.toString(), it.useHalf.toString())) }))

internal fun unpackProfile(raw: String?): FinancialData = unpackProfileOrNull(raw) ?: FinancialData()

/** Un id repetido en datos antiguos cerraría la lista de movimientos: el repetido recibe uno libre. */
private fun List<Movement>.withUniqueIds(): List<Movement> {
    val used = mutableSetOf<Int>()
    var next = (maxOfOrNull { it.id } ?: 0) + 1
    return map { item -> if (used.add(item.id)) item else item.copy(id = next++) }
}

/** null cuando el texto no es un perfil válido (por ejemplo, datos dañados en la nube). */
internal fun unpackProfileOrNull(raw: String?): FinancialData? {
    val fields = unpackFields(raw) ?: return null
    if (!(fields.size == 10 && fields[0] == "2") && !(fields.size == 12 && fields[0] == "3") && !(fields.size == 14 && fields[0] == "4") && !(fields.size == 15 && fields[0] == "5") && !(fields.size == 16 && fields[0] == "6")) return null
    // Una fila dañada no debe desaparecer al comparar con la nube.
    fun rowCount(value: String) = if (value.isEmpty()) 0 else value.lines().size
    if (decodeMovements(fields[1]).size != rowCount(fields[1]) || decodeReminders(fields[2]).size != rowCount(fields[2])) return null
    val budgets = if (fields.size > 10) unpackFields(fields[10]) ?: return null else emptyList()
    val yupayRow = budgets.lastOrNull()?.takeIf { it.startsWith("yupay:") }
    val budgetRows = if (budgets.lastOrNull()?.startsWith("yupay:") == true) budgets.dropLast(1) else budgets
    if (budgetRows.size % 2 != 0 || budgetRows.chunked(2).any { it[1].toDoubleOrNull()?.let { amount -> amount.isFinite() && amount >= 0 } != true }) return null
    if (yupayRow != null) {
        if (!(yupayRow.startsWith("yupay:v1:") || yupayRow.startsWith("yupay:v2:"))) return null
        val values = unpackFields(yupayRow.drop(9)) ?: return null
        if (values.size != 3 && values.size != 5 && values.size != 6) return null
        if (values[0].toBooleanStrictOrNull() == null) return null
        val saved = values.getOrNull(5)?.let { unpackFields(it) ?: return null }.orEmpty()
        if (saved.size % 2 != 0 || saved.chunked(2).any { pair ->
                pair[0].toIntOrNull()?.let { it > 0 } != true || pair[1].toLongOrNull()?.let { it > 0 } != true
            }) return null
    }
    val goalRows = if (fields.size > 12) unpackFields(fields[12]) ?: return null else emptyList()
    if (fields.size > 15 && unpackFields(fields[15])?.size != 4) return null
    val decoded = FinancialData(
        movements = decodeMovements(fields[1]).withUniqueIds(),
        reminders = decodeReminders(fields[2]),
        savings = fields[3].toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: 0.0,
        streak = fields[4].toIntOrNull()?.coerceAtLeast(0) ?: 0,
        streakDay = fields[5].toIntOrNull(),
        goalName = fields[6],
        goalTarget = fields[7].toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: 0.0,
        dailyLimit = fields[8].toFloatOrNull()?.takeIf { it.isFinite() }?.coerceIn(20f, 120f) ?: 45f,
        onboardingCompleted = fields[9] == "true",
        categoryBudgets = unpackFields(fields.getOrNull(10)).orEmpty().chunked(2).mapNotNull { pair ->
            pair.getOrNull(1)?.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }?.let { pair[0] to it }
        }.toMap(),
        goalArtwork = fields.getOrNull(11).orEmpty(),
        goals = unpackFields(fields.getOrNull(12)).orEmpty().mapNotNull { rawGoal ->
            val goal = unpackFields(rawGoal) ?: return@mapNotNull null
            if (goal.size != 5) return@mapNotNull null
            val id = goal[0].toIntOrNull()?.takeIf { it > 0 } ?: return@mapNotNull null
            val target = goal[2].toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: return@mapNotNull null
            val saved = goal[3].toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 } ?: return@mapNotNull null
            SavingsGoal(id, goal[1], target, saved, goal[4])
        }.distinctBy { it.id },
        nextGoalId = fields.getOrNull(13)?.toIntOrNull()?.coerceAtLeast(1) ?: 1,
        yupay = unpackYupay(fields.getOrNull(10)),
        birthDate = fields.getOrNull(14).orEmpty(),
        transitFare = unpackFields(fields.getOrNull(15))?.takeIf { it.size == 4 }?.let { fare ->
            val city = fare[0].takeIf { name -> transitFareCities.any { it.name == name } } ?: return@let null
            val full = fare[1].toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 } ?: return@let null
            val half = fare[2].toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 } ?: return@let null
            val useHalf = fare[3].toBooleanStrictOrNull() ?: return@let null
            TransitFareConfig(city, full, half, useHalf)
        },
    ).withoutYupayMovements()
    if (decoded.goals.size != goalRows.size || decoded.categoryBudgets.size != budgetRows.size / 2) return null
    if (fields.size > 15 && decoded.transitFare == null) return null
    return decoded
}

/** Copia para la nube: sin ilustraciones de metas (pesan mucho y Firestore admite hasta 1 MB por documento). */
internal fun cloudProfileText(data: FinancialData): String =
    packProfile(data.copy(goalArtwork = "", goals = data.goals.map { it.copy(artwork = "") }))

/** Al bajar datos de la nube, conserva las ilustraciones que ya estaban en este equipo. */
internal fun mergeCloudProfile(cloud: FinancialData, local: FinancialData): FinancialData {
    val art = local.goals.associate { it.id to it.artwork }
    val goals = cloud.goals.map { goal -> if (goal.artwork.isBlank()) goal.copy(artwork = art[goal.id].orEmpty()) else goal }
    val lastArtwork = goals.lastOrNull { it.name == cloud.goalName }?.artwork ?: local.goalArtwork.takeIf { local.goalName == cloud.goalName }.orEmpty()
    return cloud.copy(goals = goals, goalArtwork = cloud.goalArtwork.ifBlank { lastArtwork })
}
