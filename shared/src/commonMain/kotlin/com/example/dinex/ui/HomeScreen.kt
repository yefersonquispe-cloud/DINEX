package com.example.dinex

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.max
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import kotlin.math.sin
import dinex.shared.generated.resources.Res
import dinex.shared.generated.resources.dinex_mascot_ai
import com.example.dinex.ui.temporada.LocalDinexTemporada
import com.example.dinex.ui.temporada.Temporada
import com.example.dinex.ui.temporada.SaludoNavidad
import com.example.dinex.ui.temporada.SaludoSanValentin
import com.example.dinex.ui.temporada.SaludoHalloween
import com.example.dinex.ui.temporada.SaludoFiestasPatrias
import com.example.dinex.ui.temporada.SaludoVerano
import com.example.dinex.ui.temporada.marcoTemporada
import com.example.dinex.ui.temporada.adornoSandiaVerano
import com.example.dinex.ui.temporada.coloresTarjeta
import com.example.dinex.ui.temporada.decoracionTarjeta
import com.example.dinex.ui.temporada.adornoMunecoNieveNavidad
import com.example.dinex.ui.temporada.adornoCartaValentin
import com.example.dinex.ui.temporada.adornoFantasmaHalloween
import com.example.dinex.ui.temporada.adornoSerpentinaPatria
import com.example.dinex.ui.temporada.GuirnaldaCumpleanos

private data class RetoPaleta(
    val fondo: List<Color>, val borde: List<Color>, val boton: List<Color>,
    val acento: Color, val segundo: Color, val titulo: Color, val subtitulo: Color,
)

@Composable
internal fun HomePage(
    movements: List<Movement>, dailyLimit: Float, streak: Int, savings: Double, goalName: String, goalTarget: Double,
    onDailyLimitChange: (Float) -> Unit,
    onHistory: () -> Unit,
    onAdd: () -> Unit = {},
    onGoalDetails: () -> Unit = {},
    goals: List<SavingsGoal> = emptyList(),
    onOpenGoal: (Int) -> Unit = {},
    onScan: () -> Unit = {},
    onVoice: () -> Unit = {},
    transitFare: TransitFareConfig? = null,
    onTransitFare: () -> Unit = {},
    onEditTransitFare: () -> Unit = {},
    onMore: () -> Unit = {},
    notificationsSupported: Boolean = false,
    notificationsEnabled: Boolean = true,
    onEnableNotifications: () -> Unit = {},
    seasonalChallengeClosed: Boolean = false,
    onCloseSeasonalChallenge: () -> Unit = {},
    onSeasonalGoal: (String) -> Unit = {},
    onSeasonalAnalysis: () -> Unit = {},
    /** Parte del ahorro que puso la alcancía Yupay: está en el cajón, no sale del saldo. */
    fromYupay: Double = 0.0,
) {
    val income = movements.asSequence().filter { it.income }.sumOf { it.amount }
    val expenses = movements.asSequence().filterNot { it.income }.sumOf { it.amount }
    val balance = income - expenses - (savings - fromYupay)
    val savingRate = if (income > 0) ((income - expenses) / income * 100).toInt().coerceIn(-999, 999) else 0
    val today = movements.asSequence().filter { !it.income && it.isToday() }.sumOf { it.amount }
    val monthly = movements.filter { it.isInCurrentMonth() }
    val recent = movements.sortedWith(compareByDescending<Movement> { it.dateIso() }.thenByDescending { it.id }).take(6)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val desktop = maxWidth >= 760.dp
        LazyColumn(
            modifier = Modifier.widthIn(max = 1180.dp).fillMaxWidth().align(Alignment.TopCenter),
            contentPadding = PaddingValues(start = if (desktop) 28.dp else 18.dp, end = if (desktop) 28.dp else 18.dp,
                top = 24.dp, bottom = if (desktop) 24.dp else 132.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item {
                when (LocalDinexTemporada.current) {
                    Temporada.NAVIDAD -> SaludoNavidad()
                    Temporada.SAN_VALENTIN -> SaludoSanValentin()
                    Temporada.HALLOWEEN -> SaludoHalloween()
                    Temporada.FIESTAS_PATRIAS -> SaludoFiestasPatrias()
                    Temporada.VERANO -> SaludoVerano()
                    Temporada.CUMPLEANOS -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GuirnaldaCumpleanos(Modifier.fillMaxWidth().height(17.dp))
                        DinexPageHeading(t("CUMPLEAÑOS"), t("¡Hoy es tu día!"), t("Celebra tus logros y elige tu próxima meta."))
                    }
                    null -> DinexPageHeading(currentMonthYearLabel(), "Tu dinero, con propósito.", "Cada movimiento cuenta. Dale forma a tu próximo objetivo.")
                }
            }
            if (notificationsSupported && !notificationsEnabled) {
                item { NotificationsNudge(onEnableNotifications) }
            }
            item {
                // Accesos rápidos arriba de los ahorros.
                val quick: @Composable () -> Unit = {
                    QuickActions(onScan = onScan, onVoice = onVoice, transitFare = transitFare,
                        onTransitFare = onTransitFare, onEditTransitFare = onEditTransitFare, onMore = onMore, wide = desktop)
                }
                if (desktop) Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    quick()
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            BalanceStrip(balance, income, expenses, savingRate)
                            if (!seasonalChallengeClosed) RetoTemporada(LocalDinexTemporada.current, onCloseSeasonalChallenge, onSeasonalGoal, onSeasonalAnalysis)
                        }
                        Box(Modifier.weight(1f)) { SavingsHero(savings, goals, onClick = onGoalDetails, onOpenGoal = onOpenGoal) }
                    }
                } else Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    BalanceStrip(balance, income, expenses, savingRate)
                    if (!seasonalChallengeClosed) RetoTemporada(LocalDinexTemporada.current, onCloseSeasonalChallenge, onSeasonalGoal, onSeasonalAnalysis)
                    quick()
                    SavingsHero(savings, goals, onClick = onGoalDetails, onOpenGoal = onOpenGoal)
                }
            }
            item {
                if (desktop) Row(horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.Top) {
                    Box(Modifier.weight(1f)) { SpendingOverview(monthly) }
                    Box(Modifier.weight(1f)) { RecentCard(recent, onHistory, empty = movements.isEmpty(), onAdd = onAdd) }
                } else Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    SpendingOverview(monthly)
                    RecentCard(recent, onHistory, empty = movements.isEmpty(), onAdd = onAdd)
                }
            }
            item {
                // La racha y el ahorro se abren ahora desde la billetera de la barra superior.
                DailyBudget(today, dailyLimit, onDailyLimitChange)
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}

@Composable
internal fun NotificationsNudge(onEnable: () -> Unit) {
    DinexCard(accent = Orange) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t("Activa tus alertas"), color = Night, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(t("Te avisamos si superas tu presupuesto diario y te recordamos ahorrar antes de que termine el día."),
                    color = Gray, fontSize = 11.sp,
                )
            }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = onEnable,
                colors = ButtonDefaults.buttonColors(containerColor = Green),
            ) { Text(t("Activar"), fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
    }
}

