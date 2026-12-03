package com.example.dinex

import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dinex.shared.generated.resources.Res
import dinex.shared.generated.resources.calendario
import dinex.shared.generated.resources.dinex_mascot_ai
import org.jetbrains.compose.resources.painterResource
import kotlin.math.max
import com.example.dinex.ui.temporada.LocalDinexTemporada
import com.example.dinex.ui.temporada.Temporada
import com.example.dinex.ui.temporada.FondoFestejoNavidad
import com.example.dinex.ui.temporada.FondoFestejoHalloween
import com.example.dinex.ui.temporada.FondoFestejoValentin
import com.example.dinex.ui.temporada.FondoFestejoPatrio
import com.example.dinex.ui.temporada.FondoFestejoVerano
import com.example.dinex.ui.temporada.MascotaDinex

// ═══════════════════════════════════════════════════════════════════════════
// DIALOGS & QUICK CAPTURE
// Expense/income/saving forms, camera review, loading and notifications.
// ═══════════════════════════════════════════════════════════════════════════
@Composable
internal fun QuickAddDialog(onDismiss: () -> Unit, onExpense: () -> Unit, onIncome: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = Card,
        title = {
            Column {
                Text(t("¿Qué quieres registrar?"), fontWeight = FontWeight.Black, color = Night)
                Text(t("Elige cómo añadir tu próximo movimiento"), color = Gray, fontSize = 13.sp, fontWeight = FontWeight.Normal)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DialogAction("−", "Registrar gasto", "Monto, categoría y listo", Red.copy(alpha = .10f), Red, onExpense)
                DialogAction("+", "Registrar ingreso", "Aumenta tu saldo", Green.copy(alpha = .10f), GreenDark, onIncome)
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cerrar")) } },
    )
}

@Composable
internal fun DialogAction(code: String, title: String, subtitle: String, bg: Color, tint: Color, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(18.dp), color = bg, border = androidx.compose.foundation.BorderStroke(1.dp, tint.copy(alpha = .2f))) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(14.dp)).background(tint.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
                Icon(when(code) { "−" -> DinexNavigationIcons.ArrowDown; "+" -> DinexNavigationIcons.ArrowUp; "CAM" -> DinexNavigationIcons.Camera; "VOZ" -> DinexNavigationIcons.Microphone; else -> DinexNavigationIcons.Wallet }, null, tint = tint, modifier = Modifier.size(23.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(t(title), color = Night, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(t(subtitle), color = Gray, fontSize = 12.sp, lineHeight = 17.sp)
            }
            Icon(DinexNavigationIcons.Chevron, null, tint = tint, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun AutomationDialog(
    automation: DeviceAutomation,
    transitFare: TransitFareConfig?,
    onEditTransitFare: () -> Unit,
    onDismiss: () -> Unit,
    onVoice: (String) -> Unit,
    onImport: (List<CapturedTransaction>) -> Unit,
) {
    var listening by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var captured by remember { mutableStateOf(automation.drainNotifications()) }
    var accessRefresh by remember { mutableIntStateOf(0) }
    val notificationAccess = accessRefresh.let { automation.notificationReaderAvailable }
    var hotwordActive by remember { mutableStateOf(automation.hotwordEnabled) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, automation) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                accessRefresh++
                hotwordActive = automation.hotwordEnabled
                captured = automation.drainNotifications()
                automation.reconnectNotifications()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer); automation.stopVoice() }
    }
    val overlayAccess = accessRefresh.let { automation.overlayAvailable }
    val listenerConnected = accessRefresh.let { automation.notificationListenerConnected }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = Card,
        icon = { MascotaDinex(Modifier.size(64.dp), hablando = true, descripcion = "Dinex voz") },
        title = { Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(t("Registro automático"), color = Night, fontWeight = FontWeight.Black)
            Text(t("Registra sin escribir: con tu voz o con las alertas de tu banco"), color = Gray, fontSize = 12.sp, textAlign = TextAlign.Center, lineHeight = 16.sp)
        } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AutomationSection(
                    icon = DinexNavigationIcons.Microphone, tint = ElectricBlue, title = "Comando de voz",
                    subtitle = "Dicta un gasto o ingreso",
                    status = if (automation.voiceAvailable) "Listo" to true else "No disponible" to false,
                ) {
                    Surface(shape = RoundedCornerShape(12.dp), color = ElectricBlue.copy(alpha = .08f)) {
                        Text(t("“Dinex, registra 20 soles en comida”"), color = NightSoft, fontSize = 13.sp,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp))
                    }
                    Button(
                        onClick = { listening = true; error = null; automation.startVoice(onResult = { listening = false; onVoice(it) }, onError = { listening = false; error = it }) },
                        enabled = automation.voiceAvailable && !listening,
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                    ) {
                        Icon(DinexNavigationIcons.Microphone, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (listening) t("Escuchando...") else t("Hablar con Dinex"), fontWeight = FontWeight.Bold)
                    }
                }

                AutomationSection(
                    icon = DinexNavigationIcons.Wallet, tint = GreenDark, title = "Alertas del teléfono",
                    subtitle = "Yape, Plin y tu banco",
                    status = when {
                        !automation.notificationReaderSupported -> "No disponible" to false
                        !notificationAccess -> "Bloqueado" to false
                        listenerConnected -> "Activo" to true
                        else -> "Conectando" to false
                    },
                ) {
                    Text(t("Detecta ingresos (“te yapearon”, “recibiste”) y gastos (“yapeaste”, “pagaste”) cuando la alerta trae un monto en soles."),
                        color = Gray, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                    if (!automation.notificationReaderSupported) {
                        Text(t("En iPhone no es posible: Apple no permite que una app lea las notificaciones de otras apps. Registra tus gastos con tu voz o escaneando la boleta."),
                            color = NightSoft, fontSize = 13.sp, lineHeight = 18.sp,
                        )
                    } else if (!notificationAccess) {
                        // Pasos guiados: cada uno abre la pantalla exacta y se marca solo al volver.
                        var step = 1
                        if (automation.needsRestrictedSettings) PermissionStep(
                            number = step++, title = "Desbloquea el permiso",
                            detail = "Se abrirá la información de Dinex. Toca ⋮ (arriba a la derecha) y luego “Permitir ajustes restringidos”.",
                            done = false, actionLabel = "Abrir", onAction = { automation.openAppDetailsSettings() },
                        )
                        PermissionStep(
                            number = step, title = "Enciende Dinex en Acceso a notificaciones",
                            detail = "Busca Dinex en la lista y activa el interruptor. Al volver, Dinex lo detecta solo.",
                            done = notificationAccess, actionLabel = "Activar", primary = true,
                            onAction = { automation.openNotificationSettings() },
                        )
                        TextButton(onClick = { accessRefresh++ }, modifier = Modifier.fillMaxWidth()) {
                            Text(t("Ya lo activé, comprobar"), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    } else {
                        if (!listenerConnected) {
                            TextButton(onClick = { automation.reconnectNotifications(); accessRefresh++ }) {
                                Text(t("Reconectar lector"), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        Button(
                            onClick = { accessRefresh++; captured = automation.drainNotifications() },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Green),
                        ) { Text(t("Revisar alertas detectadas"), fontWeight = FontWeight.Bold) }
                    }
                    if (captured.isNotEmpty()) {
                        captured.take(4).forEach { item ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.source, color = Night, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${if (item.income) "+" else "−"} ${money(item.amount)}",
                                    color = if (item.income) GreenDark else Red, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                )
                            }
                        }
                        Button(
                            onClick = { onImport(captured) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Green),
                        ) { Text(t("Registrar {0}", countLabel(captured.size, "alerta", "alertas")), fontWeight = FontWeight.Bold) }
                    }
                }

                if (automation.supportsBackgroundVoice) AutomationSection(
                    icon = DinexNavigationIcons.Sparkle, tint = Lime, title = "Oye Dinex",
                    subtitle = "Sin abrir la app",
                    status = if (hotwordActive) "Activo" to true else "Apagado" to false,
                ) {
                    Text(t("Di “Oye Dinex” o toca la burbuja con la mascota para registrar gastos, ingresos o preguntar cuánto gastaste. Android muestra una notificación mientras escucha."),
                        color = Gray, fontSize = 13.sp, lineHeight = 18.sp,
                    )
                    // Lista de permisos: se marca sola al volver de cada pantalla.
                    val micAccess = accessRefresh.let { automation.microphoneAvailable }
                    var step = 1
                    PermissionStep(step++, "Micrófono", "Para escucharte solo cuando Oye Dinex está activo.", micAccess, "Permitir",
                        onAction = { automation.requestMicrophonePermission() })
                    PermissionStep(step++, "Burbuja flotante", "Busca Dinex y activa “Mostrar sobre otras apps”.", overlayAccess, "Permitir",
                        onAction = { automation.openOverlaySettings() })
                    if (automation.xiaomiDevice) {
                        PermissionStep(step++, "Permisos de Xiaomi",
                            "En “Otros permisos” activa “Mostrar ventanas emergentes mientras se ejecuta en segundo plano”. Sin esto, tu Xiaomi esconde la burbuja.",
                            null, "Abrir", onAction = { automation.openXiaomiPermissions() })
                        PermissionStep(step++, "Inicio automático y batería",
                            "Activa “Inicio automático” y pon el ahorro de batería de Dinex en “Sin restricciones” para que no se apague solo.",
                            null, "Abrir", onAction = { automation.openBatterySettings() })
                    }
                    Button(
                        onClick = {
                            error = null
                            when {
                                // Un solo botón: si falta algo, abre el siguiente permiso; si no, activa.
                                !hotwordActive && !micAccess -> automation.requestMicrophonePermission()
                                !hotwordActive && !overlayAccess -> automation.openOverlaySettings()
                                else -> {
                                    val requested = !hotwordActive
                                    val result = automation.setHotwordEnabled(requested)
                                    error = result
                                    hotwordActive = if (result == null) requested else automation.hotwordEnabled
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = if (hotwordActive) ButtonDefaults.buttonColors(containerColor = Red.copy(alpha = .12f), contentColor = Red)
                        else ButtonDefaults.buttonColors(containerColor = Green),
                    ) {
                        Text(
                            when {
                                hotwordActive -> "Desactivar Oye Dinex"
                                !micAccess -> "Siguiente: permitir micrófono"
                                !overlayAccess -> "Siguiente: permitir burbuja"
                                else -> "Activar Oye Dinex"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (hotwordActive) Text(t("Listo. Sal de Dinex y verás la burbuja con la mascota. Tócala para hablar."),
                        color = GreenDark, fontSize = 12.sp, lineHeight = 16.sp,
                    )
                    if (hotwordActive && !automation.xiaomiDevice) {
                        TextButton(onClick = { automation.openBatterySettings() }, modifier = Modifier.fillMaxWidth()) {
                            Text(t("Revisar batería e inicio automático"), color = Orange, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                AutomationSection(
                    icon = DinexNavigationIcons.Analysis, tint = Orange, title = "Ubicación",
                    subtitle = "Opcional, para tu mapa de gastos",
                    status = if (accessRefresh.let { automation.locationAvailable }) "Activa" to true else "Apagada" to false,
                ) {
                    if (automation.locationAvailable) {
                        Text(t("Estás en: {0}", automation.currentLocationLabel() ?: t("se guardará al registrar")), color = NightSoft, fontSize = 13.sp)
                        TextButton(onClick = { automation.setLocationEnabled(false); accessRefresh++ }, modifier = Modifier.fillMaxWidth()) {
                            Text(t("Apagar ubicación"), color = Red, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    } else {
                        Text(t("Solo se pide con tu permiso y se guarda en tu teléfono."), color = Gray, fontSize = 13.sp)
                        OutlinedButton(onClick = { automation.setLocationEnabled(true); accessRefresh++ }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                            Text(t("Activar ubicación"), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }

                AutomationSection(
                    icon = DinexCategoryIcons.Transport, tint = DinexCategoryIcons.colorForCategory("Transporte"),
                    title = "Pasaje", subtitle = "Tu pasaje de combi o bus",
                    status = if (transitFare == null) "Configurar" to false else "Listo" to true,
                ) {
                    Text(
                        transitFare?.let { "${t(it.city)} · ${money(it.selectedFare)}" } ?: t("Configura tu pasaje"),
                        color = NightSoft, fontSize = 13.sp,
                    )
                    OutlinedButton(onClick = onEditTransitFare, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text(t("Cambiar ciudad o tarifa"), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                error?.let {
                    Surface(shape = RoundedCornerShape(12.dp), color = Red.copy(alpha = .10f)) {
                        Text(it, color = Red, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(10.dp))
                    }
                }
                Text(t("Dinex solo lee alertas con tu autorización. “Oye Dinex” usa el micrófono únicamente mientras está activo."),
                    color = Gray, fontSize = 11.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { automation.stopVoice(); onDismiss() }) { Text(t("Cerrar"), color = GreenDark, fontWeight = FontWeight.Bold) } },
    )
}

@Composable
internal fun TransitFareDialog(
    initial: TransitFareConfig?,
    onDismiss: () -> Unit,
    onSave: (TransitFareConfig) -> Unit,
) {
    var city by remember(initial) { mutableStateOf(transitFareCities.firstOrNull { it.name == initial?.city }) }
    var fare by remember(initial) { mutableStateOf(initial?.fare?.let(::format2).orEmpty()) }
    var halfFare by remember(initial) { mutableStateOf(initial?.halfFare?.let(::format2).orEmpty()) }
    var useHalf by remember(initial) { mutableStateOf(initial?.useHalf ?: false) }
    var editing by remember(initial) { mutableStateOf(initial != null) }
    var invalid by remember { mutableStateOf(false) }
    val selectedAmount = parseMoneyInput(if (useHalf) halfFare else fare)?.takeIf { it > 0 }
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(RadiusLg),
        containerColor = Card,
        title = {
            Text(
                t(if (editing) "Tu pasaje" else "¡Hola! ¿De qué ciudad eres?"),
                color = Night, fontWeight = FontWeight.Black,
            )
        },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!editing) {
                    Text(t("Así ponemos tu pasaje de combi o bus."), color = Gray, fontSize = 13.sp)
                    transitFareCities.forEach { option ->
                        val selected = city?.name == option.name
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable(
                                onClickLabel = t("Elegir {0}", t(option.name)),
                            ) {
                                city = option
                                fare = format2(option.fare)
                                halfFare = format2(option.halfFare)
                                useHalf = false
                                invalid = false
                                editing = true
                            },
                            shape = RoundedCornerShape(RadiusMd),
                            color = CardRaised,
                            border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Green else Border),
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier.size(32.dp).background(Green.copy(alpha = .12f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(DinexNavigationIcons.MapPin, null, tint = GreenDark, modifier = Modifier.size(17.dp))
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    t(option.name), color = Night, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                                    lineHeight = 16.sp, modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(6.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(money(option.fare), color = NightSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    Text(t("medio {0}", money(option.halfFare)), color = Gray, fontSize = 10.sp)
                                }
                                if (selected) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(DinexNavigationIcons.Check, null, tint = GreenDark, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = t("Cambiar ciudad")) {
                            editing = false
                            invalid = false
                        },
                        shape = RoundedCornerShape(RadiusMd), color = CardRaised,
                        border = BorderStroke(1.dp, Border),
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier.size(40.dp).background(Green.copy(alpha = .12f), CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(DinexNavigationIcons.MapPin, null, tint = GreenDark, modifier = Modifier.size(21.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(t("Tu ciudad"), color = Gray, fontSize = 11.sp)
                                Text(t(city?.name.orEmpty()), color = Night, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            Surface(
                                shape = RoundedCornerShape(50), color = Card,
                                border = BorderStroke(1.dp, Border),
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(t("Cambiar"), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    Spacer(Modifier.width(2.dp))
                                    Icon(DinexNavigationIcons.Chevron, null, tint = GreenDark, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                    }
                    Text(t("Si tu pasaje es distinto, cámbialo aquí."), color = Gray, fontSize = 13.sp)
                    OutlinedTextField(fare, { fare = it; invalid = false }, Modifier.fillMaxWidth(),
                        label = { Text(t("Pasaje completo")) }, prefix = { Text("S/ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
                        isError = invalid && (parseMoneyInput(fare) ?: 0.0) <= 0)
                    OutlinedTextField(halfFare, { halfFare = it; invalid = false }, Modifier.fillMaxWidth(),
                        label = { Text(t("Medio pasaje (escolar o universitario)")) }, prefix = { Text("S/ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true,
                        isError = invalid && (parseMoneyInput(halfFare) ?: 0.0) <= 0)
                    Text(t("¿Qué pasaje pagas normalmente?"), color = Night, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(RadiusMd), color = CardRaised,
                        border = BorderStroke(1.dp, Border),
                    ) {
                        Row(Modifier.fillMaxWidth().padding(4.dp)) {
                            listOf(false, true).forEach { halfOption ->
                                val selected = useHalf == halfOption
                                val label = t(if (halfOption) "Medio pasaje" else "Completo")
                                Surface(
                                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(RadiusSm))
                                        .selectable(
                                            selected = selected,
                                            role = androidx.compose.ui.semantics.Role.RadioButton,
                                            onClick = { useHalf = halfOption },
                                        ),
                                    shape = RoundedCornerShape(RadiusSm),
                                    color = if (selected) Green else CardRaised,
                                ) {
                                    Row(
                                        Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (selected) {
                                            Icon(DinexNavigationIcons.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                        }
                                        Text(
                                            label, color = if (selected) Color.White else NightSoft,
                                            fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (selectedAmount != null) Text(
                        t("Cada toque registrará {0}", money(selectedAmount)),
                        color = Gray, fontSize = 12.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (invalid) Text(t("Ingresa dos montos mayores que cero."), color = Red, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            if (editing) Button(onClick = {
                val full = parseMoneyInput(fare)
                val half = parseMoneyInput(halfFare)
                val selected = city
                if (selected == null || full == null || full <= 0 || half == null || half <= 0) invalid = true
                else onSave(TransitFareConfig(selected.name, full, half, useHalf))
            }, shape = RoundedCornerShape(RadiusSm), colors = ButtonDefaults.buttonColors(containerColor = Green)) {
                Text(t("Guardar"), color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cancelar"), color = GreenDark) } },
    )
}

/**
 * Comando de voz directo (botón "Voz" del inicio): empieza a escuchar apenas se abre,
 * sin pasar por la pantalla de registro automático.
 */
@Composable
internal fun VoiceCommandDialog(
    automation: DeviceAutomation,
    onDismiss: () -> Unit,
    onVoice: (String) -> Unit,
    onMore: () -> Unit,
) {
    var listening by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var waitingMicrophone by remember { mutableStateOf(false) }
    fun listen() {
        error = null
        if (!automation.voiceAvailable) { error = t("Este equipo no tiene reconocimiento de voz disponible."); return }
        waitingMicrophone = automation.supportsBackgroundVoice && !automation.microphoneAvailable
        listening = true
        automation.startVoice(
            onResult = { listening = false; onVoice(it) },
            onError = { listening = false; error = it },
        )
    }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, automation) {
        // Si tuvo que pedir el micrófono, vuelve a escuchar solo al regresar con el permiso concedido.
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME && waitingMicrophone && !listening && automation.microphoneAvailable) listen()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer); automation.stopVoice() }
    }
    LaunchedEffect(Unit) { listen() }
    AlertDialog(
        onDismissRequest = { automation.stopVoice(); onDismiss() },
        shape = RoundedCornerShape(28.dp),
        containerColor = Card,
        icon = { MascotaDinex(Modifier.size(72.dp), hablando = true, descripcion = "Oye Dinex") },
        title = { Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(t("Oye Dinex"), color = Night, fontWeight = FontWeight.Black)
            Text(
                if (listening) t("Te escucho… habla ahora") else t("Comando de voz"),
                color = if (listening) ElectricBlue else Gray, fontSize = 13.sp, textAlign = TextAlign.Center,
            )
        } },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(shape = RoundedCornerShape(12.dp), color = ElectricBlue.copy(alpha = .08f)) {
                    Text(t("“Registra 21.50 soles en comida”, “recibí 300 soles” o “¿cuánto gasté esta semana?”"),
                        color = NightSoft, fontSize = 13.sp, lineHeight = 18.sp, textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp))
                }
                error?.let {
                    Surface(shape = RoundedCornerShape(12.dp), color = Red.copy(alpha = .10f)) {
                        Text(it, color = Red, fontSize = 13.sp, modifier = Modifier.fillMaxWidth().padding(10.dp))
                    }
                }
                Button(
                    onClick = { listen() },
                    enabled = !listening,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                ) {
                    Icon(DinexNavigationIcons.Microphone, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (listening) t("Escuchando...") else t("Volver a escuchar"), fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = { automation.stopVoice(); onMore() }) {
                    Text(t("Más opciones de voz y alertas"), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { automation.stopVoice(); onDismiss() }) { Text(t("Cerrar"), color = GreenDark, fontWeight = FontWeight.Bold) } },
    )
}

/** One block of the automation dialog: icon, title, a status pill, then its controls. */
@Composable
private fun AutomationSection(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    status: Pair<String, Boolean>,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(shape = RoundedCornerShape(18.dp), color = CardRaised, border = androidx.compose.foundation.BorderStroke(1.dp, Border)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(tint.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(t(title), color = Night, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(t(subtitle), color = Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val (label, good) = status
                Surface(shape = RoundedCornerShape(50), color = (if (good) Lime else Orange).copy(alpha = .14f)) {
                    Text(t(label), color = if (good) Lime else Orange, fontWeight = FontWeight.Bold, fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp))
                }
            }
            content()
        }
    }
}

@Composable
private fun AutomationStep(number: String, text: String) {
    Row {
        Box(Modifier.size(20.dp).clip(CircleShape).background(Orange.copy(alpha = .18f)), contentAlignment = Alignment.Center) {
            Text(number, color = Orange, fontWeight = FontWeight.Black, fontSize = 11.sp)
        }
        Spacer(Modifier.width(8.dp))
        Text(t(text), color = NightSoft, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun MovementDialog(income: Boolean, nextId: Int, onDismiss: () -> Unit, onSave: (Movement) -> Unit, onScan: (() -> Unit)? = null) {
    val isIncome = income
    var amount by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(if (isIncome) "Ingreso" else "Comida") }
    var method by remember { mutableStateOf("Efectivo") }
    val today = civilDateFromEpochDays()
    var selectedDay by remember { mutableStateOf(today.day) }
    var selectedMonth by remember { mutableStateOf(today.month) }
    var selectedYear by remember { mutableStateOf(today.year) }
    var note by remember { mutableStateOf("") }
    var showDetails by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val tint = if (isIncome) Green else Red

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dinexImePadding(),
        shape = RoundedCornerShape(24.dp),
        containerColor = Card,
        title = {
            Row {
                Box(
                    Modifier.size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tint.copy(alpha = .12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isIncome) DinexCategoryIcons.Income else DinexCategoryIcons.Expense,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        if (isIncome) "Nuevo ingreso" else "Nuevo gasto",
                        fontWeight = FontWeight.Black,
                        color = Night,
                    )
                    Text(
                        if (isIncome) "Dinero que entra" else "Dinero que sale",
                        color = Gray,
                        fontSize = 12.sp,
                    )
                }
            }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Monto
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it.filter { c -> c.isDigit() || c == '.' || c == ',' }
                        error = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(t("Monto")) },
                    prefix = { Text(t("S/ "), color = tint) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = error,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = tint,
                    ),
                )

                // Nombre con calendario integrado a la derecha (*/*/*)
                var calendarOpen by remember { mutableStateOf(false) }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(t("¿En qué fue?")) },
                    placeholder = {
                        Text(
                            if (isIncome) "Ej. Pago freelance" else "Ej. Almuerzo en el centro",
                            color = Gray,
                        )
                    },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 12.dp).clickable(onClick = { calendarOpen = true })
                        ) {
                            VerticalDivider(color = Border, modifier = Modifier.height(26.dp).padding(horizontal = 6.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(
                                    painter = painterResource(Res.drawable.calendario),
                                    contentDescription = "Cambiar fecha",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.height(2.dp))
                                val dateFmt = "$selectedDay ${currentMonthShort(selectedMonth).uppercase()}"
                                Text(dateFmt, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GreenDark)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                )
                if (calendarOpen) {
                    DinexCalendarDialog(
                        initialDay = selectedDay,
                        initialMonth = selectedMonth,
                        initialYear = selectedYear,
                        onDismiss = { calendarOpen = false },
                        onSelectDate = { d, m, y ->
                            selectedDay = d
                            selectedMonth = m
                            selectedYear = y
                        },
                    )
                }

                // Categoría (solo gasto) con iconos
                if (!isIncome) {
                    Column {
                        Text(t("Categoría"), fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Gray)
                        val categoryRow = rememberLazyListState()
                        LazyRow(
                            state = categoryRow,
                            modifier = Modifier.fadingEdges(categoryRow),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(categories.filter { it.name != "Ingreso" }) { item: CategoryInfo ->
                                CategoryChip(
                                    selected = category == item.name,
                                    icon = DinexCategoryIcons.forCategory(item.name),
                                    color = item.color,
                                    label = item.name,
                                    onClick = { category = item.name },
                                )
                            }
                        }
                    }
                }

                // Botón más detalles
                Row {
                    TextButton(
                        onClick = { showDetails = !showDetails },
                    ) {
                        Box(
                            Modifier.size(18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = DinexNavigationIcons.Chevron,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(if (showDetails) 90f else 0f),
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (showDetails) "Ocultar detalles" else "Más detalles",
                            color = tint,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                if (showDetails) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(t("Método de pago"), fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Gray)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf("Efectivo", "Yape", "Plin", "Tarjeta", "Transferencia").forEach { item ->
                                MethodChip(
                                    selected = method == item,
                                    method = item,
                                    onClick = { method = item },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it.take(80) },
                            modifier = Modifier.fillMaxWidth(),
                            label = { Text(t("Nota (opcional)")) },
                            placeholder = { Text(t("Ej. con tarjeta de crédito"), color = Gray) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                        )

                        if (onScan != null && !isIncome) {
                            OutlinedButton(
                                onClick = onScan,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                            ) {
                                Text(t("Escanear comprobante"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (error) {
                    Text(t("Ingresa un monto válido"), color = Red, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = parseMoneyInput(amount)
                    val savedTitle = buildString {
                        append(title.ifBlank { if (isIncome) "Ingreso" else category })
                        if (note.isNotBlank()) append(" · ").append(note)
                    }
                    if (value == null || value <= 0) {
                        error = true
                    } else {
                        onSave(
                            Movement(
                                id = nextId,
                                title = savedTitle,
                                category = if (isIncome) "Ingreso" else category,
                                amount = value,
                                income = isIncome,
                                day = selectedDay,
                                month = selectedMonth,
                                year = selectedYear,
                                method = method,
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = tint),
            ) {
                Text(t("Guardar"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cancelar")) } },
    )
}

/** Punto de entrada del formulario de ingreso/gasto (llamado desde App.kt). */
@Composable
internal fun MovementEntryDialog(
    isIncome: Boolean,
    nextId: Int,
    onDismiss: () -> Unit,
    onSave: (Movement) -> Unit,
    onScan: (() -> Unit)? = null,
) {
    MovementDialog(isIncome, nextId, onDismiss, onSave, onScan)
}

/** Chip de método de pago: compacto, con ícono o logo de la marca (se acomoda en varias líneas). */
@Composable
private fun MethodChip(
    selected: Boolean,
    method: String,
    onClick: () -> Unit,
) {
    val tint = DinexPaymentIcons.tintForMethod(method)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) tint.copy(alpha = .15f) else CardRaised,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) tint else Border.copy(alpha = .4f),
        ),
        modifier = Modifier.height(42.dp),
    ) {
        Row(
            Modifier.fillMaxHeight().padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isBrandPayment(method)) {
                PaymentBrandBadge(method, 24.dp)
            } else {
                Box(
                    Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(tint.copy(alpha = .20f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = DinexPaymentIcons.forMethod(method),
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            Text(
                method,
                fontWeight = FontWeight.Bold,
                color = if (selected) tint else Gray,
                fontSize = 12.sp,
                maxLines = 1,
            )
        }
    }
}

/** Chip de categoría con icono grande y color de fondo. */
@Composable
private fun CategoryChip(
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        Modifier
            .size(88.dp)
            .clickable(onClick = onClick)
            .background(
                if (selected) color.copy(alpha = .18f) else CardRaised,
                shape = RoundedCornerShape(16.dp),
            )
            .border(
                if (selected) BorderStroke(1.5.dp, color) else BorderStroke(1.dp, Border.copy(alpha = .4f)),
                shape = RoundedCornerShape(16.dp),
            ),
        shape = RoundedCornerShape(16.dp),
        color = Color.Transparent,
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = .15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                label,
                fontWeight = FontWeight.Bold,
                color = if (selected) color else Gray,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun SavingDialog(onDismiss: () -> Unit, onSave: (SavingEntry) -> Unit, available: Double = Double.MAX_VALUE, currentPurpose: String = "", currentTarget: Double = 0.0, goals: List<SavingsGoal> = emptyList(), initialGoalId: Int? = null) {
    var selectedId by remember { mutableStateOf(initialGoalId) }
    var menuOpen by remember { mutableStateOf(false) }
    val initial = goals.firstOrNull { it.id == initialGoalId }
    var amount by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf(initial?.name ?: currentPurpose) }
    var target by remember { mutableStateOf((initial?.target ?: currentTarget).let { if (it > 0) format2(it) else "" }) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dinexImePadding(),
        shape = RoundedCornerShape(28.dp),
        icon = { MascotaDinex(Modifier.size(76.dp), descripcion = "Mascota de ahorro") },
        title = { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(t("¿Cuánto ahorraste?"), fontWeight = FontWeight.Black); Text(t("Este monto irá a tu tarjeta de ahorro"), color = Gray, fontSize = 10.sp) } },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box {
                    val chosen = goals.firstOrNull { it.id == selectedId }
                    // Botón que muestra la meta elegida con su ilustración y su avance.
                    Surface(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).clickable(onClickLabel = "Elegir meta") { menuOpen = true },
                        shape = RoundedCornerShape(18.dp), color = Card, border = androidx.compose.foundation.BorderStroke(1.dp, if (menuOpen) GreenDark else Border),
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (chosen != null) GoalAvatar(chosen.name, 36.dp) else NewGoalBadge()
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(chosen?.let { displayGoalName(it.name) } ?: "Nueva meta de ahorro", color = Night, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(chosen?.let { goalSummary(it) } ?: "Escribe abajo para qué ahorras", color = Gray, fontSize = 11.sp, maxLines = 1)
                            }
                            Icon(DinexNavigationIcons.Chevron, null, tint = Gray, modifier = Modifier.size(18.dp).rotate(if (menuOpen) 270f else 90f))
                        }
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, modifier = Modifier.widthIn(min = 260.dp)) {
                        Text(t("TUS METAS"), color = Gray, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                        goals.forEach { goal ->
                            val p = if (goal.target > 0) (goal.saved / goal.target).toFloat().coerceIn(0f, 1f) else 0f
                            DropdownMenuItem(
                                leadingIcon = { GoalAvatar(goal.name, 34.dp) },
                                text = {
                                    Column(Modifier.padding(vertical = 4.dp)) {
                                        Text(displayGoalName(goal.name), color = Night, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(goalSummary(goal), color = Gray, fontSize = 11.sp)
                                        if (goal.target > 0) {
                                            Spacer(Modifier.height(4.dp))
                                            Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)).background(Border)) {
                                                Box(Modifier.fillMaxWidth(p).fillMaxHeight().clip(RoundedCornerShape(50)).background(Green))
                                            }
                                        }
                                    }
                                },
                                trailingIcon = { if (goal.id == selectedId) Icon(DinexNavigationIcons.Check, null, tint = GreenDark, modifier = Modifier.size(18.dp)) },
                                onClick = { selectedId = goal.id; purpose = goal.name; target = if (goal.target > 0) format2(goal.target) else ""; menuOpen = false },
                            )
                        }
                        HorizontalDivider(color = Border)
                        DropdownMenuItem(
                            leadingIcon = { NewGoalBadge() },
                            text = { Text(t("Nueva meta de ahorro"), color = GreenDark, fontWeight = FontWeight.Black) },
                            onClick = { selectedId = null; purpose = ""; target = ""; menuOpen = false },
                        )
                    }
                }
                Text(t("Disponible para ahorrar: {0}. Este monto se separará del saldo disponible; no es un gasto.", money(available)), color = Gray)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { char -> char.isDigit() || char == '.' || char == ',' }; error = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(t("Monto ahorrado")) },
                    prefix = { Text(t("S/ ")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = error,
                    shape = RoundedCornerShape(16.dp),
                )
                OutlinedTextField(purpose, { purpose = it.take(60) }, Modifier.fillMaxWidth(), label = { Text(t("¿Para qué estás ahorrando?")) }, placeholder = { Text(t("Ej. PlayStation, celular, emergencia")) }, readOnly = selectedId != null, singleLine = true, shape = RoundedCornerShape(16.dp))
                OutlinedTextField(target, { target = it.filter { char -> char.isDigit() || char == '.' || char == ',' } }, Modifier.fillMaxWidth(), label = { Text(t("Meta total (opcional)")) }, placeholder = { Text(t("¿Cuánto necesitas reunir?")) }, prefix = { Text(t("S/ ")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(16.dp))
                Surface(shape = RoundedCornerShape(14.dp), color = Lime.copy(alpha = .10f), border = androidx.compose.foundation.BorderStroke(1.dp, Lime.copy(alpha = .22f))) {
                    Text(t("Registrar un ahorro activa el día de tu racha. Solo cuenta una vez por día, aunque puedes agregar varios montos."), color = Lime, fontSize = 9.sp, modifier = Modifier.padding(11.dp))
                }
                if (error) Text(t("Ingresa un monto válido que no supere tu saldo disponible."), color = Red, fontSize = 12.sp)
            }
        },
        confirmButton = { Button(onClick = { val value = parseMoneyInput(amount); val targetValue = parseMoneyInput(target) ?: 0.0; if (value == null || !value.isFinite() || value <= 0 || value > available) error = true else onSave(SavingEntry(value, purpose.trim(), targetValue, selectedId)) }) { Text(t("Guardar ahorro"), fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cancelar")) } },
    )
}

private fun goalSummary(goal: SavingsGoal): String =
    if (goal.target > 0) "${money(goal.saved)} de ${money(goal.target)} · ${((goal.saved / goal.target) * 100).toInt().coerceIn(0, 100)}%"
    else t("{0} ahorrados · sin meta total", money(goal.saved))

@Composable
private fun NewGoalBadge() {
    Box(Modifier.size(34.dp).clip(CircleShape).background(Mint), contentAlignment = Alignment.Center) {
        Icon(DinexNavigationIcons.Add, null, tint = GreenDark, modifier = Modifier.size(18.dp))
    }
}

@Composable
internal fun InitialBalanceDialog(onSave: (Double) -> Unit) {
    var amount by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = {},
        modifier = Modifier.dinexImePadding(),
        shape = RoundedCornerShape(30.dp),
        icon = { MascotaDinex(Modifier.size(92.dp), descripcion = "Mascota Dinex") },
        title = { Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(t("Comencemos con tu saldo"), fontWeight = FontWeight.Black); Text(t("Así tus reportes empiezan desde cero y reflejan tu realidad."), color = Gray, fontSize = 10.sp, textAlign = TextAlign.Center) } },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' || c == ',' } }, Modifier.fillMaxWidth(), label = { Text(t("Saldo disponible este mes")) }, prefix = { Text(t("S/ ")) }, placeholder = { Text("0.00") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, shape = RoundedCornerShape(16.dp))
                Text(t("Puedes empezar sin saldo y registrar tus ingresos después desde el botón +."), color = Gray, fontSize = 10.sp)
            }
        },
        confirmButton = { Button(onClick = { onSave(parseMoneyInput(amount) ?: 0.0) }, colors = ButtonDefaults.buttonColors(containerColor = Green), shape = RoundedCornerShape(14.dp)) { Text(t("Guardar y entrar"), fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton(onClick = { onSave(0.0) }) { Text(t("Empezar con S/ 0"), color = Gray) } },
    )
}

@Composable
internal fun GoalCelebrationDialog(goalName: String, amount: Double, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(32.dp), color = Card, border = androidx.compose.foundation.BorderStroke(2.dp, Orange.copy(alpha = .72f)), shadowElevation = 28.dp) {
            Box(Modifier.fillMaxWidth().background(Brush.radialGradient(listOf(Orange.copy(alpha = .26f), Color.Transparent)))) {
                Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(DinexNavigationIcons.Sparkle, null, tint = Orange, modifier = Modifier.size(14.dp))
                        Text(t(when (LocalDinexTemporada.current) {
                            Temporada.NAVIDAD -> "¡REGALO ASEGURADO!"
                            Temporada.SAN_VALENTIN -> "¡META CON AMOR!"
                            Temporada.HALLOWEEN -> "¡CERO SUSTOS!"
                            Temporada.FIESTAS_PATRIAS -> "¡GRATI BIEN CUIDADA!"
                            Temporada.VERANO -> "¡FONDO PLAYERO LISTO!"
                            Temporada.CUMPLEANOS -> "¡META DE CUMPLEAÑOS!"
                            null -> "META CUMPLIDA"
                        }), color = Orange, fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.5.sp)
                        Icon(DinexNavigationIcons.Sparkle, null, tint = Orange, modifier = Modifier.size(14.dp))
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf(Orange, Lime, Indigo, Lime, Orange).forEach { tint ->
                            Icon(DinexNavigationIcons.Sparkle, null, tint = tint, modifier = Modifier.size(20.dp))
                        }
                    }
                    if (LocalDinexTemporada.current == Temporada.FIESTAS_PATRIAS) {
                        Surface(shape = RoundedCornerShape(50), color = Color(0xFFD91023)) {
                            Text(t("¡Viva el Perú!"), modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                    Box(Modifier.size(142.dp)) {
                        when (LocalDinexTemporada.current) {
                            Temporada.NAVIDAD -> FondoFestejoNavidad(Modifier.fillMaxSize())
                            Temporada.SAN_VALENTIN -> FondoFestejoValentin(Modifier.fillMaxSize())
                            Temporada.HALLOWEEN -> FondoFestejoHalloween(Modifier.fillMaxSize())
                            Temporada.FIESTAS_PATRIAS -> FondoFestejoPatrio(Modifier.fillMaxSize())
                            Temporada.VERANO -> FondoFestejoVerano(Modifier.fillMaxSize())
                            Temporada.CUMPLEANOS -> Unit
                            null -> Unit
                        }
                        MascotaDinex(Modifier.fillMaxSize(), feliz = true, descripcion = "Dinex celebra tu meta")
                    }
                    Text(t("¡Enhorabuena!"), color = Night, fontWeight = FontWeight.Black, fontSize = 27.sp)
                    Spacer(Modifier.height(5.dp))
                    Text(t("Ya reuniste {0} para {1}.", money(amount), goalName), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(7.dp))
                    Text(t("Disfruta tu logro y sigue construyendo tus próximas metas financieras."), color = Gray, fontSize = 10.sp, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(18.dp))
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Orange), shape = RoundedCornerShape(16.dp)) {
                        Text(t("Celebrar y continuar"), color = Color(0xFF1A1610), fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
internal fun PremiumLoadingDialog(message: String) {
    Dialog(onDismissRequest = {}) {
        Surface(shape = RoundedCornerShape(30.dp), color = Card, border = androidx.compose.foundation.BorderStroke(1.dp, Lime.copy(alpha = .38f)), shadowElevation = 24.dp) {
            Column(Modifier.padding(horizontal = 26.dp, vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                MascotaDinex(Modifier.size(120.dp), hablando = true, descripcion = "Dinex trabajando")
                CircularProgressIndicator(color = Lime, strokeWidth = 3.dp, modifier = Modifier.size(30.dp))
                Spacer(Modifier.height(14.dp)); Text(message, color = Night, fontWeight = FontWeight.Black, fontSize = 15.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.height(5.dp)); Text(t("Estamos afinando los datos para darte una mejor alternativa."), color = Gray, fontSize = 10.sp, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
internal fun ReminderDialog(nextId: Int, onDismiss: () -> Unit, onSave: (PaymentReminder) -> Unit) {
    var title by remember { mutableStateOf("") }
    val today = civilDateFromEpochDays()
    var selectedDay by remember { mutableStateOf(today.day) }
    var selectedMonth by remember { mutableStateOf(today.month) }
    var selectedYear by remember { mutableStateOf(today.year) }
    var amount by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var calendarOpen by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.dinexImePadding(),
        shape = RoundedCornerShape(28.dp),
        title = { Column { Text(t("Nuevo recordatorio"), fontWeight = FontWeight.Black); Text(t("No olvides tus próximos pagos"), color = Gray, fontSize = 10.sp, fontWeight = FontWeight.Normal) } },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(title, { title = it; error = false }, Modifier.fillMaxWidth(), label = { Text(t("Nombre del pago")) }, placeholder = { Text(t("Ej. Internet")) }, singleLine = true)
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' || c == ',' }; error = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(t("Monto")) },
                    prefix = { Text(t("S/ ")) },
                    trailingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(end = 12.dp).clickable(onClick = { calendarOpen = true })
                        ) {
                            VerticalDivider(color = Border, modifier = Modifier.height(26.dp).padding(horizontal = 6.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Image(
                                    painter = painterResource(Res.drawable.calendario),
                                    contentDescription = "Cambiar fecha",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.height(2.dp))
                                val dateFmt = "$selectedDay ${currentMonthShort(selectedMonth).uppercase()}"
                                Text(dateFmt, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GreenDark)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = error,
                    shape = RoundedCornerShape(16.dp),
                )
                if (error) Text(t("Completa el nombre y un monto válido."), color = Red, fontSize = 9.sp)
            }
        },
        confirmButton = {
            Button(onClick = {
                val value = parseMoneyInput(amount)
                val dateStr = "$selectedDay ${currentMonthShort(selectedMonth).uppercase()}"
                if (title.isBlank() || value == null || value <= 0) error = true
                else onSave(PaymentReminder(nextId, title.trim(), dateStr, value))
            }) { Text(t("Guardar recordatorio")) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Cancelar")) } },
    )
    if (calendarOpen) {
        DinexCalendarDialog(
            initialDay = selectedDay,
            initialMonth = selectedMonth,
            initialYear = selectedYear,
            onDismiss = { calendarOpen = false },
            onSelectDate = { d, m, y ->
                selectedDay = d
                selectedMonth = m
                selectedYear = y
            },
        )
    }
}

@Composable
internal fun ScanReviewDialog(result: ScannedPurchase, movementId: Int?, nextId: Int, onDismiss: () -> Unit, onSave: (Movement) -> Unit) {
    var title by remember { mutableStateOf(if (result.merchant != result.product) "${result.product} · ${result.merchant}" else result.product) }
    var amount by remember { mutableStateOf(result.amount?.let(::format2).orEmpty()) }; var category by remember { mutableStateOf(result.category) }; var error by remember { mutableStateOf(false) }
    // La fecha del comprobante solo se usa si es real: no futura y de los últimos 12 meses.
    val receiptDate = remember(result.date) {
        val today = civilDateFromEpochDays()
        result.date?.takeIf { d ->
            val key = d.year * 400 + d.month * 32 + d.day
            val now = today.year * 400 + today.month * 32 + today.day
            key <= now && key >= now - 400
        }
    }
    AlertDialog(onDismissRequest = onDismiss, modifier = Modifier.dinexImePadding(), shape = RoundedCornerShape(28.dp),
        title = { Column { Text(t("Compra detectada"), fontWeight = FontWeight.Black); Text(t("Revísala antes de registrarla. Nada se guarda sin tu confirmación."), color = Gray, fontSize = 10.sp, fontWeight = FontWeight.Normal) } },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            Surface(shape = RoundedCornerShape(16.dp), color = Indigo.copy(alpha = .14f)) { Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) { MascotaDinex(Modifier.size(46.dp), descripcion = "Dinex IA"); Spacer(Modifier.width(10.dp)); Column(Modifier.weight(1f)) { Text(if (result.analyzedWithGemini) t("Analizado con Dinex IA") else t("Análisis local completado"), color = GreenDark, fontWeight = FontWeight.Black, fontSize = 12.sp); Text(t("Confianza {0}%", result.confidence) + (if (result.priceEstimated) t(" · precio estimado") else ""), color = Gray, fontSize = 9.sp) }; Text(t("REVISAR"), color = GreenDark, fontWeight = FontWeight.Black, fontSize = 8.sp) } }
            val details = listOfNotNull(result.kind.takeIf { it.isNotBlank() }, receiptDate?.let { "${it.day.toString().padStart(2, '0')}/${it.month.toString().padStart(2, '0')}/${it.year}" }, result.method)
            if (details.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    details.forEach { Surface(shape = RoundedCornerShape(50), color = Mint) { Text(it, color = GreenDark, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) } }
                }
            }
            Spacer(Modifier.height(12.dp)); OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text(t("Producto o comercio")) }, singleLine = true)
            Spacer(Modifier.height(9.dp)); OutlinedTextField(amount, { amount = it.filter { c -> c.isDigit() || c == '.' || c == ',' }; error = false }, Modifier.fillMaxWidth(), label = { Text(if (result.priceEstimated) t("Precio estimado") else t("Precio detectado")) }, prefix = { Text(t("S/ ")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, isError = error)
            Spacer(Modifier.height(10.dp)); Text(t("Categoría sugerida"), fontWeight = FontWeight.Bold, fontSize = 10.sp); LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(categories) { item -> FilterChip(category == item.name, { category = item.name }, label = { Text(item.name) }) } }
            Spacer(Modifier.height(10.dp)); Text(if (result.analyzedWithGemini) t("Gemini procesa la foto para extraer los datos; Dinex no conserva la imagen.") else t("El reconocimiento de respaldo ocurrió en el dispositivo."), color = Gray, fontSize = 9.sp)
        } },
        confirmButton = { Button(onClick = { val value = parseMoneyInput(amount); if (value == null || value <= 0) error = true else onSave(Movement(movementId ?: nextId, title.ifBlank { "Compra escaneada" }, category, value, false, receiptDate?.day ?: currentDayOfMonth(),
                result.method ?: if (result.analyzedWithGemini) "Foto + Gemini" else "Escáner local",
                month = receiptDate?.month ?: civilDateFromEpochDays().month, year = receiptDate?.year ?: civilDateFromEpochDays().year)) }) { Text(t("Registrar gasto")) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(t("Descartar foto"), color = Red, fontWeight = FontWeight.Bold) } })
}

@Composable
internal fun InlineMessage(message: String, onDismiss: () -> Unit, actionLabel: String? = null, onAction: () -> Unit = {}) {
    LaunchedEffect(message) {
        // Con "Deshacer" se deja más tiempo para alcanzar a tocarlo.
        kotlinx.coroutines.delay(if (actionLabel != null) 6000 else 3200)
        onDismiss()
    }
    Surface(
        Modifier.padding(16.dp).fillMaxWidth(.92f).clickable(onClick = onDismiss),
        shape = RoundedCornerShape(RadiusLg),
        color = CardRaised,
        border = androidx.compose.foundation.BorderStroke(1.dp, Green.copy(alpha = .35f)),
        shadowElevation = 12.dp,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(28.dp).clip(CircleShape).background(Lime.copy(alpha = .14f)),
                contentAlignment = Alignment.Center,
            ) { Icon(DinexNavigationIcons.Check, null, tint = Lime, modifier = Modifier.size(16.dp)) }
            Spacer(Modifier.width(10.dp))
            Text(message, color = Night, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
            if (actionLabel == null) Icon(DinexNavigationIcons.Close, null, tint = Gray, modifier = Modifier.size(16.dp))
            else TextButton(onClick = onAction) { Text(t(actionLabel), color = GreenDark, fontWeight = FontWeight.Bold) }
        }
    }
}

/**
 * Aviso al superar el presupuesto diario: muestra cuánto se gastó, el límite y el
 * exceso con una barra, sin regañar, y ofrece revisar el plan.
 */
@Composable
internal fun BudgetWarningDialog(
    warning: String,
    spentToday: Double,
    limit: Double,
    onDismiss: () -> Unit,
    onOpenPlan: () -> Unit,
) {
    val over = (spentToday - limit).coerceAtLeast(0.0)
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = Card, shadowElevation = 18.dp, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 22.dp, vertical = 22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(46.dp).clip(CircleShape).background(Red.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
                        Icon(DinexNavigationIcons.Bell, null, tint = Red, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(t("PRESUPUESTO DE HOY"), color = Red, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Text(t("Superaste tu límite diario"), color = Night, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp)
                    }
                }
                Spacer(Modifier.height(18.dp))
                if (limit > 0 && spentToday > 0) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f)) {
                            Text(t("Gastaste hoy"), color = Gray, fontSize = 12.sp)
                            Text(money(spentToday), color = Night, fontSize = 28.sp, fontWeight = FontWeight.Black, letterSpacing = (-.5).sp)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(t("Tu límite"), color = Gray, fontSize = 12.sp)
                            Text(money(limit), color = Night, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    // La barra se llena hasta el límite; el tramo rojo es lo que se pasó.
                    Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Border)) {
                        val share = (limit / spentToday).toFloat().coerceIn(0f, 1f)
                        Box(Modifier.fillMaxHeight().fillMaxWidth().clip(CircleShape).background(Red))
                        Box(Modifier.fillMaxHeight().fillMaxWidth(share).clip(CircleShape).background(Green))
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(shape = RoundedCornerShape(14.dp), color = Red.copy(alpha = .10f)) {
                        Text(
                            t("Te pasaste por {0}", money(over)),
                            color = Red, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                } else {
                    Text(warning, color = NightSoft, fontSize = 15.sp, lineHeight = 22.sp)
                }
                Spacer(Modifier.height(14.dp))
                Text(t("No pasa nada: mañana tu límite empieza de cero. Si este gasto era necesario, puedes ajustar tu presupuesto en el Plan."),
                    color = Gray, fontSize = 13.sp, lineHeight = 19.sp,
                )
                Spacer(Modifier.height(20.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onOpenPlan, modifier = Modifier.weight(1f).height(48.dp), shape = CircleShape,
                        border = BorderStroke(1.dp, Border),
                    ) { Text(t("Ver mi plan"), color = Night, fontWeight = FontWeight.SemiBold) }
                    Button(
                        onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp), shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.White),
                    ) { Text(t("Entendido"), fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

/**
 * Paso de un permiso: número (o ✓ si ya está listo), qué hacer y un botón que abre la pantalla exacta.
 * [done] = null cuando Android no permite saber si ya se activó (por ejemplo, permisos de Xiaomi).
 */
@Composable
private fun PermissionStep(number: Int, title: String, detail: String, done: Boolean?, actionLabel: String, primary: Boolean = false, onAction: () -> Unit) {
    val ready = done == true
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (ready) Green.copy(alpha = .07f) else CardRaised,
        border = androidx.compose.foundation.BorderStroke(1.dp, if (ready) Green.copy(alpha = .25f) else Border),
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(if (ready) Green else Border),
                    contentAlignment = Alignment.Center,
                ) {
                    if (ready) Icon(DinexNavigationIcons.Check, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    else Text("$number", color = Night, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(t(title), color = Night, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(if (ready) t("Listo") else detail, color = if (ready) GreenDark else Gray, fontSize = 12.sp, lineHeight = 16.sp)
                }
            }
            if (!ready) {
                if (primary) Button(onClick = onAction, shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Green),
                    modifier = Modifier.fillMaxWidth().height(40.dp)) {
                    Text(actionLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                else OutlinedButton(onClick = onAction, shape = CircleShape, modifier = Modifier.fillMaxWidth().height(40.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Green.copy(alpha = .45f))) {
                    Text(actionLabel, color = GreenDark, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun DinexCalendarDialog(
    initialDay: Int,
    initialMonth: Int = civilDateFromEpochDays().month,
    initialYear: Int = civilDateFromEpochDays().year,
    onDismiss: () -> Unit,
    onSelectDate: (day: Int, month: Int, year: Int) -> Unit,
) {
    var selYear by remember { mutableStateOf(initialYear) }
    var selMonth by remember { mutableStateOf(initialMonth.coerceIn(1, 12)) }
    val lastDay = (31 downTo 28).first { validDate(selYear, selMonth, it) }
    var selectedDay by remember { mutableStateOf(initialDay.coerceIn(1, lastDay)) }
    val monthName = currentMonthName(selMonth)
    val accentGreen = Color(0xFF1B3B2B)

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        containerColor = Color(0xFFFAF8F5),
        title = null,
        text = {
            Column(
                Modifier.fillMaxWidth().widthIn(max = 310.dp).padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Left: Compact tear-off calendar preview card
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF0ECE1),
                        border = BorderStroke(1.dp, accentGreen.copy(alpha = 0.15f)),
                        modifier = Modifier.width(82.dp).height(100.dp),
                    ) {
                        Column(
                            Modifier.fillMaxSize().padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = monthName.take(3).uppercase(),
                                color = accentGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.8.sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = selectedDay.toString(),
                                color = accentGreen,
                                fontWeight = FontWeight.Black,
                                fontSize = 36.sp,
                                lineHeight = 36.sp,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = selYear.toString(),
                                color = Color(0xFF536A5A),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    // Right: Month/Year Pills & Day Grid
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Month Pill
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accentGreen,
                                modifier = Modifier.weight(1f).height(32.dp),
                            ) {
                                Row(
                                    Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Icon(
                                        DinexNavigationIcons.Back,
                                        contentDescription = "Mes anterior",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp).clickable {
                                            if (selMonth > 1) selMonth-- else { selMonth = 12; selYear-- }
                                            val newLast = (31 downTo 28).first { validDate(selYear, selMonth, it) }
                                            if (selectedDay > newLast) selectedDay = newLast
                                        },
                                    )
                                    Text(
                                        monthName,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                    )
                                    Icon(
                                        DinexNavigationIcons.Back,
                                        contentDescription = "Mes siguiente",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp).rotate(180f).clickable {
                                            if (selMonth < 12) selMonth++ else { selMonth = 1; selYear++ }
                                            val newLast = (31 downTo 28).first { validDate(selYear, selMonth, it) }
                                            if (selectedDay > newLast) selectedDay = newLast
                                        },
                                    )
                                }
                            }

                            // Year Pill
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = accentGreen,
                                modifier = Modifier.width(74.dp).height(32.dp),
                            ) {
                                Row(
                                    Modifier.fillMaxSize().padding(horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Icon(
                                        DinexNavigationIcons.Back,
                                        contentDescription = "Año anterior",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp).clickable { selYear-- },
                                    )
                                    Text(
                                        selYear.toString(),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                    )
                                    Icon(
                                        DinexNavigationIcons.Back,
                                        contentDescription = "Año siguiente",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp).rotate(180f).clickable { selYear++ },
                                    )
                                }
                            }
                        }

                        // Week Day Headers
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                            listOf("Lu", "Ma", "Mi", "Ju", "Vi", "Sa", "Do").forEach { dayLetter ->
                                Text(
                                    dayLetter,
                                    color = Color(0xFF536A5A),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.width(22.dp),
                                )
                            }
                        }

                        // Days Grid
                        val daysList = (1..lastDay).toList()
                        val rows = daysList.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            rows.forEach { rowDays ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                                    rowDays.forEach { d ->
                                        val isSelected = d == selectedDay
                                        Surface(
                                            onClick = { selectedDay = d },
                                            shape = RoundedCornerShape(6.dp),
                                            color = if (isSelected) accentGreen else Color(0xFFF0ECE1),
                                            modifier = Modifier.size(26.dp),
                                        ) {
                                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                Text(
                                                    d.toString(),
                                                    color = if (isSelected) Color.White else Color(0xFF1A1A1A),
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = 11.sp,
                                                )
                                            }
                                        }
                                    }
                                    repeat(7 - rowDays.size) {
                                        Spacer(Modifier.size(26.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accentGreen.copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f).height(38.dp),
                ) {
                    Text(t("Cancelar"), color = accentGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = { onSelectDate(selectedDay, selMonth, selYear); onDismiss() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accentGreen),
                    modifier = Modifier.weight(1f).height(38.dp),
                ) {
                    Text(t("Aceptar"), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {},
    )
}
