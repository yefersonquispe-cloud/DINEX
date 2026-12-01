package com.example.dinex.ui.temporada

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dinex.DinexPageHeading
import com.example.dinex.DinexThemeState
import com.example.dinex.LocalDinexReducedMotion
import com.example.dinex.civilDateFromEpochDays
import com.example.dinex.t
import kotlin.math.PI
import kotlin.math.sin

data class ColoresTarjeta(val base: List<Color>, val aurora: Color, val luzInferior: Color)

fun coloresTarjeta(temporada: Temporada?, oscuro: Boolean): ColoresTarjeta = when (temporada) {
    Temporada.NAVIDAD -> ColoresTarjeta(
        if (oscuro) listOf(Color(0xFF3A0A10), Color(0xFF7A1420), Color(0xFFA61E2A))
        else listOf(Color(0xFF5E0B12), Color(0xFF9E1622), Color(0xFFC62828)),
        Color(0xFFFFC46B), Color(0xFF2FA36B),
    )
    Temporada.SAN_VALENTIN -> ColoresTarjeta(
        if (oscuro) listOf(Color(0xFF4A0A26), Color(0xFF8A1048), Color(0xFFC2185B))
        else listOf(Color(0xFF7A0F3A), Color(0xFFAD1457), Color(0xFFE91E63)),
        Color(0xFFFF8FB8), Color(0xFFF2D48A),
    )
    Temporada.HALLOWEEN -> ColoresTarjeta(
        if (oscuro) listOf(Color(0xFF1A0A2E), Color(0xFF34145A), Color(0xFF4E2290))
        else listOf(Color(0xFF2A0E4A), Color(0xFF4A1A7A), Color(0xFF6A2DA8)),
        Color(0xFFFF8C1A), Color(0xFFC6F06A),
    )
    Temporada.FIESTAS_PATRIAS -> ColoresTarjeta(
        if (oscuro) listOf(Color(0xFF4A0810), Color(0xFF8A0C1A), Color(0xFFB5121F))
        else listOf(Color(0xFF7A0A14), Color(0xFFB0101F), Color(0xFFD91023)),
        Color(0xFFF2D48A), Color(0xFFFFE0E3),
    )
    Temporada.VERANO -> ColoresTarjeta(
        if (oscuro) listOf(Color(0xFF03353F), Color(0xFF086470), Color(0xFF0E8F9C))
        else listOf(Color(0xFF04535E), Color(0xFF0A8A96), Color(0xFF14B8C4)),
        Color(0xFFFFCE40), Color(0xFFFF7043),
    )
    Temporada.CUMPLEANOS -> ColoresTarjeta(
        if (oscuro) listOf(Color(0xFF392039), Color(0xFF69405B), Color(0xFF85546A))
        else listOf(Color(0xFF68405A), Color(0xFF99566F), Color(0xFFAD6880)),
        Color(0xFFF7C96B), Color(0xFF83D4BA),
    )
    null -> ColoresTarjeta(
        if (oscuro) listOf(Color(0xFF0E1C38), Color(0xFF173E68), Color(0xFF1C6A93))
        else listOf(Color(0xFF032E22), Color(0xFF075B40), Color(0xFF0B8258)),
        if (oscuro) Color(0xFF4FD8F0) else Color(0xFF3EE6C1),
        if (oscuro) Color(0xFFA493FF) else Color(0xFF2BC4E8),
    )
}

@Composable
fun Modifier.decoracionTarjeta(temporada: Temporada?): Modifier = when (temporada) {
    Temporada.NAVIDAD -> decoracionTarjetaNavidad(temporada)
    Temporada.SAN_VALENTIN -> decoracionTarjetaSanValentin()
    Temporada.HALLOWEEN -> decoracionTarjetaHalloween()
    Temporada.FIESTAS_PATRIAS -> decoracionTarjetaFiestasPatrias()
    Temporada.VERANO -> decoracionTarjetaVerano()
    Temporada.CUMPLEANOS -> this
    null -> this
}

