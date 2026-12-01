package com.example.dinex.ui.temporada

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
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

private val naranja = Color(0xFFFF8C1A)
private val calabaza = Color(0xFFFF9800)
private val oro = Color(0xFFF2D48A)
private val verde = Color(0xFF4B8B36)
private val tinta = Color(0xFF241629)
private val dosPi = (2.0 * PI).toFloat()

private fun DrawScope.estrellaHalloween(centro: Offset, radio: Float, alfa: Float) {
    val p = Path().apply {
        moveTo(centro.x, centro.y - radio)
        quadraticTo(centro.x + radio * .16f, centro.y - radio * .16f, centro.x + radio, centro.y)
        quadraticTo(centro.x + radio * .16f, centro.y + radio * .16f, centro.x, centro.y + radio)
        quadraticTo(centro.x - radio * .16f, centro.y + radio * .16f, centro.x - radio, centro.y)
        quadraticTo(centro.x - radio * .16f, centro.y - radio * .16f, centro.x, centro.y - radio)
        close()
    }
    drawPath(p, oro.copy(alpha = alfa))
}

private fun DrawScope.fantasmaHalloween(centro: Offset, lado: Float) {
    val x = centro.x; val y = centro.y
    val p = Path().apply {
        moveTo(x - lado * .35f, y + lado * .32f)
        lineTo(x - lado * .35f, y - lado * .08f)
        cubicTo(x - lado * .35f, y - lado * .55f, x + lado * .35f, y - lado * .55f, x + lado * .35f, y - lado * .08f)
        lineTo(x + lado * .35f, y + lado * .32f)
        lineTo(x + lado * .2f, y + lado * .22f)
        lineTo(x, y + lado * .35f)
        lineTo(x - lado * .2f, y + lado * .22f); close()
    }
    drawPath(p, Color.White.copy(alpha = .94f))
    drawPath(p, Color(0xFFB9A4D0), style = Stroke(lado * .025f))
    drawCircle(tinta, lado * .035f, Offset(x - lado * .13f, y - lado * .06f))
    drawCircle(tinta, lado * .035f, Offset(x + lado * .13f, y - lado * .06f))
}

private fun DrawScope.carameloHalloween(centro: Offset, ancho: Float, color: Color, giro: Float) {
    rotate(giro, centro) {
        val x = centro.x; val y = centro.y
        drawPath(Path().apply { moveTo(x - ancho * .28f, y); lineTo(x - ancho * .5f, y - ancho * .16f); lineTo(x - ancho * .5f, y + ancho * .16f); close() }, color.copy(alpha = .78f))
        drawPath(Path().apply { moveTo(x + ancho * .28f, y); lineTo(x + ancho * .5f, y - ancho * .16f); lineTo(x + ancho * .5f, y + ancho * .16f); close() }, color.copy(alpha = .78f))
        drawRoundRect(color, Offset(x - ancho * .31f, y - ancho * .13f), Size(ancho * .62f, ancho * .26f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(ancho * .12f))
        drawLine(Color.White.copy(alpha = .58f), Offset(x - ancho * .12f, y - ancho * .1f), Offset(x + ancho * .12f, y - ancho * .1f), ancho * .035f)
    }
}

@Composable
private fun faseHalloween(etiqueta: String, duracion: Int, inicial: Float = 0f): State<Float> =
    if (LocalDinexReducedMotion.current) remember { mutableFloatStateOf(inicial) }
    else rememberInfiniteTransition(label = etiqueta)
        .animateFloat(0f, 1f, infiniteRepeatable(tween(duracion, easing = LinearEasing)), label = "fase")

fun textoCuentaHalloween(anio: Int, mes: Int, dia: Int): Pair<String, Int?> = when {
    mes == 10 && dia == 31 -> "¡Feliz Halloween y Día de la Canción Criolla!" to null
    mes == 11 && dia in 1..7 -> "¡Sin sustos este mes!" to null
    else -> {
        val dias = diasHastaProximoEvento(Temporada.HALLOWEEN, anio, mes, dia)
        if (dias == 1) "Falta 1 día para Halloween" to null else "Faltan {0} días para Halloween" to dias
    }
}

@Composable
fun SaludoHalloween() {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DinexPageHeading(
                "TEMPORADA DE HALLOWEEN", "Sin sustos con propósito.", "Que los gastos hormiga no te asusten.",
                accent = if (DinexThemeState.dark) Color(0xFFFFA040) else Color(0xFFE65100),
                modifier = Modifier.weight(1f),
            )
            CalabazaSaludo(Modifier.size(width = 70.dp, height = 76.dp))
        }
        val hoy = civilDateFromEpochDays()
        val (clave, dias) = textoCuentaHalloween(hoy.year, hoy.month, hoy.day)
        Row(
            Modifier.background(if (DinexThemeState.dark) Color(0xFF3A2A1E) else Color(0xFFFFF0E0), RoundedCornerShape(50))
                .then(Modifier.drawWithContent {
                    drawContent()
                    drawRoundRect(naranja.copy(alpha = if (DinexThemeState.dark) .74f else .55f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
                        style = Stroke(.8.dp.toPx()))
                })
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CalabazaHalloween(Modifier.size(17.dp), latir = true)
            Text(if (dias == null) t(clave) else t(clave, dias),
                color = if (DinexThemeState.dark) Color(0xFFFFB266) else Color(0xFFE65100), fontSize = 11.sp)
        }
    }
}