@Composable
internal fun RetoTemporada(temporada: Temporada?, cerrar: () -> Unit, crearMeta: (String) -> Unit, verAnalisis: () -> Unit) {
    val datos = when (temporada) {
        Temporada.NAVIDAD -> Triple("Regalos sin deudas", "Separa un poco cada semana para tus regalos.", "Regalos de Navidad")
        Temporada.SAN_VALENTIN -> Triple("Detalle con amor", "Un detalle pensado vale más que gastar de más.", "Detalle de San Valentín")
        Temporada.HALLOWEEN -> Triple("Gastos fantasma", "Busca esos gastos pequeños que se esconden en tu mes.", "")
        Temporada.FIESTAS_PATRIAS -> Triple("Cuida tu gratificación", "Prueba separar el 30 % antes de gastar.", "Mi gratificación")
        Temporada.VERANO -> Triple("Fondo playero", "Planea tus vacaciones sin sorpresas para tu bolsillo.", "Vacaciones")
        Temporada.CUMPLEANOS -> Triple("Regálate una meta", "Tu próximo sueño también merece una celebración.", "Mi regalo de cumpleaños")
        null -> return
    }
    val oscuro = DinexThemeState.dark
    val paleta = remember(temporada, oscuro) { paletaReto(temporada, oscuro) }
    val forma = RoundedCornerShape(RadiusLg)
    val fondo = remember(paleta) { Brush.linearGradient(paleta.fondo) }
    val borde = remember(paleta) { Brush.linearGradient(paleta.borde) }
    val boton = remember(paleta) { Brush.horizontalGradient(paleta.boton) }
    val subtitulo = t(datos.second).let {
        if (temporada == Temporada.CUMPLEANOS && it == datos.second) {
            it.replace(" también merece ", " también\nmerece ")
        } else it
    }
    Box(Modifier.fillMaxWidth().clip(forma).background(fondo).border(1.dp, borde, forma)) {
        RetoAdorno(temporada, paleta, Modifier.fillMaxWidth().height(30.dp).align(Alignment.TopCenter))
        // El encabezado empieza debajo del adorno y deja espacio para cerrar.
        Column(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 30.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                Modifier.widthIn(max = 320.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RetoEmblema(temporada, paleta, 46.dp)
                Spacer(Modifier.width(6.dp))
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(t("RETO DE TEMPORADA"), color = paleta.acento, fontSize = 9.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp, maxLines = 1, textAlign = TextAlign.Center)
                    Text(t(datos.first), color = paleta.titulo, fontSize = 17.sp, lineHeight = 21.sp,
                        fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                }
                Box(
                    Modifier.size(40.dp)
                        .clickable(onClickLabel = t("Cerrar reto"), onClick = cerrar)
                        .semantics { contentDescription = t("Cerrar reto") },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(28.dp).clip(CircleShape)
                            .background(paleta.acento.copy(alpha = if (oscuro) .18f else .10f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("×", color = paleta.acento, fontSize = 18.sp, lineHeight = 18.sp)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(subtitulo, modifier = Modifier.widthIn(max = 280.dp).fillMaxWidth(),
                color = paleta.subtitulo, fontSize = 12.sp, lineHeight = 16.sp, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { if (datos.third.isBlank()) verAnalisis() else crearMeta(datos.third) },
                modifier = Modifier.widthIn(max = 292.dp).fillMaxWidth().padding(horizontal = 16.dp)
                    .height(40.dp).background(boton, CircleShape),
                shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 16.dp),
            ) {
                Text(t(if (datos.third.isBlank()) "Ver análisis" else "Crear meta"),
                    color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
    }
}

private fun paletaReto(temporada: Temporada, oscuro: Boolean): RetoPaleta {
    val tonos = when (temporada) {
        Temporada.NAVIDAD -> listOf(Color(0xFFFFFAF1), Color(0xFFF1F4EB), Color(0xFF172C2A), Color(0xFFA94D51), Color(0xFFC6A366), Color(0xFF802F3A))
        Temporada.SAN_VALENTIN -> listOf(Color(0xFFFFF6F7), Color(0xFFF9EDF1), Color(0xFF302532), Color(0xFFAD5778), Color(0xFFD4A674), Color(0xFF823D60))
        Temporada.HALLOWEEN -> listOf(Color(0xFFFFF8F0), Color(0xFFF2EDF4), Color(0xFF292333), Color(0xFFB97540), Color(0xFF8B719D), Color(0xFF764A5C))
        Temporada.FIESTAS_PATRIAS -> listOf(Color(0xFFFFFAF7), Color(0xFFF4EBE9), Color(0xFF30272B), Color(0xFFB3434F), Color(0xFFC9A66F), Color(0xFF92323E))
        Temporada.VERANO -> listOf(Color(0xFFFFF8EF), Color(0xFFECF5F2), Color(0xFF203238), Color(0xFFB9684F), Color(0xFF5A9E9C), Color(0xFF91523F))
        Temporada.CUMPLEANOS -> listOf(Color(0xFFFFF7F3), Color(0xFFF5EFEA), Color(0xFF302633), Color(0xFFAE607C), Color(0xFFD7AD62), Color(0xFF81304F))
    }
    val accent = tonos[3]
    val second = tonos[4]
    val darkBase = tonos[2]
    val background = if (oscuro) listOf(darkBase, lerp(darkBase, accent, .14f), darkBase)
        else listOf(tonos[0], tonos[1], tonos[0])
    val ink = if (oscuro) Color(0xFFFFF8F2) else Color(0xFF302A31)
    val sub = if (oscuro) Color(0xFFE0D4D4) else Color(0xFF645D62)
    return RetoPaleta(background, listOf(accent.copy(alpha = .55f), second.copy(alpha = .65f), accent.copy(alpha = .38f)),
        listOf(tonos[5], lerp(tonos[5], accent, .33f)),
        if (oscuro) lerp(accent, Color.White, .38f) else lerp(accent, Color.Black, .16f), second, ink, sub)
}

@Composable
private fun RetoAdorno(temporada: Temporada, paleta: RetoPaleta, modifier: Modifier = Modifier) {
    if (temporada == Temporada.CUMPLEANOS) {
        Box(modifier) { GuirnaldaCumpleanos(Modifier.fillMaxWidth().height(19.dp)) }
        return
    }
    Box(modifier.drawWithCache {
        val w = size.width
        val u = 1.dp.toPx()
        val heart = Path().apply {
            moveTo(w * .22f, 22 * u)
            cubicTo(w * .17f, 14 * u, w * .17f, 8 * u, w * .22f, 13 * u)
            cubicTo(w * .27f, 8 * u, w * .27f, 14 * u, w * .22f, 22 * u)
            close()
        }
        val bat = Path().apply {
            moveTo(w * .53f, 18 * u)
            quadraticTo(w * .49f, 10 * u, w * .46f, 17 * u)
            quadraticTo(w * .49f, 15 * u, w * .49f, 22 * u)
            quadraticTo(w * .53f, 18 * u, w * .57f, 22 * u)
            quadraticTo(w * .57f, 15 * u, w * .60f, 17 * u)
            quadraticTo(w * .57f, 10 * u, w * .53f, 18 * u)
            close()
        }
        onDrawBehind {
            when (temporada) {
                Temporada.NAVIDAD -> {
                    repeat(9) { i ->
                        val x = w * (i + .55f) / 9f
                        val y = (10 + (i * 7 % 18)) * u
                        drawCircle(if (i % 3 == 0) paleta.segundo else paleta.acento,
                            (if (i % 2 == 0) 1.5f else 2.2f) * u, Offset(x, y), alpha = .40f)
                    }
                }
                Temporada.SAN_VALENTIN -> {
                    drawPath(heart, paleta.acento.copy(alpha = .25f))
                    drawCircle(paleta.segundo.copy(alpha = .34f), 2.3f * u, Offset(w * .42f, 11 * u))
                    drawCircle(paleta.acento.copy(alpha = .3f), 1.7f * u, Offset(w * .66f, 24 * u))
                }
                Temporada.HALLOWEEN -> {
                    drawCircle(paleta.segundo.copy(alpha = .27f), 10 * u, Offset(w * .22f, 14 * u))
                    drawCircle(paleta.fondo.first(), 9 * u, Offset(w * .25f, 11 * u))
                    drawPath(bat, paleta.acento.copy(alpha = .32f))
                }
                Temporada.FIESTAS_PATRIAS -> {
                    drawLine(paleta.acento.copy(alpha = .37f), Offset(w * .12f, 7 * u), Offset(w * .68f, 7 * u), 3 * u, StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = .60f), Offset(w * .12f, 11 * u), Offset(w * .68f, 11 * u), 3 * u, StrokeCap.Round)
                    drawLine(paleta.acento.copy(alpha = .25f), Offset(w * .12f, 15 * u), Offset(w * .68f, 15 * u), 3 * u, StrokeCap.Round)
                }
                Temporada.VERANO -> {
                    val center = Offset(w * .25f, 8 * u)
                    repeat(7) { i ->
                        val a = (i * 25f + 15f) * PI.toFloat() / 180f
                        drawLine(paleta.segundo.copy(alpha = .32f),
                            center + Offset(kotlin.math.cos(a) * 11 * u, kotlin.math.sin(a) * 11 * u),
                            center + Offset(kotlin.math.cos(a) * 19 * u, kotlin.math.sin(a) * 19 * u), 1.4f * u, StrokeCap.Round)
                    }
                    drawCircle(paleta.segundo.copy(alpha = .25f), 7 * u, center)
                }
                Temporada.CUMPLEANOS -> Unit
            }
        }
    })
}

@Composable
private fun RetoEmblema(temporada: Temporada, paleta: RetoPaleta, lado: androidx.compose.ui.unit.Dp = 66.dp) {
    Box(Modifier.size(lado).drawWithCache {
        val w = size.width
        val u = w / 66f
        val c = Offset(w / 2f, w / 2f)
        val halo = Brush.radialGradient(listOf(paleta.segundo.copy(alpha = .28f), Color.Transparent), center = c, radius = w * .5f)
        val disk = Brush.linearGradient(listOf(paleta.acento.copy(alpha = .19f), paleta.segundo.copy(alpha = .15f)))
        val heart = Path().apply {
            moveTo(33 * u, 46 * u)
            cubicTo(12 * u, 32 * u, 20 * u, 18 * u, 33 * u, 27 * u)
            cubicTo(46 * u, 18 * u, 54 * u, 32 * u, 33 * u, 46 * u)
            close()
        }
        val wave = Path().apply {
            moveTo(13 * u, 44 * u)
            cubicTo(21 * u, 39 * u, 25 * u, 49 * u, 33 * u, 44 * u)
            cubicTo(41 * u, 39 * u, 45 * u, 49 * u, 53 * u, 44 * u)
        }
        onDrawBehind {
            drawCircle(halo, w * .5f, c)
            drawCircle(disk, 27 * u, c)
            drawCircle(paleta.segundo.copy(alpha = .43f), 27 * u, c, style = Stroke(1 * u))
            when (temporada) {
                Temporada.NAVIDAD -> {
                    drawRoundRect(paleta.acento, Offset(22 * u, 29 * u), androidx.compose.ui.geometry.Size(22 * u, 20 * u), CornerRadius(3 * u))
                    drawRoundRect(paleta.segundo, Offset(19 * u, 27 * u), androidx.compose.ui.geometry.Size(28 * u, 5 * u), CornerRadius(2 * u))
                    drawLine(Color.White.copy(alpha = .87f), Offset(33 * u, 28 * u), Offset(33 * u, 49 * u), 3 * u)
                    drawOval(paleta.segundo, Offset(25 * u, 21 * u), androidx.compose.ui.geometry.Size(8 * u, 7 * u), style = Stroke(2 * u))
                    drawOval(paleta.segundo, Offset(33 * u, 21 * u), androidx.compose.ui.geometry.Size(8 * u, 7 * u), style = Stroke(2 * u))
                }
                Temporada.SAN_VALENTIN -> {
                    drawPath(heart, paleta.acento)
                    drawCircle(Color.White.copy(alpha = .5f), 2 * u, Offset(26 * u, 29 * u))
                }
                Temporada.HALLOWEEN -> {
                    drawOval(paleta.acento, Offset(19 * u, 25 * u), androidx.compose.ui.geometry.Size(28 * u, 24 * u))
                    drawOval(paleta.segundo.copy(alpha = .5f), Offset(25 * u, 25 * u), androidx.compose.ui.geometry.Size(16 * u, 24 * u))
                    drawLine(Color(0xFF587456), Offset(33 * u, 26 * u), Offset(34 * u, 20 * u), 3 * u, StrokeCap.Round)
                    drawCircle(paleta.titulo, 1.6f * u, Offset(27 * u, 36 * u))
                    drawCircle(paleta.titulo, 1.6f * u, Offset(39 * u, 36 * u))
                    drawArc(paleta.titulo, 15f, 150f, false, Offset(27 * u, 36 * u), androidx.compose.ui.geometry.Size(12 * u, 9 * u), style = Stroke(1.4f * u))
                }
                Temporada.FIESTAS_PATRIAS -> {
                    drawLine(paleta.acento, Offset(27 * u, 43 * u), Offset(23 * u, 53 * u), 5 * u)
                    drawLine(paleta.acento, Offset(39 * u, 43 * u), Offset(43 * u, 53 * u), 5 * u)
                    drawCircle(paleta.acento, 17 * u, c)
                    drawCircle(Color.White, 12 * u, c)
                    drawCircle(paleta.acento, 6.5f * u, c)
                    drawCircle(paleta.segundo, 2 * u, c)
                }
                Temporada.VERANO -> {
                    repeat(8) { i ->
                        val a = i * PI.toFloat() / 4f
                        drawLine(paleta.segundo, Offset((33 + kotlin.math.cos(a) * 13) * u, (29 + kotlin.math.sin(a) * 13) * u),
                            Offset((33 + kotlin.math.cos(a) * 18) * u, (29 + kotlin.math.sin(a) * 18) * u), 1.5f * u, StrokeCap.Round)
                    }
                    drawCircle(paleta.segundo, 9 * u, Offset(33 * u, 29 * u))
                    drawPath(wave, paleta.acento, style = Stroke(2.2f * u, cap = StrokeCap.Round))
                    drawLine(paleta.acento.copy(alpha = .65f), Offset(19 * u, 51 * u), Offset(47 * u, 51 * u), 1.4f * u, StrokeCap.Round)
                }
                Temporada.CUMPLEANOS -> {
                    drawRoundRect(paleta.acento, Offset(21 * u, 36 * u), androidx.compose.ui.geometry.Size(24 * u, 14 * u), CornerRadius(3 * u))
                    drawRoundRect(Color(0xFFFFF1DD), Offset(20 * u, 32 * u), androidx.compose.ui.geometry.Size(26 * u, 6 * u), CornerRadius(3 * u))
                    drawLine(paleta.segundo, Offset(33 * u, 32 * u), Offset(33 * u, 23 * u), 3 * u)
                    drawOval(paleta.segundo, Offset(31 * u, 17 * u), androidx.compose.ui.geometry.Size(4 * u, 7 * u))
                    drawCircle(Color.White.copy(alpha = .55f), 1.5f * u, Offset(26 * u, 35 * u))
                }
            }
        }
    })
}

@Composable
private fun QuickActions(
    onScan: () -> Unit,
    onVoice: () -> Unit,
    transitFare: TransitFareConfig?,
    onTransitFare: () -> Unit,
    onEditTransitFare: () -> Unit,
    onMore: () -> Unit,
    wide: Boolean = false,
) {
    // Los cuatro con la misma forma: ícono, nombre y una línea corta debajo, así quedan alineados.
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(if (wide) 16.dp else 10.dp)) {
        QuickActionTile("Escanear", "Boleta o foto", DinexNavigationIcons.ScanReceipt, GreenDark, onScan, wide, Modifier.weight(1f))
        QuickActionTile("Voz", "Oye Dinex", DinexNavigationIcons.Microphone, ElectricBlue, onVoice, wide, Modifier.weight(1f))
        QuickActionTile("Pasaje", transitFare?.city ?: t("Configurar"), DinexCategoryIcons.Transport,
            DinexCategoryIcons.colorForCategory("Transporte"), onTransitFare, wide, Modifier.weight(1f),
            onLongClick = onEditTransitFare)
        QuickActionTile("Más", "Automático", DinexNavigationIcons.More, Orange, onMore, wide, Modifier.weight(1f))
    }
}

/** Acceso rápido del inicio. Solo Pasaje ofrece pulsación larga para editar su tarifa. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickActionTile(
    label: String,
    caption: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit,
    wide: Boolean,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Surface(
        modifier = modifier.fillMaxHeight().clip(RoundedCornerShape(RadiusMd))
            .marcoTemporada(RadiusMd, adorno = false)
            .then(if (label == "Más") when (LocalDinexTemporada.current) {
                Temporada.NAVIDAD -> Modifier.adornoMunecoNieveNavidad()
                Temporada.SAN_VALENTIN -> Modifier.adornoCartaValentin()
                Temporada.HALLOWEEN -> Modifier.adornoFantasmaHalloween()
                Temporada.FIESTAS_PATRIAS -> Modifier.adornoSerpentinaPatria()
                Temporada.VERANO -> Modifier.adornoSandiaVerano()
                Temporada.CUMPLEANOS -> Modifier.drawWithContent {
                    drawContent()
                    val gold = Color(0xFFD7AD62).copy(alpha = .54f)
                    val rose = Color(0xFFAF6580).copy(alpha = .38f)
                    val x = size.width - 14.dp.toPx()
                    val y = 15.dp.toPx()
                    drawCircle(Brush.radialGradient(listOf(rose, Color.Transparent), Offset(x, y), 20.dp.toPx()), 20.dp.toPx(), Offset(x, y))
                    drawLine(gold, Offset(x - 5.dp.toPx(), y), Offset(x + 5.dp.toPx(), y), 1.dp.toPx(), StrokeCap.Round)
                    drawLine(gold, Offset(x, y - 5.dp.toPx()), Offset(x, y + 5.dp.toPx()), 1.dp.toPx(), StrokeCap.Round)
                    drawCircle(gold, 1.dp.toPx(), Offset(x - 12.dp.toPx(), y + 12.dp.toPx()))
                }
                null -> Modifier
            } else Modifier)
            .hoverable(interaction)
            .then(if (onLongClick == null) Modifier.clickable(onClickLabel = t(label), onClick = onClick)
                else Modifier.combinedClickable(onClickLabel = t("Registrar pasaje"), onLongClickLabel = t("Editar pasaje"),
                    onClick = onClick, onLongClick = onLongClick)),
        shape = RoundedCornerShape(RadiusMd),
        color = when {
            hovered -> SurfaceHover
            else -> Card
        },
        border = BorderStroke(1.dp, if (hovered) accent.copy(alpha = .45f) else Border),
    ) {
        val badge: @Composable () -> Unit = {
            Box(
                Modifier.size(46.dp).clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = .12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(22.dp))
            }
        }
        val captionRow: @Composable () -> Unit = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(t(caption), color = Gray, fontSize = if (wide) 11.sp else 10.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (wide) {
            // Escritorio: una fila compacta con la descripción al lado.
            Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                badge()
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(t(label), color = Night, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                    captionRow()
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 4.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                badge()
                Spacer(Modifier.height(8.dp))
                Text(t(label), color = Night, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                captionRow()
            }
        }
    }
}

/**
 * Tarjeta Dinex del inicio: esmeralda intensa en modo claro y zafiro en modo oscuro, con luces de color,
 * filo dorado, chip, logo DINEX con la mascota, líneas finas como las de un billete, una chakana andina
 * de marca de agua y una franja de rombos como el tejido del chullo. Muestra el saldo, cuánto de los
 * ingresos ya se usó y los totales del mes.
 */
@Composable
internal fun BalanceStrip(balance: Double, income: Double, expenses: Double, savingRate: Int) {
    val dark = DinexThemeState.dark
    // Colores propios de la tarjeta (no cambian el resto de la app).
    val temporada = LocalDinexTemporada.current
    val colores = coloresTarjeta(temporada, dark)
    val base = colores.base
    val aurora = colores.aurora
    val warm = colores.luzInferior
    val barStart = if (dark) Color(0xFFA493FF) else Color(0xFFD8F26A)
    val gold = Color(0xFFF2D48A)
    val spentShare = if (income > 0) (expenses / income).toFloat().coerceIn(0f, 1f) else 0f
    val spentAnim by animateFloatAsState(spentShare, tween(900, easing = FastOutSlowInEasing))
    val overspent = income > 0 && expenses > income
    val shape = RoundedCornerShape(RadiusLg)
    Box(
        Modifier.fillMaxWidth().dinexEntrance()
            .shadow(18.dp, shape, ambientColor = base[1].copy(alpha = .45f), spotColor = base[2].copy(alpha = .75f))
            .clip(shape)
            .background(Brush.linearGradient(base))
            .border(1.dp, Brush.linearGradient(listOf(gold.copy(alpha = .8f), Color.White.copy(alpha = .06f), gold.copy(alpha = .5f))), shape)
            .drawBehind {
                val w = size.width
                val h = size.height
                // Luces de color: una arriba a la derecha y otra abajo a la izquierda.
                val top = Offset(w * .95f, -h * .08f)
                drawCircle(Brush.radialGradient(listOf(aurora.copy(alpha = if (dark) .46f else .36f), aurora.copy(alpha = 0f)), center = top, radius = w * .7f),
                    radius = w * .7f, center = top)
                val bottom = Offset(w * .02f, h * 1.08f)
                drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = .34f), warm.copy(alpha = 0f)), center = bottom, radius = w * .62f),
                    radius = w * .62f, center = bottom)
                // Líneas onduladas finas, como las de seguridad de un billete; se desvanecen hacia el texto.
                val ink = Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0f), Color.White.copy(alpha = .15f)), startX = w * .3f, endX = w)
                val lineWidth = .8.dp.toPx()
                for (k in 0 until 9) {
                    val wave = Path()
                    val amplitude = h * (.06f + k * .011f)
                    val middle = h * (.34f + k * .036f)
                    var x = 0f
                    wave.moveTo(0f, middle)
                    while (x <= w) {
                        wave.lineTo(x, middle + amplitude * sin(x / w * 2f * PI.toFloat() * 1.3f + k * .42f))
                        x += 6f
                    }
                    drawPath(wave, ink, style = Stroke(lineWidth))
                }
                drawChakana(Offset(w * .63f, h * .41f), 7.5.dp.toPx(), Color.White.copy(alpha = .14f))
                // Reflejo diagonal, como el brillo de una tarjeta plastificada.
                drawRect(Brush.linearGradient(
                    0f to Color.Transparent, .40f to Color.Transparent, .49f to Color.White.copy(alpha = .10f),
                    .58f to Color.Transparent, 1f to Color.Transparent,
                    start = Offset.Zero, end = Offset(w, h)))
                drawAndeanBand(gold, aurora)
                if (temporada == Temporada.CUMPLEANOS) {
                    // Lazo fino sobre el borde; deja libre el saldo y los indicadores.
                    val x = w * .54f
                    val y = 5.dp.toPx()
                    val cinta = Color(0xFFFFE5AF).copy(alpha = .48f)
                    drawLine(cinta, Offset(w * .30f, y), Offset(w * .75f, y), .9.dp.toPx(), StrokeCap.Round)
                    drawOval(cinta, Offset(x - 12.dp.toPx(), y - 2.dp.toPx()), androidx.compose.ui.geometry.Size(12.dp.toPx(), 8.dp.toPx()), style = Stroke(.9.dp.toPx()))
                    drawOval(cinta, Offset(x, y - 2.dp.toPx()), androidx.compose.ui.geometry.Size(12.dp.toPx(), 8.dp.toPx()), style = Stroke(.9.dp.toPx()))
                    drawCircle(Color(0xFFFFEED1).copy(alpha = .7f), 1.6.dp.toPx(), Offset(x, y + 2.dp.toPx()))
                    drawCircle(cinta, 1.dp.toPx(), Offset(w * .17f, h * .21f))
                    drawCircle(cinta, .8.dp.toPx(), Offset(w * .89f, h * .54f))
                }
            }.decoracionTarjeta(temporada),
    ) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 24.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                CardChip()
                Spacer(Modifier.width(8.dp))
                ContactlessMark(Modifier.size(width = 12.dp, height = 18.dp))
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(Color.White).border(1.5.dp, gold, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Image(painterResource(Res.drawable.dinex_mascot_ai), contentDescription = null, modifier = Modifier.size(23.dp)) }
                Spacer(Modifier.width(7.dp))
                Text("DINEX", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 2.8.sp)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(t("SALDO DISPONIBLE"), color = Color.White.copy(alpha = .95f), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 1.3.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (income > 0) {
                    Spacer(Modifier.width(8.dp))
                    Row(
                        Modifier.clip(CircleShape).background(if (overspent) Color(0x40FF8FA3) else Color.White.copy(alpha = .14f))
                            .border(1.dp, if (overspent) Color(0x80FFC0CB) else gold.copy(alpha = .45f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(if (overspent) Color(0xFFFFB4BE) else gold))
                        Spacer(Modifier.width(5.dp))
                        Text(if (overspent) t("Gastas de más") else t("Ahorras {0}%", savingRate.coerceAtLeast(0)),
                            color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
            Text(
                moneyGrouped(rememberCountUp(balance)), color = Color.White, fontWeight = FontWeight.ExtraBold,
                fontSize = 32.sp, letterSpacing = (-1).sp, maxLines = 1,
                style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = .28f), Offset(0f, 3f), 10f)),
            )
            if (income > 0) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(Color.White.copy(alpha = .15f))) {
                        Box(
                            Modifier.fillMaxWidth(spentAnim).fillMaxHeight().clip(CircleShape)
                                .background(
                                    if (spentShare >= .8f) Brush.horizontalGradient(listOf(Color(0xFFFF8FA3), Color(0xFFFFC2CB)))
                                    else Brush.horizontalGradient(listOf(barStart, aurora)),
                                ),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(t("Usaste {0}%", ((expenses / income) * 100).toInt()), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                        style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = .35f), Offset(0f, 1f), 4f)))
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BalanceStat("Ingresos", moneyGrouped(income), Modifier.weight(1f), expense = false)
                BalanceStat("Gastos", moneyGrouped(expenses), Modifier.weight(1f), expense = true)
            }
        }
    }
}

