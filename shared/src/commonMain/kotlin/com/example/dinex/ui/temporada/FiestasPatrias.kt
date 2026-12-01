package com.example.dinex.ui.temporada

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import kotlin.math.cos
import kotlin.math.sin

private val rojoPatrio = Color(0xFFD91023)
private val rojoProfundo = Color(0xFF9A0D1B)
private val oroPatrio = Color(0xFFF2D48A)
private val blancoPatrio = Color(0xFFFFFAF5)
private val bordeBandera = Color(0xFFB9B7B4)
private val vuelta = (2.0 * PI).toFloat()

@Composable
private fun fasePatria(nombre: String, duracion: Int): State<Float> =
    if (LocalDinexReducedMotion.current) remember { mutableFloatStateOf(0f) }
    else rememberInfiniteTransition(label = nombre)
        .animateFloat(0f, 1f, infiniteRepeatable(tween(duracion, easing = LinearEasing)), label = "fase")

fun textoCuentaFiestasPatrias(anio: Int, mes: Int, dia: Int): Pair<String, Int?> = when {
    mes == 7 && dia == 28 -> "¡Felices Fiestas Patrias!" to null
    mes == 7 && dia == 29 -> "¡Viva el Perú!" to null
    (mes == 7 && dia >= 30) || (mes == 8 && dia in 1..4) -> "¡Sigue cuidando tu gratificación!" to null
    else -> {
        val dias = diasHastaProximoEvento(Temporada.FIESTAS_PATRIAS, anio, mes, dia)
        if (dias == 1) "Falta 1 día para Fiestas Patrias" to null
        else "Faltan {0} días para Fiestas Patrias" to dias
    }
}

private fun DrawScope.destelloPatrio(centro: Offset, radio: Float, alfa: Float) {
    drawLine(oroPatrio.copy(alpha = alfa), centro + Offset(-radio, 0f), centro + Offset(radio, 0f), .8.dp.toPx())
    drawLine(blancoPatrio.copy(alpha = alfa), centro + Offset(0f, -radio), centro + Offset(0f, radio), .8.dp.toPx())
    drawCircle(blancoPatrio.copy(alpha = alfa), .8.dp.toPx(), centro)
}

private fun DrawScope.fuegoPatrio(centro: Offset, radio: Float, progreso: Float, color: Color, suave: Boolean = false) {
    val avance = if (suave) .72f else progreso
    val alfa = if (suave) .55f else (1f - progreso) * .8f
    repeat(10) { i ->
        val angulo = vuelta * i / 10f + (if (suave) 0f else progreso * .18f)
        val ux = cos(angulo)
        val uy = sin(angulo)
        val corto = radio * (.25f + avance * .42f)
        val largo = radio * (.42f + avance * .52f)
        val inicio = centro + Offset(ux * corto, uy * corto)
        val fin = centro + Offset(ux * largo, uy * largo)
        drawLine(color.copy(alpha = alfa), inicio, fin, .9.dp.toPx())
        if (i % 2 == 0) drawCircle(blancoPatrio.copy(alpha = alfa * .8f), .7.dp.toPx(), fin)
    }
    drawCircle(oroPatrio.copy(alpha = alfa * .65f), 1.dp.toPx(), centro)
}

// Tres paños verticales con borde ondulado; el gris mantiene visible el blanco.
private fun DrawScope.banderaPatria(origen: Offset, ancho: Float, alto: Float, fase: Float, mastil: Boolean = true) {
    val x = origen.x
    val y = origen.y
    if (mastil) {
        drawLine(Color(0xFF9D6A2B), Offset(x, y - alto * .15f), Offset(x, y + alto * 1.25f), 2.dp.toPx())
        drawLine(oroPatrio, Offset(x - .4.dp.toPx(), y - alto * .15f), Offset(x - .4.dp.toPx(), y + alto * 1.25f), .8.dp.toPx())
        drawCircle(oroPatrio, 2.dp.toPx(), Offset(x, y - alto * .18f))
    }
    fun borde(px: Float, abajo: Boolean): Float = y + (if (abajo) alto else 0f) +
        sin(px / ancho * PI.toFloat() * 1.6f + fase * vuelta) * alto * .055f * (px / ancho)
    repeat(3) { tercio ->
        val izq = ancho * tercio / 3f
        val der = ancho * (tercio + 1) / 3f
        val paño = Path().apply {
            moveTo(x + izq, borde(izq, false))
            repeat(5) { j ->
                val px = izq + (der - izq) * (j + 1) / 5f
                lineTo(x + px, borde(px, false))
            }
            repeat(6) { j ->
                val px = der - (der - izq) * j / 5f
                lineTo(x + px, borde(px, true))
            }
            close()
        }
        drawPath(paño, if (tercio == 1) blancoPatrio else rojoPatrio)
        if (tercio == 1) drawPath(paño, bordeBandera.copy(alpha = .75f), style = Stroke(.45.dp.toPx()))
    }
    drawPath(Path().apply {
        moveTo(x, borde(0f, false))
        lineTo(x + ancho, borde(ancho, false))
        lineTo(x + ancho, borde(ancho, true))
        lineTo(x, borde(0f, true))
        close()
    }, bordeBandera.copy(alpha = .65f), style = Stroke(.5.dp.toPx()))
}

