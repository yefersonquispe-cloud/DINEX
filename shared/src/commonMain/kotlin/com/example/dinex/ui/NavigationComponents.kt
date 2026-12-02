package com.example.dinex

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dinex.shared.generated.resources.Res
import dinex.shared.generated.resources.dinex_mascot_ai
import org.jetbrains.compose.resources.painterResource
import com.example.dinex.ui.temporada.LocalDinexTemporada
import com.example.dinex.ui.temporada.Temporada
import com.example.dinex.ui.temporada.LucesNavidad
import com.example.dinex.ui.temporada.NevadaNavidad
import com.example.dinex.ui.temporada.botonNavidad
import com.example.dinex.ui.temporada.botonMasNavidad
import com.example.dinex.ui.temporada.CorazonesValentin
import com.example.dinex.ui.temporada.GuirnaldaValentin
import com.example.dinex.ui.temporada.SelectorTemas
import com.example.dinex.ui.temporada.SelectorTemasState
import com.example.dinex.ui.temporada.BOTON_TEMAS_DE_PRUEBA
import com.example.dinex.ui.temporada.selectorTemasEnPerfil
import com.example.dinex.ui.temporada.etiquetaTema
import com.example.dinex.ui.temporada.MascotaDinex
import com.example.dinex.ui.temporada.AvionRegistroCapa
import com.example.dinex.ui.temporada.FondoAmbienteTemporada
import com.example.dinex.ui.temporada.marcoTemporada
import com.example.dinex.ui.temporada.GloboMascota
import com.example.dinex.ui.temporada.frasesMascota
import com.example.dinex.ui.temporada.botonSanValentin
import com.example.dinex.ui.temporada.botonMasSanValentin
import com.example.dinex.ui.temporada.haloBotonSanValentin
import com.example.dinex.ui.temporada.BanderinesHalloween
import com.example.dinex.ui.temporada.MurcielagosHalloween
import com.example.dinex.ui.temporada.botonHalloween
import com.example.dinex.ui.temporada.botonMasHalloween
import com.example.dinex.ui.temporada.haloBotonHalloween
import com.example.dinex.ui.temporada.BanderinesPatrios
import com.example.dinex.ui.temporada.BurbujasVerano
import com.example.dinex.ui.temporada.OlasVerano
import com.example.dinex.ui.temporada.botonVerano
import com.example.dinex.ui.temporada.botonMasVerano
import com.example.dinex.ui.temporada.haloBotonVerano
import com.example.dinex.ui.temporada.ConfetiPatrio
import com.example.dinex.ui.temporada.botonFiestasPatrias
import com.example.dinex.ui.temporada.botonMasFiestasPatrias
import com.example.dinex.ui.temporada.haloBotonFiestasPatrias

