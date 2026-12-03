package com.example.dinex

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.advanceUntilIdle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CloudSyncTest {
    private val goal = SavingsGoal(1, "Viaje", 500.0, 120.0, "imagen-grande")
    private val data = FinancialData(
        movements = listOf(Movement(1, "Almuerzo \"menú\"", "Comida", 18.5, false, 3, "Yape")),
        savings = 120.0, goals = listOf(goal), goalName = "Viaje", goalTarget = 500.0, goalArtwork = "imagen-grande",
    )

    @Test fun cloudCopyLeavesOutHeavyArtwork() {
        val text = cloudProfileText(data)
        assertTrue("imagen-grande" !in text)
        val restored = unpackProfileOrNull(text)!!
        assertEquals(data.movements, restored.movements)
        assertEquals("", restored.goals.single().artwork)
    }

    @Test fun cloudCopyKeepsBirthday() {
        val text = cloudProfileText(data.copy(birthDate = "1998-07-28"))
        assertEquals("1998-07-28", unpackProfileOrNull(text)?.birthDate)
    }

    @Test fun downloadKeepsLocalArtwork() {
        val cloud = unpackProfileOrNull(cloudProfileText(data))!!
        val merged = mergeCloudProfile(cloud, data)
        assertEquals("imagen-grande", merged.goals.single().artwork)
        assertEquals("imagen-grande", merged.goalArtwork)
    }

    @Test fun brokenCloudDataIsIgnored() {
        assertNull(unpackProfileOrNull("basura"))
        assertNull(unpackProfileOrNull(null))
        assertNull(unpackProfileOrNull(packProfile(data).replaceFirst("1:5", "1:7")))
    }

    @Test fun profileWithBrokenInnerRowsIsUnreadable() {
        val complete = data.copy(
            reminders = listOf(PaymentReminder(1, "Renta", "Mañana", 50.0)),
            categoryBudgets = mapOf("Comida" to 50.0),
        )
        val raw = packProfile(complete)
        assertNull(unpackProfileOrNull(raw.replaceFirst("m4|1|", "m4|x|")))
        assertNull(unpackProfileOrNull(raw.replaceFirst("1|Renta", "x|Renta")))
        assertNull(unpackProfileOrNull(raw.replaceFirst("4:50.0", "4:oops")))
        assertNull(unpackProfileOrNull(raw.replaceFirst("1:1", "1:x")))
        val yupay = packProfile(FinancialData(yupay = YupaySettings(saved = mapOf(1 to 120L))))
        assertNull(unpackProfileOrNull(yupay.replaceFirst("3:120", "3:bad")))
    }

    @Test fun jsonTextSurvivesRoundTrip() {
        val original = "línea 1\nComillas \" y \\ barra\ttab"
        assertEquals(original, parseJson(jsonString(original)))
    }

    @Test fun firebaseErrorsUseSimpleSpanish() {
        assertEquals("Correo o contraseña incorrectos.", cloudErrorMessage("INVALID_LOGIN_CREDENTIALS"))
        assertTrue(sessionRevoked("TOKEN_EXPIRED"))
    }

    @Test fun googleCredentialCreatesFirebaseSession() = kotlinx.coroutines.test.runTest {
        var requestBody = ""
        val cloud = DinexCloud(http = { method, url, body, _ ->
            assertEquals("POST", method)
            assertTrue(url.contains("signInWithIdp"))
            requestBody = body.orEmpty()
            CloudResponse(200, """{"localId":"uid-1","email":"persona@gmail.com","displayName":"Ana Quispe","idToken":"firebase-token","refreshToken":"refresh","expiresIn":"3600"}""")
        })
        val (session, name, isNew) = cloud.signInWithGoogle(GoogleIdentityToken("google-token", true))
        assertEquals(false, isNew)
        assertTrue(requestBody.contains("id_token=google-token&providerId=google.com"))
        assertEquals("Ana Quispe", name)
        assertEquals("uid-1", session.uid)
        assertEquals("firebase-token", session.idToken)
    }

    @Test fun aiUsageIsStoredApartFromTheProfile() = kotlinx.coroutines.test.runTest {
        val requests = mutableListOf<Triple<String, String, String>>()
        val cloud = DinexCloud(http = { method, url, body, _ ->
            requests += Triple(method, url, body.orEmpty())
            if (method == "GET") CloudResponse(200, """{"fields":{"aiDay":{"integerValue":"20500"},"aiCount":{"integerValue":"2"}}}""")
            else CloudResponse(200, "{}")
        })
        val session = CloudSession("uid-1", "qa@dinex.test", "token", "refresh", Long.MAX_VALUE)
        assertEquals(AiUsage(20500, 2), cloud.aiUsage(session))
        assertTrue(requests.last().second.endsWith("?mask.fieldPaths=aiDay&mask.fieldPaths=aiCount"))

        cloud.saveAiUsage(session, AiUsage(20500, 3))
        val save = requests.last()
        assertTrue(save.second.endsWith("?updateMask.fieldPaths=aiDay&updateMask.fieldPaths=aiCount"))
        assertTrue("\"aiCount\":{\"integerValue\":\"3\"}" in save.third && "profile" !in save.third)

        // Subir el perfil no debe borrar el conteo: solo reemplaza sus propios campos.
        cloud.upload(session, CloudProfile("Ana", "qa@dinex.test", "perfil", 10L))
        assertTrue(requests.last().second.endsWith("?updateMask.fieldPaths=name&updateMask.fieldPaths=email&updateMask.fieldPaths=profile&updateMask.fieldPaths=updatedAt"))
    }

    @Test fun aiUsageMergeKeepsTheHighestCountOfTheLatestDay() {
        val store = object : DinexStore {
            val values = mutableMapOf<String, String>()
            override fun get(key: String) = values[key]
            override fun put(key: String, value: String?) { if (value == null) values.remove(key) else values[key] = value }
        }
        val repo = DinexRepository(store, migrateLegacy = false)
        repo.recordAiQuery("qa@dinex.test", today = 100)
        repo.mergeAiUsage("qa@dinex.test", AiUsage(100, 3))   // se usó 3 veces en otro equipo
        assertEquals(3, repo.aiQueriesToday("qa@dinex.test", 100))
        repo.mergeAiUsage("qa@dinex.test", AiUsage(100, 1))   // un dato viejo no baja el conteo
        assertEquals(3, repo.aiQueriesToday("qa@dinex.test", 100))
        repo.mergeAiUsage("qa@dinex.test", AiUsage(99, 0))    // un día anterior no cuenta
        assertEquals(3, repo.aiQueriesToday("qa@dinex.test", 100))
        repo.mergeAiUsage("qa@dinex.test", AiUsage(101, 1))   // día nuevo
        assertEquals(1, repo.aiQueriesToday("qa@dinex.test", 101))
    }

    private class MemoryStore : DinexStore {
        val values = mutableMapOf<String, String>()
        override fun get(key: String) = values[key]
        override fun put(key: String, value: String?) { if (value == null) values.remove(key) else values[key] = value }
    }

    private object FakeGoogle : GoogleIdentity {
        override val available = true
        override suspend fun requestToken() = GoogleIdentityToken("google-token", true)
    }

    /** Firebase de mentira: [hasProfile] indica si la cuenta ya existía. */
    private class GoogleFixture(hasProfile: Boolean) {
        val requests = mutableListOf<Pair<String, String>>()
        val store = MemoryStore()
        val cloud = DinexCloud(http = { method, url, body, _ ->
            requests += method to url + " " + body.orEmpty()
            when {
                "signInWithIdp" in url -> CloudResponse(200, """{"localId":"uid-1","email":"ana@gmail.com","displayName":"Ana","idToken":"t","refreshToken":"r","expiresIn":"3600","isNewUser":${!hasProfile}}""")
                method == "GET" && !hasProfile -> CloudResponse(404, "{}")
                method == "GET" -> CloudResponse(200, """{"fields":{"name":{"stringValue":"Ana"},"email":{"stringValue":"ana@gmail.com"},"profile":{"stringValue":${jsonString(cloudProfileText(FinancialData(onboardingCompleted = true)))}},"updatedAt":{"integerValue":"5"},"termsVersion":{"stringValue":"2026-01-a"},"termsAcceptedAt":{"integerValue":"7"}}}""")
                else -> CloudResponse(200, "{}")
            }
        })
        val model = DinexViewModel(DinexRepository(store, migrateLegacy = false), cloud)
    }

    private fun googleTest(block: suspend kotlinx.coroutines.test.TestScope.() -> Unit) = kotlinx.coroutines.test.runTest {
        kotlinx.coroutines.Dispatchers.setMain(kotlinx.coroutines.test.UnconfinedTestDispatcher(testScheduler))
        try { block() } finally { kotlinx.coroutines.Dispatchers.resetMain() }
    }

    @Test fun existingGoogleAccountEntersWithoutAskingForTermsAgain() = googleTest {
        val fixture = GoogleFixture(hasProfile = true)
        fixture.model.signInWithGoogle(FakeGoogle)
        assertEquals("ana@gmail.com", fixture.model.state.value.email)
        assertEquals(false, fixture.model.state.value.googleTermsRequired)
        // Se conserva la constancia original: entrar no cuenta como una nueva aceptación.
        assertEquals("2026-01-a", DinexRepository(fixture.store, migrateLegacy = false).termsConsent("ana@gmail.com")?.version)
    }

    @Test fun newGoogleAccountMustAcceptTermsBeforeEntering() = googleTest {
        val fixture = GoogleFixture(hasProfile = false)
        fixture.model.signInWithGoogle(FakeGoogle)
        assertNull(fixture.model.state.value.email)
        assertTrue(fixture.model.state.value.googleTermsRequired)
        fixture.model.acceptGoogleTerms()
        assertEquals("ana@gmail.com", fixture.model.state.value.email)
        assertEquals(false, fixture.model.state.value.googleTermsRequired)
        assertEquals(DinexLegal.VERSION, DinexRepository(fixture.store, migrateLegacy = false).termsConsent("ana@gmail.com")?.version)
        assertTrue(fixture.requests.any { it.first == "PATCH" && "termsVersion" in it.second })
    }

    @Test fun decliningTermsRemovesTheNewGoogleAccount() = googleTest {
        val fixture = GoogleFixture(hasProfile = false)
        fixture.model.signInWithGoogle(FakeGoogle)
        fixture.model.declineGoogleTerms()
        assertNull(fixture.model.state.value.email)
        assertEquals(false, fixture.model.state.value.googleTermsRequired)
        assertTrue(fixture.requests.any { ":delete" in it.second })
    }

    @Test fun termsAcceptedInTheFormAreNotAskedTwice() = googleTest {
        val fixture = GoogleFixture(hasProfile = false)
        fixture.model.signInWithGoogle(FakeGoogle, acceptedTerms = true)
        assertEquals("ana@gmail.com", fixture.model.state.value.email)
        assertEquals(false, fixture.model.state.value.googleTermsRequired)
    }

    /** Firebase de mentira que permite simular cortes de internet y respuestas de error. */
    private class CloudFixture(googleName: String = "Ana", private val profileExists: Boolean = true,
                               resumeProfile: FinancialData? = null) {
        var offline = resumeProfile != null
        var resetError = false
        var deleteError: String? = null
        /** La cuenta se eliminó desde otro equipo: el documento ya no existe y la sesión no se renueva. */
        var deletedElsewhere = false
        /** Cuenta de Google que elige la persona al confirmar (otra cuenta = otro uid). */
        var googleUid = "uid-1"
        /** Rutas que devuelve la búsqueda de reportes de IA. */
        var reportNames = listOf("projects/dinex-63ed4/databases/(default)/documents/aiReports/r1")
        var remoteAt = 5L
        var remote = FinancialData(onboardingCompleted = true)
        var remoteText: String? = null
        val requests = mutableListOf<Pair<String, String>>()
        val store = MemoryStore()
        private val account = """"localId":"uid-1","email":"ana@gmail.com","idToken":"t","refreshToken":"r","expiresIn":"3600""""
        val cloud = DinexCloud(projectId = "dinex-63ed4", http = { method, url, body, _ ->
            if (offline) throw IllegalStateException("sin internet")
            requests += method to url + " " + body.orEmpty()
            when {
                "signInWithPassword" in url && "Mala" in body.orEmpty() -> CloudResponse(400, """{"error":{"message":"INVALID_LOGIN_CREDENTIALS"}}""")
                "signInWithPassword" in url -> CloudResponse(200, "{$account}")
                "signInWithIdp" in url -> CloudResponse(200, """{${account.replace("uid-1", googleUid)},"displayName":"$googleName","isNewUser":${!profileExists}}""")
                "securetoken" in url && deletedElsewhere -> CloudResponse(400, """{"error":"INVALID_REFRESH_TOKEN"}""")
                "securetoken" in url -> CloudResponse(200, """{"user_id":"uid-1","id_token":"t2","refresh_token":"r","expires_in":"3600"}""")
                "accounts:lookup" in url -> CloudResponse(200, """{"users":[{"localId":"uid-1","passwordHash":"x","providerUserInfo":[{"providerId":"password"},{"providerId":"google.com"}]}]}""")
                ":runQuery" in url -> CloudResponse(200, reportNames.joinToString(",", "[", "]") { """{"document":{"name":"$it"}}""" }.takeIf { reportNames.isNotEmpty() } ?: """[{"readTime":"2026-11-19T00:00:00Z"}]""")
                "sendOobCode" in url && resetError -> CloudResponse(400, """{"error":{"message":"EMAIL_NOT_FOUND"}}""")
                "accounts:delete" in url && deleteError != null -> CloudResponse(400, """{"error":{"message":"$deleteError"}}""")
                deletedElsewhere && (method == "GET" || "currentDocument.exists" in url) ->
                    CloudResponse(404, """{"error":{"code":404,"message":"No document to update","status":"NOT_FOUND"}}""")
                method == "GET" && !profileExists -> CloudResponse(404, "{}")
                method == "GET" -> CloudResponse(200, """{"fields":{"name":{"stringValue":"Ana"},"email":{"stringValue":"ana@gmail.com"},"profile":{"stringValue":${jsonString(remoteText ?: cloudProfileText(remote))}},"updatedAt":{"integerValue":"$remoteAt"}}}""")
                else -> CloudResponse(200, "{}")
            }
        })
        val repository = DinexRepository(store, migrateLegacy = false)
        init {
            if (resumeProfile != null) {
                repository.saveAccounts(listOf(UserAccount("Ana", "ana@gmail.com", "cloud:uid-1")))
                repository.saveProfile("ana@gmail.com", resumeProfile, epochMillis() + 60_000)
                repository.setSession("ana@gmail.com")
                repository.setCloudSession(CloudSession("uid-1", "ana@gmail.com", "", "r", 0))
            }
        }
        val model = DinexViewModel(repository, cloud)
    }

    @Test fun acceptingTermsCanBeRetriedAfterLosingConnection() = googleTest {
        val fixture = CloudFixture(profileExists = false)
        fixture.model.signInWithGoogle(FakeGoogle)
        fixture.offline = true
        fixture.model.acceptGoogleTerms()
        assertNull(fixture.model.state.value.email)
        assertTrue(fixture.model.state.value.googleTermsRequired)
        assertTrue(fixture.model.state.value.authError != null)
        fixture.offline = false
        fixture.model.acceptGoogleTerms()
        assertEquals("ana@gmail.com", fixture.model.state.value.email)
    }

    @Test fun passwordResetNeverRevealsWhetherAnEmailIsRegistered() = googleTest {
        val fixture = CloudFixture().apply { resetError = true }
        fixture.model.sendPasswordReset("nadie@gmail.com")
        assertNull(fixture.model.state.value.authError)
        assertTrue(fixture.model.state.value.authNotice.orEmpty().startsWith("Si nadie@gmail.com tiene una cuenta"))
    }

    @Test fun changesMadeOutsideTheAppReachTheCloudWhenReturning() = googleTest {
        val fixture = CloudFixture()
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        val voice = Movement(1, "Por voz", "Comida", 10.0, false, 1, "Voz")
        fixture.repository.saveProfile("ana@gmail.com", fixture.model.state.value.data.copy(movements = listOf(voice)))
        fixture.requests.clear()
        fixture.model.refreshProfile()
        assertTrue(fixture.requests.any { it.first == "PATCH" && "Por voz" in it.second })
    }

    @Test fun changesFromAnotherDeviceArriveWhenReturningToTheApp() = googleTest {
        val fixture = CloudFixture()
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        fixture.remote = FinancialData(onboardingCompleted = true, movements = listOf(Movement(9, "Desde la web", "Otros", 7.0, false, 1, "Yape")))
        fixture.remoteAt = epochMillis() + 60_000
        fixture.model.refreshProfile()
        assertEquals("Desde la web", fixture.model.state.value.data.movements.single().title)
    }

    @Test fun unreadableCloudProfileKeepsLocalDataAndBlocksUploads() = googleTest {
        val fixture = CloudFixture()
        val email = "ana@gmail.com"
        val local = data.copy(goalArtwork = "")
        fixture.repository.saveAccounts(listOf(UserAccount("Ana", email, "cloud:uid-1")))
        fixture.repository.saveProfile(email, local)
        fixture.remoteText = "datos de una versión nueva"
        fixture.model.signIn(email, "Clave123!")
        assertEquals(local, fixture.repository.profile(email))
        assertEquals("No pudimos leer tus datos de la nube. Actualiza Dinex para no perderlos.", fixture.model.state.value.message)
        fixture.model.setDailyLimit(60f)
        advanceUntilIdle()
        assertTrue(fixture.requests.none { it.first == "PATCH" })
    }

    @Test fun emptyLocalProfileAdoptsFullCloudProfileEvenWhenLocalIsNewer() = googleTest {
        val fixture = CloudFixture()
        val email = "ana@gmail.com"
        fixture.remote = data.copy(goalArtwork = "")
        fixture.repository.saveAccounts(listOf(UserAccount("Ana", email, "cloud:uid-1")))
        fixture.repository.saveProfile(email, FinancialData(), epochMillis() + 60_000)
        fixture.model.signIn(email, "Clave123!")
        assertEquals(data.movements, fixture.repository.profile(email).movements)
        assertTrue(fixture.requests.none { it.first == "PATCH" })
    }

    @Test fun firstSyncMergesMissingCloudMovementsBeforeUpload() = googleTest {
        val localOnly = data.movements.single().copy(id = 2, title = "Solo local")
        val fixture = CloudFixture(resumeProfile = FinancialData(movements = listOf(localOnly)))
        fixture.remote = data.copy(movements = listOf(data.movements.single().copy(id = 1, title = "Solo nube")))
        fixture.offline = false
        fixture.model.setDailyLimit(60f)
        advanceUntilIdle()
        val movements = fixture.repository.profile("ana@gmail.com").movements
        assertEquals(listOf("Solo nube", "Solo local"), movements.map { it.title })
        assertEquals(2, movements.map { it.id }.distinct().size)
        assertTrue(movements.last().id > 2)
        val get = fixture.requests.indexOfFirst { it.first == "GET" }
        val patch = fixture.requests.indexOfFirst { it.first == "PATCH" }
        assertTrue(get in 0 until patch)
        assertTrue("Solo nube" in fixture.requests[patch].second && "Solo local" in fixture.requests[patch].second)
    }

    @Test fun logoutChecksCloudBeforeUploadingPendingChange() = googleTest {
        val localOnly = data.movements.single().copy(id = 2, title = "Solo local")
        val fixture = CloudFixture(resumeProfile = FinancialData(movements = listOf(localOnly)))
        fixture.remote = data.copy(movements = listOf(data.movements.single().copy(title = "Solo nube")))
        fixture.offline = false
        fixture.model.setDailyLimit(60f)
        fixture.model.logout()
        advanceUntilIdle()
        assertEquals(listOf("Solo nube", "Solo local"), fixture.repository.profile("ana@gmail.com").movements.map { it.title })
        val get = fixture.requests.indexOfFirst { it.first == "GET" }
        val patch = fixture.requests.indexOfFirst { it.first == "PATCH" }
        assertTrue(get in 0 until patch)
    }

    @Test fun deliberateDeleteAfterCloudCheckIsUploaded() = googleTest {
        // Ya se comparó con la nube al entrar: borrar el último movimiento es decisión del usuario.
        val fixture = CloudFixture()
        fixture.remote = data.copy(goalArtwork = "")
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        fixture.model.deleteMovement(data.movements.single())
        advanceUntilIdle()
        assertTrue(fixture.repository.profile("ana@gmail.com").movements.isEmpty())
        assertTrue(fixture.requests.any { it.first == "PATCH" })
    }

    @Test fun unreadableLocalProfileIsPreservedWhenCloudHasNoProfile() = googleTest {
        val fixture = CloudFixture(profileExists = false)
        val email = "ana@gmail.com"
        val raw = "999999:incomplete"
        fixture.repository.saveAccounts(listOf(UserAccount("Ana", email, "cloud:uid-1")))
        fixture.store.put("profile:$email", raw)
        fixture.model.signIn(email, "Clave123!")
        assertEquals(raw, fixture.store.get("profile:$email"))
        assertTrue(fixture.requests.none { it.first == "PATCH" })
    }

    @Test fun validCloudProfileReplacesUnreadableLocalAfterBackingItUp() = googleTest {
        val fixture = CloudFixture()
        val email = "ana@gmail.com"
        val raw = "999999:incomplete"
        fixture.remote = data.copy(goalArtwork = "")
        fixture.repository.saveAccounts(listOf(UserAccount("Ana", email, "cloud:uid-1")))
        fixture.store.put("profile:$email", raw)
        fixture.model.signIn(email, "Clave123!")
        assertEquals(raw, fixture.repository.lastProfileBackup(email))
        assertEquals(data.movements, fixture.repository.profile(email).movements)
        assertTrue(fixture.requests.none { it.first == "PATCH" })
    }

    private fun CloudFixture.indexOf(method: String, part: String) = requests.indexOfFirst { it.first == method && part in it.second }

    @Test fun deletingTheAccountConfirmsIdentityAndDeletesReportsProfileAndAccountInOrder() = googleTest {
        val fixture = CloudFixture()
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        fixture.requests.clear()
        var result: String? = "pendiente"
        fixture.model.deleteAccount("Clave123!", null) { result = it }
        assertNull(result)
        val reauth = fixture.indexOf("POST", "signInWithPassword")
        val report = fixture.indexOf("DELETE", "aiReports/r1")
        val profile = fixture.indexOf("DELETE", "documents/users/uid-1")
        val account = fixture.indexOf("POST", "accounts:delete")
        assertTrue(reauth in 0 until report && report < profile && profile < account, "Orden: ${fixture.requests.map { it.first }}")
        assertTrue(fixture.requests[fixture.indexOf("POST", ":runQuery")].second.contains("\"stringValue\":\"uid-1\""))
        assertNull(fixture.model.state.value.email)
        val local = DinexRepository(fixture.store, migrateLegacy = false)
        assertTrue(local.accounts().none { it.email == "ana@gmail.com" })
        assertNull(local.cloudSession())
        assertEquals(FinancialData(), local.profile("ana@gmail.com"))
    }

    @Test fun wrongPasswordDeletesNothing() = googleTest {
        val fixture = CloudFixture()
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        fixture.requests.clear()
        var result: String? = null
        fixture.model.deleteAccount("Mala", null) { result = it }
        assertEquals("La contraseña no es correcta.", result)
        assertTrue(fixture.requests.none { it.first == "DELETE" || "accounts:delete" in it.second })
        assertEquals("ana@gmail.com", fixture.model.state.value.email)
    }

    @Test fun withoutInternetNothingIsDeleted() = googleTest {
        val fixture = CloudFixture()
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        fixture.offline = true
        var result: String? = null
        fixture.model.deleteAccount("Clave123!", null) { result = it }
        assertTrue(result.orEmpty().contains("internet"))
        assertEquals("ana@gmail.com", fixture.model.state.value.email)
        assertTrue(DinexRepository(fixture.store, migrateLegacy = false).accounts().any { it.email == "ana@gmail.com" })
    }

    @Test fun ifTheAccountCannotBeDeletedItsCloudCopyReturns() = googleTest {
        val fixture = CloudFixture().apply { deleteError = "INTERNAL_ERROR" }
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        fixture.requests.clear()
        var result: String? = null
        fixture.model.deleteAccount("Clave123!", null) { result = it }
        assertTrue(result.orEmpty().contains("Tu cuenta no se eliminó"))
        assertEquals("ana@gmail.com", fixture.model.state.value.email)
        assertTrue(fixture.indexOf("PATCH", "documents/users/uid-1") > fixture.indexOf("DELETE", "documents/users/uid-1"))
    }

    @Test fun confirmingWithAnotherGoogleAccountDeletesNothing() = googleTest {
        val fixture = CloudFixture().apply { googleUid = "uid-2" }
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        fixture.requests.clear()
        var result: String? = null
        fixture.model.deleteAccount(null, FakeGoogle) { result = it }
        assertTrue(result.orEmpty().contains("Esa no es la cuenta"))
        assertTrue(fixture.requests.none { it.first == "DELETE" })
        assertEquals("ana@gmail.com", fixture.model.state.value.email)
    }

    @Test fun reportsOutsideTheAiReportsCollectionAreNeverDeleted() = googleTest {
        val fixture = CloudFixture().apply { reportNames = listOf("projects/dinex-63ed4/databases/(default)/documents/users/uid-2") }
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        fixture.requests.clear()
        var result: String? = null
        fixture.model.deleteAccount("Clave123!", null) { result = it }
        assertTrue(result != null)
        assertTrue(fixture.requests.none { it.first == "DELETE" && "users/uid-2" in it.second })
        assertTrue(fixture.requests.none { "accounts:delete" in it.second })
    }

    @Test fun deleteMethodsComeFromFirebase() = googleTest {
        val fixture = CloudFixture()
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        var methods: Set<String>? = null
        fixture.model.loadDeleteMethods { found, _ -> methods = found }
        assertEquals(setOf("password", "google.com"), methods)
    }

    @Test fun anotherDeviceForgetsAnAccountDeletedElsewhere() = googleTest {
        val fixture = CloudFixture()
        fixture.model.signIn("ana@gmail.com", "Clave123!")
        fixture.deletedElsewhere = true
        fixture.requests.clear()
        fixture.model.refreshProfile()
        // No vuelve a crear el documento en la nube y borra la copia de este equipo.
        assertTrue(fixture.requests.none { it.first == "PATCH" && "currentDocument.exists" !in it.second })
        assertNull(fixture.model.state.value.email)
        assertTrue(DinexRepository(fixture.store, migrateLegacy = false).accounts().none { it.email == "ana@gmail.com" })
    }

    @Test fun veryLongGoogleNamesFitTheCloudRules() = googleTest {
        val fixture = CloudFixture(googleName = "A".repeat(120), profileExists = false)
        fixture.model.signInWithGoogle(FakeGoogle, acceptedTerms = true)
        val upload = fixture.requests.first { it.first == "PATCH" }.second
        assertTrue("A".repeat(80) in upload && "A".repeat(81) !in upload)
    }
}