private fun DrawScope.confetiPatrio(fase: Float, reducido: Boolean, cantidad: Int = 22, alfa: Float = .32f) {
    repeat(cantidad) { i ->
        val xBase = ((i * 47 + 11) % 101) / 101f * size.width
        val avance = if (reducido) 0f else fase * (.65f + i % 5 * .08f)
        val x = xBase + (if (reducido) 0f else sin(fase * vuelta + i * .9f) * 7.dp.toPx())
        val y = (((i * 37 + 17) % 97) / 97f + avance) % 1f * size.height
        val color = when (i % 3) { 0 -> rojoPatrio; 1 -> blancoPatrio; else -> oroPatrio }
        rotate(if (reducido) i * 23f else fase * 240f + i * 23f, Offset(x, y)) {
            val esquina = Offset(x - 2.dp.toPx(), y - 1.dp.toPx())
            val medida = Size(4.dp.toPx(), 2.dp.toPx())
            drawRect(color.copy(alpha = alfa), esquina, medida)
            if (i % 3 == 1) drawRect(bordeBandera.copy(alpha = alfa), esquina, medida, style = Stroke(.5.dp.toPx()))
        }
    }
}

@Composable
fun SaludoFiestasPatrias() {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DinexPageHeading(
                "TEMPORADA DE FIESTAS PATRIAS", "Perú con propósito.", "Cuida tu gratificación de julio.",
                accent = if (DinexThemeState.dark) Color(0xFFFF6B78) else rojoPatrio,
                modifier = Modifier.weight(1f),
            )
            BanderaSaludoPatrio(Modifier.size(width = 72.dp, height = 80.dp))
        }
        val hoy = civilDateFromEpochDays()
        val (clave, dias) = textoCuentaFiestasPatrias(hoy.year, hoy.month, hoy.day)
        Row(
            Modifier.background(if (DinexThemeState.dark) Color(0xFF3A1E22) else Color(0xFFFFE4E6), RoundedCornerShape(50))
                .drawWithContent {
                    drawContent()
                    drawRoundRect(rojoPatrio.copy(alpha = .65f), cornerRadius = CornerRadius(size.height / 2f), style = Stroke(.8.dp.toPx()))
                }.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MiniBanderaPatria(Modifier.size(17.dp))
            Text(if (dias == null) t(clave) else t(clave, dias),
                color = if (DinexThemeState.dark) Color(0xFFFF8A94) else Color(0xFFB0101F), fontSize = 11.sp)
        }
    }
}

@Composable
private fun BanderaSaludoPatrio(modifier: Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val onda = fasePatria("bandera del Perú", 2200)
    val fiesta = fasePatria("fuegos patrios", 3600)
    val papel = fasePatria("confeti del saludo", 8500)
    Canvas(modifier) {
        val fase = fiesta.value
        repeat(3) { i ->
            val progreso = if (reducido) .66f else (fase * 2f + i * .67f) % 1f
            fuegoPatrio(Offset(size.width * (.28f + i * .25f), size.height * (.18f + i % 2 * .17f)),
                (8f + i * 2f).dp.toPx(), progreso, listOf(oroPatrio, rojoPatrio, Color.White)[i], reducido)
        }
        confetiPatrio(papel.value, reducido, 11, .48f)
        banderaPatria(Offset(size.width * .18f, size.height * .37f), size.width * .65f, size.height * .39f, onda.value)
        destelloPatrio(Offset(size.width * .89f, size.height * .68f), 3.dp.toPx(), .65f)
    }
}

@Composable
fun MiniBanderaPatria(modifier: Modifier = Modifier) {
    val onda = fasePatria("mini bandera", 2200)
    Canvas(modifier) {
        banderaPatria(Offset(size.width * .14f, size.height * .22f), size.width * .72f, size.height * .46f, onda.value)
    }
}