@Composable
internal fun ValidationHint(label: String, valid: Boolean) {
    Text(
        "${if (valid) t("Cumple:") else t("Requisito:")} ${t(label)}",
        color = if (valid) Lime else Gray,
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
internal fun DinexAppShell(
    page: Int,
    onSelectPage: (Int) -> Unit,
    onAdd: () -> Unit,
    onProfile: () -> Unit,
    onAssistant: () -> Unit,
    onWalletClick: () -> Unit,
    onMarket: () -> Unit,
    onTips: () -> Unit,
    onYupay: () -> Unit,
    darkMode: Boolean,
    onToggleTheme: () -> Unit,
    streak: Int,
    name: String,
    email: String,
    profilePhoto: String,
    content: @Composable (PaddingValues) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize().background(AppBg)) {
        DinexAuroraBackground()
        FondoAmbienteTemporada(Modifier.fillMaxSize())
        val wide = maxWidth >= DesktopBreakpoint
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                DinexSidebar(
                    page = page,
                    onSelectPage = onSelectPage,
                    onAdd = onAdd,
                    onProfile = onProfile,
                    onAssistant = onAssistant,
                    onTips = onTips,
                    onYupay = onYupay,
                    name = name,
                    email = email,
                    profilePhoto = profilePhoto,
                )
                Column(Modifier.weight(1f).fillMaxHeight()) {
                    DinexDesktopTopBar(
                        streak = streak,
                        name = name,
                        email = email,
                        profilePhoto = profilePhoto,
                        onProfile = onProfile,
                        onWalletClick = onWalletClick,
                        onMarket = onMarket,
                        onTips = onTips,
                        darkMode = darkMode,
                        onToggleTheme = onToggleTheme,
                    )
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        content(PaddingValues(0.dp))
                    }
                }
            }
            when (LocalDinexTemporada.current) {
                Temporada.SAN_VALENTIN -> {
                    CorazonesValentin(Modifier.fillMaxSize())
                    GuirnaldaValentin(Modifier.fillMaxWidth().padding(start = 256.dp, top = 72.dp).height(16.dp))
                }
                Temporada.HALLOWEEN -> {
                    MurcielagosHalloween(Modifier.fillMaxSize())
                    BanderinesHalloween(Modifier.fillMaxWidth().padding(start = 256.dp, top = 72.dp).height(16.dp))
                }
                Temporada.FIESTAS_PATRIAS -> {
                    ConfetiPatrio(Modifier.fillMaxSize())
                    BanderinesPatrios(Modifier.fillMaxWidth().padding(start = 256.dp, top = 72.dp).height(16.dp))
                }
                Temporada.VERANO -> {
                    BurbujasVerano(Modifier.fillMaxSize())
                    OlasVerano(Modifier.fillMaxWidth().padding(start = 256.dp, top = 72.dp).height(16.dp))
                }
                else -> Unit
            }
            Box(Modifier.fillMaxSize().padding(end = 24.dp, bottom = 24.dp), contentAlignment = Alignment.BottomEnd) {
                DinexAssistantBubble(onClick = onAssistant, pagina = page)
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                DinexTopBar(streak = streak, name = name, email = email, profilePhoto = profilePhoto, onProfile = onProfile, onWalletClick = onWalletClick, onYupay = onYupay,
                    onMarket = onMarket, onTips = onTips, darkMode = darkMode, onToggleTheme = onToggleTheme)
                // El espacio final de cada lista deja visible el último elemento sobre la barra.
                Box(Modifier.weight(1f).dinexImePadding()) { content(PaddingValues(0.dp)) }
            }
            when (LocalDinexTemporada.current) {
                Temporada.NAVIDAD -> {
                    NevadaNavidad(Modifier.fillMaxSize())
                    LucesNavidad(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 60.dp).height(16.dp))
                }
                Temporada.SAN_VALENTIN -> {
                    CorazonesValentin(Modifier.fillMaxSize())
                    GuirnaldaValentin(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 60.dp).height(16.dp))
                }
                Temporada.HALLOWEEN -> {
                    MurcielagosHalloween(Modifier.fillMaxSize())
                    BanderinesHalloween(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 60.dp).height(16.dp))
                }
                Temporada.FIESTAS_PATRIAS -> {
                    ConfetiPatrio(Modifier.fillMaxSize())
                    BanderinesPatrios(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 60.dp).height(16.dp))
                }
                Temporada.VERANO -> {
                    BurbujasVerano(Modifier.fillMaxSize())
                    OlasVerano(Modifier.fillMaxWidth().statusBarsPadding().padding(top = 60.dp).height(16.dp))
                }
                Temporada.CUMPLEANOS -> Unit
                null -> Unit
            }
            Box(Modifier.align(Alignment.BottomCenter)) { BottomNavigation(page, onSelect = onSelectPage, onAdd = onAdd) }
            Box(Modifier.align(Alignment.BottomEnd).padding(end = 18.dp).dinexFloatingControlInsets(88.dp)) { DinexAssistantBubble(onClick = onAssistant, pagina = page) }
        }
        SelectorTemas(
            if (wide) Modifier.align(Alignment.BottomStart).padding(start = 24.dp, bottom = 24.dp).navigationBarsPadding()
            else Modifier.align(Alignment.BottomStart).padding(start = 18.dp).dinexFloatingControlInsets(88.dp)
        )
        AvionRegistroCapa(Modifier.fillMaxSize())
    }
}