private fun DrawScope.dibujarCalabaza(centro: Offset, lado: Float, luz: Float = 1f) {
    val x = centro.x
    val y = centro.y
    drawOval(Color(0xFFE66A00), Offset(x - lado * .42f, y - lado * .25f), Size(lado * .84f, lado * .63f))
    drawOval(calabaza, Offset(x - lado * .31f, y - lado * .28f), Size(lado * .62f, lado * .68f))
    for (signo in listOf(-1f, 1f)) {
        val gajo = Path().apply {
            moveTo(x, y - lado * .27f)
            cubicTo(x + signo * lado * .23f, y - lado * .18f, x + signo * lado * .23f, y + lado * .27f, x, y + lado * .4f)
        }
        drawPath(gajo, Color(0xFFB84A00).copy(alpha = .22f), style = Stroke(lado * .022f))
    }
    drawPath(Path().apply {
        moveTo(x - lado * .035f, y - lado * .27f); lineTo(x - lado * .02f, y - lado * .43f)
        lineTo(x + lado * .075f, y - lado * .46f); lineTo(x + lado * .055f, y - lado * .27f); close()
    }, verde)
    drawOval(Color(0xFF72A943), Offset(x + lado * .035f, y - lado * .42f), Size(lado * .15f, lado * .07f))
    val amarillo = Color(0xFFFFE073).copy(alpha = .75f + .25f * luz)
    for (signo in listOf(-1f, 1f)) {
        drawPath(Path().apply {
            moveTo(x + signo * lado * .09f, y - lado * .07f)
            lineTo(x + signo * lado * .22f, y + lado * .03f)
            lineTo(x + signo * lado * .05f, y + lado * .045f); close()
        }, amarillo)
    }
    drawPath(Path().apply {
        moveTo(x - lado * .22f, y + lado * .13f)
        lineTo(x - lado * .13f, y + lado * .25f)
        lineTo(x - lado * .06f, y + lado * .19f)
        lineTo(x, y + lado * .29f)
        lineTo(x + lado * .075f, y + lado * .19f)
        lineTo(x + lado * .14f, y + lado * .24f)
        lineTo(x + lado * .23f, y + lado * .12f)
        close()
    }, amarillo)
}

@Composable
fun CalabazaHalloween(modifier: Modifier = Modifier, latir: Boolean = false) {
    val fase = faseHalloween("mini calabaza", 1600)
    Canvas(modifier) {
        val pulso = if (latir) 1f + .08f * (sin(fase.value * dosPi) + 1f) / 2f else 1f
        dibujarCalabaza(Offset(size.width / 2f, size.height / 2f), size.minDimension * pulso)
        drawCircle(Color.White.copy(alpha = .8f), .7.dp.toPx(), Offset(size.width * .37f, size.height * .3f))
    }
}

