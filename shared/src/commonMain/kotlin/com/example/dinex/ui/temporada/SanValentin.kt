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

private val rosa = Color(0xFFFF6FA5)
private val rojo = Color(0xFFE53935)
private val oro = Color(0xFFF2D48A)

private fun corazon(centro: Offset, lado: Float): Path = Path().apply {
    val x = centro.x
    val y = centro.y
    moveTo(x, y + lado * .43f)
    cubicTo(x - lado * .15f, y + lado * .25f, x - lado * .53f, y + lado * .03f, x - lado * .43f, y - lado * .24f)
    cubicTo(x - lado * .35f, y - lado * .49f, x - lado * .11f, y - lado * .43f, x, y - lado * .2f)
    cubicTo(x + lado * .11f, y - lado * .43f, x + lado * .35f, y - lado * .49f, x + lado * .43f, y - lado * .24f)
    cubicTo(x + lado * .53f, y + lado * .03f, x + lado * .15f, y + lado * .25f, x, y + lado * .43f)
    close()
}

private fun DrawScope.dibujarCorazon(centro: Offset, lado: Float, color: Color) {
    drawPath(corazon(centro, lado), color)
}

private fun DrawScope.destelloValentin(centro: Offset, radio: Float, alfa: Float) {
    val p = Path().apply {
        moveTo(centro.x, centro.y - radio)
        quadraticTo(centro.x + radio * .18f, centro.y - radio * .18f, centro.x + radio, centro.y)
        quadraticTo(centro.x + radio * .18f, centro.y + radio * .18f, centro.x, centro.y + radio)
        quadraticTo(centro.x - radio * .18f, centro.y + radio * .18f, centro.x - radio, centro.y)
        quadraticTo(centro.x - radio * .18f, centro.y - radio * .18f, centro.x, centro.y - radio)
        close()
    }
    drawPath(p, oro.copy(alpha = alfa))
    drawCircle(Color.White.copy(alpha = alfa * .8f), radio * .15f, centro)
}

private fun DrawScope.flechaCupido(inicio: Offset, fin: Offset, escala: Float) {
    drawLine(Color(0xFF9B622B).copy(alpha = .55f), inicio + Offset(0f, escala * .8f), fin + Offset(0f, escala * .8f), escala * 1.4f)
    drawLine(oro, inicio, fin, escala * 1.45f)
    drawLine(Color.White.copy(alpha = .7f), inicio + Offset(0f, -escala * .35f), fin + Offset(0f, -escala * .35f), escala * .35f)
    val dx = fin.x - inicio.x
    val dy = fin.y - inicio.y
    val largo = kotlin.math.sqrt(dx * dx + dy * dy)
    val ux = dx / largo
    val uy = dy / largo
    val punta = Path().apply {
        moveTo(fin.x + ux * escala * 7f, fin.y + uy * escala * 7f)
        lineTo(fin.x - ux * escala * 4f - uy * escala * 3f, fin.y - uy * escala * 4f + ux * escala * 3f)
        lineTo(fin.x - ux * escala * 3f, fin.y - uy * escala * 3f)
        lineTo(fin.x - ux * escala * 4f + uy * escala * 3f, fin.y - uy * escala * 4f - ux * escala * 3f)
        close()
    }
    drawPath(punta, oro)
    repeat(3) { i ->
        val base = inicio + Offset(ux * escala * i * 2f, uy * escala * i * 2f)
        drawLine(Color.White.copy(alpha = .9f), base, base + Offset(-ux * escala * 5f - uy * escala * (3 - i), -uy * escala * 5f + ux * escala * (3 - i)), escala * .7f)
    }
}

private fun latido(fase: Float): Float = when {
    fase < .12f -> 1f + fase / .12f * .13f
    fase < .24f -> 1.13f - (fase - .12f) / .12f * .13f
    fase < .36f -> 1f + (fase - .24f) / .12f * .09f
    fase < .52f -> 1.09f - (fase - .36f) / .16f * .09f
    else -> 1f
}