@Composable
fun BanderinesPatrios(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = fasePatria("banderines patrios", 2700)
    Canvas(modifier) {
        val paso = 25.dp.toPx()
        val cantidad = (size.width / paso).toInt() + 1
        val hilo = Path().apply {
            moveTo(0f, 2.dp.toPx())
            repeat(cantidad) { i -> quadraticTo((i + .5f) * paso, 8.dp.toPx(), (i + 1f) * paso, 2.dp.toPx()) }
        }
        drawPath(hilo, if (DinexThemeState.dark) Color(0xFFFFDDE0) else Color(0xFF765157), style = Stroke(.8.dp.toPx()))
        repeat(cantidad) { i ->
            val x = (i + .5f) * paso
            val y = 5.dp.toPx()
            val giro = if (reducido) 0f else sin(fase.value * vuelta + i * .7f) * 6f
            drawLine(oroPatrio.copy(alpha = .75f), Offset(x, y), Offset(x, y + 2.dp.toPx()), .7.dp.toPx())
            rotate(giro, Offset(x, y)) {
                if (i % 4 == 3) {
                    banderaPatria(Offset(x - 4.dp.toPx(), y + 2.dp.toPx()), 8.dp.toPx(), 6.dp.toPx(), fase.value, false)
                } else {
                    val p = Path().apply {
                        moveTo(x - 5.dp.toPx(), y + 2.dp.toPx())
                        lineTo(x + 5.dp.toPx(), y + 2.dp.toPx())
                        lineTo(x, y + 11.dp.toPx()); close()
                    }
                    drawPath(p, if (i % 2 == 0) rojoPatrio else blancoPatrio)
                    if (i % 2 != 0) drawPath(p, bordeBandera, style = Stroke(.5.dp.toPx()))
                }
            }
        }
    }
}

@Composable
fun ConfetiPatrio(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = fasePatria("confeti patrio", 11000)
    Canvas(modifier) {
        confetiPatrio(fase.value, reducido, if (reducido) 5 else if (size.width < 500.dp.toPx()) 12 else 20)
        repeat(4) { i ->
            val alfa = if (reducido) .25f else .12f + .24f * (sin(fase.value * vuelta * 2f + i) + 1f) / 2f
            destelloPatrio(Offset(size.width * ((i * 29 + 8) % 91) / 91f,
                size.height * ((i * 41 + 13) % 87) / 87f), 2.5.dp.toPx(), alfa)
        }
    }
}

val botonFiestasPatrias = Brush.linearGradient(listOf(Color(0xFFE53945), rojoProfundo), Offset.Zero, Offset.Infinite)

private fun DrawScope.estrellaCincoPuntas(centro: Offset, radio: Float, color: Color) {
    val p = Path()
    repeat(10) { i ->
        val angulo = -PI.toFloat() / 2f + i * PI.toFloat() / 5f
        val r = if (i % 2 == 0) radio else radio * .44f
        val punto = centro + Offset(cos(angulo) * r, sin(angulo) * r)
        if (i == 0) p.moveTo(punto.x, punto.y) else p.lineTo(punto.x, punto.y)
    }
    p.close()
    drawPath(p, color)
}

fun Modifier.botonMasFiestasPatrias(): Modifier = drawWithContent {
    val radio = size.minDimension / 2f
    val centro = Offset(size.width * .34f, size.height * .23f)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .18f), Color.Transparent), center = centro,
        radius = radio * .75f), radius = radio * .75f, center = centro)
    drawContent()
    estrellaCincoPuntas(Offset(size.width * .17f, size.height * .17f), 3.2.dp.toPx(), oroPatrio)
    drawCircle(oroPatrio, radio - .75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
}

@Composable
fun Modifier.haloBotonFiestasPatrias(): Modifier {
    val reducido = LocalDinexReducedMotion.current
    val fase = fasePatria("halo patrio", 2200)
    return drawWithContent {
        val pulso = if (reducido) .5f else (sin(fase.value * vuelta) + 1f) / 2f
        drawCircle(rojoPatrio.copy(alpha = .15f + pulso * .15f), 27.dp.toPx() + pulso * 3.dp.toPx(),
            Offset(size.width / 2f, size.height / 2f))
        drawContent()
    }
}

@Composable
fun BanderaMascotaPatria(modifier: Modifier = Modifier) = MiniBanderaPatria(modifier)