@Composable
private fun CalabazaSaludo(modifier: Modifier) {
    val fase = faseHalloween("luz de calabaza", 1200)
    Canvas(modifier) {
        val centro = Offset(size.width * .55f, size.height * .55f)
        val pulso = (sin(fase.value * dosPi) + 1f) * .5f
        val luna = Offset(size.width * .7f, size.height * .25f)
        drawCircle(Color(0xFFFFE9A8), size.minDimension * .30f, luna)
        drawCircle(Brush.radialGradient(listOf(naranja.copy(alpha = .20f + pulso * .19f), Color.Transparent),
            center = centro, radius = size.minDimension * .55f), size.minDimension * .55f, centro)
        fantasmaHalloween(Offset(size.width * .16f, size.height * (.49f + sin(fase.value * dosPi) * .045f)), size.minDimension * .29f)
        dibujarCalabaza(centro, size.minDimension * .77f, pulso)
        carameloHalloween(Offset(size.width * .21f, size.height * .83f), size.width * .19f, Color(0xFFEA7020), -18f)
        carameloHalloween(Offset(size.width * .79f, size.height * .85f), size.width * .18f, Color(0xFF9D60D3), 23f)
        listOf(.08f to .17f, .43f to .09f, .92f to .52f, .3f to .62f).forEachIndexed { i, (x, y) ->
            estrellaHalloween(Offset(size.width * x, size.height * y), (2f + i % 2).dp.toPx(),
                .45f + .4f * (sin(fase.value * dosPi + i * 1.4f) + 1f) / 2f)
        }
    }
}

private fun DrawScope.dibujarArana(centro: Offset, radio: Float, color: Color = tinta) {
    drawCircle(color, radio, centro)
    drawCircle(color, radio * .55f, Offset(centro.x, centro.y - radio * 1.25f))
    for (signo in listOf(-1f, 1f)) for (i in 0..3) {
        val origen = Offset(centro.x + signo * radio * .65f, centro.y - radio * .55f + i * radio * .36f)
        val codo = Offset(centro.x + signo * radio * 1.65f, centro.y - radio * 1.25f + i * radio * .65f)
        val punta = Offset(centro.x + signo * radio * 2.1f, codo.y + radio * .5f)
        drawLine(color, origen, codo, radio * .13f)
        drawLine(color, codo, punta, radio * .13f)
    }
    drawCircle(Color.White, radio * .16f, Offset(centro.x - radio * .28f, centro.y - radio * 1.33f))
    drawCircle(Color.White, radio * .16f, Offset(centro.x + radio * .28f, centro.y - radio * 1.33f))
}

private fun DrawScope.dibujarMurcielago(centro: Offset, ancho: Float, ala: Float, color: Color, borde: Color? = null) {
    val x = centro.x
    val y = centro.y
    val p = Path().apply {
        moveTo(x, y + ancho * .10f)
        cubicTo(x - ancho * .12f, y - ancho * .06f, x - ancho * .28f, y - ancho * .18f * ala, x - ancho * .5f, y - ancho * .08f * ala)
        quadraticTo(x - ancho * .42f, y + ancho * .04f, x - ancho * .34f, y + ancho * .035f)
        quadraticTo(x - ancho * .24f, y + ancho * .13f, x - ancho * .16f, y + ancho * .08f)
        lineTo(x - ancho * .08f, y - ancho * .12f)
        lineTo(x, y - ancho * .04f)
        lineTo(x + ancho * .08f, y - ancho * .12f)
        lineTo(x + ancho * .16f, y + ancho * .08f)
        quadraticTo(x + ancho * .24f, y + ancho * .13f, x + ancho * .34f, y + ancho * .035f)
        quadraticTo(x + ancho * .42f, y + ancho * .04f, x + ancho * .5f, y - ancho * .08f * ala)
        cubicTo(x + ancho * .28f, y - ancho * .18f * ala, x + ancho * .12f, y - ancho * .06f, x, y + ancho * .10f)
        close()
    }
    drawPath(p, color)
    if (borde != null) drawPath(p, borde, style = Stroke(ancho * .025f))
}