@Composable
internal fun DinexSidebar(
    page: Int,
    onSelectPage: (Int) -> Unit,
    onAdd: () -> Unit,
    onProfile: () -> Unit,
    onAssistant: () -> Unit,
    onTips: () -> Unit,
    onYupay: () -> Unit,
    name: String,
    email: String,
    profilePhoto: String,
) {
    Row(Modifier.fillMaxHeight()) {
        Column(
            Modifier.fillMaxHeight().width(256.dp).background(Card.copy(alpha = .94f))
                .padding(horizontal = 16.dp, vertical = 20.dp),
        ) {
            var brandMenu by remember { mutableStateOf(false) }
            Box {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp).clickable(onClickLabel = "Abrir menú de DINEX", onClick = { brandMenu = true })) {
                Box(
                    Modifier.size(42.dp).clip(RoundedCornerShape(13.dp)).background(Mint),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(Res.drawable.dinex_mascot_ai),
                        contentDescription = "Logo Dinex",
                        modifier = Modifier.size(36.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column {
                    Text(t("DINEX"), color = Night, fontWeight = FontWeight.Black, fontSize = 17.sp, letterSpacing = 1.6.sp)
                    Text(t("Tu dinero, con propósito."), color = Gray, fontSize = 11.sp)
                }
            }
            YupayBrandMenu(brandMenu, onDismiss = { brandMenu = false }, onOpen = { brandMenu = false; onYupay() })
            }
            Spacer(Modifier.height(22.dp))
            Button(
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Color.White),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, hoveredElevation = 3.dp),
            ) {
                Icon(DinexNavigationIcons.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(t("Registrar movimiento"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Spacer(Modifier.height(24.dp))
            SidebarSection("Menú")
            SidebarItem("Inicio", "IN", page == 0) { onSelectPage(0) }
            SidebarItem("Movimientos", "MO", page == 1) { onSelectPage(1) }
            SidebarItem("Plan", "PL", page == 2) { onSelectPage(2) }
            SidebarItem("Análisis", "AN", page == 3) { onSelectPage(3) }
            Spacer(Modifier.height(18.dp))
            SidebarSection("Más")
            SidebarItem("Dinex IA", "IA", false) { onAssistant() }
            SidebarItem("Consejos", "TI", false) { onTips() }
            SidebarItem("Configuración", "CF", false) { onProfile() }
            Spacer(Modifier.weight(1f))
            Surface(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(RadiusMd)).clickable(onClickLabel = "Abrir perfil", onClick = onProfile),
                shape = RoundedCornerShape(RadiusMd),
                color = CardRaised,
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
                    ProfilePhoto(name, profilePhoto, 36.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, color = Night, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(email, color = Gray, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(DinexNavigationIcons.Settings, null, tint = Gray, modifier = Modifier.size(18.dp))
                }
            }
        }
        Box(Modifier.fillMaxHeight().width(1.dp).background(Border.copy(alpha = .7f)))
    }
}

@Composable
private fun SidebarSection(title: String) {
    Text(
        title.uppercase(),
        color = Gray.copy(alpha = .8f),
        fontWeight = FontWeight.Bold,
        fontSize = 10.sp,
        letterSpacing = 1.2.sp,
        modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
    )
}

@Composable
internal fun SidebarItem(label: String, code: String, selected: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val bg by animateColorAsState(
        when {
            selected -> Green.copy(alpha = .13f)
            hovered -> SurfaceHover
            else -> Color.Transparent
        },
        tween(if (LocalDinexReducedMotion.current) 0 else 140),
    )
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp).height(44.dp).clip(RoundedCornerShape(12.dp)).background(bg)
            .hoverable(interaction).selectable(selected = selected, role = Role.Tab, onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A short accent bar marks the current page without relying on color alone.
        Box(
            Modifier.width(4.dp).height(20.dp).clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                .background(if (selected) GreenDark else Color.Transparent),
        )
        Spacer(Modifier.width(10.dp))
        val icon = DinexNavigationIcons.forCode(code)
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = if (selected) GreenDark else NavigationMuted, modifier = Modifier.size(21.dp))
            Spacer(Modifier.width(12.dp))
        } else {
            Text(code, color = if (selected) GreenDark else Gray, fontWeight = FontWeight.Black, fontSize = 9.sp, modifier = Modifier.width(33.dp))
        }
        Text(t(label), color = if (selected) Night else NightSoft, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 14.sp)
    }
}

@Composable
internal fun DinexDesktopTopBar(
    streak: Int, name: String, email: String, profilePhoto: String, onProfile: () -> Unit, onWalletClick: () -> Unit,
    onMarket: () -> Unit, onTips: () -> Unit, darkMode: Boolean, onToggleTheme: () -> Unit,
) {
    val level = streakLevel(streak)
    Column {
        Row(
            Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 28.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(t("Hola, {0}", name.substringBefore(' ')), color = Night, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(currentDateLabel(), color = Gray, fontSize = 12.sp)
            }
            Surface(
                modifier = Modifier.height(40.dp).clip(RoundedCornerShape(20.dp))
                    .clickable(onClickLabel = "Ver mi racha y ahorro", role = Role.Button, onClick = onWalletClick),
                shape = RoundedCornerShape(20.dp),
                color = level.color.copy(alpha = .12f),
                border = BorderStroke(1.dp, level.color.copy(alpha = .32f)),
            ) {
                Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    StreakBadge(level, 30.dp, locked = streak == 0)
                    Spacer(Modifier.width(7.dp))
                    Text("$streak d · ${level.name}", color = readableAccent(level.color), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.width(10.dp))
            Surface(shape = CircleShape, color = Card, border = BorderStroke(1.dp, Border)) {
                TipsButton(onTips, 40.dp)
            }
            Spacer(Modifier.width(10.dp))
            Surface(shape = CircleShape, color = Card, border = BorderStroke(1.dp, Border)) {
                MarketButton(onMarket, 40.dp)
            }
            Spacer(Modifier.width(10.dp))
            Surface(shape = CircleShape, color = Card, border = BorderStroke(1.dp, Border)) {
                ThemeToggle(darkMode, onToggleTheme, 40.dp)
            }
            Spacer(Modifier.width(10.dp))
            ProfilePhoto(name, profilePhoto, 40.dp, Modifier.clip(CircleShape).clickable(onClickLabel = "Abrir perfil", onClick = onProfile))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Border.copy(alpha = .55f)))
    }
}