@Composable
private fun faseAnimada(etiqueta: String, duracion: Int, inicial: Float = 0f): State<Float> =
    if (LocalDinexReducedMotion.current) remember { mutableFloatStateOf(inicial) }
    else rememberInfiniteTransition(label = etiqueta)
        .animateFloat(0f, 1f, infiniteRepeatable(tween(duracion, easing = LinearEasing)), label = "fase")

fun textoCuentaSanValentin(anio: Int, mes: Int, dia: Int): Pair<String, Int?> = when {
    mes == 2 && dia == 14 -> "¡Feliz San Valentín!" to null
    mes == 2 && dia in 15..21 -> "¡Que el amor siga ahorrando!" to null
    else -> {
        val dias = diasHastaProximoEvento(Temporada.SAN_VALENTIN, anio, mes, dia)
        if (dias == 1) "Falta 1 día para San Valentín" to null else "Faltan {0} días para San Valentín" to dias
    }
}

@Composable
fun SaludoSanValentin() {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DinexPageHeading(
                "TEMPORADA DE SAN VALENTÍN", "Amor con propósito.", "Meta en pareja: ahorren juntos.",
                accent = if (DinexThemeState.dark) Color(0xFFFF7AA8) else Color(0xFFD81B60),
                modifier = Modifier.weight(1f),
            )
            CorazonSaludo(Modifier.size(width = 78.dp, height = 82.dp))
        }
        val hoy = civilDateFromEpochDays()
        val (clave, dias) = textoCuentaSanValentin(hoy.year, hoy.month, hoy.day)
        Row(
            Modifier.background(if (DinexThemeState.dark) Color(0xFF3D2230) else Color(0xFFFCE4EC), RoundedCornerShape(50))
                .then(Modifier.drawWithContent {
                    drawContent()
                    drawRoundRect(rosa.copy(alpha = if (DinexThemeState.dark) .72f else .55f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f),
                        style = Stroke(.8.dp.toPx()))
                })
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            SobreValentin(Modifier.size(17.dp))
            Text(if (dias == null) t(clave) else t(clave, dias),
                color = if (DinexThemeState.dark) Color(0xFFFF8AB5) else Color(0xFFC2185B), fontSize = 11.sp)
        }
    }
}

@Composable
private fun CorazonSaludo(modifier: Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = faseAnimada("corazón de San Valentín", 1200)
    Canvas(modifier) {
        val tiempo = fase.value
        val centro = Offset(size.width * .51f, size.height * .51f)
        val lado = size.minDimension * .76f * if (reducido) 1f else latido(tiempo)
        drawCircle(Brush.radialGradient(listOf(rosa.copy(alpha = .28f), rosa.copy(alpha = 0f)), center = centro,
            radius = size.minDimension * .56f), size.minDimension * .56f, centro)
        drawPath(corazon(centro, lado), Brush.linearGradient(listOf(Color(0xFFFF5E86), Color(0xFFC2185B)),
            start = Offset(0f, 0f), end = Offset(size.width, size.height)))
        drawOval(Color.White.copy(alpha = .58f), Offset(centro.x - lado * .31f, centro.y - lado * .28f), Size(lado * .18f, lado * .09f))
        flechaCupido(Offset(size.width * .13f, size.height * .77f), Offset(size.width * .82f, size.height * .24f), 1.dp.toPx())
        repeat(4) { i ->
            val angulo = tiempo * 2f * PI.toFloat() + i * PI.toFloat() / 2f
            val progreso = if (reducido) .16f + i * .19f else (tiempo + i * .25f) % 1f
            dibujarCorazon(
                Offset(centro.x + cos(angulo) * size.width * (.38f + i % 2 * .04f),
                    size.height * (.72f - progreso * .49f) + sin(angulo) * 3.dp.toPx()),
                (6f + i % 2 * 2f).dp.toPx(), rosa.copy(alpha = .35f + (1f - progreso) * .48f),
            )
        }
        listOf(.13f to .31f, .88f to .53f, .28f to .88f, .69f to .08f).forEachIndexed { i, (x, y) ->
            val alfa = if (reducido) .62f else .42f + .48f * (sin(tiempo * 2f * PI.toFloat() + i * 1.5f) + 1f) / 2f
            destelloValentin(Offset(size.width * x, size.height * y), (3.5f + i % 2 * 1.5f).dp.toPx(), alfa)
        }
    }
}