/** Chakana (cruz andina escalonada) en línea fina, doble y con su círculo al centro. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawChakana(center: Offset, unit: Float, color: Color) {
    val corners = listOf(-1 to -3, 1 to -3, 1 to -2, 2 to -2, 2 to -1, 3 to -1, 3 to 1, 2 to 1, 2 to 2, 1 to 2,
        1 to 3, -1 to 3, -1 to 2, -2 to 2, -2 to 1, -3 to 1, -3 to -1, -2 to -1, -2 to -2, -1 to -2)
    val stroke = Stroke(1.2.dp.toPx())
    for (scale in listOf(1f, .7f)) {
        val shape = Path()
        corners.forEachIndexed { i, (x, y) ->
            val px = center.x + x * unit * scale
            val py = center.y + y * unit * scale
            if (i == 0) shape.moveTo(px, py) else shape.lineTo(px, py)
        }
        shape.close()
        drawPath(shape, color, style = stroke)
    }
    drawCircle(color, radius = unit * .7f, center = center, style = stroke)
}

/** Franja andina al pie de la tarjeta: rombos dorados y de color, como el tejido del chullo de la mascota. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawAndeanBand(gold: Color, accent: Color) {
    val unit = 7.dp.toPx()
    val y = size.height - unit * 1.35f
    drawLine(gold.copy(alpha = .35f), Offset(0f, y - unit * .95f), Offset(size.width, y - unit * .95f), 1.dp.toPx())
    var x = unit
    var i = 0
    while (x < size.width) {
        val color = if (i % 2 == 0) gold.copy(alpha = .8f) else accent.copy(alpha = .75f)
        val half = unit * .6f
        val diamond = Path().apply {
            moveTo(x, y - half); lineTo(x + half, y); lineTo(x, y + half); lineTo(x - half, y); close()
        }
        drawPath(diamond, color)
        drawCircle(Color.White.copy(alpha = .35f), radius = 1.1.dp.toPx(), center = Offset(x + unit, y))
        x += unit * 2f
        i++
    }
}

/** Chip dorado de tarjeta dibujado a mano. */
@Composable
private fun CardChip() {
    Canvas(Modifier.size(width = 34.dp, height = 25.dp)) {
        val r = CornerRadius(6.dp.toPx())
        drawRoundRect(Brush.linearGradient(listOf(Color(0xFFFFEDB0), Color(0xFFE2BC5F), Color(0xFFB98F38), Color(0xFFEBCB7A)),
            start = Offset.Zero, end = Offset(size.width, size.height)), cornerRadius = r)
        val line = Color(0xFF7E5E1E).copy(alpha = .55f)
        val w = 1.dp.toPx()
        drawLine(line, Offset(size.width * .34f, 0f), Offset(size.width * .34f, size.height), w)
        drawLine(line, Offset(size.width * .66f, 0f), Offset(size.width * .66f, size.height), w)
        drawLine(line, Offset(0f, size.height * .5f), Offset(size.width * .34f, size.height * .5f), w)
        drawLine(line, Offset(size.width * .66f, size.height * .5f), Offset(size.width, size.height * .5f), w)
        drawRoundRect(line, topLeft = Offset(size.width * .34f, size.height * .28f),
            size = androidx.compose.ui.geometry.Size(size.width * .32f, size.height * .44f), cornerRadius = CornerRadius(3.dp.toPx()), style = Stroke(w))
        drawRoundRect(Color.White.copy(alpha = .45f), cornerRadius = r, style = Stroke(w))
    }
}

