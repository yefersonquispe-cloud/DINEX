package com.example.dinex

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.dinex.ui.temporada.AvionRegistro
import com.example.dinex.ui.temporada.LocalDinexTemporada
import com.example.dinex.ui.temporada.SelectorTemasState
import com.example.dinex.ui.temporada.temaElegidoOFecha
import com.example.dinex.ui.temporada.temporadaPara
import com.example.dinex.ui.temporada.Temporada
import com.example.dinex.ui.temporada.CumpleanosFechaDialog
import com.example.dinex.ui.temporada.CelebracionCumpleanos
import com.example.dinex.ui.temporada.debePreguntarCumpleanos
import com.example.dinex.ui.temporada.debeMostrarCumpleanos
import com.example.dinex.ui.temporada.edadEn
import com.example.dinex.ui.temporada.leerNacimiento
import com.example.dinex.ui.temporada.MurcielagoEntradaHalloween

/** View layer: navigation, screens and presentation-only dialog state. */
@Composable
fun App(onThemeChanged: (Boolean) -> Unit = {}, onDataChanged: () -> Unit = {}, webLayout: Boolean = false) {
    val model = viewModel { DinexViewModel(cloud = DinexCloud()) }
    val googleIdentity = rememberGoogleIdentity()
    val state by model.state.collectAsState()
    // Quien entra desde un botón del widget va directo a lo que pidió, sin la animación.
    var launchVisible by rememberSaveable { mutableStateOf(DinexQuickActions.pending == null) }
    // La entrada es oscura: mientras dura, los íconos del sistema se muestran claros.
    SideEffect { onThemeChanged(state.darkMode || launchVisible) }
    LaunchedEffect(state.email, state.data, state.darkMode) { onDataChanged() }
    val density = LocalDensity.current
    var diaVisible by remember { mutableIntStateOf(currentDayIndex()) }
    val ownerApp = LocalLifecycleOwner.current
    DisposableEffect(ownerApp) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) diaVisible = currentDayIndex() }
        ownerApp.lifecycle.addObserver(observer)
        onDispose { ownerApp.lifecycle.removeObserver(observer) }
    }
    val hoy = civilDateFromEpochDays(diaVisible)
    val temporadaDeFecha = temporadaPara(hoy.year, hoy.month, hoy.day, state.data.birthDate)
    val temporada = if (temporadaDeFecha == Temporada.CUMPLEANOS) Temporada.CUMPLEANOS
        else temaElegidoOFecha(SelectorTemasState.elegido, temporadaDeFecha)
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * if (state.largeText) 1.2f else 1f),
        LocalDinexReducedMotion provides state.reduceMotion,
        LocalDinexTemporada provides temporada,
        LocalWebLayout provides webLayout,
    ) {
        MaterialTheme(colorScheme = colors, typography = if (webLayout) webTypography() else dinexTypography, shapes = dinexShapes) {
            Crossfade(launchVisible, animationSpec = tween(if (state.reduceMotion) 0 else 320), label = "entrada") { showingLaunch ->
                if (showingLaunch) {
                    DinexLaunchScreen(reduceMotion = state.reduceMotion) { launchVisible = false }
                } else if (state.email == null) {
                    AuthFlow(
                        accounts = state.accounts,
                        busy = state.authBusy,
                        serverError = state.authError,
                        notice = state.authNotice,
                        onRegister = model::register,
                        onSignIn = model::signIn,
                        onForgotPassword = model::sendPasswordReset,
                        googleAvailable = googleIdentity.available,
                        onGoogleSignIn = { accepted -> model.signInWithGoogle(googleIdentity, accepted) },
                        googleTermsRequired = state.googleTermsRequired,
                        onAcceptGoogleTerms = model::acceptGoogleTerms,
                        onDeclineGoogleTerms = model::declineGoogleTerms,
                        onClearMessages = model::clearAuthMessages,
                    )
                } else {
                    key(state.email) { DinexSignedInView(model, state) }
                }
            }
        }
    }
}