@Composable
fun SobreValentin(modifier: Modifier = Modifier) {
    val fase = faseAnimada("sello de sobre", 1500)
    Canvas(modifier) { dibujarSobre(Offset.Zero, size.minDimension, latido(fase.value)) }
}

private fun DrawScope.dibujarSobre(esquina: Offset, lado: Float, pulso: Float = 1f) {
    val x = esquina.x
    val y = esquina.y
    val p = Path().apply {
        moveTo(x, y + lado * .24f); lineTo(x + lado, y + lado * .24f)
        lineTo(x + lado, y + lado * .81f); lineTo(x, y + lado * .81f); close()
    }
    drawPath(p, Color.White)
    drawPath(p, Color(0xFFC6A9B4), style = Stroke(lado * .035f))
    drawPath(Path().apply {
        moveTo(x, y + lado * .26f); lineTo(x + lado * .5f, y + lado * .57f)
        lineTo(x + lado, y + lado * .26f)
    }, Color(0xFFC6A9B4), style = Stroke(lado * .035f))
    dibujarCorazon(Offset(x + lado * .5f, y + lado * .54f), lado * .25f * pulso, rojo)
    drawCircle(Color.White.copy(alpha = .8f), lado * .018f, Offset(x + lado * .46f, y + lado * .49f))
}

@Composable
fun GuirnaldaValentin(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = faseAnimada("guirnalda de corazones", 1600)
    Canvas(modifier) {
        val paso = 29.dp.toPx()
        val cantidad = (size.width / paso).toInt() + 1
        val hilo = Path().apply {
            moveTo(0f, 2.dp.toPx())
            repeat(cantidad) { i -> quadraticTo((i + .5f) * paso, 8.dp.toPx(), (i + 1f) * paso, 2.dp.toPx()) }
        }
        drawPath(hilo, if (DinexThemeState.dark) Color(0xFFFFD5E0) else Color(0xFF9D6078), style = Stroke(1.dp.toPx()))
        val colores = listOf(rojo, rosa, Color(0xFFFFB3CF))
        repeat(cantidad) { i ->
            val x = (i + .5f) * paso
            val largo = (3f + i % 3 * 2f).dp.toPx()
            val giro = if (reducido) 0f else sin(fase.value * 2f * PI.toFloat() + i * .8f) * 9f
            drawLine(Color(0xFFB77A8C), Offset(x, 6.dp.toPx()), Offset(x, 6.dp.toPx() + largo), .8.dp.toPx())
            rotate(giro, Offset(x, 6.dp.toPx())) {
                dibujarCorazon(Offset(x, 7.dp.toPx() + largo), (7f + i % 3 * 1.4f).dp.toPx(), colores[i % colores.size])
            }
            if (i % 3 == 1) {
                val y = 4.dp.toPx(); val r = 4.dp.toPx()
                drawPath(Path().apply { moveTo(x, y); quadraticTo(x - r * 1.6f, y - r, x - r * 1.3f, y + r); lineTo(x, y + r * .4f); close() }, Color(0xFFFFA4C1))
                drawPath(Path().apply { moveTo(x, y); quadraticTo(x + r * 1.6f, y - r, x + r * 1.3f, y + r); lineTo(x, y + r * .4f); close() }, Color(0xFFFFA4C1))
                drawCircle(oro, 1.dp.toPx(), Offset(x, y + r * .2f))
            }
        }
    }
}