/** Ondas de pago sin contacto. */
@Composable
private fun ContactlessMark(modifier: Modifier) {
    Canvas(modifier) {
        val stroke = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
        for (k in 0..2) {
            val radius = size.height * (.22f + k * .17f)
            drawArc(Color.White.copy(alpha = .9f - k * .15f), startAngle = -50f, sweepAngle = 100f, useCenter = false,
                topLeft = Offset(-radius + 2.dp.toPx(), size.height / 2 - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2), style = stroke)
        }
    }
}

@Composable
private fun BalanceStat(label: String, value: String, modifier: Modifier, expense: Boolean) {
    // Cajita de vidrio: ícono suave, etiqueta pequeña y monto en blanco con el signo de color.
    val accent = if (expense) Color(0xFFFF9DB0) else Color(0xFF7DF2B8)
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier.clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = .16f), Color.White.copy(alpha = .06f))))
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = .28f), Color.White.copy(alpha = .06f))), shape)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier.size(20.dp).clip(RoundedCornerShape(7.dp)).background(accent.copy(alpha = .2f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (expense) DinexNavigationIcons.ArrowDown else DinexNavigationIcons.ArrowUp, contentDescription = null,
                    tint = accent, modifier = Modifier.size(12.dp))
            }
            Text(t(label).uppercase(), color = Color.White.copy(alpha = .82f), fontSize = 10.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp, maxLines = 1)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (expense) "−" else "+", color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            Spacer(Modifier.width(3.dp))
            Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, style = TextStyle(shadow = Shadow(Color.Black.copy(alpha = .3f), Offset(0f, 1f), 3f)))
        }
    }
}