@Composable
fun Modifier.decoracionTarjetaNavidad(temporada: Temporada?): Modifier {
    if (temporada != Temporada.NAVIDAD) return this
    val reducido = LocalDinexReducedMotion.current
    val brillo: State<Float> = if (reducido) remember { mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "brillo navideño")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(6000, easing = LinearEasing)), label = "recorrido")
    val destello: State<Float> = if (reducido) remember { mutableFloatStateOf(.7f) } else rememberInfiniteTransition(label = "destellos navideños")
        .animateFloat(.35f, 1f, infiniteRepeatable(tween(1300), RepeatMode.Reverse), label = "luz")
    return drawWithContent {
        drawContent()
        // Montículos bajos para dejar libres el chip y el nombre.
        val alto = 11.dp.toPx()
        val nieve = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, alto * .38f)
            cubicTo(size.width * .91f, alto * .17f, size.width * .83f, alto * .62f, size.width * .75f, alto * .5f)
            cubicTo(size.width * .63f, alto * .32f, size.width * .59f, alto * .91f, size.width * .48f, alto * .75f)
            cubicTo(size.width * .36f, alto * .5f, size.width * .31f, alto * 1.04f, size.width * .21f, alto * .76f)
            cubicTo(size.width * .12f, alto * .48f, size.width * .07f, alto * .89f, 0f, alto * .59f)
            close()
        }
        drawPath(nieve, Brush.verticalGradient(listOf(Color.White, Color(0xFFE1EDFA)), 0f, alto))
        listOf(.06f to .34f, .27f to .52f, .55f to .46f, .88f to .29f).forEach { (x, y) ->
            drawCircle(Color.White.copy(alpha = .95f), .75.dp.toPx(), Offset(size.width * x, alto * y))
        }
        if (!reducido && brillo.value < .2f) {
            val x = (brillo.value / .2f) * (size.width + 150.dp.toPx()) - 75.dp.toPx()
            val franja = Path().apply {
                moveTo(x - 35.dp.toPx(), 0f)
                lineTo(x + 16.dp.toPx(), 0f)
                lineTo(x + 70.dp.toPx(), size.height)
                lineTo(x + 19.dp.toPx(), size.height)
                close()
            }
            drawPath(franja, Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .22f), Color.Transparent), x - 35.dp.toPx(), x + 70.dp.toPx()))
        }
        dibujarEstrella(Offset(size.width * .73f, size.height * .22f), 5.dp.toPx(), Color.White.copy(alpha = destello.value))
        dibujarEstrella(Offset(size.width * .17f, size.height * .55f), 3.5.dp.toPx(), Color(0xFFFFE6AA).copy(alpha = destello.value * .8f))
    }
}

private fun DrawScope.dibujarEstrella(centro: Offset, radio: Float, color: Color) {
    val p = Path().apply {
        moveTo(centro.x, centro.y - radio)
        quadraticTo(centro.x + radio * .22f, centro.y - radio * .22f, centro.x + radio, centro.y)
        quadraticTo(centro.x + radio * .22f, centro.y + radio * .22f, centro.x, centro.y + radio)
        quadraticTo(centro.x - radio * .22f, centro.y + radio * .22f, centro.x - radio, centro.y)
        quadraticTo(centro.x - radio * .22f, centro.y - radio * .22f, centro.x, centro.y - radio)
        close()
    }
    drawPath(p, color)
}

@Composable
fun SaludoNavidad() {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DinexPageHeading(
                "TEMPORADA NAVIDEÑA", "Navidad con propósito.", "Regalos sin deudas: guarda S/ 10 al día.",
                accent = if (DinexThemeState.dark) Color(0xFFFF6B6B) else Color(0xFFC62828),
                modifier = Modifier.weight(1f),
            )
            ArbolNavidad(Modifier.size(width = 72.dp, height = 78.dp))
        }
        val hoy = civilDateFromEpochDays()
        val (clave, dias) = textoCuentaNavidad(hoy.year, hoy.month, hoy.day)
        Row(
            Modifier.background(if (DinexThemeState.dark) Color(0xFF3A2226) else Color(0xFFFDE4E4), RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            RegaloNavidad(Modifier.size(14.dp))
            Text(if (dias == null) t(clave) else t(clave, dias),
                color = if (DinexThemeState.dark) Color(0xFFFF8A8A) else Color(0xFFC62828), fontSize = 11.sp)
        }
    }
}

fun textoCuentaNavidad(anio: Int, mes: Int, dia: Int): Pair<String, Int?> = when {
    mes == 12 && dia == 24 -> "¡Hoy es Nochebuena!" to null
    mes == 12 && dia == 25 -> "¡Feliz Navidad!" to null
    (mes == 12 && dia >= 26) || (mes == 1 && dia == 1) -> "¡Felices fiestas!" to null
    else -> {
        val dias = diasHastaProximoEvento(Temporada.NAVIDAD, anio, mes, dia)
        if (dias == 1) "Falta 1 día para Navidad" to null else "Faltan {0} días para Navidad" to dias
    }
}