private fun DrawScope.telaranaHalloween(esquina: Offset, radio: Float, color: Color) {
    repeat(9) { i ->
        val angulo = (PI * .5 + i * PI / 16).toFloat()
        drawLine(color, esquina, Offset(esquina.x + cos(angulo) * radio, esquina.y + sin(angulo) * radio), .55.dp.toPx())
    }
    repeat(5) { fila ->
        val d = radio * (fila + 1) / 6f
        drawPath(Path().apply {
            moveTo(esquina.x - d, esquina.y)
            quadraticTo(esquina.x - d * .78f, esquina.y + d * .78f, esquina.x, esquina.y + d)
        }, color, style = Stroke(.55.dp.toPx()))
    }
}

@Composable
fun BanderinesHalloween(modifier: Modifier = Modifier) {
    val fase = faseHalloween("banderines Halloween", 3000)
    val arana = faseHalloween("araña banderines", 3000)
    Canvas(modifier) {
        val paso = 24.dp.toPx()
        val cantidad = (size.width / paso).toInt() + 1
        val cable = if (DinexThemeState.dark) Color(0xFFC8A8D9) else Color(0xFF59405E)
        val hilo = Path().apply {
            moveTo(0f, 2.dp.toPx())
            repeat(cantidad) { i -> quadraticTo((i + .5f) * paso, 8.dp.toPx(), (i + 1f) * paso, 2.dp.toPx()) }
        }
        drawPath(hilo, cable, style = Stroke(1.dp.toPx()))
        val colores = listOf(naranja, Color(0xFF6A2DA8), Color(0xFF1E1E24))
        repeat(cantidad) { i ->
            val x = (i + .5f) * paso
            val giro = sin(fase.value * dosPi + i * .7f) * 4f
            rotate(giro, Offset(x, 6.dp.toPx())) {
                drawPath(Path().apply {
                    moveTo(x - 6.dp.toPx(), 6.dp.toPx())
                    lineTo(x + 6.dp.toPx(), 6.dp.toPx())
                    lineTo(x, 15.dp.toPx()); close()
                }, colores[i % colores.size])
            }
        }
        // Dos murciélagos cuelgan de la cuerda sin bajar hasta los controles.
        listOf(.27f, .73f).forEachIndexed { i, fraccion ->
            val bx = size.width * fraccion
            val giro = sin(fase.value * dosPi + i * 1.7f) * 11f
            val ancla = Offset(bx, 5.dp.toPx())
            val cuerpo = Offset(bx, 11.dp.toPx())
            drawLine(cable, ancla, cuerpo, .7.dp.toPx())
            rotate(180f + giro, cuerpo) {
                dibujarMurcielago(cuerpo, 11.dp.toPx(), .75f, tinta.copy(alpha = .85f),
                    if (DinexThemeState.dark) Color(0xFFC8A8D9).copy(alpha = .6f) else null)
            }
        }
        telaranaHalloween(Offset(size.width - 1.dp.toPx(), 1.dp.toPx()), 12.dp.toPx(), cable.copy(alpha = .55f))
        val x = size.width - 5.dp.toPx()
        val y = 9.dp.toPx() + (sin(arana.value * dosPi) + 1f) * 1.5.dp.toPx()
        drawLine(cable, Offset(x, 2.dp.toPx()), Offset(x, y), .7.dp.toPx())
        dibujarArana(Offset(x, y + 2.dp.toPx()), 1.7.dp.toPx(), cable)
    }
}

