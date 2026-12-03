package com.example.dinex

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class MemoryDinexStore : DinexStore {
    private val values = mutableMapOf<String, String>()
    override fun get(key: String) = values[key]
    override fun put(key: String, value: String?) { if (value == null) values.remove(key) else values[key] = value }
}

class DinexViewModelTest {
    private fun repository(store: DinexStore = MemoryDinexStore()) = DinexRepository(store, migrateLegacy = false)
    private fun account(email: String = "qa@dinex.test") = UserAccount("Persona de prueba", email, "digest")
    private fun expense(id: Int = 1) = Movement(id, "Almuerzo", "Comida", 20.0, false, 2, "Efectivo")

    @Test fun newAccountStartsAtZeroAndOnboardsOnce() {
        val model = DinexViewModel(repository())
        model.createAccount(account())
        assertTrue(model.state.value.initialBalanceRequired)
        assertTrue(model.state.value.data.movements.isEmpty())
        assertEquals(0.0, model.state.value.data.savings)
        model.setInitialBalance(150.0)
        model.setInitialBalance(150.0)
        assertFalse(model.state.value.initialBalanceRequired)
        assertEquals(1, model.state.value.data.movements.size)
        assertEquals(150.0, model.state.value.data.movements.single().amount)
    }

    @Test fun aiAssistantAllowsThreeQueriesPerUserPerDay() {
        val store = MemoryDinexStore()
        val repo = repository(store)
        val model = DinexViewModel(repo)
        model.createAccount(account())
        assertEquals(DAILY_AI_QUERIES, model.aiQueriesLeft())
        repeat(3) { model.recordAiQuery() }
        assertEquals(0, model.aiQueriesLeft())
        // Otra cuenta en el mismo equipo tiene sus propias consultas.
        model.logout()
        model.createAccount(account("other@dinex.test"))
        assertEquals(3, model.aiQueriesLeft())
        // Al día siguiente se renuevan.
        assertEquals(3, repo.aiQueriesToday("qa@dinex.test", currentDayIndex()))
        assertEquals(0, repo.aiQueriesToday("qa@dinex.test", currentDayIndex() + 1))
        // El conteo sigue al volver a abrir la app.
        assertEquals(3, repository(store).aiQueriesToday("QA@dinex.test"))
    }

    @Test fun profilesStayIsolatedAndSurviveRecreation() {
        val store = MemoryDinexStore()
        val model = DinexViewModel(repository(store))
        model.createAccount(account())
        model.setInitialBalance(100.0)
        model.saveMovement(expense(model.nextMovementId()))
        model.logout()
        model.createAccount(account("other@dinex.test"))
        assertTrue(model.state.value.data.movements.isEmpty())
        model.logout()
        model.authenticate("qa@dinex.test")
        assertEquals(2, model.state.value.data.movements.size)
        assertEquals(expense(2), DinexViewModel(repository(store)).state.value.data.movements.first())
        model.logout()
        assertNull(DinexViewModel(repository(store)).state.value.email)
    }

    @Test fun importUsesUniqueIdsAndRejectsInvalidAmounts() {
        val model = DinexViewModel(repository())
        model.createAccount(account())
        model.saveMovement(expense(12))
        model.importMovements(listOf(expense(), expense(), expense().copy(amount = Double.NaN)))
        assertEquals(listOf(13, 14, 12), model.state.value.data.movements.map { it.id })
        model.saveMovement(expense().copy(amount = -2.0))
        assertEquals(3, model.state.value.data.movements.size)
    }