@Composable
fun Modifier.adornoSerpentinaPatria(): Modifier {
    val fase = fasePatria("serpentina patria", 2500)
    return drawWithContent {
        drawContent()
        val x = size.width - 21.dp.toPx()
        val y = 4.dp.toPx() + sin(fase.value * vuelta) * 1.5.dp.toPx()
        rotate(-23f, Offset(x + 9.dp.toPx(), y + 9.dp.toPx())) {
            drawPath(Path().apply {
                moveTo(x + 3.dp.toPx(), y + 15.dp.toPx())
                lineTo(x + 13.dp.toPx(), y + 7.dp.toPx())
                lineTo(x + 17.dp.toPx(), y + 12.dp.toPx()); close()
            }, rojoPatrio)
            drawLine(oroPatrio, Offset(x + 4.dp.toPx(), y + 14.dp.toPx()), Offset(x + 13.dp.toPx(), y + 8.dp.toPx()), .9.dp.toPx())
            val espiral = Path().apply {
                moveTo(x + 14.dp.toPx(), y + 8.dp.toPx())
                cubicTo(x + 18.dp.toPx(), y + 5.dp.toPx(), x + 10.dp.toPx(), y + 2.dp.toPx(), x + 13.dp.toPx(), y + 1.dp.toPx())
                cubicTo(x + 15.dp.toPx(), y, x + 18.dp.toPx(), y + 1.dp.toPx(), x + 18.dp.toPx(), y + 3.dp.toPx())
            }
            drawPath(espiral, oroPatrio, style = Stroke(1.2.dp.toPx()))
            destelloPatrio(Offset(x + 3.dp.toPx(), y + 4.dp.toPx()), 2.dp.toPx(), .8f)
        }
    }
}

@Composable
fun Modifier.decoracionTarjetaFiestasPatrias(): Modifier {
    val reducido = LocalDinexReducedMotion.current
    val brillo = fasePatria("brillo tarjeta patria", 6000)
    val chispas = fasePatria("fuegos tarjeta patria", 3500)
    return drawWithContent {
        val w = size.width
        val h = size.height
        // La franja y el laurel quedan debajo del contenido de la tarjeta.
        drawRect(Color.White.copy(alpha = .07f), Offset(w * .4f, 0f), Size(w * .2f, h))
        val tallo = Path().apply {
            moveTo(w - 38.dp.toPx(), h - 15.dp.toPx())
            quadraticTo(w - 24.dp.toPx(), h - 34.dp.toPx(), w - 12.dp.toPx(), h - 45.dp.toPx())
        }
        drawPath(tallo, oroPatrio.copy(alpha = .65f), style = Stroke(.8.dp.toPx()))
        repeat(5) { i ->
            val x = w - (35f - i * 5f).dp.toPx()
            val y = h - (18f + i * 5f).dp.toPx()
            repeat(2) { lado ->
                val signo = if (lado == 0) -1f else 1f
                drawOval(oroPatrio.copy(alpha = .45f), Offset(x + signo * 3.dp.toPx(), y - 2.dp.toPx()),
                    Size(4.dp.toPx(), 2.dp.toPx()))
            }
        }
        repeat(2) { i ->
            val progreso = if (reducido) .65f else (chispas.value * 2f + i * .5f) % 1f
            fuegoPatrio(Offset(w * (.84f + i * .10f), h * (.36f + i * .12f)),
                (9f + i * 2f).dp.toPx(), progreso, if (i == 0) oroPatrio else blancoPatrio, reducido)
        }
        if (!reducido && brillo.value < .2f) {
            val x = brillo.value / .2f * (w + 150.dp.toPx()) - 75.dp.toPx()
            drawPath(Path().apply {
                moveTo(x - 35.dp.toPx(), 0f); lineTo(x + 16.dp.toPx(), 0f)
                lineTo(x + 70.dp.toPx(), h); lineTo(x + 19.dp.toPx(), h); close()
            }, Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .18f), Color.Transparent),
                x - 35.dp.toPx(), x + 70.dp.toPx()))
        }
        listOf(.68f to .16f, .91f to .23f, .78f to .53f).forEachIndexed { i, (x, y) ->
            val alfa = if (reducido) .46f else .2f + .45f * (sin(chispas.value * vuelta + i * 1.8f) + 1f) / 2f
            destelloPatrio(Offset(w * x, h * y), (2f + i % 2).dp.toPx(), alfa)
        }
        drawContent()
    }
}

@Composable
fun FondoFestejoPatrio(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = fasePatria("festejo patrio", 4500)
    val papel = fasePatria("papel de festejo patrio", 8000)
    Canvas(modifier) {
        confetiPatrio(papel.value, reducido, 18, .58f)
        repeat(2) { i ->
            val progreso = if (reducido) .7f else (fase.value * 2f + i * .5f) % 1f
            fuegoPatrio(Offset(size.width * (if (i == 0) .2f else .8f), size.height * .25f),
                22.dp.toPx(), progreso, if (i == 0) oroPatrio else rojoPatrio, reducido)
        }
    }
}