@Composable
internal fun DinexAssistantBubble(onClick: () -> Unit, pagina: Int = 0) {
    val reducido = LocalDinexReducedMotion.current
    val pulse: State<Float> = if (reducido) remember { mutableStateOf(1f) }
    else rememberInfiniteTransition(label = "assistant invitation").animateFloat(1f, 1.07f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "halo")
    val temporada = LocalDinexTemporada.current
    val frases = frasesMascota(temporada)
    var frase by remember { mutableStateOf<String?>(null) }
    var siguiente by remember { mutableStateOf(0) }
    val interaccion = remember { MutableInteractionSource() }
    val encima by interaccion.collectIsHoveredAsState()
    // Habla al aparecer, al cambiar de pantalla o de tema, y cada cierto tiempo.
    LaunchedEffect(pagina, temporada, encima) {
        kotlinx.coroutines.delay(if (encima) 0L else 1200L)
        while (true) {
            frase = frases[siguiente % frases.size]
            siguiente++
            kotlinx.coroutines.delay(4800L)
            frase = null
            kotlinx.coroutines.delay(45000L)
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        AnimatedVisibility(
            visible = frase != null,
            enter = fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 4 },
            exit = fadeOut(tween(200)),
        ) {
            var ultima by remember { mutableStateOf("") }
            frase?.let { ultima = it }
            GloboMascota(ultima, Modifier.padding(end = 12.dp).clickable(onClick = onClick))
        }
        Box(Modifier.size(70.dp).hoverable(interaccion), contentAlignment = Alignment.Center) {
            Box(Modifier.size(69.dp).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
                .clip(CircleShape).background(Brush.linearGradient(listOf(Green.copy(alpha = .22f), Mint))))
            Surface(
                modifier = Modifier.size(64.dp),
                shape = CircleShape,
                color = Card,
                border = BorderStroke(1.dp, Green.copy(alpha = .28f)),
                shadowElevation = 12.dp,
            ) {}
            MascotaDinex(
                Modifier.size(70.dp).offset(y = (-2).dp)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick),
                temporada = temporada,
                hablando = frase != null,
                descripcion = "Abrir Dinex IA, tu guía de dinero",
            )
            Box(
                Modifier.align(Alignment.BottomEnd).offset((-4).dp, (-4).dp).size(11.dp)
                    .clip(CircleShape).background(AppBg).padding(2.dp).clip(CircleShape).background(Lime)
            )
        }
    }
}

@Composable
internal fun DinexTopBar(
    streak: Int, name: String, email: String, profilePhoto: String, onProfile: () -> Unit, onWalletClick: () -> Unit,
    onMarket: () -> Unit, onTips: () -> Unit, onYupay: () -> Unit, darkMode: Boolean, onToggleTheme: () -> Unit,
) {
    val level = streakLevel(streak)
    var brandMenu by remember { mutableStateOf(false) }
    Surface(modifier = Modifier.statusBarsPadding(), color = AppBg.copy(alpha = .88f)) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Celulares angostos o con letra grande (por ejemplo Honor X8b): todo se achica un poco
        // y el nombre se recorta, para que la foto de perfil nunca se salga de la pantalla.
        val compact = maxWidth < 400.dp
        val tight = maxWidth < 350.dp
        val button = if (tight) 34.dp else if (compact) 37.dp else 40.dp
        Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = if (compact) 10.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
            // El logo usa todo el espacio libre; si falta, la fecha se corta con "…".
            Box(Modifier.weight(1f).clickable(onClickLabel = "Abrir menú de DINEX", onClick = { brandMenu = true })) {
            Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(Res.drawable.dinex_mascot_ai),
                contentDescription = "Logo Dinex",
                modifier = Modifier.size(if (compact) 32.dp else 38.dp),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.width(if (compact) 6.dp else 10.dp))
            Column {
                Text(t("DINEX"), color = Night, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 1.2.sp, maxLines = 1, overflow = TextOverflow.Clip)
                if (!tight) Text(currentDateLabel(), color = Gray, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            }
            YupayBrandMenu(brandMenu, onDismiss = { brandMenu = false }, onOpen = { brandMenu = false; onYupay() })
            }
            Spacer(Modifier.width(4.dp))
            Surface(
                modifier = Modifier.clickable(onClickLabel = "Ver mi racha y ahorro", role = Role.Button, onClick = onWalletClick),
                shape = RoundedCornerShape(16.dp),
                color = level.color.copy(alpha = .12f),
                border = BorderStroke(1.dp, level.color.copy(alpha = .32f)),
            ) {
                Row(Modifier.padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    StreakBadge(level, if (compact) 24.dp else 28.dp, locked = streak == 0)
                    Spacer(Modifier.width(if (compact) 3.dp else 5.dp))
                    Text("$streak", color = readableAccent(level.color), fontWeight = FontWeight.Black, fontSize = 11.sp, maxLines = 1)
                }
            }
            Spacer(Modifier.width(if (compact) 2.dp else 4.dp))
            TipsButton(onTips, button)
            MarketButton(onMarket, button)
            ThemeToggle(darkMode, onToggleTheme, button)
            Spacer(Modifier.width(if (compact) 2.dp else 4.dp))
            ProfilePhoto(name, profilePhoto, if (tight) 36.dp else if (compact) 40.dp else 44.dp, Modifier.clickable(onClickLabel = "Abrir perfil y accesibilidad", onClick = onProfile))
        }
        }
    }
}

/** Opens the personal financial tips screen. */
@Composable
internal fun TipsButton(onClick: () -> Unit, size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape)
            .clickable(onClickLabel = "Abrir consejos financieros", role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(DinexNavigationIcons.Tips, contentDescription = "Consejos financieros", tint = Orange, modifier = Modifier.size(size * .56f))
    }
}

/** Opens the full-screen live market (exchange rate, metals, crypto). */
@Composable
internal fun MarketButton(onClick: () -> Unit, size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape)
            .clickable(onClickLabel = "Abrir mercado en vivo", role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(DinexNavigationIcons.Market, contentDescription = "Mercado en vivo", tint = GreenDark, modifier = Modifier.size(size * .56f))
    }
}