    @Test fun appWritesPreserveVoiceSavesAndUndosFromTheSameProfile() {
        val store = MemoryDinexStore()
        val appRepository = repository(store)
        val serviceRepository = repository(store)
        val model = DinexViewModel(appRepository)
        model.createAccount(account())
        model.saveMovement(expense(1))
        val email = "qa@dinex.test"
        val voice = Movement(2, "Pasaje · Arequipa", "Transporte", 1.30, false, 2, "Efectivo")

        // The service saves while the app's ViewModel still has only movement 1.
        serviceRepository.saveProfile(email, serviceRepository.profile(email).let {
            it.copy(movements = listOf(voice) + it.movements)
        })
        model.setDailyLimit(60f)
        assertEquals(listOf(2, 1), appRepository.profile(email).movements.map { it.id })

        // The service undoes movement 2 while the ViewModel still displays it.
        serviceRepository.saveProfile(email, serviceRepository.profile(email).let {
            it.copy(movements = it.movements.filterNot { movement -> movement.id == 2 })
        })
        model.setDailyLimit(70f)
        assertEquals(listOf(1), appRepository.profile(email).movements.map { it.id })

        // A new app movement based on a stale nextId must not replace the service's movement.
        serviceRepository.saveProfile(email, serviceRepository.profile(email).let {
            it.copy(movements = listOf(voice) + it.movements)
        })
        model.saveMovement(expense(2).copy(title = "Desde la app"))
        assertEquals(listOf("Desde la app", "Pasaje · Arequipa", "Almuerzo"),
            appRepository.profile(email).movements.map { it.title })
        assertEquals(3, appRepository.profile(email).movements.map { it.id }.distinct().size)

        val halfFare = voice.copy(id = 4, title = "Medio pasaje · Arequipa", amount = 0.50)
        serviceRepository.saveProfile(email, serviceRepository.profile(email).let {
            it.copy(movements = listOf(halfFare) + it.movements)
        })
        model.deleteMovement(expense(1))
        assertEquals(listOf("Medio pasaje · Arequipa", "Desde la app", "Pasaje · Arequipa"),
            appRepository.profile(email).movements.map { it.title })
    }

    @Test fun streakIsZeroOnceADayIsMissed() {
        val data = FinancialData(streak = 7, streakDay = 100)
        assertEquals(7, data.activeStreak(today = 100))
        assertEquals(7, data.activeStreak(today = 101))
        assertEquals(0, data.activeStreak(today = 102))
        assertEquals(0, FinancialData(streak = 3).activeStreak(today = 5))
    }

    @Test fun savingsCountConsecutiveDaysNotDeposits() {
        val model = DinexViewModel(repository())
        model.createAccount(account())
        model.setInitialBalance(200.0)
        val saving = SavingEntry(10.0, "Celular", 100.0)
        model.saveSaving(saving, today = 100)
        model.saveSaving(saving, today = 100)
        assertEquals(1, model.state.value.data.streak)
        model.saveSaving(saving, today = 101)
        assertEquals(2, model.state.value.data.streak)
        model.saveSaving(saving, today = 104)
        assertEquals(1, model.state.value.data.streak)
        assertEquals(40.0, model.state.value.data.savings)
    }

    @Test fun eachNewStreakMedalIsCelebratedOnce() {
        val model = DinexViewModel(repository())
        model.createAccount(account())
        model.setInitialBalance(500.0)
        val saving = SavingEntry(1.0, "Monedas", 0.0)
        model.saveSaving(saving, today = 1)
        assertEquals("Cobre", model.state.value.levelCelebration?.name)
        model.dismissCelebrations()
        for (day in 2..7) model.saveSaving(saving, today = day)
        assertEquals(null, model.state.value.levelCelebration)
        model.saveSaving(saving, today = 8)
        assertEquals("Plata", model.state.value.levelCelebration?.name)
        model.dismissCelebrations()
        model.saveSaving(saving, today = 8)
        assertEquals(null, model.state.value.levelCelebration)
    }

    @Test fun reachingGoalCelebratesOnceAndInvalidSavingsDoNotPersist() {
        val model = DinexViewModel(repository())
        model.createAccount(account())
        model.setInitialBalance(200.0)
        model.saveSaving(SavingEntry(100.0, "Celular", 100.0), 100)
        assertTrue(model.state.value.goalCelebration)
        model.dismissCelebrations()
        model.saveSaving(SavingEntry(5.0, "Celular", 100.0), 100)
        assertFalse(model.state.value.goalCelebration)
        model.saveSaving(SavingEntry(Double.POSITIVE_INFINITY, "Celular", 100.0), 101)
        assertEquals(105.0, model.state.value.data.savings)
    }

