package com.example.dinex

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dinex.shared.generated.resources.Res
import dinex.shared.generated.resources.dinex_mascot_ai
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import kotlin.math.abs
import kotlin.math.roundToInt

// ═══════════════════════════════════════════════════════════════════════════
// GUÍA DE BIENVENIDA
// Se abre al crear la cuenta y desde Perfil → Ver guía. Es un recorrido por temas:
// cada paso tiene una demostración que se puede tocar para entender la función.
// ═══════════════════════════════════════════════════════════════════════════
internal enum class GuideAction { Automation, Market, Tips, Assistant }

private class GuideCard(
    val chapter: String,
    val tag: String,
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accent: Color,
    val where: String,
    val points: List<String>,
    val action: Pair<String, GuideAction>? = null,
    val demo: @Composable () -> Unit,
)

@Composable
internal fun WelcomeGuideDialog(name: String, onDismiss: () -> Unit, onAction: (GuideAction) -> Unit) {
    var legalTab by remember { mutableStateOf<Int?>(null) }
    val firstName = name.trim().substringBefore(' ')
    val platform = guidePlatform
    val cards = remember(firstName, platform, DinexI18n.language) { guideCards(firstName, platform) { legalTab = it } }
    val pager = rememberPagerState(pageCount = { cards.size })
    val scope = rememberCoroutineScope()
    val page = pager.currentPage
    val last = page == cards.lastIndex
    val still = LocalDinexReducedMotion.current
    val accent by animateColorAsState(cards[page].accent, tween(if (still) 0 else 350), label = "color de la guía")
    val dark = DinexThemeState.dark
    var indexOpen by remember { mutableStateOf(false) }
    val visited = remember(cards.size) { mutableStateListOf(0) }
    LaunchedEffect(page) { if (page !in visited) visited.add(page) }

    Dialog(onDismissRequest = onDismiss, properties = fullScreenDialogProperties()) {
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .45f)), contentAlignment = Alignment.Center) {
            val compact = maxWidth < 560.dp
            Surface(
                modifier = (if (compact) Modifier.fillMaxSize() else Modifier.widthIn(max = 500.dp).heightIn(max = 800.dp).fillMaxHeight(.94f))
                    .shadow(if (compact) 0.dp else 24.dp, RoundedCornerShape(if (compact) 0.dp else 28.dp)),
                shape = RoundedCornerShape(if (compact) 0.dp else 28.dp),
                color = Color.Transparent,
            ) {
                Box(Modifier.fillMaxSize()) {
                    GuideBackdrop(accent, dark, Modifier.matchParentSize())
                    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                    Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(onClick = { indexOpen = true }, shape = CircleShape, color = Card, border = BorderStroke(1.dp, Border), modifier = Modifier.weight(1f, fill = false)) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                Text(t("Temas"), color = Night, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(t("{0} de {1}", page + 1, cards.size), color = Gray, fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        if (!last) TextButton(onClick = onDismiss) { Text(t("Saltar"), color = Gray, fontWeight = FontWeight.SemiBold) }
                        else Spacer(Modifier.height(48.dp))
                    }
                    // Cada tramo muestra el avance de un capítulo.
                    Row(Modifier.padding(horizontal = 22.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Lo básico", "Ahorra", "Entiende tu dinero", "Hazlo tuyo").forEach { chapter ->
                            val indices = cards.indices.filter { cards[it].chapter == chapter }
                            val fraction = if (indices.isEmpty()) 0f else ((page - indices.first() + 1).toFloat() / indices.size).coerceIn(0f, 1f)
                            Box(Modifier.weight(1f).height(5.dp).clip(CircleShape).background(Border)) {
                                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(CircleShape).background(accent))
                            }
                        }
                    }
                    HorizontalPager(pager, Modifier.weight(1f).fillMaxWidth()) { index ->
                        val offset = (page - index) + pager.currentPageOffsetFraction
                        CompositionLocalProvider(LocalGuideActive provides (page == index)) {
                            GuidePage(cards[index], offset, onAction)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AnimatedVisibility(page > 0,
                            enter = if (still) EnterTransition.None else fadeIn() + expandHorizontally(),
                            exit = if (still) ExitTransition.None else fadeOut() + shrinkHorizontally()) {
                            OutlinedIconButton(
                                onClick = { scope.launch { if (still) pager.scrollToPage(page - 1) else pager.animateScrollToPage(page - 1) } },
                                modifier = Modifier.size(54.dp),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Border),
                            ) { Icon(DinexNavigationIcons.Back, t("Atrás"), tint = Night, modifier = Modifier.size(20.dp)) }
                        }
                        val interaction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { if (last) onDismiss() else scope.launch { if (still) pager.scrollToPage(page + 1) else pager.animateScrollToPage(page + 1) } },
                            interactionSource = interaction,
                            modifier = Modifier.weight(1f).height(54.dp).dinexPress(interaction),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.White),
                        ) {
                            Text(if (last) t("Empezar a usar Dinex") else if (page == 0) t("Comenzar") else t("Siguiente"), fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        }
                    }
                    }
                }
            }
        }
    }
    if (indexOpen) Dialog(onDismissRequest = { indexOpen = false }) {
        Surface(Modifier.fillMaxWidth().widthIn(max = 500.dp).heightIn(max = 650.dp), shape = RoundedCornerShape(26.dp), color = Color.Transparent) {
            Box {
                GuideBackdrop(accent, dark, Modifier.matchParentSize())
                Column(Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(t("Explora la guía"), color = Night, fontWeight = FontWeight.Bold, fontSize = 21.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { indexOpen = false }) { Text(t("Cerrar")) }
                }
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Lo básico", "Ahorra", "Entiende tu dinero", "Hazlo tuyo").forEach { chapter ->
                        Text(t(chapter).uppercase(), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
                        cards.withIndex().filter { it.value.chapter == chapter }.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { (index, card) ->
                                    Surface(onClick = { indexOpen = false; scope.launch { if (still) pager.scrollToPage(index) else pager.animateScrollToPage(index) } },
                                        shape = RoundedCornerShape(15.dp), color = if (index == page) card.accent.copy(alpha = .18f) else Card,
                                        border = BorderStroke(1.dp, if (index == page) card.accent else Border), modifier = Modifier.weight(1f)) {
                                        Row(Modifier.padding(11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                            Icon(card.icon, null, tint = readableAccent(card.accent), modifier = Modifier.size(17.dp))
                                            Text(t(card.tag), color = Night, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                            if (index in visited) Icon(DinexNavigationIcons.Check, null, tint = GreenDark, modifier = Modifier.size(13.dp))
                                        }
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
                }
            }
        }
    }
    legalTab?.let { LegalDialog(it) { legalTab = null } }
}

@Composable
private fun GuideBackdrop(accent: Color, dark: Boolean, modifier: Modifier = Modifier) {
    val base = remember(dark) {
        if (dark) listOf(Color(0xFF0D1925), Color(0xFF122331), Color(0xFF101B28))
        else listOf(Color(0xFFF9FBFA), Color(0xFFF2F7F5), Color(0xFFFFFBF5))
    }
    val glow = remember(accent, dark) { accent.copy(alpha = if (dark) .19f else .13f) }
    val lower = remember(accent, dark) { accent.copy(alpha = if (dark) .09f else .075f) }
    val dots = remember(dark) { (if (dark) Color.White else Color(0xFF214C58)).copy(alpha = if (dark) .055f else .045f) }
    Canvas(modifier.drawWithCache {
        val top = Offset(size.width * .88f, size.height * .03f)
        val bottom = Offset(size.width * .08f, size.height * .93f)
        val topRadius = size.width * 1.1f
        val bottomRadius = size.width * .92f
        val field = Brush.verticalGradient(base)
        val topGlow = Brush.radialGradient(listOf(glow, Color.Transparent), top, topRadius)
        val bottomGlow = Brush.radialGradient(listOf(lower, Color.Transparent), bottom, bottomRadius)
        val step = 24.dp.toPx()
        val dotRadius = .6.dp.toPx()
        onDrawBehind {
            drawRect(field)
            drawCircle(topGlow, topRadius, top)
            drawCircle(bottomGlow, bottomRadius, bottom)
            // Retícula muy tenue detrás del contenido.
            var x = step * .5f
            while (x < size.width) {
                var y = step * .5f
                while (y < size.height) {
                    drawCircle(dots, dotRadius, Offset(x, y))
                    y += step
                }
                x += step
            }
        }
    }) {}
}

@Composable
private fun GuidePage(card: GuideCard, offset: Float, onAction: (GuideAction) -> Unit) {
    val distance = abs(offset).coerceIn(0f, 1f)
    val still = LocalDinexReducedMotion.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // En pantallas altas el escenario ocupa todo el espacio libre, así no quedan huecos.
        // En pantallas bajas la página se desplaza y el escenario tiene una altura fija.
        val spaciousDemo = card.tag == "Mapa de calor" || card.tag == "Yupay"
        val tall = maxHeight >= if (spaciousDemo) 780.dp else 560.dp
        Column(
            Modifier.fillMaxSize()
                .then(if (tall) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(start = 22.dp, end = 22.dp, top = 16.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            GuideStage(
                card,
                Modifier.fillMaxWidth()
                    .then(if (tall) Modifier.weight(1f).heightIn(min = 220.dp) else Modifier.height(if (spaciousDemo) 330.dp else 250.dp))
                    .graphicsLayer {
                        translationX = if (still) 0f else offset * size.width * .22f
                        val scale = if (still) 1f else 1f - distance * .08f
                        scaleX = scale; scaleY = scale; alpha = 1f - distance * .5f
                    },
            )
            GuideText(card, onAction, Modifier.graphicsLayer { translationX = if (still) 0f else offset * size.width * -.12f; alpha = 1f - distance })
        }
    }
}

// Indica si la página está a la vista, para que las demostraciones arranquen solas solo ahí.
private val LocalGuideActive = compositionLocalOf { true }

/** Avance de 0 a 1 para que cada elemento entre en orden al llegar a la página. */
@Composable
private fun rememberEntrance(order: Int): Float {
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    val progress = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(active, still) {
        if (still) progress.snapTo(1f)
        else if (active) { delay(90L * order); progress.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
    }
    return progress.value
}

private fun Modifier.entrance(progress: Float) = graphicsLayer {
    alpha = progress
    translationY = (1f - progress) * 28.dp.toPx()
}

@Composable
private fun GuideStage(card: GuideCard, modifier: Modifier) {
    val shape = RoundedCornerShape(28.dp)
    val still = LocalDinexReducedMotion.current
    val drift = rememberInfiniteTransition(label = "fondo de la guía")
    val angle by drift.animateFloat(0f, if (still) 0f else 6.2832f, infiniteRepeatable(tween(14000, easing = LinearEasing)), label = "giro")
    val pop = rememberEntrance(0)
    val dark = DinexThemeState.dark
    val accent = card.accent
    val sparkle = remember(accent, dark) { (if (dark) Color(0xFFFFE9C1) else accent).copy(alpha = if (dark) .46f else .32f) }
    val glass = remember(accent, dark) {
        Brush.verticalGradient(if (dark) listOf(Color(0xFF233848), Color(0xFF152B39), Color(0xFF172B37))
            else listOf(Color.White.copy(alpha = .9f), Color(0xFFF2F8F6), Color(0xFFF7F4F3)))
    }
    val rim = remember(accent, dark) { Brush.linearGradient(listOf(accent.copy(alpha = if (dark) .55f else .36f), Color.White.copy(alpha = .32f), Color.Transparent, accent.copy(alpha = .18f))) }
    Box(
        modifier.shadow(15.dp, shape, ambientColor = accent.copy(alpha = .12f), spotColor = accent.copy(alpha = .2f))
            .clip(shape).background(glass).border(1.dp, rim, shape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize().drawWithCache {
            val radius = maxOf(size.width, size.height) * .65f
            val upper = Offset(size.width * .86f, size.height * .12f)
            val lower = Offset(size.width * .12f, size.height * .9f)
            val auroraA = Brush.radialGradient(listOf(accent.copy(alpha = if (dark) .22f else .17f), Color.Transparent), upper, radius)
            val auroraB = Brush.radialGradient(listOf(accent.copy(alpha = if (dark) .12f else .1f), Color.Transparent), lower, radius * .8f)
            val highlight = Brush.verticalGradient(listOf(Color.White.copy(alpha = if (dark) .12f else .65f), Color.Transparent), 0f, size.height * .32f)
            val highlightLine = Color.White.copy(alpha = if (dark) .15f else .55f)
            val thin = 1.dp.toPx()
            val tiny = 1.25.dp.toPx()
            onDrawBehind {
                val dx = kotlin.math.cos(angle) * size.minDimension * .055f
                val dy = kotlin.math.sin(angle) * size.minDimension * .045f
                withTransform({ translate(dx, dy) }) { drawCircle(auroraA, radius, upper) }
                withTransform({ translate(-dx, -dy) }) { drawCircle(auroraB, radius * .8f, lower) }
                drawRect(highlight, size = Size(size.width, size.height * .32f))
                drawLine(highlightLine, Offset(size.width * .12f, thin), Offset(size.width * .88f, thin), thin)
                for (i in 0 until 9) {
                    val x = size.width * (.12f + (i * 37 % 79) / 100f)
                    val y = size.height * (.13f + (i * 23 % 67) / 100f)
                    drawCircle(sparkle, tiny, Offset(x, y))
                    if (i % 3 == 0) {
                        drawLine(sparkle, Offset(x - tiny * 2f, y), Offset(x + tiny * 2f, y), thin)
                        drawLine(sparkle, Offset(x, y - tiny * 2f), Offset(x, y + tiny * 2f), thin)
                    }
                }
            }
        }) {}
        Box(
            Modifier.fillMaxWidth().padding(20.dp).graphicsLayer {
                val s = .88f + .12f * pop
                scaleX = s; scaleY = s; alpha = pop
            },
            contentAlignment = Alignment.Center,
        ) { card.demo() }
    }
}

@Composable
private fun GuideText(card: GuideCard, onAction: (GuideAction) -> Unit, modifier: Modifier) {
    val tone = readableAccent(card.accent)
    val step = List(5) { rememberEntrance(it + 1) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(t(card.chapter).uppercase(), color = Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Surface(shape = CircleShape, color = card.accent.copy(alpha = .12f), modifier = Modifier.entrance(step[0])) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(card.icon, null, tint = tone, modifier = Modifier.size(14.dp))
                Text(t(card.tag).uppercase(), color = tone, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            }
        }
        Text(t(card.title), color = Night, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 31.sp, letterSpacing = (-.5).sp, modifier = Modifier.entrance(step[1]))
        Text(t(card.body), color = NightSoft, fontSize = 15.sp, lineHeight = 22.sp, modifier = Modifier.entrance(step[2]))
        // Datos extra y ubicación de la función, agrupados en una tarjeta.
        if (card.points.isNotEmpty() || card.where.isNotBlank()) {
            Surface(shape = RoundedCornerShape(18.dp), color = Card, border = BorderStroke(1.dp, Border), modifier = Modifier.fillMaxWidth().padding(top = 4.dp).entrance(step[3])) {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    card.points.forEach { point ->
                        Row(verticalAlignment = Alignment.Top) {
                            Box(Modifier.size(20.dp).clip(CircleShape).background(card.accent.copy(alpha = .14f)), contentAlignment = Alignment.Center) {
                                Icon(DinexNavigationIcons.Check, null, tint = tone, modifier = Modifier.size(12.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(t(point), color = Night, fontSize = 14.sp, lineHeight = 20.sp)
                        }
                    }
                    if (card.where.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(20.dp).clip(CircleShape).background(Border.copy(alpha = .6f)), contentAlignment = Alignment.Center) {
                            Icon(DinexNavigationIcons.MapPin, null, tint = Gray, modifier = Modifier.size(12.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(t(card.where), color = Gray, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        card.action?.let { (label, action) ->
            OutlinedButton(
                onClick = { onAction(action) },
                shape = CircleShape,
                border = BorderStroke(1.dp, card.accent.copy(alpha = .6f)),
                modifier = Modifier.fillMaxWidth().height(46.dp).entrance(step[4]),
            ) { Text(t(label), color = tone, fontWeight = FontWeight.SemiBold) }
        }
    }
}

private fun guideCards(firstName: String, platform: GuidePlatform, openLegal: (Int) -> Unit): List<GuideCard> {
    val web = platform == GuidePlatform.Web
    val android = platform == GuidePlatform.Android
    val basic = "Lo básico"
    val save = "Ahorra"
    val understand = "Entiende tu dinero"
    val yours = "Hazlo tuyo"
    return buildList {
        add(GuideCard(basic, "Bienvenida", if (firstName.isBlank()) "Te damos la bienvenida a Dinex" else t("Hola, {0}. Bienvenido a Dinex", firstName),
            "Conoce cómo ordenar tu dinero, ahorrar para tus metas y entender tus gastos.", DinexNavigationIcons.Sparkle, Color(0xFF2B8456), "", emptyList()) { MascotDemo() })
        add(GuideCard(basic, "Registrar", "Anota cada movimiento en segundos",
            "Elige gasto o ingreso, escribe el monto y el medio de pago: Yape, Plin, efectivo, tarjeta o transferencia.",
            DinexNavigationIcons.Add, Color(0xFF176B43), if (web) "Nuevo movimiento" else "Botón + de la barra inferior",
            listOf("Importa movimientos de Excel o CSV y exporta tus reportes en ambos formatos.")) { RegisterDemo() })
        add(GuideCard(basic, "Registro rápido", if (web) "Escanea tus comprobantes" else "Escanea boletas o usa tu voz",
            when (platform) {
                GuidePlatform.Web -> "Sube una foto de la boleta para leer el total. Revisa el resultado antes de guardar."
                GuidePlatform.Ios -> "Escanea una boleta o dicta un gasto o ingreso con tu voz. Revisa el resultado antes de guardar."
                GuidePlatform.Android -> "Escanea una boleta o dicta un movimiento. Con permiso, Dinex también detecta avisos de Yape, Plin y tu banco."
            }, DinexNavigationIcons.ScanReceipt, Color(0xFF326D91),
            if (web) "Nuevo movimiento → Escanear comprobante" else "Inicio → Escanear o Voz",
            if (android) listOf("Di “Oye Dinex” o toca la burbuja de la mascota para registrar o preguntar.", "Activa estas opciones en el registro automático.") else emptyList(),
            action = if (android) "Configurar registro automático" to GuideAction.Automation else null) {
            if (web) ReceiptDemo() else VoiceDemo()
        })
        add(GuideCard(save, "Metas y racha", "Ahorra con un propósito",
            "Crea metas, separa dinero de tu saldo y sigue tus días de ahorro. La racha trae medallas para celebrar tus avances.",
            DinexNavigationIcons.Target, Color(0xFFA66822), if (web) "Menú → Metas" else "Inicio → Metas",
            if (android) listOf("Puedes activar un recordatorio diario para ahorrar.") else emptyList()) { GoalDemo() })
        add(GuideCard(save, "Yupay", "Tu alcancía inteligente",
            "Vincula tu alcancía Yupay y mira las monedas que entran. Puedes conectar ese ahorro con una meta de Dinex para ver su avance.",
            DinexNavigationIcons.Wallet, Color(0xFF4B7839), "Toca el nombre Dinex en la barra superior → Yupay",
            listOf("La pantalla muestra el total, las monedas recientes y el progreso de la meta.")) { YupayDemo() })
        add(GuideCard(save, "Presupuesto", "Pon un límite a tus gastos",
            "Define tu límite diario y por categoría. Dinex te avisa si un gasto supera el límite; también puedes guardar recordatorios de pagos.",
            DinexNavigationIcons.Plan, Color(0xFFB84754), if (web) "Menú → Presupuesto" else "Barra inferior → Plan",
            listOf("Organiza pagos como luz, agua o internet.")) { LimitDemo() })
        add(GuideCard(understand, "Análisis", "Descubre tus patrones de gasto",
            "Compara ingresos y gastos por mes o por semana. Mira categorías, el calendario de gasto y el Pulso del dinero para entender cada día.",
            DinexNavigationIcons.Analysis, Color(0xFFD9480F), if (web) "Menú → Análisis" else "Barra inferior → Análisis", emptyList()) { AnalysisDemo() })
        add(GuideCard(understand, "Mapa de calor", "Mira dónde gastas más",
            if (web) "Si guardas el nombre de un lugar al registrar un gasto, verás sus totales en Lugares por nombre."
            else if (platform == GuidePlatform.Ios) "Con tu permiso, Dinex guarda dónde hiciste cada gasto. En iPhone puedes ver los lugares y montos en una lista, además de Lugares por nombre."
            else "Con tu permiso de ubicación, Dinex guarda dónde hiciste cada gasto. El mapa marca las zonas con más gasto y Lugares por nombre resume los sitios.",
            DinexNavigationIcons.MapPin, Color(0xFFB34254), "Análisis → ¿Dónde gastas más?",
            when (platform) {
                GuidePlatform.Web -> listOf("El mapa interactivo está disponible en Android.")
                GuidePlatform.Ios -> listOf("El mapa interactivo está disponible en Android; la ubicación es opcional.")
                GuidePlatform.Android -> listOf("La ubicación es opcional; también puedes ver lugares guardados por nombre.")
            }) { if (android) HeatmapDemo() else NamedPlacesDemo() })
        add(GuideCard(understand, "Mercado", "Consulta monedas y criptomonedas",
            "Consulta el dólar y otras divisas, convierte entre soles y monedas, y revisa criptomonedas en vivo con sus gráficos.",
            DinexNavigationIcons.Market, Color(0xFF277A70), "Icono de mercado en la barra superior",
            emptyList(), "Abrir el mercado" to GuideAction.Market) { MarketDemo() })
        add(GuideCard(understand, "Consejos y salud financiera", "Entiende tu salud financiera",
            "Mira un puntaje de 0 a 100, recibe consejos basados en tus movimientos y prueba la calculadora de interés compuesto.",
            DinexNavigationIcons.Tips, Color(0xFFA66324), "Foco de consejos en la barra superior",
            emptyList(), "Abrir consejos" to GuideAction.Tips) { HealthDemo() })
        add(GuideCard(understand, "Dinex IA", "Pregunta con tus números",
            t("Dinex IA responde con tus propios números y te da consejos prácticos. Tienes {0} consultas al día.", DAILY_AI_QUERIES),
            DinexNavigationIcons.Sparkle, Color(0xFF438A53), "", listOf("La decisión sobre tu dinero siempre es tuya."),
            "Probar Dinex IA" to GuideAction.Assistant) { ChatDemo() })
        add(GuideCard(yours, "Temas y cumpleaños", "Dinex cambia con las fechas",
            "Verás temas de Navidad, San Valentín, Halloween y Canción Criolla, Fiestas Patrias y verano. Añade tu cumpleaños para recibir una sorpresa ese día.",
            DinexNavigationIcons.Sparkle, Color(0xFF9A5AA7), "Mi perfil → Preferencias → Cumpleaños",
            if (com.example.dinex.ui.temporada.BOTON_TEMAS_DE_PRUEBA && com.example.dinex.ui.temporada.selectorTemasEnPerfil)
                listOf("Para probarlos: Mi perfil → Preferencias → Cambiar tema.") else emptyList()) { ThemeDemo() })
        add(GuideCard(yours, "Idioma y personalización", "Pon Dinex a tu gusto",
            "Usa toda la app en Español, English o Runasimi. Elige modo oscuro, reduce el movimiento o agranda el texto.",
            DinexNavigationIcons.Sun, Color(0xFF496A9B), "Mi perfil → Preferencias → Idioma",
            listOf("Estos ajustes se cambian en Mi perfil → Preferencias.")) { LanguageDemo() })
        if (android) add(GuideCard(yours, "Widgets", "Dinex en tu pantalla de inicio",
            "Añade widgets de saldo, metas o presupuesto a la pantalla de inicio de tu teléfono Android.",
            DinexNavigationIcons.Wallet, Color(0xFF3C7A8F), "Pantalla de inicio de Android → Widgets",
            listOf("Consulta tus cifras sin abrir la app.")) { WidgetsDemo() })
        add(GuideCard(yours, "Privacidad", "Tus datos son tuyos",
            "Tú decides qué permisos dar. Puedes revisar tu información y eliminar tu cuenta desde Mi perfil.",
            DinexNavigationIcons.Shield, Color(0xFF115B38), "Mi perfil → Ayuda y privacidad",
            emptyList()) { PrivacyDemo(platform, openLegal) })
    }
}

// ── Demostraciones ────────────────────────────────────────────────────────────
@Composable
private fun MascotDemo() {
    val still = LocalDinexReducedMotion.current
    val bounce = rememberInfiniteTransition(label = "mascota")
    val y by bounce.animateFloat(0f, if (still) 0f else -10f, infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "salto")
    val tilt by bounce.animateFloat(-4f, if (still) -4f else 4f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "balanceo")
    var waves by remember { mutableIntStateOf(0) }
    val wave = remember { Animatable(0f) }
    LaunchedEffect(waves) {
        if (waves > 0 && !still) { wave.snapTo(0f); wave.animateTo(1f, tween(500)) }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Image(
            painterResource(Res.drawable.dinex_mascot_ai), t("Mascota de Dinex"),
            Modifier.size(176.dp).offset(y = y.dp)
                .graphicsLayer {
                    rotationZ = (if (still) 0f else tilt) + kotlin.math.sin(wave.value * 18.85f) * 10f * (1f - wave.value)
                    val pop = 1f + kotlin.math.sin(wave.value * 3.1416f) * .12f
                    scaleX = pop; scaleY = pop
                }
                .clickable(onClickLabel = t("Saludar")) { waves++ },
            contentScale = ContentScale.Fit,
        )
        Spacer(Modifier.height(10.dp))
        Surface(shape = CircleShape, color = Card, border = BorderStroke(1.dp, Border)) {
            Text(
                t(when (waves % 3) { 0 -> "¡Tócame!"; 1 -> "¡Hola! Vamos a ahorrar juntos."; else -> "Tu dinero, con propósito." }),
                color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }
    }
}

@Composable
private fun RegisterDemo() {
    var income by remember { mutableStateOf(false) }
    var method by remember { mutableStateOf("Yape") }
    var touched by remember { mutableStateOf(false) }
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    // Se muestra sola alternando gasto, ingreso y método hasta que la persona la toque.
    LaunchedEffect(active, touched) {
        val methods = listOf("Yape", "Plin", "Efectivo")
        while (active && !touched && !still) {
            delay(1900)
            if (method == methods.last()) income = !income
            method = methods[(methods.indexOf(method) + 1) % methods.size]
        }
    }
    val tone by animateColorAsState(if (income) Green else Red, tween(if (still) 0 else 300), label = "tipo")
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Selector tipo segmento, con los colores de Dinex.
        Row(Modifier.clip(CircleShape).background(Card).border(1.dp, Border, CircleShape).padding(4.dp)) {
            listOf(false to "Gasto", true to "Ingreso").forEach { (value, label) ->
                val selected = income == value
                Box(
                    Modifier.clip(CircleShape).background(if (selected) Green else Color.Transparent)
                        .clickable { touched = true; income = value }.padding(horizontal = 20.dp, vertical = 8.dp),
                ) { Text(t(label), color = if (selected) Color.White else Gray, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
            }
        }
        Surface(shape = RoundedCornerShape(20.dp), color = Card, border = BorderStroke(1.dp, Border), shadowElevation = 2.dp, modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(tone.copy(alpha = .15f)), contentAlignment = Alignment.Center) {
                    Icon(if (income) DinexNavigationIcons.ArrowUp else DinexNavigationIcons.ArrowDown, null, tint = tone, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(if (income) t("Pago de clases") else t("Almuerzo"), color = Night, fontWeight = FontWeight.Bold)
                    Text("${if (income) t("Ingreso") else t("Comida")} · ${t(method)}", color = Gray, fontSize = 12.sp)
                }
                Text((if (income) "+ " else "- ") + "S/ ${if (income) "120.00" else "18.50"}", color = tone, fontWeight = FontWeight.Black)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Yape", "Plin", "Efectivo").forEach { option ->
                val selected = method == option
                Surface(
                    onClick = { touched = true; method = option }, shape = CircleShape,
                    color = if (selected) Mint else Card,
                    border = BorderStroke(1.dp, if (selected) Green.copy(alpha = .5f) else Border),
                ) {
                    Text(
                        option, color = if (selected) GreenDark else Gray, fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceDemo() {
    val phrase = t("Registra 20 soles en comida")
    var listening by remember { mutableStateOf(false) }
    var shown by remember { mutableIntStateOf(0) }
    val still = LocalDinexReducedMotion.current
    LaunchedEffect(listening, still) {
        if (!listening) return@LaunchedEffect
        shown = if (still) phrase.length else 0
        while (shown < phrase.length) { delay(45); shown++ }
        if (!still) delay(500)
        listening = false
    }
    val active = LocalGuideActive.current
    // Al llegar a la página, el micrófono se activa solo una vez para mostrar el ejemplo.
    LaunchedEffect(active) {
        if (active && shown == 0 && !listening) { if (!still) delay(700); listening = true }
    }
    val pulse = rememberInfiniteTransition(label = "voz")
    val scale by pulse.animateFloat(1f, if (listening && !still) 1.18f else 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "pulso")
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.size(64.dp).graphicsLayer { scaleX = scale; scaleY = scale }.clip(CircleShape).background(ElectricBlue).clickable(onClickLabel = t("Probar la voz")) { listening = true },
            contentAlignment = Alignment.Center,
        ) { Icon(DinexNavigationIcons.Microphone, null, tint = Color.White, modifier = Modifier.size(28.dp)) }
        Text(
            if (shown == 0 && !listening) t("Toca el micrófono") else "\"${phrase.take(shown)}\"",
            color = Night, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        AnimatedVisibility(shown == phrase.length && !listening, enter = if (still) EnterTransition.None else fadeIn() + slideInVertically { it / 2 }) {
            Surface(shape = RoundedCornerShape(14.dp), color = Mint) {
                Text(t("Gasto guardado: Comida · S/ 20.00"), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
            }
        }
    }
}

@Composable
private fun GoalDemo() {
    var saved by remember { mutableFloatStateOf(150f) }
    val target = 500f
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    var played by remember { mutableStateOf(false) }
    // La meta se llena sola la primera vez que se ve la página.
    LaunchedEffect(active) {
        if (active && !played && !still) {
            played = true
            animate(0f, 300f, animationSpec = tween(1400, easing = FastOutSlowInEasing)) { value, _ -> saved = value }
        }
    }
    val progress by animateFloatAsState(saved / target, tween(if (still) 0 else 300), label = "meta")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(t("Viaje a Cusco"), color = Night, fontWeight = FontWeight.Black, fontSize = 17.sp)
                Text(t("S/ {0} de S/ {1}", saved.toInt(), target.toInt()), color = Gray, fontSize = 12.sp)
            }
            Surface(shape = RoundedCornerShape(12.dp), color = Orange.copy(alpha = .18f)) {
                Text(t("Racha {0} días", (saved / 50).toInt()), color = readableAccent(Orange), fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
            }
        }
        Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(Border)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(progress).clip(CircleShape).background(Brush.horizontalGradient(listOf(Orange, Green))))
        }
        Slider(saved, { saved = it }, valueRange = 0f..target, steps = 9, colors = guideSliderColors())
        Text(if (saved >= target) t("¡Meta cumplida!") else t("Mueve la barra para ahorrar"), color = GreenDark, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun LimitDemo() {
    var limit by remember { mutableFloatStateOf(45f) }
    val spent = 52f
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    var played by remember { mutableStateOf(false) }
    // El límite baja solo hasta pasarse, para que se vea el aviso en rojo.
    LaunchedEffect(active) {
        if (active && !played && !still) {
            played = true
            animate(90f, 45f, animationSpec = tween(1600, delayMillis = 300, easing = FastOutSlowInEasing)) { value, _ -> limit = value }
        }
    }
    val over = spent > limit
    val tone by animateColorAsState(if (over) Red else Green, tween(if (still) 0 else 300), label = "limite")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(t("Límite diario: S/ {0}", limit.toInt()), color = Night, fontWeight = FontWeight.Black, fontSize = 17.sp)
        Box(Modifier.fillMaxWidth().height(14.dp).clip(CircleShape).background(Border)) {
            Box(Modifier.fillMaxHeight().fillMaxWidth((spent / limit).coerceAtMost(1f)).clip(CircleShape).background(tone))
        }
        Text(t("Hoy gastaste S/ {0}", spent.toInt()), color = Gray, fontSize = 12.sp)
        Slider(limit, { limit = it }, valueRange = 20f..120f, colors = guideSliderColors())
        Surface(shape = RoundedCornerShape(14.dp), color = tone.copy(alpha = .12f), modifier = Modifier.fillMaxWidth()) {
            Text(
                if (over) t("Te pasaste por S/ {0}. Dinex te avisaría ahora.", (spent - limit).toInt()) else t("Vas bien: te quedan S/ {0} para hoy.", (limit - spent).toInt()),
                color = tone, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(10.dp),
            )
        }
    }
}

@Composable
private fun HeatmapDemo() {
    val start = remember { listOf(Offset(.24f, .36f), Offset(.57f, .58f), Offset(.46f, .35f), Offset(.62f, .63f)) }
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    val spots = remember { mutableStateListOf<Offset>().apply { if (still) addAll(start) } }
    // Los puntos de gasto aparecen uno por uno y el calor late suave.
    LaunchedEffect(active, still) {
        if (active) start.forEach { spot ->
            if (spot !in spots) {
                if (!still) delay(350)
                spots.add(spot)
            }
        }
    }
    val heat = rememberInfiniteTransition(label = "calor").animateFloat(
        1f, if (still) 1f else .82f, infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "latido",
    )
    val dark = DinexThemeState.dark
    val mapLand = if (dark) Color(0xFF283036) else Color(0xFFE8EDE7)
    val block = if (dark) Color(0xFF3A4549) else Color(0xFFD8E0D6)
    val blockEdge = if (dark) Color(0xFF4B595C) else Color(0xFFC6D2C5)
    val street = if (dark) Color(0xFF536166) else Color(0xFFF9FAF5)
    val avenue = if (dark) Color(0xFF718082) else Color(0xFFFFFFFF)
    val park = if (dark) Color(0xFF355B4C) else Color(0xFFB9D8AC)
    val water = if (dark) Color(0xFF28536A) else Color(0xFFA9D5DB)
    val waterEdge = if (dark) Color(0xFF438099) else Color(0xFF7DB9C2)
    val waterPath = remember { Path() }
    val blocks = remember {
        listOf(
            floatArrayOf(.04f, .05f, .19f, .17f), floatArrayOf(.28f, .06f, .21f, .15f),
            floatArrayOf(.53f, .06f, .21f, .18f), floatArrayOf(.05f, .28f, .17f, .20f),
            floatArrayOf(.28f, .27f, .23f, .20f), floatArrayOf(.55f, .30f, .20f, .16f),
            floatArrayOf(.04f, .56f, .22f, .17f), floatArrayOf(.30f, .54f, .20f, .18f),
            floatArrayOf(.55f, .53f, .20f, .18f), floatArrayOf(.06f, .80f, .20f, .15f),
            floatArrayOf(.31f, .78f, .22f, .16f), floatArrayOf(.57f, .78f, .18f, .16f),
        )
    }
    val density = LocalDensity.current
    val heatRadius = remember(density) { with(density) { 51.dp.toPx() } }
    val heatBrush = remember(heatRadius) {
        Brush.radialGradient(
            0f to Color(0xE6D7263D), .25f to Color(0xD9F2762E),
            .58f to Color(0x88FDB44B), 1f to Color.Transparent,
            center = Offset.Zero, radius = heatRadius,
        )
    }
    val legendBrush = remember { Brush.horizontalGradient(HeatColors) }
    val mapShape = remember { RoundedCornerShape(18.dp) }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(220.dp).clip(mapShape).background(mapLand).border(1.dp, blockEdge, mapShape)) {
            Canvas(Modifier.matchParentSize()) {
                // Manzanas, parque y ribera de una ciudad pequeña.
                blocks.forEach { rect ->
                    drawRoundRect(
                        block, Offset(size.width * rect[0], size.height * rect[1]),
                        Size(size.width * rect[2], size.height * rect[3]), CornerRadius(7.dp.toPx()),
                    )
                }
                drawRoundRect(park, Offset(size.width * .06f, size.height * .06f), Size(size.width * .15f, size.height * .13f), CornerRadius(9.dp.toPx()))
                waterPath.reset()
                waterPath.moveTo(size.width * .84f, 0f)
                waterPath.cubicTo(size.width * .80f, size.height * .34f, size.width * .89f, size.height * .62f, size.width * .82f, size.height)
                waterPath.lineTo(size.width, size.height)
                waterPath.lineTo(size.width, 0f)
                waterPath.close()
                drawPath(waterPath, water)
                drawLine(waterEdge, Offset(size.width * .84f, 0f), Offset(size.width * .82f, size.height), 2.dp.toPx())
                for (i in 1..3) {
                    val x = size.width * (i * .25f)
                    drawLine(street, Offset(x, 0f), Offset(x + size.width * .03f, size.height), 6.dp.toPx())
                }
                for (i in 1..3) {
                    val y = size.height * (i * .25f)
                    drawLine(street, Offset(0f, y), Offset(size.width * .82f, y - size.height * .04f), 6.dp.toPx())
                }
                drawLine(avenue, Offset(0f, size.height * .92f), Offset(size.width * .78f, size.height * .08f), 22.dp.toPx(), cap = StrokeCap.Round)
                drawLine(if (dark) blockEdge else block, Offset(0f, size.height * .92f), Offset(size.width * .78f, size.height * .08f), 1.5.dp.toPx())
            }
            Canvas(Modifier.matchParentSize().pointerInput(Unit) {
                detectTapGestures { tap -> spots.add(Offset(tap.x / size.width, tap.y / size.height)) }
            }) {
                spots.forEach { spot ->
                    drawContext.canvas.save()
                    drawContext.canvas.translate(spot.x * size.width, spot.y * size.height)
                    drawCircle(heatBrush, radius = heatRadius, center = Offset.Zero, alpha = heat.value)
                    drawContext.canvas.restore()
                }
            }
            if (spots.isNotEmpty()) MapPlaceChip(t("Mercado · S/ 72"), Modifier.align(Alignment.TopStart).offset(x = maxWidth * .05f, y = 15.dp))
            if (spots.size >= 3) MapPlaceChip(t("Cafetería · S/ 48"), Modifier.align(Alignment.TopStart).offset(x = maxWidth * .43f, y = 153.dp))
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(t("Menos gasto"), color = Gray, fontSize = 10.sp)
            Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(legendBrush))
            Text(t("Más gasto"), color = Gray, fontSize = 10.sp)
        }
        Text(t("Toca el mapa para marcar un gasto"), color = Gray, fontSize = 11.sp)
    }
}

@Composable
private fun MapPlaceChip(label: String, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = CircleShape, color = Card, shadowElevation = 3.dp, border = BorderStroke(1.dp, Border)) {
        Row(Modifier.padding(horizontal = 7.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(DinexNavigationIcons.MapPin, null, tint = readableAccent(Color(0xFFD7263D)), modifier = Modifier.size(12.dp))
            Text(label, color = Night, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun ChatDemo() {
    var asked by remember { mutableStateOf(false) }
    val active = LocalGuideActive.current
    // La pregunta se envía sola al llegar a la página.
    val still = LocalDinexReducedMotion.current
    LaunchedEffect(active, still) {
        if (active && !asked) { if (!still) delay(1100); asked = true }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp), color = Green,
            modifier = Modifier.align(Alignment.End).clickable(onClickLabel = t("Preguntar")) { asked = true },
        ) { Text(t("¿En qué gasté más esta semana?"), color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp)) }
        if (!asked) Text(t("Toca la pregunta"), color = Gray, fontSize = 11.sp, modifier = Modifier.align(Alignment.End))
        AnimatedVisibility(asked, enter = if (still) EnterTransition.None else fadeIn() + slideInVertically { it / 2 }) {
            Row(verticalAlignment = Alignment.Bottom) {
                Image(painterResource(Res.drawable.dinex_mascot_ai), null, Modifier.size(40.dp), contentScale = ContentScale.Fit)
                Spacer(Modifier.width(6.dp))
                Surface(shape = RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp), color = Card) {
                    Text(t("En Comida: S/ 96. Si llevas almuerzo 2 días, ahorras unos S/ 30"), color = Night, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }
    }
}

@Composable
private fun ReceiptDemo() {
    var scanned by remember { mutableStateOf(false) }
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    LaunchedEffect(active, still) { if (active && !scanned && !still) { delay(650); scanned = true } }
    Surface(onClick = { scanned = !scanned }, shape = RoundedCornerShape(18.dp), color = Card, border = BorderStroke(1.dp, Border)) {
        Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Icon(DinexNavigationIcons.ScanReceipt, null, tint = ElectricBlue, modifier = Modifier.size(36.dp))
            Text(t("Boleta de ejemplo"), color = Night, fontWeight = FontWeight.Bold)
            Text(if (scanned) t("Total detectado: S/ 20.00") else t("Toca para escanear"), color = GreenDark, fontSize = 13.sp)
            if (scanned) Text(t("Revisa antes de guardar"), color = Gray, fontSize = 11.sp)
        }
    }
}

@Composable
private fun NamedPlacesDemo() {
    var second by remember { mutableStateOf(false) }
    val still = LocalDinexReducedMotion.current
    val barBrush = remember { Brush.horizontalGradient(HeatColors) }
    val places = listOf(Triple("Mercado", 72, 1), Triple("Cafetería", if (second) 48 else 30, 2), Triple("Farmacia", 24, 3))
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(t("Lugares por nombre"), color = Night, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        places.forEach { (name, amount, rank) ->
            val share by animateFloatAsState(amount / 72f, tween(if (still) 0 else 550), label = "gasto de $name")
            Surface(onClick = { second = !second }, shape = RoundedCornerShape(13.dp), color = Card, border = BorderStroke(1.dp, Border)) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text("$rank", color = Gray, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                        Icon(DinexNavigationIcons.MapPin, null, tint = readableAccent(Color(0xFFD7263D)), modifier = Modifier.size(14.dp))
                        Text(t(name), color = Night, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(t("S/ {0}", amount), color = Red, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(Border)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(share).clip(CircleShape).background(barBrush))
                    }
                }
            }
        }
        Text(t("Toca un lugar para ver el cambio"), color = Gray, fontSize = 11.sp)
    }
}

@Composable
private fun YupayDemo() {
    var coins by remember { mutableIntStateOf(2) }
    val falling = remember { Animatable(0f) }
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    LaunchedEffect(active, still) {
        if (active && !still && coins == 2) repeat(3) { delay(450); coins++ }
    }
    LaunchedEffect(coins, still) {
        falling.snapTo(if (still) 1f else 0f)
        if (!still) falling.animateTo(1f, tween(440, easing = FastOutSlowInEasing))
    }
    val fraction by animateFloatAsState(coins / 10f, tween(if (still) 0 else 600), label = "monedas")
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(140.dp, 112.dp).clickable(onClickLabel = t("Agregar moneda")) { coins = (coins + 1).coerceAtMost(10) }, contentAlignment = Alignment.BottomCenter) {
            Box(Modifier.fillMaxWidth().height(91.dp).clip(RoundedCornerShape(38.dp, 38.dp, 28.dp, 28.dp)).background(Card)
                .border(2.dp, GreenDark, RoundedCornerShape(38.dp, 38.dp, 28.dp, 28.dp))) {
                Box(Modifier.fillMaxWidth().fillMaxHeight(fraction).align(Alignment.BottomCenter).background(Lime.copy(alpha = .45f)))
                Text("${(fraction * 100).roundToInt()}%", color = Night, fontWeight = FontWeight.Black, fontSize = 23.sp, modifier = Modifier.align(Alignment.Center))
            }
            Box(Modifier.align(Alignment.TopCenter).size(46.dp, 8.dp).clip(CircleShape).background(GreenDark))
            Box(Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 14.dp).offset(y = (falling.value * 38).dp).size(22.dp).clip(CircleShape).background(Color(0xFFF0B429))
                .border(2.dp, Color(0xFFA66822), CircleShape))
        }
        Text(t("Toca para añadir una moneda"), color = Gray, fontSize = 12.sp)
        Text(t("Meta: Viaje a Cusco"), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        // Tarjeta informativa: la compra no ejecuta ninguna acción desde la guía.
        val dark = DinexThemeState.dark
        val promoShape = RoundedCornerShape(17.dp)
        Row(
            Modifier.fillMaxWidth().clip(promoShape)
                .background(Brush.horizontalGradient(if (dark) listOf(Color(0xFF354536), Color(0xFF3B362B)) else listOf(Color(0xFFE9F0DC), Color(0xFFFFEBC4))))
                .border(1.dp, if (dark) Color(0xFF8C7846) else Color(0xFFD8B66A), promoShape)
                .padding(11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(Color(0xFFF0B429))
                .border(2.dp, Color(0xFFA66822), CircleShape), contentAlignment = Alignment.Center) {
                Box(Modifier.size(24.dp).border(1.dp, Color(0xFFA66822), CircleShape))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(t("Compra tu Dinex Yupay"), color = if (dark) Color(0xFFF6D182) else Color(0xFF795018), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(t("La alcancía inteligente que se conecta con tus metas de ahorro."), color = NightSoft, fontSize = 11.sp, lineHeight = 14.sp)
            }
        }
    }
}

@Composable
private fun AnalysisDemo() {
    var selected by remember { mutableIntStateOf(2) }
    val amounts = remember { listOf(.35f, .68f, .51f, .84f, .58f) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(t("Pulso del dinero"), color = Night, fontWeight = FontWeight.Bold, fontSize = 15.sp)
        Row(Modifier.fillMaxWidth().height(94.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
            amounts.forEachIndexed { index, amount ->
                Box(Modifier.weight(1f).fillMaxHeight(amount).clip(RoundedCornerShape(9.dp, 9.dp, 0.dp, 0.dp))
                    .background(if (index == selected) Green else Green.copy(alpha = .35f))
                    .clickable { selected = index })
            }
        }
        Text(t("Día {0}: S/ {1} en gastos", selected + 1, listOf(12, 24, 18, 32, 20)[selected]), color = Gray, fontSize = 12.sp)
    }
}

@Composable
private fun MarketDemo() {
    var reverse by remember { mutableStateOf(false) }
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    LaunchedEffect(active, still, reverse) {
        if (active && !still) { delay(1700); reverse = !reverse }
    }
    val values = remember { listOf(.36f, .43f, .39f, .57f, .53f, .68f, .63f, .83f) }
    val path = remember { Path() }
    val density = LocalDensity.current
    val lineStroke = remember(density) { Stroke(with(density) { 2.5.dp.toPx() }, cap = StrokeCap.Round) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(onClick = { reverse = !reverse }, shape = RoundedCornerShape(15.dp), color = Card, border = BorderStroke(1.dp, Border)) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (reverse) "US$ 10" else "S/ 37", color = Night, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f))
                Text("⇄", color = GreenDark, fontSize = 24.sp)
                Text(if (reverse) "S/ 37" else "US$ 10", color = Night, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
            }
        }
        Text(t("Ejemplo: S/ 3.70 por US$ 1"), color = Gray, fontSize = 11.sp)
        Canvas(Modifier.fillMaxWidth().height(45.dp)) {
            path.reset()
            values.forEachIndexed { index, value ->
                val x = size.width * index / (values.size - 1)
                val y = size.height * (1f - value)
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, GreenDark, style = lineStroke)
        }
    }
}

@Composable
private fun HealthDemo() {
    var score by remember { mutableIntStateOf(72) }
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    LaunchedEffect(active, still) { if (active && !still) { delay(350); score = 78 } }
    val sweep by animateFloatAsState(score * 3.6f, tween(if (still) 0 else 900), label = "salud")
    val density = LocalDensity.current
    val ringStroke = remember(density) { Stroke(with(density) { 10.dp.toPx() }, cap = StrokeCap.Round) }
    Box(Modifier.size(145.dp).clickable(onClickLabel = t("Ver otro puntaje")) { score = if (score == 78) 72 else 78 }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawArc(Border, -90f, 360f, false, style = ringStroke)
            drawArc(GreenDark, -90f, sweep, false, style = ringStroke)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", color = Night, fontSize = 34.sp, fontWeight = FontWeight.Black)
            Text(t("de 100"), color = Gray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun ThemeDemo() {
    var theme by remember { mutableIntStateOf(0) }
    val names = remember { listOf("Navidad", "San Valentín", "Halloween", "Fiestas Patrias", "Verano") }
    val colors = remember { listOf(Color(0xFF176B43), Color(0xFFC55476), Color(0xFF84418D), Color(0xFFCC4650), Color(0xFF168E9B)) }
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    LaunchedEffect(active, still, theme) { if (active && !still) { delay(1600); theme = (theme + 1) % names.size } }
    val tone by animateColorAsState(colors[theme], tween(if (still) 0 else 500), label = "tema")
    val particle = remember { Color.White.copy(alpha = .24f) }
    Surface(onClick = { theme = (theme + 1) % names.size }, shape = RoundedCornerShape(22.dp), color = tone, modifier = Modifier.fillMaxWidth()) {
        Box {
            Canvas(Modifier.matchParentSize()) {
                for (i in 0..8) {
                    val x = size.width * ((i * 37 % 91) / 100f)
                    val y = size.height * ((i * 53 % 83) / 100f)
                    drawCircle(particle, 2.5.dp.toPx(), Offset(x, y))
                }
            }
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(t(names[theme]), color = Color.White, fontWeight = FontWeight.Bold)
                Text("S/ 1,250.00", color = Color.White, fontWeight = FontWeight.Black, fontSize = 26.sp)
                Text(t("Toca para cambiar el tema"), color = Color.White.copy(alpha = .85f), fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun LanguageDemo() {
    var language by remember { mutableIntStateOf(0) }
    var dark by remember { mutableStateOf(false) }
    val active = LocalGuideActive.current
    val still = LocalDinexReducedMotion.current
    val greetings = remember { listOf("¡Hola!", "Hello!", "¡Rimaykullayki!") }
    val labels = remember { listOf("Español", "English", "Runasimi") }
    LaunchedEffect(active, still, language) { if (active && !still) { delay(1600); language = (language + 1) % 3 } }
    Surface(shape = RoundedCornerShape(20.dp), color = if (dark) Color(0xFF252B30) else Card, border = BorderStroke(1.dp, Border), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(t(greetings[language]), color = if (dark) Color.White else Night, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                labels.forEachIndexed { index, label ->
                    Surface(onClick = { language = index }, shape = CircleShape, color = if (index == language) Green else Border) {
                        Text(t(label), color = if (index == language) Color.White else Night, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                    }
                }
            }
            TextButton(onClick = { dark = !dark }) { Icon(if (dark) DinexNavigationIcons.Sun else DinexNavigationIcons.Moon, null); Spacer(Modifier.width(5.dp)); Text(t("Modo oscuro")) }
        }
    }
}

@Composable
private fun WidgetsDemo() {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        listOf(Triple("Saldo", "S/ 1,250", DinexNavigationIcons.Wallet), Triple("Metas", "60%", DinexNavigationIcons.Target), Triple("Presupuesto", "S/ 45", DinexNavigationIcons.Plan)).forEach { (label, value, icon) ->
            Surface(shape = RoundedCornerShape(13.dp), color = Card, border = BorderStroke(1.dp, Border)) {
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = GreenDark, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(t(label), color = Night, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    Text(value, color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun PrivacyDemo(platform: GuidePlatform, openLegal: (Int) -> Unit) {
    val permissions = buildList {
        add(Triple(DinexNavigationIcons.Camera, "Fotos", "Escanear boletas"))
        if (platform != GuidePlatform.Web) add(Triple(DinexNavigationIcons.Microphone, "Micrófono", "Registrar con la voz"))
        if (platform != GuidePlatform.Web) add(Triple(DinexNavigationIcons.MapPin, "Ubicación", "Mapa de calor"))
        if (platform == GuidePlatform.Android) add(Triple(DinexNavigationIcons.Bell, "Notificaciones", "Avisos de Yape, Plin y banco"))
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        permissions.forEachIndexed { index, (icon, title, use) ->
            var allowed by remember { mutableStateOf(true) }
            Row(Modifier.entrance(rememberEntrance(index + 1)), verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = GreenDark, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(t(title), color = Night, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(t(use), color = Gray, fontSize = 11.sp)
                }
                Switch(allowed, { allowed = it }, modifier = Modifier.height(30.dp))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
            LegalLink(t("Ver términos")) { openLegal(0) }
            LegalLink(t("Ver privacidad")) { openLegal(1) }
        }
    }
}

@Composable
private fun guideSliderColors() = SliderDefaults.colors(
    thumbColor = Green, activeTrackColor = Green, inactiveTrackColor = Border,
    activeTickColor = Color.White.copy(alpha = .6f), inactiveTickColor = Green.copy(alpha = .35f),
)