/** Moon in light mode, sun in dark mode: one tap switches the theme. */
@Composable
internal fun ThemeToggle(darkMode: Boolean, onToggle: () -> Unit, size: Dp) {
    Box(
        Modifier.size(size).clip(CircleShape)
            .clickable(onClickLabel = if (darkMode) "Cambiar a modo claro" else "Cambiar a modo oscuro", role = Role.Button, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            if (darkMode) DinexNavigationIcons.Sun else DinexNavigationIcons.Moon,
            contentDescription = if (darkMode) "Modo claro" else "Modo oscuro",
            tint = if (darkMode) Orange else Night,
            modifier = Modifier.size(size * .58f),
        )
    }
}

@Composable
internal fun ProfileDialog(
    name: String,
    email: String,
    streak: Int,
    savings: Double,
    movements: List<Movement>,
    onDismiss: () -> Unit,
    onLogout: () -> Unit,
    reduceMotion: Boolean,
    onReduceMotion: (Boolean) -> Unit,
    largeText: Boolean,
    onLargeText: (Boolean) -> Unit,
    darkMode: Boolean,
    onDarkMode: (Boolean) -> Unit,
    budgetAlerts: Boolean,
    onBudgetAlerts: (Boolean) -> Unit,
    saveReminderEnabled: Boolean,
    onSaveReminderEnabled: (Boolean) -> Unit,
    saveReminderHour: Int,
    onSaveReminderHour: (Int) -> Unit,
    notificationsSupported: Boolean,
    notificationsEnabled: Boolean,
    onRequestNotifications: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    profilePhoto: String,
    onProfilePhoto: (String?) -> Boolean,
    birthDate: String = "",
    onEditBirthDate: () -> Unit = {},
    onAutomation: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenLegal: (Int) -> Unit,
    onLoadDeleteMethods: (onDone: (methods: Set<String>?, error: String?) -> Unit) -> Unit,
    onDeleteAccount: (password: String?, useGoogle: Boolean, onDone: (String?) -> Unit) -> Unit,
    googleAvailable: Boolean,
    onLanguage: (DinexLanguage) -> Unit = {},
    webSidePanel: Boolean = false,
    /** Parte del ahorro que puso la alcancía Yupay: está en el cajón, no sale del saldo. */
    fromYupay: Double = 0.0,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    val income = movements.filter { it.income }.sumOf { it.amount }
    val expenses = movements.filterNot { it.income }.sumOf { it.amount }
    val level = streakLevel(streak)
    val next = nextStreakLevel(streak)
    var photoError by remember { mutableStateOf("") }
    val files = rememberFileTransfer(
        onImport = { file ->
            if (file != null) runCatching { validatedProfilePhoto(file) }
                .onSuccess { photoError = if (onProfilePhoto(it)) "" else "No se pudo guardar la foto. Prueba con una imagen más pequeña." }
                .onFailure { photoError = it.message ?: "No pudimos leer la imagen." }
        }, onSaved = {}, onError = { photoError = it },
    )
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        BoxWithConstraints(Modifier.fillMaxSize().dinexImePadding().background(if (webSidePanel) Color.Transparent else AppBg)) {
        if (webSidePanel) Box(Modifier.fillMaxSize().clickable(onClick = onDismiss))
        val panelWidth = if (webSidePanel) maxOf(380.dp, minOf(560.dp, maxWidth * .34f)) else maxWidth
        val appearing = remember(webSidePanel) { MutableTransitionState(false) }
        SideEffect { appearing.targetState = true }
        AnimatedVisibility(
            visibleState = appearing,
            modifier = Modifier.align(Alignment.CenterEnd),
            enter = slideInHorizontally(tween(if (webSidePanel && !reduceMotion) 220 else 0)) { it } + fadeIn(tween(if (webSidePanel && !reduceMotion) 220 else 0)),
        ) {
        Surface(
            Modifier.width(panelWidth).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) {},
            shape = if (webSidePanel) RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp) else RectangleShape,
            color = AppBg,
        ) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                // Cabecera: foto, nombre, correo y nivel de racha sobre el verde de la marca.
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                        .background(Brush.verticalGradient(if (DinexThemeState.dark) listOf(HeroGradient.last(), HeroGradient.first()) else listOf(Color(0xFF1F7A4D), Color(0xFF0F4A2E)))),
                ) {
                    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = if (webSidePanel) 14.dp else 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onDismiss) {
                                Icon(DinexNavigationIcons.Back, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(t("Volver"), color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.weight(1f))
                            Text(t("MI PERFIL"), color = Color.White.copy(alpha = .75f), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp,
                                modifier = Modifier.padding(end = 12.dp))
                        }
                        Box {
                            Box(Modifier.clip(CircleShape).border(3.dp, Color.White, CircleShape)) { ProfilePhoto(name, profilePhoto, if (webSidePanel) 70.dp else 96.dp) }
                            Box(
                                Modifier.align(Alignment.BottomEnd).size(32.dp).clip(CircleShape).background(Color.White)
                                    .clickable(onClickLabel = if (profilePhoto.isBlank()) "Agregar foto" else "Cambiar foto") { files.chooseImport() },
                                contentAlignment = Alignment.Center,
                            ) { Icon(DinexNavigationIcons.Camera, null, tint = Color(0xFF0F4A2E), modifier = Modifier.size(17.dp)) }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(name, fontWeight = FontWeight.Black, fontSize = if (webSidePanel) 20.sp else 24.sp, color = Color.White, textAlign = TextAlign.Center)
                        Text(email, color = Color.White.copy(alpha = .8f), fontSize = 13.sp)
                        if (profilePhoto.isNotBlank()) TextButton(onClick = { photoError = if (onProfilePhoto(null)) "" else "No se pudo quitar la foto." }) {
                            Text(t("Quitar foto"), color = Color.White.copy(alpha = .85f), fontSize = 12.sp)
                        }
                        if (photoError.isNotBlank()) Text(photoError, color = Color(0xFFFFC2C8), fontSize = 12.sp)
                        Spacer(Modifier.height(12.dp))
                        Surface(shape = RoundedCornerShape(50), color = Color.White.copy(alpha = .14f), border = BorderStroke(1.dp, Color.White.copy(alpha = .25f))) {
                            Row(Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                StreakBadge(level, 30.dp, locked = streak == 0)
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    Text(if (streak == 0) t("Aún sin racha") else t("Nivel {0} · {1} de racha", t(level.name), countLabel(streak, "día", "días")), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(if (next == null) t("Completaste los 365 días") else t("{0} para {1}", countLabel(next.startsAt - streak, "día", "días"), t(next.name)), color = Color.White.copy(alpha = .75f), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
                Column(
                    Modifier.fillMaxWidth().widthIn(max = 640.dp).align(Alignment.CenterHorizontally).padding(horizontal = 18.dp).navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                ) {
                    Spacer(Modifier.height(2.dp))
                    // Resumen del dinero en una sola tarjeta.
                    Surface(shape = RoundedCornerShape(RadiusLg), color = Card, border = BorderStroke(1.dp, Border), shadowElevation = 2.dp) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                            Row(Modifier.height(IntrinsicSize.Min)) {
                                ProfileFigure("Saldo disponible", moneyGrouped(income - expenses - (savings - fromYupay)), Night, DinexNavigationIcons.Wallet, Modifier.weight(1f))
                                VerticalDivider(color = Border)
                                ProfileFigure("Ahorrado", moneyGrouped(savings), GreenDark, DinexNavigationIcons.Target, Modifier.weight(1f))
                            }
                            HorizontalDivider(color = Border, modifier = Modifier.padding(horizontal = 14.dp))
                            Row(Modifier.height(IntrinsicSize.Min)) {
                                ProfileFigure("Ingresos", moneyGrouped(income), if (DinexThemeState.dark) Color(0xFF56FF9C) else Color(0xFF087C40), DinexNavigationIcons.ArrowUp, Modifier.weight(1f))
                                VerticalDivider(color = Border)
                                ProfileFigure("Egresos", moneyGrouped(expenses), if (DinexThemeState.dark) Color(0xFFFF7182) else Color(0xFFD90F32), DinexNavigationIcons.ArrowDown, Modifier.weight(1f))
                            }
                            Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(DinexNavigationIcons.Check, null, tint = GreenDark, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(t("{0} sincronizados con tu cuenta", countLabel(movements.size, "movimiento", "movimientos")), color = Gray, fontSize = 11.sp)
                            }
                        }
                    }
                    ProfileSection("Preferencias") {
                        LanguagePicker(DinexI18n.language, onLanguage)
                        ProfileRowDivider()
                        ProfileLinkRow(DinexNavigationIcons.Sparkle, "Cumpleaños",
                            if (birthDate.length == 10) "${birthDate.substring(8, 10)}/${birthDate.substring(5, 7)}/${birthDate.substring(0, 4)}" else "Agregar fecha",
                            onEditBirthDate)
                        ProfileRowDivider()
                        ProfileSwitchRow(if (darkMode) DinexNavigationIcons.Moon else DinexNavigationIcons.Sun, "Modo oscuro", if (darkMode) "Gris carbón" else "Verde y blanco", darkMode, onDarkMode)
                        ProfileRowDivider()
                        ProfileSwitchRow(DinexNavigationIcons.Sparkle, "Reducir movimiento", "Menos animaciones", reduceMotion, onReduceMotion)
                        ProfileRowDivider()
                        ProfileSwitchRow(DinexNavigationIcons.Eye, "Texto más grande", "Respeta el tamaño del sistema", largeText, onLargeText)
                        // iPhone: el botón de temas de prueba vive aquí, no en la pantalla principal.
                        if (BOTON_TEMAS_DE_PRUEBA && selectorTemasEnPerfil) {
                            val temaActual = LocalDinexTemporada.current
                            ProfileRowDivider()
                            ProfileLinkRow(DinexNavigationIcons.Sparkle, "Cambiar tema", etiquetaTema(temaActual), { SelectorTemasState.siguiente(temaActual) })
                        }
                    }
                    if (notificationsSupported) ProfileSection("Recordatorios") {
                        ProfileSwitchRow(DinexNavigationIcons.Bell, "Aviso de presupuesto", "Cuando superes tu límite diario", budgetAlerts, onBudgetAlerts)
                        ProfileRowDivider()
                        ProfileSwitchRow(
                            DinexNavigationIcons.Target, "Recordatorio para ahorrar",
                            if (saveReminderEnabled) t("Si aún no ahorras, a las {0}", reminderHourLabel(saveReminderHour)) else "Un aviso al día para no romper tu racha",
                            saveReminderEnabled,
                        ) { enabled ->
                            onSaveReminderEnabled(enabled)
                            if (enabled && !notificationsEnabled) onRequestNotifications()
                        }
                        if (saveReminderEnabled) Row(Modifier.fillMaxWidth().padding(start = 62.dp, end = 14.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(18, 20, 21).forEach { hour ->
                                FilterChip(selected = saveReminderHour == hour, onClick = { onSaveReminderHour(hour) }, label = { Text(reminderHourLabel(hour), fontSize = 11.sp) })
                            }
                        }
                        if (!notificationsEnabled) Column(Modifier.padding(start = 62.dp, end = 14.dp, bottom = 10.dp)) {
                            Text(t("Las notificaciones están bloqueadas en Android. Actívalas para que Dinex pueda avisarte."), color = Orange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = onRequestNotifications) { Text(t("Permitir"), color = GreenDark, fontWeight = FontWeight.Bold) }
                                TextButton(onClick = onOpenNotificationSettings) { Text(t("Abrir ajustes"), color = Gray, fontWeight = FontWeight.Bold) }
                            }
                        }
                        ProfileRowDivider()
                        ProfileLinkRow(DinexNavigationIcons.Microphone, "Voz y notificaciones", "Registro automático con Yape, Plin y tu voz", onAutomation)
                    }
                    if (!notificationsSupported) ProfileSection("Registro automático") {
                        ProfileLinkRow(DinexNavigationIcons.Microphone, "Voz y notificaciones", "Registro automático con Yape, Plin y tu voz", onAutomation)
                    }
                    ProfileSection("Ayuda y privacidad") {
                        ProfileLinkRow(DinexNavigationIcons.Tips, "Ver guía de Dinex", "Repasa todas las funciones", onOpenGuide)
                        ProfileRowDivider()
                        ProfileLinkRow(DinexNavigationIcons.Plan, "Términos y condiciones", "Reglas de uso de la app", { onOpenLegal(0) })
                        ProfileRowDivider()
                        ProfileLinkRow(DinexNavigationIcons.Shield, "Política de privacidad", "Cómo cuidamos tus datos (Ley N.° 29733)", { onOpenLegal(1) })
                    }
                    ProfileSection("Cuenta") {
                        ProfileLinkRow(DinexNavigationIcons.Back, "Cerrar sesión", "Tus datos quedan guardados en la nube", onLogout)
                        ProfileRowDivider()
                        ProfileLinkRow(DinexNavigationIcons.Close, "Eliminar mi cuenta", "Borra tu cuenta y todos tus datos", { confirmDelete = true }, danger = true)
                    }
                    Text(t("DINEX · Tu dinero, con propósito."), color = Gray, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
        }
        }
    }
    if (confirmDelete) DeleteAccountDialog(
        email = email,
        googleAvailable = googleAvailable,
        onLoadMethods = onLoadDeleteMethods,
        onDelete = onDeleteAccount,
        onDismiss = { confirmDelete = false },
    )
}

@Composable
private fun ProfileSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(t(title).uppercase(), color = Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp, modifier = Modifier.padding(start = 6.dp))
        Surface(shape = RoundedCornerShape(RadiusLg), color = Card, border = BorderStroke(1.dp, Border)) {
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp), content = content)
        }
    }
}