@Composable
internal fun DinexSignedInView(model: DinexViewModel, state: DinexUiState) {
    // Para confirmar con Google antes de eliminar la cuenta.
    val googleIdentity = rememberGoogleIdentity()
    val data = state.data
    val movements = data.movements
    val reminders = data.reminders
    val dailyLimit = data.dailyLimit
    val streak = state.streak
    val savings = data.savings
    val goals = state.goals
    var quickAdd by remember { mutableStateOf(false) }
    var manualIncome by remember { mutableStateOf<Boolean?>(null) }
    var scanResult by remember { mutableStateOf<ScannedPurchase?>(null) }
    var reminderDialog by remember { mutableStateOf(false) }
    var movementToDelete by remember { mutableStateOf<Movement?>(null) }
    var reminderToResolve by remember { mutableStateOf<PaymentReminder?>(null) }
    var profileOpen by remember { mutableStateOf(false) }
    var assistantOpen by remember { mutableStateOf(false) }
    var marketOpen by remember { mutableStateOf(false) }
    var yupayOpen by remember { mutableStateOf(false) }
    var tipsOpen by remember { mutableStateOf(false) }
    var welcomeGuideOpen by remember { mutableStateOf(false) }
    var legalTab by remember { mutableStateOf<Int?>(null) }
    var savingDialog by remember { mutableStateOf(false) }
    var importDialog by remember { mutableStateOf(false) }
    var exportDialog by remember { mutableStateOf(false) }
    var premiumLoading by remember { mutableStateOf<String?>(null) }
    var automationDialog by remember { mutableStateOf(false) }
    var transitFareDialog by remember { mutableStateOf(false) }
    var transitFareUndoId by remember { mutableStateOf<Int?>(null) }
    var transitFareFeedback by remember { mutableStateOf<String?>(null) }
    fun registerTransitFare() {
        val config = data.transitFare
        if (config == null) { transitFareDialog = true; return }
        val movement = config.movement(model.nextMovementId())
        model.saveMovement(movement, confirmed = true)
        transitFareUndoId = movement.id
        transitFareFeedback = t("{0} {1} registrado", t(if (config.useHalf) "Medio pasaje" else "Pasaje"), money(config.selectedFare))
        model.showMessage(transitFareFeedback)
    }
    fun undoTransitFare() {
        movements.firstOrNull { it.id == transitFareUndoId }?.let(model::deleteMovement)
        transitFareUndoId = null
        transitFareFeedback = null
    }
    LaunchedEffect(state.message) {
        if (state.message == null) { transitFareUndoId = null; transitFareFeedback = null }
    }
    var voiceDialog by remember { mutableStateOf(false) }
    var goalDetails by remember { mutableStateOf(false) }
    var selectedGoalId by remember { mutableStateOf<Int?>(null) }
    var savingGoalId by remember { mutableStateOf<Int?>(null) }
    var goalToDelete by remember { mutableStateOf<SavingsGoal?>(null) }
    var walletBubbleOpen by remember { mutableStateOf(false) }
    var birthdayEditor by remember { mutableStateOf(false) }
    var birthdayPromptHandled by remember { mutableStateOf(false) }
    var birthdayCelebration by remember { mutableStateOf(false) }
    var challengeRevision by remember { mutableIntStateOf(0) }
    var seasonalGoalName by remember { mutableStateOf("") }
    val todayIndex = currentDayIndex()
    val activeSeason = LocalDinexTemporada.current
    LaunchedEffect(state.data.birthDate, todayIndex, activeSeason, state.initialBalanceRequired, welcomeGuideOpen) {
        if (!birthdayPromptHandled && !state.initialBalanceRequired && !welcomeGuideOpen &&
            debePreguntarCumpleanos(state.data.birthDate, model.birthdayDeferredDay(), todayIndex)) {
            birthdayPromptHandled = true
            birthdayEditor = true
        }
        val automatico = debeMostrarCumpleanos(state.data.birthDate, model.birthdayShownDay(), todayIndex)
        if (automatico || (activeSeason == Temporada.CUMPLEANOS && SelectorTemasState.elegido != null)) {
            birthdayCelebration = true
            if (automatico) model.markBirthdayShown()
        }
    }

    val scanner = rememberReceiptScanner(
        onResult = { premiumLoading = null; scanResult = it; model.showMessage(null) },
        onError = { premiumLoading = null; model.showMessage(it) },
        onAnalyzing = { premiumLoading = "Analizando tu foto…" },
        onCancelled = { premiumLoading = null; model.showMessage(null) },
    )
    val assistant = rememberGeminiAssistant()
    val automation = rememberDeviceAutomation()
    val owner = LocalLifecycleOwner.current
    val permissionRevision = DinexNotificationPermission.revision
    // Se vuelve a leer al volver de los permisos y desde el diálogo Más.
    var locationSwitch by remember { mutableIntStateOf(0) }
    val locationAvailable = remember(permissionRevision, automation, locationSwitch) { automation.locationAvailable }
    val notificationsSupported = automation.systemNotificationsSupported
    val notificationsEnabled = remember(permissionRevision, automation) { automation.systemNotificationsEnabled }
    // A command can arrive while MainActivity is already alive. Consume on every resume.
    DisposableEffect(owner, automation, model) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                model.refreshProfile()
                DinexNotificationPermission.refresh()
                locationSwitch++
                automation.consumePendingVoiceCommand()?.let { conVuelo(model) { model.handleVoice(it, automation.currentLocationLabel()) } }
            }
        }
        owner.lifecycle.addObserver(observer)
        automation.consumePendingVoiceCommand()?.let { conVuelo(model) { model.handleVoice(it, automation.currentLocationLabel()) } }
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    val assistantModel = viewModel(key = "asistente-${state.email}") { AssistantViewModel(model) }
    val name = state.displayName
    val quickAction = DinexQuickActions.pending
    LaunchedEffect(quickAction) {
        when (DinexQuickActions.consume()) {
            DinexQuickAction.EXPENSE -> manualIncome = false
            DinexQuickAction.INCOME -> manualIncome = true
            DinexQuickAction.SAVE -> { savingGoalId = null; savingDialog = true }
            DinexQuickAction.GOALS -> { selectedGoalId = null; goalDetails = true }
            DinexQuickAction.PLAN -> model.selectPage(2)
            DinexQuickAction.HISTORY -> model.selectPage(1)
            DinexQuickAction.YUPAY -> yupayOpen = true
            null -> Unit
        }
    }

    // Dinex YUPAY: lo que entra en la alcancía se guarda como ahorro en la meta elegida.
    LaunchedEffect(Unit) { model.keepYupaySaving() }

    // Oye Dinex: preguntas que no son comandos se envían a Dinex IA (con su límite diario).
    LaunchedEffect(state.pendingAiQuestion) {
        model.consumePendingAiQuestion()?.let { question ->
            assistantOpen = true
            assistantModel.send(question, assistant, state.data)
        }
    }
    // Oye Dinex: confirmación antes de guardar un movimiento dictado con dudas.
    state.voiceConfirmation?.let { draft ->
        val item = draft.movement
        AlertDialog(
            onDismissRequest = { model.confirmVoice(false) },
            title = { Text(if (item.income) t("¿Guardo este ingreso?") else t("¿Guardo este gasto?"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(money(item.amount), color = if (item.income) Green else Red, fontSize = 28.sp, fontWeight = FontWeight.Black)
                    Text("${item.title} · ${t(item.category)} · ${item.day}/${item.month}/${item.year}", color = Night)
                    draft.doubts.forEach { Text("• $it", color = Gray, fontSize = 13.sp) }
                }
            },
            confirmButton = { Button(onClick = { conVuelo(model) { model.confirmVoice(true, automation.currentLocationLabel()) } }, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text(t("Guardar")) } },
            dismissButton = { TextButton(onClick = { model.confirmVoice(false) }) { Text(t("Cancelar")) } },
        )
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
      // En la web, con pantalla ancha, se usa el diseño de escritorio (WebWorkspace.kt).
      if (LocalWebLayout.current && maxWidth >= WebDesktopMinWidth) {
        WebWorkspace(
            model = model,
            state = state,
            actions = WebActions(
                onExpense = { manualIncome = false },
                onIncome = { manualIncome = true },
                onScan = { scanner() },
                onTransitFare = ::registerTransitFare,
                onEditTransitFare = { transitFareDialog = true },
                transitFareUndoId = transitFareUndoId.takeIf { state.message == transitFareFeedback },
                onUndoTransitFare = ::undoTransitFare,
                onImport = { importDialog = true },
                onExport = { exportDialog = true },
                onDeleteMovement = { movementToDelete = it },
                onSave = { goalId -> savingGoalId = goalId; savingDialog = true },
                onOpenGoal = { goalId -> selectedGoalId = goalId; goalDetails = true },
                onAddReminder = { reminderDialog = true },
                onResolveReminder = { reminderToResolve = it },
                onProfile = { profileOpen = true },
                onYupay = { yupayOpen = true },
                onSeasonalGoal = { seasonalGoalName = t(it); savingGoalId = null; savingDialog = true },
                onCloseSeasonalChallenge = { model.closeChallenge(it); challengeRevision++ },
                isSeasonalChallengeClosed = { theme -> challengeRevision.let { model.challengeClosedDay(theme) == todayIndex } },
            ),
            assistant = {
                WebAssistantPage(assistant, assistantModel, data)
            },
        )
      } else {
        DinexAppShell(
            page = state.page,
            onSelectPage = model::selectPage,
            onAdd = { quickAdd = true },
            onProfile = { profileOpen = true },
            onAssistant = { assistantOpen = true },
            onWalletClick = { walletBubbleOpen = true },
            onMarket = { marketOpen = true },
            onTips = { tipsOpen = true },
            onYupay = { yupayOpen = true },
            darkMode = state.darkMode,
            onToggleTheme = { model.setDarkMode(!state.darkMode) },
            streak = streak,
            name = name,
            email = state.email.orEmpty(),
            profilePhoto = state.profilePhoto,
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
                AnimatedContent(
                    targetState = state.page,
                    modifier = Modifier.fillMaxSize(),
                    transitionSpec = {
                        (fadeIn(tween(if (state.reduceMotion) 0 else 260)) + slideInVertically(tween(if (state.reduceMotion) 0 else 320)) { if (state.reduceMotion) 0 else it / 35 }) togetherWith
                            (fadeOut(tween(if (state.reduceMotion) 0 else 120)) + slideOutVertically(tween(if (state.reduceMotion) 0 else 180)) { if (state.reduceMotion) 0 else -it / 60 })
                    },
                    label = "page",
                ) { page ->
                    when (page) {
                        1 -> HistoryPage(movements, onAdd = { quickAdd = true }, onDelete = { movementToDelete = it },
                            onImport = { importDialog = true }, onExport = { exportDialog = true })
                        2 -> PlanPage(state.monthMovements, dailyLimit, reminders, onDailyLimitChange = model::setDailyLimit,
                            onAddReminder = { reminderDialog = true }, onDeleteReminder = { reminderToResolve = it }, categoryBudgets = data.categoryBudgets,
                            historyMovements = movements,
                            onCategoryBudgetsSave = { model.setCategoryBudgets(it) }, onCategoryBudgetsReset = model::resetCategoryBudgets)
                        3 -> InsightsPage(
                            movements,
                            onExport = { exportDialog = true },
                            locationAvailable = locationAvailable,
                            onRequestLocation = { automation.requestLocationPermission() },
                            dailyLimit = dailyLimit.toDouble(),
                        )
                        else -> HomePage(movements, dailyLimit, streak, savings, countLabel(goals.size, "meta", "metas"), goals.sumOf { it.target },
                            fromYupay = data.yupaySavedTotal(),
                            onDailyLimitChange = model::setDailyLimit,
                            onHistory = { model.selectPage(1) }, onAdd = { quickAdd = true }, onGoalDetails = { selectedGoalId = null; goalDetails = true },
                            goals = goals, onOpenGoal = { selectedGoalId = it; goalDetails = true },
                            onScan = { scanner() }, onVoice = { voiceDialog = true },
                            transitFare = data.transitFare,
                            onTransitFare = ::registerTransitFare,
                            onEditTransitFare = { transitFareDialog = true },
                            onMore = { automationDialog = true },
                            notificationsSupported = notificationsSupported, notificationsEnabled = notificationsEnabled,
                            onEnableNotifications = { automation.requestSystemNotificationPermission() },
                            seasonalChallengeClosed = challengeRevision.let { activeSeason == null || model.challengeClosedDay(activeSeason.name) == todayIndex },
                            onCloseSeasonalChallenge = { activeSeason?.let { model.closeChallenge(it.name) }; challengeRevision++ },
                            onSeasonalGoal = { seasonalGoalName = t(it); savingGoalId = null; savingDialog = true },
                            onSeasonalAnalysis = { model.selectPage(3) })
                    }
                }
                state.message?.let { message ->
                    val undoId = transitFareUndoId.takeIf { message == transitFareFeedback }
                    key(undoId ?: message) {
                        InlineMessage(message, onDismiss = {
                            if (transitFareUndoId == undoId) { transitFareUndoId = null; transitFareFeedback = null }
                            model.showMessage(null)
                        }, actionLabel = if (undoId != null) "Deshacer" else null, onAction = {
                            undoTransitFare()
                        })
                    }
                }
            }
        }

        if (activeSeason == Temporada.HALLOWEEN) MurcielagoEntradaHalloween(Modifier.fillMaxSize())
        if (walletBubbleOpen) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize()
                        .background(Color.Black.copy(alpha = .32f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { walletBubbleOpen = false },
                )
                Box(
                    Modifier.fillMaxSize().statusBarsPadding().padding(top = 64.dp, start = 14.dp, end = 14.dp),
                    contentAlignment = Alignment.TopEnd,
                ) {
                    SavingsBubble(
                        streak = streak,
                        savedToday = state.savedToday,
                        onSaveToday = {
                            walletBubbleOpen = false
                            savingGoalId = null
                            savingDialog = true
                        },
                        onClose = { walletBubbleOpen = false },
                    )
                }
            }
        }
      }
    }

    if (quickAdd) QuickAddDialog(
        onDismiss = { quickAdd = false },
        onExpense = { quickAdd = false; manualIncome = false },
        onIncome = { quickAdd = false; manualIncome = true },
    )
    if (voiceDialog) VoiceCommandDialog(
        automation, onDismiss = { voiceDialog = false },
        onVoice = { conVuelo(model) { model.handleVoice(it, automation.currentLocationLabel()) }; voiceDialog = false },
        onMore = { voiceDialog = false; automationDialog = true },
    )
    if (automationDialog) AutomationDialog(
        automation, transitFare = data.transitFare,
        onEditTransitFare = { automationDialog = false; transitFareDialog = true },
        onDismiss = { automationDialog = false; locationSwitch++ },
        onVoice = { conVuelo(model) { model.handleVoice(it, automation.currentLocationLabel()) }; automationDialog = false },
        onImport = { model.importNotifications(it, automation.currentLocationLabel()); automation.acknowledgeNotifications(it); automationDialog = false },
    )
    if (transitFareDialog) TransitFareDialog(data.transitFare,
        onDismiss = { transitFareDialog = false },
        onSave = { model.setTransitFare(it); transitFareDialog = false })
    manualIncome?.let { income ->
        MovementEntryDialog(
            isIncome = income,
            nextId = model.nextMovementId(),
            onDismiss = { manualIncome = null },
            onSave = { movimiento -> conVuelo(model) { model.saveMovement(movimiento) }; manualIncome = null },
            onScan = { manualIncome = null; scanner() }
        )
    }
    scanResult?.let { result ->
        ScanReviewDialog(result, movementId = null, nextId = model.nextMovementId(),
            onDismiss = { scanResult = null; model.showMessage("Foto descartada") },
            onSave = { model.saveMovement(it); scanResult = null })
    }
    if (savingDialog) SavingDialog(available = state.availableBalance, goals = goals, initialGoalId = savingGoalId, currentPurpose = seasonalGoalName,
        onDismiss = { savingDialog = false; seasonalGoalName = "" }, onSave = { entry -> if (model.saveSaving(entry)) {
            savingDialog = false; goalDetails = true
            seasonalGoalName = ""
            selectedGoalId = model.state.value.lastSavedGoalId
        } })
    if (goalDetails) {
        val goal = goals.firstOrNull { it.id == selectedGoalId }
        if (goal == null) SavingsGoalsDialog(goals, onOpen = { selectedGoalId = it },
            onNew = { goalDetails = false; savingGoalId = null; savingDialog = true }, onDismiss = { goalDetails = false })
        else key(goal.id) { SavingsGoalDialog(goal, onDismiss = { selectedGoalId = null },
            onAdd = { goalDetails = false; savingGoalId = goal.id; savingDialog = true },
            onDelete = { goalToDelete = goal }) }
    }
    goalToDelete?.let { goal -> AlertDialog(onDismissRequest = { goalToDelete = null }, title = { Text(t("¿Eliminar {0}?", goal.name)) },
        text = { Text(t("Se eliminará esta meta. {0} volverán al saldo disponible. Las demás metas y tu historial no cambiarán.", money(goal.saved))) },
        confirmButton = { TextButton(onClick = { model.deleteSavingsGoal(goal.id); goalToDelete = null; selectedGoalId = null }) { Text(t("Eliminar meta"), color = Red) } },
        dismissButton = { TextButton(onClick = { goalToDelete = null }) { Text(t("Conservar meta")) } }) }
    state.pendingExpense?.let { pending ->
        AlertDialog(onDismissRequest = model::cancelPendingExpense, title = { Text(t("¿Deseas continuar?")) }, text = {
            Text(t("Ya alcanzaste tu límite diario de {0}. Registrar {1} por {2} aumentará tu gasto de hoy. No se guardará hasta que confirmes.", money(dailyLimit.toDouble()), pending.title, money(pending.amount)))
        }, confirmButton = { Button(onClick = { conVuelo(model) { model.confirmPendingExpense() } }) { Text(t("Sí, registrar gasto")) } }, dismissButton = { TextButton(onClick = model::cancelPendingExpense) { Text(t("Cancelar gasto")) } })
    }
    state.budgetWarning?.let { warning ->
        BudgetWarningDialog(
            warning = warning,
            spentToday = state.data.movements.filter { !it.income && it.isToday() }.sumOf { it.amount },
            limit = state.data.dailyLimit.toDouble(),
            onDismiss = model::dismissBudgetWarning,
            onOpenPlan = { model.dismissBudgetWarning(); model.selectPage(2) },
        )
    }
    if (state.goalCelebration) GoalCelebrationDialog(state.celebrationGoal?.name ?: "tu meta", state.celebrationGoal?.saved ?: savings, onDismiss = model::dismissCelebrations)
    state.levelCelebration?.let { StreakLevelDialog(it, streak, onDismiss = model::dismissCelebrations) }
    if (state.initialBalanceRequired) InitialBalanceDialog(onSave = { model.setInitialBalance(it); welcomeGuideOpen = true })
    if (welcomeGuideOpen) WelcomeGuideDialog(
        name = state.activeAccount?.name.orEmpty(),
        onDismiss = { welcomeGuideOpen = false },
        onAction = { action ->
            welcomeGuideOpen = false
            when (action) {
                GuideAction.Automation -> automationDialog = true
                GuideAction.Market -> marketOpen = true
                GuideAction.Tips -> tipsOpen = true
                GuideAction.Assistant -> assistantOpen = true
            }
        },
    )
    legalTab?.let { LegalDialog(it) { legalTab = null } }
    if (assistantOpen) Dialog(onDismissRequest = { assistantOpen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().dinexFullScreenDialogInsets().padding(16.dp), contentAlignment = Alignment.Center) {
            Surface(Modifier.fillMaxWidth().widthIn(max = 700.dp).heightIn(max = maxHeight - 24.dp).height(maxHeight.coerceAtMost(760.dp)),
                shape = RoundedCornerShape(28.dp), color = Card, shadowElevation = 20.dp) {
                Column {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(t("Dinex IA · tu guía de dinero"), color = Night, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                        TextButton(onClick = { assistantOpen = false }) { Text(t("Cerrar")) }
                    }
                    HorizontalDivider(color = Border)
                    Box(Modifier.weight(1f)) { AssistantPage(assistant, assistantModel, data) }
                }
            }
        }
    }
    if (marketOpen) Dialog(
        onDismissRequest = { marketOpen = false },
        properties = fullScreenDialogProperties(),
    ) {
        MarketScreen(onClose = { marketOpen = false })
    }
    if (yupayOpen) Dialog(onDismissRequest = { yupayOpen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        YupayScreen(model, onClose = { yupayOpen = false })
    }
    if (tipsOpen) Dialog(
        onDismissRequest = { tipsOpen = false },
        properties = fullScreenDialogProperties(),
    ) {
        TipsScreen(data, onClose = { tipsOpen = false }, onAction = { action ->
            tipsOpen = false
            when (action) {
                TipAction.AddMovement -> quickAdd = true
                TipAction.Save -> { savingGoalId = null; savingDialog = true }
                TipAction.Plan -> model.selectPage(2)
                TipAction.Analysis -> model.selectPage(3)
                TipAction.Assistant -> assistantOpen = true
            }
        })
    }
    if (importDialog) ImportMovementsDialog(movements, onDismiss = { importDialog = false }, onImport = { model.importMovements(it); importDialog = false })
    if (exportDialog) ExportReportDialog(
        movements, name, onDismiss = { exportDialog = false },
        context = ReportContext(goals = state.goals, savings = state.data.savings, dailyLimit = state.data.dailyLimit.toDouble()),
    )
    if (reminderDialog) ReminderDialog(model.nextReminderId(), onDismiss = { reminderDialog = false }, onSave = { model.saveReminder(it); reminderDialog = false })
    movementToDelete?.let { movement ->
        AlertDialog(
            onDismissRequest = { movementToDelete = null },
            title = { Text(t("¿Eliminar movimiento?")) },
            text = { Text(movement.title + " · " + money(movement.amount) + " se quitará del historial.") },
            confirmButton = { TextButton(onClick = { model.deleteMovement(movement); movementToDelete = null }) { Text(t("Eliminar"), color = Red) } },
            dismissButton = { TextButton(onClick = { movementToDelete = null }) { Text(t("Cancelar")) } },
        )
    }
    reminderToResolve?.let { reminder ->
        ReminderPaymentDialog(reminder, onDismiss = { reminderToResolve = null },
            onRemoveOnly = { model.resolveReminder(reminder, false); reminderToResolve = null },
            onRegisterExpense = { model.resolveReminder(reminder, true); reminderToResolve = null })
    }
    if (profileOpen) BoxWithConstraints(Modifier.fillMaxSize()) { ProfileDialog(
        name, state.email.orEmpty(), streak, savings, movements,
        fromYupay = state.data.yupaySavedTotal(),
        onDismiss = { profileOpen = false }, onLogout = { profileOpen = false; automation.setHotwordEnabled(false); model.logout() },
        reduceMotion = state.reduceMotion, onReduceMotion = model::setReduceMotion,
        largeText = state.largeText, onLargeText = model::setLargeText,
        darkMode = state.darkMode, onDarkMode = model::setDarkMode,
        budgetAlerts = state.budgetAlerts, onBudgetAlerts = model::setBudgetAlerts,
        saveReminderEnabled = state.saveReminderEnabled, onSaveReminderEnabled = model::setSaveReminderEnabled,
        saveReminderHour = state.saveReminderHour, onSaveReminderHour = model::setSaveReminderHour,
        notificationsSupported = notificationsSupported, notificationsEnabled = notificationsEnabled,
        onRequestNotifications = { automation.requestSystemNotificationPermission() },
        onOpenNotificationSettings = { automation.openAppDetailsSettings() },
        profilePhoto = state.profilePhoto, onProfilePhoto = model::setProfilePhoto,
        birthDate = data.birthDate, onEditBirthDate = { birthdayEditor = true },
        onAutomation = { profileOpen = false; automationDialog = true },
        onOpenGuide = { profileOpen = false; welcomeGuideOpen = true },
        onOpenLegal = { legalTab = it },
        onLoadDeleteMethods = model::loadDeleteMethods,
        onDeleteAccount = { password, useGoogle, done ->
            model.deleteAccount(password, if (useGoogle) googleIdentity else null) { error ->
                if (error == null) {
                    // La cuenta ya no existe: se apaga Oye Dinex y se borra lo que el equipo guarda aparte.
                    automation.setHotwordEnabled(false)
                    automation.clearAccountData()
                }
                done(error)
            }
        },
        googleAvailable = googleIdentity.available,
        onLanguage = model::setLanguage,
        webSidePanel = LocalWebLayout.current && maxWidth >= WebDesktopMinWidth,
    ) }
    if (birthdayEditor) CumpleanosFechaDialog(data.birthDate,
        onDismiss = { birthdayEditor = false; if (data.birthDate.isBlank()) model.deferBirthday() },
        onSave = { model.setBirthDate(it); birthdayEditor = false })
    if (birthdayCelebration) {
        val birth = leerNacimiento(data.birthDate)
        val hoy = civilDateFromEpochDays()
        CelebracionCumpleanos(name, birth?.let { edadEn(it, hoy) } ?: 21, hoy.year,
            onDismiss = { birthdayCelebration = false })
    }
    premiumLoading?.let { PremiumLoadingDialog(it) }
}

// La moneda (gasto) o el billete (ingreso) vuela solo cuando se registra un movimiento
// nuevo a mano o por voz; editar, escanear, importar o pagar recordatorios no la lanza.
private fun conVuelo(model: DinexViewModel, registrar: () -> Unit) {
    val antes = model.state.value.data.movements.maxOfOrNull { it.id } ?: 0
    registrar()
    val nuevo = model.state.value.data.movements.maxByOrNull { it.id }
    if (nuevo != null && nuevo.id > antes) AvionRegistro.lanzar(nuevo.income)
}