@Composable
internal fun MiniStat(label: String, value: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(RadiusSm), color = Card.copy(alpha = .65f), border = BorderStroke(1.dp, tint.copy(alpha = .24f))) {
        Column(Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (label == "Ingresos" || label == "Gastos") Icon(if (label == "Ingresos") DinexNavigationIcons.ArrowUp else DinexNavigationIcons.ArrowDown, null, tint = tint, modifier = Modifier.size(14.dp))
                Text(t(label), color = Gray, fontSize = 12.sp)
            }
            Text(value, color = tint, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 2)
        }
    }
}

/**
 * Tarjeta de ahorro del inicio: el total reservado, el avance de todas las metas juntas
 * y un resumen de hasta tres metas. Tocar la tarjeta abre "Mis metas"; tocar una meta la abre directo.
 */
@Composable
internal fun SavingsHero(
    savings: Double,
    goals: List<SavingsGoal>,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onOpenGoal: (Int) -> Unit = {},
) {
    val totalTarget = goals.sumOf { it.target }
    val withTarget = goals.filter { it.target > 0 }
    val progress = if (withTarget.isNotEmpty()) (withTarget.sumOf { minOf(it.saved, it.target) } / withTarget.sumOf { it.target }).toFloat().coerceIn(0f, 1f) else 0f
    val missing = (totalTarget - withTarget.sumOf { minOf(it.saved, it.target) }).coerceAtLeast(0.0)
    DinexCard(modifier = modifier.fillMaxWidth(), accent = Green, onClick = onClick) {
        // Encabezado
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Green.copy(alpha = if (DinexThemeState.dark) .22f else .09f)),
                contentAlignment = Alignment.Center,
            ) { Icon(DinexNavigationIcons.Target, null, tint = GreenDark, modifier = Modifier.size(18.dp)) }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(t("Mis ahorros"), color = Night, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(t("Cada sol te acerca a tu meta"), color = Gray, fontSize = 12.sp)
            }
            Text(
                when (goals.size) { 0 -> t("Sin metas"); 1 -> t("1 meta"); else -> t("{0} metas", goals.size) },
                color = NightSoft, fontSize = 11.sp, fontWeight = FontWeight.Medium,
                modifier = Modifier.border(1.dp, Border, CircleShape).padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        // Total ahorrado y avance general
        Spacer(Modifier.height(18.dp))
        Text(t("Total ahorrado"), color = Gray, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(moneyGrouped(savings), color = Night, fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = (-0.5).sp, modifier = Modifier.weight(1f))
            if (totalTarget > 0) Text(savingsPercent(progress), color = GreenDark, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 6.dp))
        }
        if (totalTarget > 0) {
            Spacer(Modifier.height(10.dp))
            SavingsProgress(progress, Green, 12.dp)
            Spacer(Modifier.height(8.dp))
            Row {
                Text(t("Meta total {0}", moneyGrouped(totalTarget)), color = Gray, fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text(if (missing > 0) t("Faltan {0}", moneyGrouped(missing)) else t("¡Metas cumplidas!"), color = Gray, fontSize = 11.sp)
            }
        }

        // Metas
        Spacer(Modifier.height(18.dp))
        if (goals.isEmpty()) {
            Text(t("Crea una meta para darle un propósito a tu ahorro."), color = Gray, fontSize = 13.sp)
        } else {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Card).border(1.dp, Border.copy(alpha = .8f), RoundedCornerShape(14.dp))) {
                // Se muestran primero las metas con más avance, sin alterar sus importes.
                val shown = goals.sortedByDescending { if (it.target > 0) it.saved / it.target else 0.0 }.take(3)
                shown.forEachIndexed { index, goal ->
                    SavingsGoalRow(goal) { onOpenGoal(goal.id) }
                    if (index < shown.lastIndex) HorizontalDivider(color = Border.copy(alpha = .7f), modifier = Modifier.padding(horizontal = 14.dp))
                }
            }
            if (goals.size > 3) {
                Spacer(Modifier.height(8.dp))
                Text(t("Y {0}", countLabel(goals.size - 3, "meta más", "metas más")), color = Gray, fontSize = 11.sp)
            }
        }

        if (onClick != null) {
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (goals.isEmpty()) t("Crear mi primera meta") else t("Ver todas mis metas"),
                    color = GreenDark, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(DinexNavigationIcons.Chevron, null, tint = GreenDark, modifier = Modifier.size(16.dp))
            }
        }
    }
}