@Composable
fun MurcielagosHalloween(modifier: Modifier = Modifier, claroSobreOscuro: Boolean = false) {
    val reducido = LocalDinexReducedMotion.current
    val fase = faseHalloween("vuelo de murciélagos", 14000)
    Canvas(modifier) {
        val tiempo = fase.value
        // Niebla ligera sobre la parte baja; el Canvas no captura toques.
        repeat(3) { i ->
            val ancho = size.width * (.65f + i * .13f)
            val x = size.width * (i * .38f - .24f) + sin(tiempo * dosPi + i) * 26.dp.toPx()
            val y = size.height * (.77f + i * .07f)
            val centro = Offset(x + ancho / 2f, y)
            drawOval(Brush.radialGradient(listOf(Color(0xFFB993DB).copy(alpha = if (DinexThemeState.dark) .10f else .08f),
                Color.Transparent), center = centro, radius = ancho * .56f),
                Offset(x, y - 42.dp.toPx()), Size(ancho, 84.dp.toPx()))
        }
        repeat(if (reducido) 2 else if (size.width < 500.dp.toPx()) 4 else 6) { i ->
            val inicio = ((i * 47) % 97) / 97f
            val avance = tiempo * (.65f + i % 3 * .08f)
            val x = ((inicio + avance) % 1f) * (size.width + 70.dp.toPx()) - 35.dp.toPx()
            val y = size.height * (.13f + ((i * 31) % 70) / 100f) + sin(tiempo * dosPi + i) * 5.dp.toPx()
            val ala = .55f + .45f * sin(tiempo * dosPi * 8f + i)
            val ancho = (16f + i % 3 * 5f).dp.toPx()
            val oscuro = DinexThemeState.dark || claroSobreOscuro
            dibujarMurcielago(Offset(x, y), ancho, ala,
                (if (oscuro) Color(0xFF2B2732) else Color.Black).copy(alpha = if (oscuro) .48f else .31f),
                if (oscuro) Color(0xFFB998D6).copy(alpha = .38f) else null)
        }
        repeat(if (reducido) 3 else if (size.width < 500.dp.toPx()) 6 else 9) { i ->
            val x = ((i * 47 + 7) % 101) / 101f * size.width + sin(tiempo * dosPi + i) * 8.dp.toPx()
            val y = (((i * 29 + 13) % 97) / 97f + tiempo * (.3f + i % 3 * .05f)) % 1f * size.height
            rotate(i * 31f + tiempo * 230f, Offset(x, y)) {
                drawOval(Brush.linearGradient(listOf(Color(0xFFB95D22).copy(alpha = .25f), Color(0xFFFFA54A).copy(alpha = .42f))),
                    Offset(x - 4.dp.toPx(), y - 2.dp.toPx()), Size(8.dp.toPx(), 4.dp.toPx()))
            }
        }
        if (DinexThemeState.dark || claroSobreOscuro) repeat(10) { i ->
            val x = size.width * ((i * 37 + 7) % 97) / 97f
            val y = size.height * ((i * 19 + 9) % 67) / 100f
            estrellaHalloween(Offset(x, y), (1.6f + i % 3).dp.toPx(),
                .14f + .28f * (sin(tiempo * dosPi * 2f + i) + 1f) / 2f)
        }
    }
}

@Composable
fun MurcielagoEntradaHalloween(modifier: Modifier = Modifier) {
    if (LocalDinexReducedMotion.current) return
    val avance = remember { Animatable(0f) }
    LaunchedEffect(Unit) { avance.animateTo(1f, tween(2800, easing = LinearEasing)) }
    if (avance.value >= 1f) return
    Canvas(modifier) {
        val x = (avance.value * 1.2f - .1f) * size.width
        val y = size.height * .18f + sin(avance.value * dosPi * 2f) * 9.dp.toPx()
        dibujarMurcielago(Offset(x, y), 17.dp.toPx(), .7f + .3f * sin(avance.value * 50f),
            Color(0xFF3A2148).copy(alpha = .55f * (1f - avance.value * .3f)), null)
    }
}

val botonHalloween = Brush.linearGradient(listOf(Color(0xFFFF9800), Color(0xFFE65100)), Offset.Zero, Offset.Infinite)

fun Modifier.botonMasHalloween(): Modifier = drawWithContent {
    val radio = size.minDimension / 2f
    val centro = Offset(size.width / 2f, size.height / 2f)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .2f), Color.Transparent),
        center = Offset(size.width * .32f, size.height * .2f), radius = radio * .9f),
        radius = radio * .9f, center = Offset(size.width * .32f, size.height * .2f))
    for (signo in listOf(-1f, 1f)) {
        drawPath(Path().apply {
            moveTo(centro.x + signo * radio * .34f, size.height * .13f)
            cubicTo(centro.x + signo * radio * .62f, size.height * .34f,
                centro.x + signo * radio * .62f, size.height * .67f,
                centro.x + signo * radio * .30f, size.height * .86f)
        }, Color(0xFF762A00).copy(alpha = .15f), style = Stroke(1.dp.toPx()))
    }
    drawPath(Path().apply {
        moveTo(centro.x - 2.dp.toPx(), 8.dp.toPx())
        lineTo(centro.x - 1.dp.toPx(), 3.dp.toPx())
        lineTo(centro.x + 2.dp.toPx(), 3.dp.toPx())
        lineTo(centro.x + 1.dp.toPx(), 8.dp.toPx()); close()
    }, verde)
    drawOval(Color(0xFF73AD43), Offset(centro.x + 1.dp.toPx(), 4.dp.toPx()), Size(5.dp.toPx(), 2.5.dp.toPx()))
    for (signo in listOf(-1f, 1f)) {
        drawPath(Path().apply {
            moveTo(centro.x + signo * radio * .33f, centro.y - radio * .08f)
            lineTo(centro.x + signo * radio * .20f, centro.y + radio * .06f)
            lineTo(centro.x + signo * radio * .40f, centro.y + radio * .10f)
            close()
        }, tinta.copy(alpha = .25f))
    }
    drawContent()
    drawCircle(oro, radio - .75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
}