    @Test fun reminderToExpenseIsAtomicAndCannotBeDuplicated() {
        val model = DinexViewModel(repository())
        model.createAccount(account())
        val reminder = PaymentReminder(1, "Internet", "Mañana", 50.0)
        model.saveReminder(reminder)
        model.resolveReminder(reminder, true)
        model.resolveReminder(reminder, true)
        assertTrue(model.state.value.data.reminders.isEmpty())
        assertEquals(1, model.state.value.data.movements.size)
        assertEquals(50.0, model.state.value.data.movements.single().amount)
    }

    @Test fun preferencesAndComplexGoalTextSurviveRestart() {
        val store = MemoryDinexStore()
        val repo = repository(store)
        val data = FinancialData(goalName = "Meta: Perú | viaje\n2027 🎉", savings = 12.5, dailyLimit = 90f)
        repo.saveProfile("qa@dinex.test", data)
        assertEquals(data, repository(store).profile("qa@dinex.test"))
        repo.setReduceMotion(true)
        repo.setLargeText(true)
        assertTrue(repository(store).reduceMotion())
        assertTrue(repository(store).largeText())
    }

    @Test fun corruptedProfileFallsBackSafely() {
        val store = MemoryDinexStore()
        store.put("profile:qa@dinex.test", "999999:incomplete")
        val repo = repository(store)
        assertEquals(FinancialData(), repo.profile("qa@dinex.test"))
        assertFalse(repo.profileReadable("qa@dinex.test"))
        assertNull(repo.profileOrNull("qa@dinex.test"))
    }

    @Test fun largeMovementReductionKeepsThePreviousRawProfile() {
        val repo = repository()
        val email = "qa@dinex.test"
        val full = FinancialData(movements = (1..5).map(::expense))
        repo.saveProfile(email, full)
        repo.saveProfile(email, full.copy(movements = full.movements.take(1)))
        assertEquals(full, unpackProfileOrNull(repo.lastProfileBackup(email)))
        repo.saveProfile(email, FinancialData())
        assertEquals(5, unpackProfileOrNull(repo.lastProfileBackup(email))?.movements?.size)
    }

    @Test fun unreadableBackupCanBeReplaced() {
        val store = MemoryDinexStore()
        val repo = repository(store)
        val email = "qa@dinex.test"
        val full = FinancialData(movements = (1..5).map(::expense))
        repo.saveProfile(email, full)
        store.put("profile_backup:$email", "roto")
        repo.saveProfile(email, FinancialData())
        assertEquals(full, unpackProfileOrNull(repo.lastProfileBackup(email)))
    }

    @Test fun readableBackupSurvivesUnreadablePreviousProfile() {
        val store = MemoryDinexStore()
        val repo = repository(store)
        val email = "qa@dinex.test"
        val full = FinancialData(movements = (1..5).map(::expense))
        repo.saveProfile(email, full)
        repo.saveProfile(email, FinancialData())
        store.put("profile:$email", "roto")
        repo.saveProfile(email, FinancialData())
        assertEquals(full, unpackProfileOrNull(repo.lastProfileBackup(email)))
    }

    @Test fun savingReservesAvailableMoneyWithoutInflatingExpenses() {
        val store = MemoryDinexStore()
        val model = DinexViewModel(repository(store))
        model.createAccount(account()); model.setInitialBalance(100.0)
        assertTrue(model.saveSaving(SavingEntry(30.0, "Viaje", 100.0)))
        assertEquals(70.0, model.state.value.data.availableBalance())
        assertEquals(0, model.state.value.data.movements.count { !it.income })
        assertFalse(model.saveSaving(SavingEntry(71.0, "Viaje", 100.0)))
        assertEquals(30.0, model.state.value.data.savings)
        assertEquals(70.0, DinexViewModel(repository(store)).state.value.data.availableBalance())
    }