@Composable
fun CorazonesValentin(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = faseAnimada("corazones que suben", 11000)
    Canvas(modifier) {
        repeat(if (reducido) 5 else if (size.width < 500.dp.toPx()) 9 else 15) { i ->
            val inicio = ((i * 37) % 101) / 101f
            val avance = if (reducido) 0f else fase.value * (.7f + i % 5 * .07f)
            val y = (1f - (inicio + avance) % 1f) * size.height
            val x = ((i * 53) % 101) / 101f * size.width +
                (if (reducido) 0f else sin(fase.value * 2f * PI.toFloat() + i) * 8.dp.toPx())
            dibujarCorazon(Offset(x, y), (6f + i % 4 * 2f).dp.toPx(),
                (if (i % 2 == 0) rosa else rojo).copy(alpha = .15f + i % 5 * .05f))
        }
        repeat(if (reducido) 3 else if (size.width < 500.dp.toPx()) 6 else 10) { i ->
            val inicio = ((i * 41 + 13) % 97) / 97f
            val avance = if (reducido) 0f else fase.value * (.36f + i % 4 * .04f)
            val x = ((i * 67 + 9) % 101) / 101f * size.width + sin(fase.value * 2f * PI.toFloat() + i) * 9.dp.toPx()
            val y = ((inicio + avance) % 1f) * size.height
            rotate(if (reducido) i * 21f else fase.value * 210f + i * 21f, Offset(x, y)) {
                drawOval(Brush.linearGradient(listOf(Color(0xFFE53959).copy(alpha = .14f), rosa.copy(alpha = .32f), Color.Transparent)),
                    Offset(x - 4.dp.toPx(), y - 2.dp.toPx()), Size(8.dp.toPx(), 4.dp.toPx()))
            }
        }
        repeat(5) { i ->
            val alfa = if (reducido) .25f else .12f + .2f * (sin(fase.value * 2f * PI.toFloat() + i) + 1f) / 2f
            destelloValentin(Offset(size.width * ((i * 23 + 8) % 91) / 91f,
                size.height * ((i * 39 + 17) % 83) / 83f), 3.dp.toPx(), alfa)
        }
    }
}

val botonSanValentin = Brush.linearGradient(listOf(Color(0xFFEC407A), Color(0xFFAD1457)), Offset.Zero, Offset.Infinite)

fun Modifier.botonMasSanValentin(): Modifier = drawWithContent {
    val radio = size.minDimension / 2f
    val brillo = Offset(size.width * .35f, size.height * .17f)
    drawContent()
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .12f), Color.Transparent), center = brillo, radius = radio),
        radius = radio, center = brillo)
    dibujarCorazon(Offset(size.width * .25f, size.height * .25f), 8.dp.toPx(), Color.White)
    destelloValentin(Offset(size.width * .29f, size.height * .20f), 2.3.dp.toPx(), .9f)
    drawCircle(oro, radius = radio - .75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
}

@Composable
fun Modifier.haloBotonSanValentin(): Modifier {
    val fase = faseAnimada("halo botón amor", 2200)
    return drawWithContent {
        val pulso = (sin(fase.value * 2f * PI.toFloat()) + 1f) / 2f
        drawCircle(rosa.copy(alpha = .17f + pulso * .14f), radius = 27.dp.toPx() + pulso * 3.dp.toPx(),
            center = Offset(size.width / 2f, size.height / 2f))
        drawContent()
    }
}

@Composable
fun CorazonMascotaValentin(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = faseAnimada("corazón mascota", 1200)
    Canvas(modifier) {
        dibujarCorazon(Offset(size.width * .5f, size.height * .5f), size.minDimension * (if (reducido) 1f else latido(fase.value)), rojo)
    }
}

fun Modifier.adornoCartaValentin(): Modifier = drawWithContent {
    drawContent()
    val lado = 20.dp.toPx()
    val esquina = Offset(size.width - 23.dp.toPx(), 3.dp.toPx())
    rotate(-12f, Offset(esquina.x + lado * .5f, esquina.y + lado * .5f)) { dibujarSobre(esquina, lado) }
}