@Composable
fun Modifier.haloBotonHalloween(): Modifier {
    val fase = faseHalloween("halo botón Halloween", 2300)
    return drawWithContent {
        val pulso = (sin(fase.value * dosPi) + 1f) / 2f
        drawCircle(naranja.copy(alpha = .17f + pulso * .14f), 27.dp.toPx() + pulso * 3.dp.toPx(),
            Offset(size.width / 2f, size.height / 2f))
        drawContent()
    }
}

@Composable
fun CalabazaMascotaHalloween(modifier: Modifier = Modifier) {
    val fase = faseHalloween("calabaza mascota", 2000)
    Canvas(modifier) {
        rotate(sin(fase.value * dosPi) * 7f, Offset(size.width / 2f, size.height / 2f)) {
            dibujarCalabaza(Offset(size.width / 2f, size.height / 2f), size.minDimension)
        }
    }
}

@Composable
fun Modifier.adornoFantasmaHalloween(): Modifier {
    val fase = faseHalloween("fantasma flotante", 2600)
    return drawWithContent {
        drawContent()
        val lado = 20.dp.toPx()
        val x = size.width - 23.dp.toPx()
        val y = 3.dp.toPx() + sin(fase.value * dosPi) * 2.dp.toPx()
        rotate(-12f, Offset(x + lado * .5f, y + lado * .5f)) {
            val p = Path().apply {
                moveTo(x + lado * .16f, y + lado * .74f)
                lineTo(x + lado * .16f, y + lado * .36f)
                cubicTo(x + lado * .16f, y - lado * .03f, x + lado * .84f, y - lado * .03f, x + lado * .84f, y + lado * .36f)
                lineTo(x + lado * .84f, y + lado * .74f)
                lineTo(x + lado * .68f, y + lado * .64f)
                lineTo(x + lado * .5f, y + lado * .76f)
                lineTo(x + lado * .32f, y + lado * .64f); close()
            }
            drawPath(p, Color.White)
            drawPath(p, Color(0xFFB6C7CD), style = Stroke(lado * .025f))
            drawCircle(tinta, lado * .045f, Offset(x + lado * .39f, y + lado * .34f))
            drawCircle(tinta, lado * .045f, Offset(x + lado * .61f, y + lado * .34f))
            drawOval(tinta, Offset(x + lado * .46f, y + lado * .47f), Size(lado * .08f, lado * .12f))
        }
    }
}