/** Una meta en una fila: nombre, avance en porcentaje, cuánto lleva de cuánto y su barra. */
@Composable
private fun SavingsGoalRow(goal: SavingsGoal, onOpen: () -> Unit) {
    val name = displayGoalName(goal.name)
    val goalProgress = if (goal.target > 0) (goal.saved / goal.target).toFloat().coerceIn(0f, 1f) else 0f
    Column(
        Modifier.fillMaxWidth().clickable(onClickLabel = t("Abrir meta {0}", name), onClick = onOpen).padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = Night, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (goal.target > 0) Text(
                savingsPercent(goalProgress),
                color = if (goalProgress >= 1f) Color.White else GreenDark, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                modifier = Modifier.clip(CircleShape).background(if (goalProgress >= 1f) Green else Green.copy(alpha = if (DinexThemeState.dark) .22f else .10f))
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(moneyGrouped(goal.saved), color = Night, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            if (goal.target > 0) Text(t(" de {0}", moneyGrouped(goal.target)), color = Gray, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            else Text(t(" ahorrados"), color = Gray, fontSize = 12.sp)
        }
        if (goal.target > 0) {
            Spacer(Modifier.height(10.dp))
            SavingsProgress(goalProgress, Green, 10.dp)
        }
    }
}

/** 0.2 %, 4.5 %, 37 %: con decimal cuando el avance es pequeño, para que no diga solo "<1%". */
private fun savingsPercent(progress: Float): String {
    val value = progress * 100
    return when {
        value <= 0f -> "0%"
        value < 10f -> "${fixed(value.toDouble(), 1)}%"
        else -> "${value.toInt()}%"
    }
}

/**
 * Barra de ahorro de Dinex: degradado verde que avanza animado, hitos al 25, 50 y 75 %
 * que se encienden al pasarlos, un brillo que recorre el avance y una perla en la punta.
 */
@Composable
private fun SavingsProgress(progress: Float, color: Color, height: androidx.compose.ui.unit.Dp) {
    val still = LocalDinexReducedMotion.current
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), tween(if (still) 0 else 900, easing = FastOutSlowInEasing), label = "avance de ahorro")
    val shine by rememberInfiniteTransition(label = "brillo de ahorro").animateFloat(
        0f, if (still) 0f else 1f, infiniteRepeatable(tween(2200, easing = LinearEasing)), label = "brillo",
    )
    val track = if (DinexThemeState.dark) CardRaised else Color(0xFFE6EFE9)
    val dark = Color(0xFF0E5A36)
    val lime = Color(0xFF7BE0A0)
    val tick = if (DinexThemeState.dark) Color.White.copy(alpha = .18f) else Color(0xFFC9DACF)
    Canvas(Modifier.fillMaxWidth().height(height).semantics { contentDescription = t("Avance {0}", savingsPercent(progress)) }) {
        val h = size.height
        val r = CornerRadius(h / 2f, h / 2f)
        drawRoundRect(track, size = size, cornerRadius = r)
        // Hitos: se ven sobre la pista y se encienden cuando el avance los pasa.
        listOf(.25f, .5f, .75f).forEach { mark ->
            val x = size.width * mark
            val reached = animated >= mark
            drawCircle(if (reached) Color.White.copy(alpha = .85f) else tick, h * .16f, Offset(x, h / 2f))
        }
        if (progress <= 0f) return@Canvas
        val w = maxOf(size.width * animated, h)
        drawRoundRect(
            Brush.horizontalGradient(listOf(dark, color, lime), startX = 0f, endX = maxOf(w, 1f)),
            size = androidx.compose.ui.geometry.Size(w, h), cornerRadius = r,
        )
        // Brillo que recorre la parte avanzada.
        if (!still && w > h * 2) {
            val band = w * .35f
            val x = -band + (w + band) * shine
            clipRect(right = w) {
                drawRoundRect(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .38f), Color.Transparent), startX = x, endX = x + band),
                    size = androidx.compose.ui.geometry.Size(w, h), cornerRadius = r,
                )
            }
        }
        // Hitos ya alcanzados, en blanco sobre el verde.
        listOf(.25f, .5f, .75f).filter { it * size.width < w - h / 2f }.forEach { mark ->
            drawCircle(Color.White.copy(alpha = .8f), h * .16f, Offset(size.width * mark, h / 2f))
        }
        // Perla en la punta del avance.
        drawCircle(Color.White, h * .36f, Offset(w - h / 2f, h / 2f))
        drawCircle(color, h * .2f, Offset(w - h / 2f, h / 2f))
    }
}