@Composable
fun ArbolNavidad(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase: State<Float> = if (reducido) remember { mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "árbol navideño")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "luces")
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(Color(0xFF765035), topLeft = Offset(w * .45f, h * .76f), size = androidx.compose.ui.geometry.Size(w * .1f, h * .18f))
        for (i in 0..2) {
            val top = h * (.17f + i * .19f)
            val bottom = h * (.54f + i * .14f)
            val half = w * (.23f + i * .11f)
            drawPath(Path().apply { moveTo(w * .5f, top); lineTo(w * .5f + half, bottom); lineTo(w * .5f - half, bottom); close() },
                if (i % 2 == 0) Color(0xFF176B42) else Color(0xFF218451))
        }
        val luces = listOf(
            Triple(.43f, .36f, Color(0xFFEB4034)), Triple(.58f, .45f, Color(0xFFFFC83C)),
            Triple(.33f, .58f, Color(0xFF4696FF)), Triple(.63f, .63f, Color(0xFFEB4034)),
            Triple(.49f, .72f, Color(0xFFFFC83C)),
        )
        luces.forEachIndexed { i, (x, y, color) ->
            val encendida = reducido || ((fase.value >= .5f) == (i % 2 == 0))
            drawCircle(color.copy(alpha = if (encendida) 1f else .35f), 2.5.dp.toPx(), Offset(w * x, h * y))
        }
        dibujarEstrella(Offset(w * .5f, h * .13f), 7.dp.toPx() * if (reducido) 1f else .9f + .12f * sin(fase.value * 2f * PI.toFloat()),
            Color(0xFFFFD76C).copy(alpha = if (reducido) 1f else .8f + .2f * sin(fase.value * 2f * PI.toFloat())))
        dibujarRegalo(Offset(w * .19f, h * .8f), 13.dp.toPx(), Color(0xFFC62828), Color(0xFFFFD76C))
        dibujarRegalo(Offset(w * .61f, h * .83f), 12.dp.toPx(), Color(0xFF218451), Color(0xFFEB4034))
        drawRect(Color(0xFFFFD76C), Offset(w * .61f + 1.dp.toPx(), h * .83f + 10.dp.toPx()),
            androidx.compose.ui.geometry.Size(3.dp.toPx(), 1.dp.toPx()))
    }
}

@Composable
fun LucesNavidad(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase: State<Float> = if (reducido) remember { mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "luces navideñas")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(1000, easing = LinearEasing)), label = "alternancia")
    Canvas(modifier) {
        val paso = 24.dp.toPx()
        val cantidad = (size.width / paso).toInt() + 1
        val cable = if (DinexThemeState.dark) Color(0xFFCDD2D8) else Color(0xFF4D535A)
        val colores = listOf(Color(0xFFEB4034), Color(0xFFFFC83C), Color(0xFF3CBE5A), Color(0xFF4696FF))
        val p = Path().apply {
            moveTo(0f, 2.dp.toPx())
            for (i in 0 until cantidad) {
                val x0 = i * paso
                quadraticTo(x0 + paso * .5f, 8.dp.toPx(), x0 + paso, 2.dp.toPx())
            }
        }
        drawPath(p, cable, style = Stroke(1.dp.toPx()))
        for (i in 0 until cantidad) {
            val x = i * paso + paso * .5f
            val y = 7.dp.toPx()
            val color = colores[i % colores.size]
            val encendida = reducido || ((fase.value >= .5f) == (i % 2 == 0))
            if (encendida) drawCircle(color.copy(alpha = .23f), 7.dp.toPx(), Offset(x, y + 3.dp.toPx()))
            drawOval(color.copy(alpha = if (encendida) 1f else .38f),
                topLeft = Offset(x - 3.dp.toPx(), y), size = androidx.compose.ui.geometry.Size(6.dp.toPx(), 8.dp.toPx()))
        }
    }
}

@Composable
fun NevadaNavidad(modifier: Modifier = Modifier, colorCopo: Color? = null) {
    val reducido = LocalDinexReducedMotion.current
    val fase: State<Float> = if (reducido) remember { mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "nevada navideña")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(8000, easing = LinearEasing)), label = "caída")
    Canvas(modifier) {
        val color = colorCopo ?: if (DinexThemeState.dark) Color.White else Color(0xFFAAC4DA)
        repeat(if (reducido) 7 else if (size.width < 500.dp.toPx()) 14 else 24) { i ->
            val inicio = ((i * 37) % 101) / 101f
            val y = ((inicio + fase.value * (.75f + (i % 5) * .07f)) % 1f) * size.height
            val x = ((i * 53) % 101) / 101f * size.width + sin(fase.value * 2f * PI.toFloat() + i) * 8.dp.toPx()
            val copo = color.copy(alpha = .18f + (i % 4) * .06f)
            if (i % 3 == 0) {
                rotate(if (reducido) 0f else fase.value * 60f + i * 17f, Offset(x, y)) {
                    dibujarCopoNavidad(Offset(x, y), (5f + (i / 3) % 3).dp.toPx() / 2f, copo)
                }
            } else {
                drawCircle(copo, (1.2f + (i % 3) * .65f).dp.toPx(), Offset(x, y))
            }
        }
    }
}

val botonNavidad = Brush.linearGradient(
    listOf(Color(0xFFD32F2F), Color(0xFF8E1520)), start = Offset.Zero, end = Offset.Infinite,
)