@Composable
fun Modifier.decoracionTarjetaHalloween(): Modifier {
    val reducido = LocalDinexReducedMotion.current
    val brillo = faseHalloween("brillo tarjeta Halloween", 6000)
    val arana = faseHalloween("araña tarjeta Halloween", 3000)
    val niebla = faseHalloween("niebla tarjeta Halloween", 10000)
    return drawWithContent {
        drawContent()
        val esquina = Offset(size.width - 5.dp.toPx(), 4.dp.toPx())
        val r = 56.dp.toPx()
        val hilo = Color.White.copy(alpha = .35f)
        telaranaHalloween(esquina, r, hilo)
        repeat(3) { i ->
            val ancho = size.width * (.42f + i * .14f)
            val x = size.width * (i * .31f - .13f) + sin(niebla.value * dosPi + i) * 14.dp.toPx()
            val y = size.height - (12f + i * 6f).dp.toPx()
            val centro = Offset(x + ancho * .5f, y)
            drawOval(Brush.radialGradient(listOf(Color(0xFFC799E3).copy(alpha = .08f), Color.Transparent),
                center = centro, radius = ancho * .52f), Offset(x, y - 27.dp.toPx()), Size(ancho, 54.dp.toPx()))
        }
        val sx = esquina.x - 31.dp.toPx()
        val sy = 30.dp.toPx() + (sin(arana.value * dosPi) + 1f) * 4.dp.toPx()
        drawLine(hilo, Offset(sx, 0f), Offset(sx, sy), .6.dp.toPx())
        dibujarArana(Offset(sx, sy), 2.dp.toPx(), Color(0xFF1E1429).copy(alpha = .7f))
        dibujarMurcielago(Offset(size.width * .87f, size.height * .53f), 9.dp.toPx(), .75f, tinta.copy(alpha = .23f))
        if (!reducido && brillo.value < .2f) {
            val x = brillo.value / .2f * (size.width + 150.dp.toPx()) - 75.dp.toPx()
            drawPath(Path().apply {
                moveTo(x - 35.dp.toPx(), 0f); lineTo(x + 16.dp.toPx(), 0f)
                lineTo(x + 70.dp.toPx(), size.height); lineTo(x + 19.dp.toPx(), size.height); close()
            }, Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .2f), Color.Transparent),
                x - 35.dp.toPx(), x + 70.dp.toPx()))
        }
        listOf(.59f to .09f, .88f to .18f, .94f to .43f).forEachIndexed { i, (x, y) ->
            val alfa = if (reducido) .46f else .23f + .42f * (sin(arana.value * dosPi + i * 1.7f) + 1f) / 2f
            estrellaHalloween(Offset(size.width * x, size.height * y), (2.5f + i % 2).dp.toPx(), alfa)
        }
    }
}

@Composable
fun FondoFestejoHalloween(modifier: Modifier = Modifier) {
    val fase = faseHalloween("festejo Halloween", 5000)
    Canvas(modifier) {
        val tiempo = fase.value
        repeat(2) { i ->
            val ancho = size.width * .8f
            val x = size.width * (i * .55f - .2f) + sin(tiempo * dosPi + i) * 10.dp.toPx()
            val y = size.height * (.78f + i * .1f)
            drawOval(Brush.radialGradient(listOf(Color(0xFFB993DB).copy(alpha = .12f), Color.Transparent),
                center = Offset(x + ancho / 2f, y), radius = ancho * .55f),
                Offset(x, y - 22.dp.toPx()), Size(ancho, 44.dp.toPx()))
        }
        repeat(9) { i ->
            val x = ((i * 41 + 7) % 97) / 97f * size.width
            val y = (((i * 31 + 11) % 89) / 89f + tiempo * .3f) % 1f * size.height
            rotate(tiempo * 230f + i * 27f, Offset(x, y)) {
                drawOval(Color(0xFFD9792B).copy(alpha = .35f), Offset(x - 4.dp.toPx(), y - 2.dp.toPx()),
                    Size(8.dp.toPx(), 4.dp.toPx()))
            }
        }
        repeat(6) { i ->
            val x = ((i * 43) % 97) / 97f * size.width
            val y = (((i * 29) % 89) / 89f + fase.value * .2f) % 1f * size.height
            dibujarMurcielago(Offset(x, y), size.minDimension * .12f,
                .7f + .3f * sin(fase.value * dosPi * 4f + i), Color(0xFF271330).copy(alpha = .4f))
        }
        repeat(5) { i ->
            val x = ((i * 37) % 91) / 91f * size.width
            val y = ((i * 61) % 89) / 89f * size.height
            val r = size.minDimension * .018f
            drawPath(Path().apply {
                moveTo(x, y - r); lineTo(x + r * .2f, y - r * .2f)
                lineTo(x + r, y); lineTo(x + r * .2f, y + r * .2f)
                lineTo(x, y + r); lineTo(x - r * .2f, y + r * .2f)
                lineTo(x - r, y); lineTo(x - r * .2f, y - r * .2f); close()
            }, oro.copy(alpha = .55f + .25f * sin(fase.value * dosPi + i)))
        }
    }
}