@Composable
internal fun SavingsStreak(streak: Int, savedToday: Boolean, onSaveToday: () -> Unit, elevated: Boolean = false) {
    val level = streakLevel(streak)
    val next = nextStreakLevel(streak)
    DinexCard(accent = level.color, elevated = elevated) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StreakBadge(level, 58.dp, locked = streak == 0)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(t("Racha actual"), color = Gray, fontSize = 10.sp)
                Text(countLabel(streak, "día", "días"), color = Night, fontWeight = FontWeight.Black, fontSize = 22.sp)
                Text(t("Nivel {0}", t(level.name).uppercase()), color = readableAccent(level.color), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                if (next != null) Text(t("Progreso hacia {0}", t(next.name)), color = Gray, fontSize = 10.sp)
            }
            FilledTonalButton(
                onClick = onSaveToday,
                enabled = !savedToday,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = level.color.copy(alpha = .16f),
                    contentColor = readableAccent(level.color),
                    disabledContainerColor = CardRaised,
                    disabledContentColor = Gray,
                ),
            ) { Text(if (savedToday) t("Registrado") else t("Ahorré hoy"), fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }
        if (!savedToday) {
            Spacer(Modifier.height(8.dp))
            Text(t("Ahorra hoy y suma +1 a tu racha. Aunque sea S/ 1, cuenta."), color = Orange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("L", "M", "X", "J", "V", "S", "D").forEachIndexed { index, day ->
                val complete = if (streak <= 0) false else index < (((streak - 1) % 7) + 1).coerceAtMost(7)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(if (complete) level.color else CardRaised),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (complete) Icon(DinexNavigationIcons.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                        else Text(day, color = Gray, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(t("Camino de niveles"), color = Gray, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(streakLevels) { item ->
                val unlocked = streak >= item.startsAt
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    StreakBadge(item, 48.dp, locked = !unlocked)
                    Spacer(Modifier.height(4.dp))
                    Text(item.name, color = if (unlocked) readableAccent(item.color) else Gray.copy(alpha = .75f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    if (unlocked) Icon(DinexNavigationIcons.Check, null, tint = Lime, modifier = Modifier.size(10.dp))
                    else Text("${item.startsAt}d", color = Gray, fontSize = 7.sp)
                }
            }
        }
    }
}

/** Floating bubble opened from the wallet in the top bar. */
@Composable
internal fun SavingsBubble(streak: Int, savedToday: Boolean, onSaveToday: () -> Unit, onClose: () -> Unit) {
    // Aprovecha el ancho disponible dejando solo un margen pequeño a los lados.
    Box(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
        SavingsStreak(streak, savedToday, onSaveToday, elevated = true)
        Surface(
            modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-6).dp).size(32.dp)
                .clickable(onClickLabel = "Cerrar mi ahorro", onClick = onClose),
            shape = CircleShape,
            color = Card,
            border = BorderStroke(1.dp, Border),
            shadowElevation = 6.dp,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text("×", color = Gray, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun DailyBudget(today: Double, limit: Float, onChange: (Float) -> Unit, onAdjustCategories: (() -> Unit)? = null) {
    val ratio = (today / limit.coerceAtLeast(1f)).toFloat()
    val warning = ratio >= .8f
    val remaining = max(limit - today, 0.0)
    DinexCard(accent = if (warning) Red else Green) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(t("Tu presupuesto"), color = Night, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
            if (onAdjustCategories != null) {
                TextButton(onClick = onAdjustCategories) { Text(t("Ajustar categorías"), color = GreenDark, fontSize = 11.sp) }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniStat("Diario", money(limit.toDouble()), GreenDark, Modifier.weight(1f))
            MiniStat("Gastado", money(today), if (warning) Red else Night, Modifier.weight(1f))
            MiniStat("Disponible", money(remaining), if (warning) Orange else Lime, Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        DinexProgress(ratio, if (warning) Red else Green, height = 8.dp)
        Spacer(Modifier.height(8.dp))
        Text(
            if (warning) t("Estás cerca del límite de hoy") else t("Aún tienes {0} hoy", money(remaining)),
            color = if (warning) Red else Gray,
            fontSize = 11.sp,
        )
        Slider(
            value = limit,
            onValueChange = onChange,
            valueRange = 20f..120f,
            steps = 9,
            colors = SliderDefaults.colors(
                thumbColor = if (warning) Red else Green,
                activeTrackColor = if (warning) Red else Green,
                inactiveTrackColor = Border,
            ),
        )
    }
}

@Composable
internal fun SpendingOverview(movements: List<Movement>) {
    val expenses = movementChartCategories(movements).map { category -> category to movements.filter { !it.income && it.category == category.name }.sumOf { it.amount } }
    val realTotal = expenses.sumOf { it.second }
    val safeTotal = realTotal.coerceAtLeast(1.0)
    var selected by remember(expenses.map { it.first.name }) { mutableStateOf<Int?>(null) }
    val visible = selected?.let { listOf(expenses[it]) } ?: expenses.filter { it.second > 0 }
    DinexCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t("¿A dónde se fue tu dinero?"), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Night)
                Text(if (selected == null) t("Toca una porción para filtrar") else t("Filtro activo"), color = Gray, fontSize = 11.sp)
            }
            Text(money(realTotal), fontWeight = FontWeight.Black, color = Night, fontSize = 14.sp)
        }
        Spacer(Modifier.height(14.dp))
        if (realTotal <= 0) {
            Text(t("Todavía no hay gastos registrados este mes."), color = Gray, fontSize = 11.sp)
        } else {
            val onCategory: (String) -> Unit = { name ->
                val index = expenses.indexOfFirst { it.first.name == name }
                selected = if (selected == index) null else index
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val chart: @Composable () -> Unit = {
                    Donut(expenses.map { it.second }, expenses.map { it.first.color }, safeTotal, selected, expenses.map { it.first.name }) { index ->
                    selected = if (selected == index) null else index
                    }
                }
                if (maxWidth < 340.dp) Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp)) {
                    chart()
                    SpendingLegend(visible, safeTotal, selected, onCategory, { selected = null }, Modifier.fillMaxWidth())
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    chart()
                    Spacer(Modifier.width(20.dp))
                    SpendingLegend(visible, safeTotal, selected, onCategory, { selected = null }, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun SpendingLegend(visible: List<Pair<CategoryInfo, Double>>, total: Double, selected: Int?, onCategory: (String) -> Unit, onClear: () -> Unit, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        visible.take(5).forEach { (category, value) ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp))
                .background(category.color.copy(alpha = .06f))
                .clickable(onClickLabel = t("Filtrar {0}", category.name)) { onCategory(category.name) }.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(category.color))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(category.name, color = Gray, fontSize = 13.sp)
                    if (selected == null) Text(money(value), color = Gray.copy(alpha = .85f), fontSize = 11.sp)
                }
                Text(if (selected == null) "${percent(value, total)}%" else money(value), color = Night, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }
        if (selected != null) TextButton(onClick = onClear) { Text(t("Ver todas"), color = GreenDark) }
    }
}

@Composable
internal fun Donut(values: List<Double>, chartColors: List<Color>, total: Double, selected: Int?, labels: List<String>, onSelect: (Int) -> Unit) {
    val reduced = LocalDinexReducedMotion.current
    val reveal = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(values, reduced) {
        if (reduced) reveal.snapTo(1f) else { reveal.snapTo(0f); reveal.animateTo(1f, tween(650)) }
    }
    Box(Modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().pointerInput(values, total) {
            detectTapGestures { tap ->
                val dx = tap.x - size.width / 2f
                val dy = tap.y - size.height / 2f
                val distance = kotlin.math.sqrt(dx * dx + dy * dy)
                val minDimension = minOf(size.width, size.height).toFloat()
                if (distance < minDimension * .24f || distance > minDimension * .54f) return@detectTapGestures
                val angle = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI + 90.0 + 360.0) % 360.0)
                var cursor = 0.0
                values.forEachIndexed { index, value ->
                    val sweep = value / total * 360.0
                    if (value > 0 && angle >= cursor && angle < cursor + sweep) { onSelect(index); return@detectTapGestures }
                    cursor += sweep
                }
            }
        }) {
            var start = -90f
            values.forEachIndexed { index, value ->
                val sweep = (value / total * 360).toFloat()
                val active = selected == null || selected == index
                drawArc(
                    chartColors[index].copy(alpha = if (active) 1f else .16f),
                    start,
                    sweep * reveal.value,
                    false,
                    style = Stroke((if (selected == index) 16.dp else 12.dp).toPx(), cap = StrokeCap.Butt),
                )
                start += sweep
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val value = selected?.let { values.getOrNull(it) } ?: values.maxOrNull() ?: 0.0
            Text("${percent(value, total)}%", fontWeight = FontWeight.Bold, fontSize = 24.sp, color = Night)
            Text(selected?.let { labels.getOrNull(it)?.lowercase() } ?: "principal", color = Gray, fontSize = 11.sp)
        }
    }
}

@Composable
internal fun RecentCard(movements: List<Movement>, onHistory: () -> Unit, empty: Boolean = false, onAdd: () -> Unit = {}) {
    DinexCard {
        SectionHeader("Últimos movimientos", action = "Ver todos", onAction = onHistory)
        Spacer(Modifier.height(4.dp))
        if (empty || movements.isEmpty()) {
            DinexEmptyState("Sin movimientos todavía", "Usa el botón + para registrar tu primer ingreso o gasto.", "Ver movimientos", onHistory)
        } else {
            movements.forEach { MovementRow(it) }
        }
    }
}

@Composable
internal fun MovementRow(movement: Movement, onClick: (() -> Unit)? = null) {
    val tint = movementTint(movement)
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg by animateColorAsState(if (hovered) SurfaceHover else Color.Transparent, tween(120))
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(RadiusSm)).background(bg)
            .then(if (onClick != null) Modifier.hoverable(interaction).clickable(onClick = onClick) else Modifier)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryMark(movementCode(movement), tint)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(movement.displayTitle, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Night, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                MethodMark(movement.method, tint)
                Spacer(Modifier.width(6.dp))
                Text(
                    "${t(movement.category)} · ${t(movement.method)} · ${movement.dateLabel()}",
                    color = Gray,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        AmountText(movement.amount, movement.income)
    }
}