    @Test fun budgetCrossingAlertsAndLaterExpensesNeedConfirmation() {
        val model = DinexViewModel(repository())
        model.createAccount(account())
        val date = civilDateFromEpochDays()
        fun today(id: Int, amount: Double) = expense(id).copy(amount = amount, day = date.day, month = date.month, year = date.year)
        model.saveMovement(today(1, 50.0))
        assertTrue(model.state.value.budgetWarning != null)
        model.dismissBudgetWarning()
        model.saveMovement(today(2, 10.0))
        assertEquals(1, model.state.value.data.movements.size)
        assertTrue(model.state.value.pendingExpense != null)
        model.cancelPendingExpense()
        assertEquals(1, model.state.value.data.movements.size)
        model.saveMovement(today(2, 10.0)); model.confirmPendingExpense()
        assertEquals(2, model.state.value.data.movements.size)
        model.saveMovement(today(3, 100.0).copy(income = true))
        assertNull(model.state.value.pendingExpense)
        assertEquals(3, model.state.value.data.movements.size)
    }

    @Test fun categoryBudgetsStayWithTheirProfile() {
        val store = MemoryDinexStore()
        val model = DinexViewModel(repository(store))
        model.createAccount(account()); model.setInitialBalance(100.0)
        model.saveSaving(SavingEntry(10.0, "Celular", 500.0))
        assertTrue(model.setCategoryBudgets(mapOf("Comida" to 150.0)))
        val restored = DinexViewModel(repository(store)).state.value.data
        assertEquals(150.0, restored.categoryBudgets["Comida"])
    }

    @Test fun multipleGoalsAndDeletionPreserveMoneyAndOtherGoals() {
        val store = MemoryDinexStore()
        val model = DinexViewModel(repository(store))
        model.createAccount(account()); model.setInitialBalance(300.0)
        assertTrue(model.saveSaving(SavingEntry(30.0, "Viaje", 100.0)))
        val travel = model.state.value.data.goals.single()
        assertTrue(model.saveSaving(SavingEntry(50.0, "Celular", 50.0)))
        val phone = model.state.value.data.goals.last()
        assertTrue(model.state.value.goalCelebration)
        model.dismissCelebrations()
        assertTrue(model.saveSaving(SavingEntry(20.0, "Viaje", 100.0, travel.id)))
        assertFalse(model.state.value.goalCelebration)
        assertEquals(2, DinexViewModel(repository(store)).state.value.data.goals.size)
        assertEquals(200.0, model.state.value.data.availableBalance())
        assertTrue(model.deleteSavingsGoal(travel.id))
        assertEquals(phone.id, model.state.value.data.goals.single().id)
        assertEquals(250.0, model.state.value.data.availableBalance())
        assertEquals(1, model.state.value.data.movements.size)
        assertFalse(model.deleteSavingsGoal(travel.id))
        assertTrue(model.deleteSavingsGoal(phone.id))
        assertTrue(model.state.value.data.savingGoals().isEmpty())
        assertEquals(300.0, DinexViewModel(repository(store)).state.value.data.availableBalance())
    }

    @Test fun legacyGoalCanBeDeletedWithoutLosingOtherMoney() {
        val store = MemoryDinexStore(); val repo = repository(store)
        val model = DinexViewModel(repo); model.createAccount(account()); model.setInitialBalance(100.0)
        repo.saveProfile("qa@dinex.test", model.state.value.data.copy(savings = 25.0, goalName = "Anterior", goalTarget = 100.0))
        model.refreshProfile()
        assertEquals(75.0, model.state.value.data.availableBalance())
        model.deleteSavingsGoal(1)
        assertEquals(100.0, model.state.value.data.availableBalance())
        assertTrue(model.state.value.data.savingGoals().isEmpty())
    }