@Composable
private fun ProfileRowDivider() = HorizontalDivider(color = Border.copy(alpha = .7f), modifier = Modifier.padding(start = 62.dp))

@Composable
private fun ProfileRowIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, danger: Boolean = false) {
    val tint = if (danger) Red else GreenDark
    Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(tint.copy(alpha = .10f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ProfileLinkRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, detail: String, onClick: () -> Unit, danger: Boolean = false) {
    Row(
        Modifier.fillMaxWidth().clickable(onClickLabel = label, onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ProfileRowIcon(icon, danger)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(t(label), color = if (danger) Red else Night, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(t(detail), color = Gray, fontSize = 11.sp)
        }
        Icon(DinexNavigationIcons.Chevron, null, tint = Gray, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun ProfileSwitchRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, detail: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        ProfileRowIcon(icon)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(t(label), color = Night, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(t(detail), color = Gray, fontSize = 11.sp)
        }
        Switch(value, onChange, modifier = Modifier.semantics { contentDescription = label })
    }
}

@Composable
private fun ProfileFigure(label: String, value: String, tint: Color, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Column(modifier.padding(horizontal = 10.dp, vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = Gray, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(5.dp))
            Text(t(label), color = Gray, fontSize = 11.sp)
        }
        Spacer(Modifier.height(4.dp))
        Text(value, color = tint, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 1, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun BottomNavigation(page: Int, onSelect: (Int) -> Unit, onAdd: () -> Unit) {
    val shape = RoundedCornerShape(32.dp)
    // Soft white glass surface with a green rim and accessible contrast.
    Surface(
        modifier = Modifier.fillMaxWidth(.88f).widthIn(max = 540.dp).dinexBottomBarInsets()
            .shadow(18.dp, shape, ambientColor = Green.copy(alpha = .10f), spotColor = NavigationAqua.copy(alpha = .10f))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Card.copy(alpha = .90f), CardRaised.copy(alpha = .82f))))
            .marcoTemporada(32.dp, adorno = false),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, Brush.linearGradient(listOf(Green.copy(alpha = .28f), Border, Border))),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 70.dp).padding(horizontal = 6.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            BottomItem(DinexNavigationIcons.Home, "Inicio", page == 0, Modifier.weight(1f)) { onSelect(0) }
            BottomItem(DinexNavigationIcons.Movements, "Movimientos", page == 1, Modifier.weight(1.3f)) { onSelect(1) }
            Box(Modifier.weight(1.05f).then(when (LocalDinexTemporada.current) {
                Temporada.SAN_VALENTIN -> Modifier.haloBotonSanValentin()
                Temporada.HALLOWEEN -> Modifier.haloBotonHalloween()
                Temporada.FIESTAS_PATRIAS -> Modifier.haloBotonFiestasPatrias()
                Temporada.VERANO -> Modifier.haloBotonVerano()
                else -> Modifier
            }), contentAlignment = Alignment.Center) {
                val addInteraction = remember { MutableInteractionSource() }
                val fondoAgregar = when (LocalDinexTemporada.current) {
                    Temporada.NAVIDAD -> Modifier.background(botonNavidad).botonMasNavidad()
                    Temporada.SAN_VALENTIN -> Modifier.background(botonSanValentin).botonMasSanValentin()
                    Temporada.HALLOWEEN -> Modifier.background(botonHalloween).botonMasHalloween()
                    Temporada.FIESTAS_PATRIAS -> Modifier.background(botonFiestasPatrias).botonMasFiestasPatrias()
                    Temporada.VERANO -> Modifier.background(botonVerano).botonMasVerano()
                    Temporada.CUMPLEANOS -> Modifier.background(Green)
                    null -> Modifier.background(Green)
                }
                Box(
                    Modifier.dinexPress(addInteraction, .9f).size(54.dp).shadow(9.dp, CircleShape, spotColor = NavigationAqua.copy(alpha = .35f)).clip(CircleShape)
                        .then(fondoAgregar)
                        .semantics { contentDescription = "Registrar gasto, ingreso o ahorro" }
                        .clickable(interactionSource = addInteraction, indication = LocalIndication.current, role = Role.Button, onClick = onAdd),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(DinexNavigationIcons.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(29.dp))
                }
            }
            BottomItem(DinexNavigationIcons.Plan, "Plan", page == 2, Modifier.weight(1f)) { onSelect(2) }
            BottomItem(DinexNavigationIcons.Analysis, "Análisis", page == 3, Modifier.weight(1f)) { onSelect(3) }
        }
    }
}

@Composable
internal fun BottomItem(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val tint by animateColorAsState(if (selected) NavigationAqua else NavigationMuted, tween(if (LocalDinexReducedMotion.current) 0 else 160))
    val highlight by animateColorAsState(if (selected) Mint else Color.Transparent, tween(if (LocalDinexReducedMotion.current) 0 else 160))
    Column(
        modifier.heightIn(min = 58.dp).clip(RoundedCornerShape(21.dp)).background(highlight)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick).padding(horizontal = 2.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val bounce by animateFloatAsState(
            if (selected && !LocalDinexReducedMotion.current) 1.14f else 1f,
            spring(dampingRatio = .42f, stiffness = Spring.StiffnessMediumLow), label = "ícono activo",
        )
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(25.dp).graphicsLayer { scaleX = bounce; scaleY = bounce })
        Spacer(Modifier.height(5.dp))
        Text(
            t(label),
            color = if (selected) Night else NavigationMuted,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val NavigationAqua get() = if (DinexThemeState.dark) GreenDark else Green
private val NavigationMuted get() = Gray

/** Selector de idioma del perfil: Español, English y Runasimi en un control segmentado. */
@Composable
private fun LanguagePicker(current: DinexLanguage, onChange: (DinexLanguage) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Mint), contentAlignment = Alignment.Center) {
                Text("Aa", color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(t("Idioma"), color = Night, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(t("Elige el idioma de toda la app"), color = Gray, fontSize = 12.sp)
            }
        }
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(CardRaised).border(1.dp, Border, CircleShape).padding(4.dp)) {
            DinexLanguage.entries.forEach { language ->
                val chosen = language == current
                Box(
                    Modifier.weight(1f).height(36.dp).clip(CircleShape).background(if (chosen) Green else androidx.compose.ui.graphics.Color.Transparent)
                        .clickable(onClickLabel = language.label) { onChange(language) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(language.label, color = if (chosen) androidx.compose.ui.graphics.Color.White else NightSoft, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}