@Composable
fun FondoFestejoValentin(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = faseAnimada("festejo con amor", 4200)
    Canvas(modifier) {
        repeat(15) { i ->
            val x = ((i * 43) % 97) / 97f * size.width
            val inicio = ((i * 29) % 89) / 89f
            val avance = if (reducido) 0f else fase.value * (.6f + i % 3 * .1f)
            val y = (1f - (inicio + avance) % 1f) * size.height
            dibujarCorazon(Offset(x, y), size.minDimension * .05f, rosa.copy(alpha = .5f))
        }
        repeat(9) { i ->
            val x = ((i * 47 + 9) % 97) / 97f * size.width + sin(fase.value * 2f * PI.toFloat() + i) * 5.dp.toPx()
            val y = (((i * 31 + 7) % 89) / 89f + fase.value * .35f) % 1f * size.height
            rotate(if (reducido) i * 23f else fase.value * 190f + i * 23f, Offset(x, y)) {
                drawOval(Brush.linearGradient(listOf(rojo.copy(alpha = .22f), rosa.copy(alpha = .4f), Color.Transparent)),
                    Offset(x - 4.dp.toPx(), y - 2.dp.toPx()), Size(8.dp.toPx(), 4.dp.toPx()))
            }
        }
        repeat(3) { i ->
            val x = size.width * listOf(.13f, .78f, .88f)[i]
            val y = size.height * listOf(.24f, .18f, .69f)[i]
            val brillo = if (reducido) .8f else .45f + .45f * (sin((fase.value + i * .34f) * 2f * PI.toFloat()) + 1f) / 2f
            val r = size.minDimension * .035f
            drawPath(Path().apply {
                moveTo(x, y - r); lineTo(x + r * .2f, y - r * .2f); lineTo(x + r, y)
                lineTo(x + r * .2f, y + r * .2f); lineTo(x, y + r); lineTo(x - r * .2f, y + r * .2f)
                lineTo(x - r, y); lineTo(x - r * .2f, y - r * .2f); close()
            }, oro.copy(alpha = brillo))
        }
    }
}

@Composable
fun Modifier.decoracionTarjetaSanValentin(): Modifier {
    val reducido = LocalDinexReducedMotion.current
    val brillo = faseAnimada("brillo tarjeta de amor", 6000)
    val titilar = faseAnimada("corazones tarjeta", 1500, .5f)
    return drawWithContent {
        drawContent()
        // El monograma es tan tenue que deja leer el texto; el lazo va en el borde.
        val paso = 35.dp.toPx()
        val filas = (size.height / paso).toInt() + 1
        val columnas = (size.width / paso).toInt() + 1
        repeat(filas) { fila -> repeat(columnas) { columna ->
            val x = columna * paso + fila % 2 * paso * .5f + 6.dp.toPx()
            val y = fila * paso + 11.dp.toPx()
            rotate(-28f, Offset(x, y)) {
                dibujarCorazon(Offset(x, y), 7.dp.toPx(), Color.White.copy(alpha = .06f))
            }
        } }
        if (!reducido && brillo.value < .2f) {
            val x = brillo.value / .2f * (size.width + 150.dp.toPx()) - 75.dp.toPx()
            val franja = Path().apply {
                moveTo(x - 35.dp.toPx(), 0f); lineTo(x + 16.dp.toPx(), 0f)
                lineTo(x + 70.dp.toPx(), size.height); lineTo(x + 19.dp.toPx(), size.height); close()
            }
            drawPath(franja, Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .22f), Color.Transparent),
                x - 35.dp.toPx(), x + 70.dp.toPx()))
        }
        listOf(.86f to .19f, .92f to .37f, .88f to .56f, .78f to .77f, .15f to .82f).forEachIndexed { i, (x, y) ->
            val alfa = if (reducido) .36f else .23f + .18f * (sin(titilar.value * 2f * PI.toFloat() + i) + 1f) / 2f
            destelloValentin(Offset(size.width * x, size.height * y), (3f + i % 2 * 2f).dp.toPx(), alfa)
        }
        // El corazón queda sobre la franja andina, debajo de los montos.
        val centro = Offset(36.dp.toPx(), size.height - 9.dp.toPx())
        dibujarCorazon(centro, 19.dp.toPx(), Color(0xFFFFA5C4))
        drawLine(oro, Offset(centro.x - 14.dp.toPx(), centro.y + 8.dp.toPx()),
            Offset(centro.x + 14.dp.toPx(), centro.y - 8.dp.toPx()), 1.5.dp.toPx())
        drawPath(Path().apply {
            moveTo(centro.x + 14.dp.toPx(), centro.y - 8.dp.toPx())
            lineTo(centro.x + 8.dp.toPx(), centro.y - 7.dp.toPx())
            lineTo(centro.x + 12.dp.toPx(), centro.y - 2.dp.toPx()); close()
        }, oro)
    }
}