    @Test fun notificationAmountsKeepAllDigitsAndSupportPeruvianFormats() {
        assertEquals(2500.0, parseDinexTransactionNotification("BCP", "Pagaste S/ 2500 en una tienda")?.amount)
        assertEquals(2500.50, parseDinexTransactionNotification("Yape", "Recibiste S/ 2,500.50")?.amount)
        assertEquals(2500.50, parseDinexTransactionNotification("Interbank", "Compraste por 2.500,50 soles")?.amount)
        assertEquals(20.50, parseDinexTransactionNotification("Lemon", "Pago exitoso PEN 20,50")?.amount)
        assertTrue(parseDinexTransactionNotification("Yape", "Recibiste S/ 20")?.income == true)
        assertFalse(parseDinexTransactionNotification("BCP", "Pagaste S/ 20")?.income ?: true)
    }

    @Test fun notificationPromotionsAndFailedPaymentsAreNotExpenses() {
        assertNull(parseDinexTransactionNotification("BCP", "Pago rechazado S/ 100"))
        assertNull(parseDinexTransactionNotification("Tienda", "Compra y gana por S/ 50"))
        assertNull(parseDinexTransactionNotification("Banco", "Código de verificación 1234, pagaste S/ 20"))
        assertNull(parseDinexTransactionNotification("Yape", "Hola, ¿cómo estás?"))
        assertNull(parseDinexTransactionNotification("BCP", "Pagaste S/ 0"))
    }

    @Test fun yupayCoinsGrowTheGoalWithoutTouchingTheBalanceOrMovements() {
        val model = DinexViewModel(repository())
        model.createAccount(account())
        model.setInitialBalance(100.0)
        assertTrue(model.saveSaving(SavingEntry(30.0, "Bici", 500.0), 100))
        val goal = model.state.value.data.savingGoals().single()
        model.setYupayGoal(goal.id)
        // Primera lectura: solo marca el punto de partida.
        model.applyYupayCoins("qa@dinex.test", YupayNewCoins(emptyList(), 10), 100)
        model.applyYupayCoins("qa@dinex.test", YupayNewCoins(listOf(YupayCoinRow(11, 500, 2)), 11), 100)
        val data = model.state.value.data
        assertEquals(40.0, data.savingGoals().single().saved)
        assertEquals(40.0, data.savings)
        assertEquals(1, data.movements.size) // solo el saldo inicial: la alcancía no crea movimientos
        assertEquals(70.0, data.availableBalance())
        assertEquals(10.0, data.yupaySavedTotal())
        // Al borrar la meta solo vuelve al saldo lo que se separó desde Dinex.
        assertTrue(model.deleteSavingsGoal(goal.id))
        assertEquals(100.0, model.state.value.data.availableBalance())
        assertTrue(model.state.value.data.yupay.saved.isEmpty())
    }

    @Test fun oldYupayIncomeMovementsMoveOutOfTheMovementList() {
        val old = FinancialData(
            movements = listOf(
                Movement(1, "Saldo inicial", "Ingreso", 100.0, true, 1, "Saldo inicial"),
                Movement(2, "Alcancía Dinex Yupay (3 monedas)", "Ingreso", 7.0, true, 2, "Alcancía Yupay", "yupay:40"),
            ),
            savings = 37.0, goals = listOf(SavingsGoal(1, "Bici", 500.0, 37.0)), nextGoalId = 2,
            yupay = YupaySettings(linked = true, goalId = 1, lastCoinId = 40),
        )
        val balanceBefore = old.movements.sumOf { if (it.income) it.amount else -it.amount } - old.savings
        val migrated = unpackProfile(packProfile(old))
        assertEquals(listOf(old.movements.first()), migrated.movements)
        assertEquals(mapOf(1 to 700L), migrated.yupay.saved)
        assertEquals(balanceBefore, migrated.availableBalance())
        assertEquals(37.0, migrated.savingGoals().single().saved)
        assertEquals(migrated, unpackProfile(packProfile(migrated)))
    }
}
