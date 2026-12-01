package com.example.dinex.ui.temporada

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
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
import com.example.dinex.LocalDinexReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val rojoRegalo = Color(0xFFC62828)
private val oroRegalo = Color(0xFFFFD76C)

fun Modifier.botonMasNavidad(): Modifier = drawWithContent {
    val w = size.width
    val h = size.height
    val radio = size.minDimension / 2f
    val brillo = Offset(w * .35f, h * .17f)
    drawCircle(
        Brush.radialGradient(listOf(Color.White.copy(alpha = .18f), Color.Transparent), center = brillo, radius = radio * 1.25f),
        radius = radio * 1.25f, center = brillo,
    )

    // La sombra sigue la onda y queda debajo del gorrito blanco.
    fun nieve(desplazamiento: Float): Path = Path().apply {
        moveTo(0f, desplazamiento)
        lineTo(w, desplazamiento)
        lineTo(w, h * .21f + desplazamiento)
        cubicTo(w * .87f, h * .15f + desplazamiento, w * .79f, h * .29f + desplazamiento, w * .66f, h * .23f + desplazamiento)
        cubicTo(w * .56f, h * .18f + desplazamiento, w * .47f, h * .31f + desplazamiento, w * .34f, h * .24f + desplazamiento)
        cubicTo(w * .21f, h * .17f + desplazamiento, w * .10f, h * .29f + desplazamiento, 0f, h * .21f + desplazamiento)
        close()
    }
    drawPath(nieve(2.dp.toPx()), Color(0xFFB5D3E3).copy(alpha = .28f))
    drawPath(nieve(0f), Color.White)
    dibujarAceboNavidad(Offset(w * .37f, h * .18f))

    // El signo + queda encima de la nieve; el aro permanece en el borde interior.
    drawContent()
    drawCircle(Color(0xFFF2D48A), radius = radio - .75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
}

private fun DrawScope.dibujarAceboNavidad(centro: Offset) {
    val u = 1.dp.toPx()
    val x = centro.x
    val y = centro.y
    val verde = Color(0xFF2E7D32)
    val hojaIzquierda = Path().apply {
        moveTo(x, y)
        cubicTo(x - 2f * u, y - 5f * u, x - 5f * u, y - 5f * u, x - 7f * u, y - 3f * u)
        cubicTo(x - 6f * u, y + u, x - 2f * u, y + u, x, y)
        close()
    }
    val hojaDerecha = Path().apply {
        moveTo(x, y)
        cubicTo(x + u, y - 5f * u, x + 4f * u, y - 7f * u, x + 6f * u, y - 6f * u)
        cubicTo(x + 7f * u, y - 2f * u, x + 3f * u, y, x, y)
        close()
    }
    drawPath(hojaIzquierda, verde)
    drawPath(hojaDerecha, verde)
    val rojo = Color(0xFFE53935)
    listOf(Offset(x - 1.2f * u, y + 1.3f * u), Offset(x + 1.6f * u, y + 1.2f * u), Offset(x + .2f * u, y + 3.2f * u)).forEach { baya ->
        drawCircle(rojo, 1.45f * u, baya)
        drawCircle(Color.White.copy(alpha = .8f), .35f * u, Offset(baya.x - .45f * u, baya.y - .5f * u))
    }
}

@Composable
fun RegaloNavidad(modifier: Modifier = Modifier) {
    Canvas(modifier) { dibujarRegalo(Offset.Zero, size.minDimension, rojoRegalo, oroRegalo) }
}

// La caja y el moño comparten escala para usarse en distintos adornos.
internal fun DrawScope.dibujarRegalo(esquina: Offset, lado: Float, caja: Color, cinta: Color) {
    val x = esquina.x
    val y = esquina.y
    drawRect(caja, Offset(x + lado * .07f, y + lado * .37f), Size(lado * .86f, lado * .57f))
    drawRect(caja.copy(alpha = .9f), Offset(x, y + lado * .3f), Size(lado, lado * .15f))
    drawRect(cinta, Offset(x + lado * .43f, y + lado * .3f), Size(lado * .14f, lado * .64f))
    drawRect(cinta, Offset(x + lado * .07f, y + lado * .59f), Size(lado * .86f, lado * .11f))
    val izquierdo = Path().apply {
        moveTo(x + lado * .5f, y + lado * .31f)
        cubicTo(x + lado * .12f, y - lado * .05f, x + lado * .1f, y + lado * .38f, x + lado * .5f, y + lado * .31f)
    }
    val derecho = Path().apply {
        moveTo(x + lado * .5f, y + lado * .31f)
        cubicTo(x + lado * .9f, y - lado * .05f, x + lado * .91f, y + lado * .38f, x + lado * .5f, y + lado * .31f)
    }
    drawPath(izquierdo, cinta, style = Stroke(lado * .11f))
    drawPath(derecho, cinta, style = Stroke(lado * .11f))
    drawCircle(cinta, lado * .08f, Offset(x + lado * .5f, y + lado * .31f))
}

@Composable
fun RegaloMascotaNavidad(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val giro: State<Float> = if (reducido) remember { mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "regalo mascota")
        .animateFloat(-6f, 6f, infiniteRepeatable(tween(1000, easing = LinearEasing), RepeatMode.Reverse), label = "balanceo")
    Canvas(modifier) {
        rotate(giro.value, Offset(size.width * .5f, size.height * .5f)) {
            dibujarRegalo(Offset.Zero, size.minDimension, rojoRegalo, oroRegalo)
        }
    }
}

fun Modifier.adornoMunecoNieveNavidad(): Modifier = drawWithContent {
    drawContent()
    dibujarMunecoNieve(Offset(size.width - 23.dp.toPx(), 3.dp.toPx()), 20.dp.toPx())
}

private fun DrawScope.dibujarMunecoNieve(esquina: Offset, lado: Float) {
        rotate(-12f, Offset(esquina.x + lado * .5f, esquina.y + lado * .5f)) {
            val w = lado
            val h = lado
            val x = esquina.x
            val y = esquina.y
            val borde = Color(0xFFB6C7CD)
            drawCircle(Color.White, w * .28f, Offset(x + w * .5f, y + h * .69f))
            drawCircle(borde, w * .28f, Offset(x + w * .5f, y + h * .69f), style = Stroke(w * .035f))
            drawCircle(Color.White, w * .22f, Offset(x + w * .5f, y + h * .34f))
            drawCircle(borde, w * .22f, Offset(x + w * .5f, y + h * .34f), style = Stroke(w * .035f))
            drawCircle(Color(0xFF263238), w * .025f, Offset(x + w * .43f, y + h * .31f))
            drawCircle(Color(0xFF263238), w * .025f, Offset(x + w * .57f, y + h * .31f))
            drawPath(Path().apply {
                moveTo(x + w * .5f, y + h * .36f); lineTo(x + w * .75f, y + h * .4f); lineTo(x + w * .5f, y + h * .44f); close()
            }, Color(0xFFFF8A25))
            drawLine(rojoRegalo, Offset(x + w * .29f, y + h * .52f), Offset(x + w * .71f, y + h * .52f), w * .105f)
            drawLine(rojoRegalo, Offset(x + w * .65f, y + h * .53f), Offset(x + w * .71f, y + h * .71f), w * .08f)
        }
}

internal fun DrawScope.dibujarCopoNavidad(centro: Offset, radio: Float, color: Color) {
    repeat(6) { brazo ->
        val angulo = brazo * PI.toFloat() / 3f
        val dx = cos(angulo)
        val dy = sin(angulo)
        val punta = Offset(centro.x + dx * radio, centro.y + dy * radio)
        drawLine(color, centro, punta, radio * .18f)
        val rama = radio * .72f
        val base = Offset(centro.x + dx * rama, centro.y + dy * rama)
        for (lado in listOf(-1f, 1f)) {
            val a = angulo + lado * PI.toFloat() / 3f
            drawLine(color, base, Offset(base.x - cos(a) * radio * .28f, base.y - sin(a) * radio * .28f), radio * .14f)
        }
    }
}

@Composable
fun FondoFestejoNavidad(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase: State<Float> = if (reducido) remember { mutableFloatStateOf(.5f) } else rememberInfiniteTransition(label = "festejo navideño")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "nieve y estrellas")
    Canvas(modifier) {
        repeat(15) { i ->
            val x = ((i * 43) % 97) / 97f * size.width
            val y = (((i * 29) % 89) / 89f + if (reducido) 0f else fase.value * (.6f + i % 3 * .1f)) % 1f * size.height
            dibujarCopoNavidad(Offset(x, y), size.minDimension * .025f, Color(0xFFB7D8E5).copy(alpha = .6f))
        }
        repeat(3) { i ->
            val x = size.width * listOf(.13f, .78f, .88f)[i]
            val y = size.height * listOf(.24f, .18f, .69f)[i]
            val brillo = if (reducido) .8f else .45f + .45f * (sin((fase.value + i * .34f) * 2f * PI.toFloat()) + 1f) / 2f
            val r = size.minDimension * .035f
            val estrella = Path().apply {
                moveTo(x, y - r); lineTo(x + r * .2f, y - r * .2f)
                lineTo(x + r, y); lineTo(x + r * .2f, y + r * .2f)
                lineTo(x, y + r); lineTo(x - r * .2f, y + r * .2f)
                lineTo(x - r, y); lineTo(x - r * .2f, y - r * .2f); close()
            }
            drawPath(estrella, oroRegalo.copy(alpha = brillo))
        }
    }
}
