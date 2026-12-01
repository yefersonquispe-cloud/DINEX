package com.example.dinex.ui.temporada

import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dinex.DinexThemeState
import com.example.dinex.LocalDinexReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Toque temático de toda la app: marco con brillo para tarjetas, adorno en la esquina,
// resplandor de fondo y borde de la barra inferior.

private val vueltaAmbiente = (2.0 * PI).toFloat()

@Composable
private fun faseAmbiente(nombre: String, duracion: Int): State<Float> =
    if (LocalDinexReducedMotion.current) remember { mutableFloatStateOf(.25f) }
    else rememberInfiniteTransition(label = nombre)
        .animateFloat(0f, 1f, infiniteRepeatable(tween(duracion, easing = LinearEasing)), label = "fase")

private fun coloresMarco(temporada: Temporada?, oscuro: Boolean): List<Color>? = when (temporada) {
    Temporada.NAVIDAD -> listOf(Color(0xFFC62828), Color(0xFFF2C46B), Color(0xFF2E7D32), Color(0xFFF2C46B), Color(0xFFC62828))
    Temporada.SAN_VALENTIN -> listOf(Color(0xFFE91E63), Color(0xFFF2D48A), Color(0xFFFF8FB8), Color(0xFFE91E63))
    Temporada.HALLOWEEN -> listOf(Color(0xFFFF8C1A), Color(0xFF8E4FE0), Color(0xFFC6F06A), Color(0xFFFF8C1A))
    Temporada.FIESTAS_PATRIAS -> listOf(Color(0xFFD91023), Color(0xFFF2D48A),
        if (oscuro) Color(0xFFFFFAF5) else Color(0xFFD9CFC8), Color(0xFFD91023))
    Temporada.VERANO -> listOf(Color(0xFFFF7043), Color(0xFFFFCE40), Color(0xFF26C6DA), Color(0xFFFF7043))
    Temporada.CUMPLEANOS -> listOf(Color(0xFF81304F), Color(0xFFD7AD62), Color(0xFF8BBEAA), Color(0xFFD7AD62), Color(0xFF81304F))
    null -> null
}

private fun colorResplandor(temporada: Temporada?): Pair<Color, Color> = when (temporada) {
    Temporada.NAVIDAD -> Color(0xFFE53935) to Color(0xFFF2C46B)
    Temporada.SAN_VALENTIN -> Color(0xFFFF4F8B) to Color(0xFFF2D48A)
    Temporada.HALLOWEEN -> Color(0xFF8E4FE0) to Color(0xFFFF8C1A)
    Temporada.FIESTAS_PATRIAS -> Color(0xFFD91023) to Color(0xFFF2D48A)
    Temporada.VERANO -> Color(0xFFFF8A50) to Color(0xFF26C6DA)
    Temporada.CUMPLEANOS -> Color(0xFFA94F71) to Color(0xFFD7AD62)
    null -> Color.Transparent to Color.Transparent
}

/**
 * Marco temático para tarjetas: resplandor y adorno detrás del contenido (no tapan textos)
 * y un borde con degradado que brilla despacio por encima.
 */
@Composable
fun Modifier.marcoTemporada(radio: Dp, adorno: Boolean = true): Modifier {
    val temporada = LocalDinexTemporada.current ?: return this
    val oscuro = DinexThemeState.dark
    val colores = coloresMarco(temporada, oscuro) ?: return this
    val reducido = LocalDinexReducedMotion.current
    val brillo = faseAmbiente("marco de temporada", 9000)
    val vida = faseAmbiente("adorno de temporada", 4200)
    val (principal, segundo) = colorResplandor(temporada)
    return drawWithContent {
        val w = size.width
        val h = size.height
        val esquina = CornerRadius(radio.toPx())
        if (adorno) {
            drawRect(Brush.radialGradient(listOf(principal.copy(alpha = if (oscuro) .09f else .06f), Color.Transparent),
                center = Offset(w, 0f), radius = 150.dp.toPx()), size = size)
            drawRect(Brush.radialGradient(listOf(segundo.copy(alpha = if (oscuro) .07f else .05f), Color.Transparent),
                center = Offset(0f, h), radius = 120.dp.toPx()), size = size)
            adornoEsquina(temporada, vida.value, reducido, oscuro)
        }
        drawContent()
        val avance = brillo.value * w * 2f
        val trazo = 1.dp.toPx()
        // Colores apagados y transparentes para que el borde acompañe sin cansar la vista.
        drawRoundRect(
            Brush.linearGradient(colores.map { lerp(it, Color(0xFF8C9298), .45f).copy(alpha = if (oscuro) .38f else .32f) },
                Offset(avance - w, 0f), Offset(avance, h), TileMode.Mirror),
            Offset(trazo / 2f, trazo / 2f), Size(w - trazo, h - trazo), esquina, style = Stroke(trazo),
        )
    }
}

private fun DrawScope.chispa(centro: Offset, radio: Float, color: Color) {
    val p = Path().apply {
        moveTo(centro.x, centro.y - radio)
        quadraticTo(centro.x, centro.y, centro.x + radio, centro.y)
        quadraticTo(centro.x, centro.y, centro.x, centro.y + radio)
        quadraticTo(centro.x, centro.y, centro.x - radio, centro.y)
        quadraticTo(centro.x, centro.y, centro.x, centro.y - radio)
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.hojaPunta(base: Offset, largo: Float, grados: Float, color: Color) {
    rotate(grados, base) {
        val p = Path().apply {
            moveTo(base.x, base.y)
            quadraticTo(base.x + largo * .5f, base.y - largo * .32f, base.x + largo, base.y)
            quadraticTo(base.x + largo * .5f, base.y + largo * .32f, base.x, base.y)
            close()
        }
        drawPath(p, color)
        drawLine(Color.White.copy(alpha = .25f), base, base + Offset(largo * .9f, 0f), .6.dp.toPx())
    }
}

private fun DrawScope.corazonAmbiente(centro: Offset, r: Float, color: Color, relleno: Boolean) {
    val p = Path().apply {
        moveTo(centro.x, centro.y + r * .9f)
        cubicTo(centro.x - r * 1.4f, centro.y, centro.x - r * .8f, centro.y - r * 1.1f, centro.x, centro.y - r * .4f)
        cubicTo(centro.x + r * .8f, centro.y - r * 1.1f, centro.x + r * 1.4f, centro.y, centro.x, centro.y + r * .9f)
        close()
    }
    if (relleno) drawPath(p, color) else drawPath(p, color, style = Stroke(1.3.dp.toPx()))
}

private fun DrawScope.adornoEsquina(temporada: Temporada, fase: Float, reducido: Boolean, oscuro: Boolean) {
    val w = size.width
    val alfa = if (oscuro) .38f else .32f
    val late = if (reducido) .6f else (sin(fase * vueltaAmbiente) + 1f) / 2f
    when (temporada) {
        Temporada.NAVIDAD -> {
            val c = Offset(w - 26.dp.toPx(), 20.dp.toPx())
            hojaPunta(c, 15.dp.toPx(), -160f, Color(0xFF2E7D32).copy(alpha = alfa))
            hojaPunta(c, 15.dp.toPx(), -20f, Color(0xFF43A047).copy(alpha = alfa))
            hojaPunta(c, 12.dp.toPx(), -95f, Color(0xFF388E3C).copy(alpha = alfa))
            listOf(Offset(-2.5f, 2f), Offset(2.5f, 2f), Offset(0f, -1.5f)).forEach { o ->
                drawCircle(Color(0xFFE53935).copy(alpha = alfa + .2f), 2.8.dp.toPx(), c + Offset(o.x.dp.toPx(), o.y.dp.toPx()))
            }
            chispa(Offset(w - 52.dp.toPx(), 12.dp.toPx()), (2.5f + late * 2f).dp.toPx(), Color(0xFFF2C46B).copy(alpha = .3f + late * .5f))
        }
        Temporada.SAN_VALENTIN -> {
            val escala = 1f + late * .12f
            corazonAmbiente(Offset(w - 24.dp.toPx(), 20.dp.toPx()), 9.dp.toPx() * escala, Color(0xFFFF4F8B).copy(alpha = alfa), false)
            corazonAmbiente(Offset(w - 40.dp.toPx(), 12.dp.toPx()), 4.5.dp.toPx() * (2f - escala), Color(0xFFFF8FB8).copy(alpha = alfa), true)
            chispa(Offset(w - 12.dp.toPx(), 36.dp.toPx()), (2f + late * 2f).dp.toPx(), Color(0xFFF2D48A).copy(alpha = .3f + late * .5f))
        }
        Temporada.HALLOWEEN -> {
            val hilo = if (oscuro) Color.White.copy(alpha = .28f) else Color(0xFF3D2A4F).copy(alpha = .25f)
            val esquina = Offset(w, 0f)
            val radiales = 5
            repeat(radiales) { i ->
                val a = (90f + i * 22.5f) / 180f * PI.toFloat()
                drawLine(hilo, esquina, esquina + Offset(cos(a) * 52.dp.toPx(), sin(a) * 52.dp.toPx()), .7.dp.toPx())
            }
            listOf(14f, 26f, 40f).forEach { r ->
                val p = Path()
                repeat(radiales) { i ->
                    val a = (90f + i * 22.5f) / 180f * PI.toFloat()
                    val punto = esquina + Offset(cos(a) * r.dp.toPx(), sin(a) * r.dp.toPx())
                    if (i == 0) p.moveTo(punto.x, punto.y)
                    else {
                        val am = (90f + (i - .5f) * 22.5f) / 180f * PI.toFloat()
                        val medio = esquina + Offset(cos(am) * r.dp.toPx() * .86f, sin(am) * r.dp.toPx() * .86f)
                        p.quadraticTo(medio.x, medio.y, punto.x, punto.y)
                    }
                }
                drawPath(p, hilo, style = Stroke(.7.dp.toPx()))
            }
            // Arañita que sube y baja de su hilo.
            val x = w - 34.dp.toPx()
            val y = (20f + late * 10f).dp.toPx()
            drawLine(hilo, Offset(x, 0f), Offset(x, y), .6.dp.toPx())
            val cuerpo = if (oscuro) Color(0xFFE6DDF2).copy(alpha = .7f) else Color(0xFF2A1A3A).copy(alpha = .6f)
            repeat(4) { i ->
                val dy = (i - 1.5f) * 1.6f
                drawLine(cuerpo, Offset(x, y), Offset(x - 5.dp.toPx(), y + (dy + .8f).dp.toPx()), .6.dp.toPx())
                drawLine(cuerpo, Offset(x, y), Offset(x + 5.dp.toPx(), y + (dy + .8f).dp.toPx()), .6.dp.toPx())
            }
            drawCircle(cuerpo, 2.6.dp.toPx(), Offset(x, y + 1.dp.toPx()))
            drawCircle(Color(0xFFFF8C1A).copy(alpha = .9f), .6.dp.toPx(), Offset(x - .9.dp.toPx(), y + .6.dp.toPx()))
            drawCircle(Color(0xFFFF8C1A).copy(alpha = .9f), .6.dp.toPx(), Offset(x + .9.dp.toPx(), y + .6.dp.toPx()))
        }
        Temporada.FIESTAS_PATRIAS -> {
            val oro = Color(0xFFE0B24F).copy(alpha = alfa + .1f)
            val tallo = Path().apply {
                moveTo(w - 50.dp.toPx(), 30.dp.toPx())
                quadraticTo(w - 26.dp.toPx(), 30.dp.toPx(), w - 14.dp.toPx(), 8.dp.toPx())
            }
            drawPath(tallo, oro, style = Stroke(1.dp.toPx(), cap = StrokeCap.Round))
            repeat(6) { i ->
                val t = .12f + i * .15f
                val u = 1f - t
                val px = u * u * (w - 50.dp.toPx()) + 2 * u * t * (w - 26.dp.toPx()) + t * t * (w - 14.dp.toPx())
                val py = u * u * 30.dp.toPx() + 2 * u * t * 30.dp.toPx() + t * t * 8.dp.toPx()
                hojaPunta(Offset(px, py), 7.dp.toPx(), -70f - i * 8f, oro)
                hojaPunta(Offset(px, py), 7.dp.toPx(), 40f - i * 12f, oro)
            }
            chispa(Offset(w - 14.dp.toPx(), 34.dp.toPx()), (2f + late * 2.4f).dp.toPx(), Color(0xFFD91023).copy(alpha = .35f + late * .4f))
        }
        Temporada.VERANO -> {
            val centro = Offset(w, 0f)
            rotate(fase * 60f, centro) {
                repeat(14) { i ->
                    val a = vueltaAmbiente * i / 14f
                    drawLine(Color(0xFFFFB300).copy(alpha = alfa * .7f),
                        centro + Offset(cos(a) * 22.dp.toPx(), sin(a) * 22.dp.toPx()),
                        centro + Offset(cos(a) * (30f + (i % 2) * 6f).dp.toPx(), sin(a) * (30f + (i % 2) * 6f).dp.toPx()),
                        1.4.dp.toPx(), StrokeCap.Round)
                }
            }
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE082).copy(alpha = alfa + .1f), Color(0xFFFF8A50).copy(alpha = alfa * .7f)),
                center = centro, radius = 18.dp.toPx()), 18.dp.toPx(), centro)
            chispa(Offset(w - 44.dp.toPx(), 14.dp.toPx()), (2f + late * 2f).dp.toPx(), Color(0xFFFFCE40).copy(alpha = .3f + late * .5f))
        }
        Temporada.CUMPLEANOS -> {
            val cuerda = Path().apply {
                moveTo(w - 65.dp.toPx(), 5.dp.toPx())
                quadraticTo(w - 33.dp.toPx(), 10.dp.toPx(), w, 4.dp.toPx())
            }
            drawPath(cuerda, Color(0xFFD7AD62).copy(alpha = alfa + .14f), style = Stroke(.9.dp.toPx()))
            repeat(4) { i ->
                val x = w - (12 + i * 12).dp.toPx()
                val y = (6 + if (i == 1 || i == 2) 2 else 0).dp.toPx()
                drawLine(Color(0xFFD7AD62).copy(alpha = .5f), Offset(x, y - 4.dp.toPx()), Offset(x, y), .7.dp.toPx())
                val banderin = Path().apply { moveTo(x - 4.dp.toPx(), y); lineTo(x + 4.dp.toPx(), y); lineTo(x, y + 8.dp.toPx()); close() }
                val tono = if (i % 2 == 0) Color(0xFF9A365C) else Color(0xFF8BBEAA)
                drawPath(banderin, Brush.verticalGradient(listOf(tono.copy(alpha = .65f), tono.copy(alpha = .3f)), y, y + 8.dp.toPx()))
            }
            chispa(Offset(w - 65.dp.toPx(), 27.dp.toPx()), (2f + late).dp.toPx(), Color(0xFFD7AD62).copy(alpha = .45f + late * .3f))
            drawCircle(Color(0xFFFFEDC7).copy(alpha = .3f + late * .25f), .8.dp.toPx(), Offset(w - 7.dp.toPx(), 23.dp.toPx()))
        }
    }
}

/** Resplandor suave de color detrás de todas las pantallas cuando hay temática. */
@Composable
fun FondoAmbienteTemporada(modifier: Modifier = Modifier) {
    val temporada = LocalDinexTemporada.current ?: return
    val oscuro = DinexThemeState.dark
    val reducido = LocalDinexReducedMotion.current
    val respira = faseAmbiente("respiración del fondo", 7000)
    val (principal, segundo) = colorResplandor(temporada)
    val globoRosa = remember { Brush.linearGradient(listOf(Color(0xFF8D3659), Color(0xFFE6A8BB), Color(0xFF9E5270))) }
    val globoMenta = remember { Brush.linearGradient(listOf(Color(0xFF5F9C8D), Color(0xFFC8E2D3), Color(0xFF77AD9E))) }
    val globoOro = remember { Brush.linearGradient(listOf(Color(0xFFB88D4A), Color(0xFFFFE9B8), Color(0xFFC49D5C))) }
    Canvas(modifier) {
        val pulso = (sin(respira.value * vueltaAmbiente) + 1f) / 2f
        val fuerza = if (oscuro) .16f else .10f
        drawRect(Brush.radialGradient(listOf(principal.copy(alpha = fuerza * (.75f + pulso * .25f)), Color.Transparent),
            center = Offset(size.width * .85f, 0f), radius = size.width * .95f))
        drawRect(Brush.radialGradient(listOf(segundo.copy(alpha = fuerza * (1f - pulso * .3f)), Color.Transparent),
            center = Offset(0f, size.height * .62f), radius = size.width * .8f))
        if (temporada == Temporada.CUMPLEANOS) {
            val vaiven = if (reducido) 0f else sin(respira.value * vueltaAmbiente) * 5.dp.toPx()
            val alfa = if (oscuro) .30f else .22f
            globoAmbiente(Offset(10.dp.toPx() + vaiven, 20.dp.toPx()), 27.dp.toPx(), 37.dp.toPx(), globoRosa, alfa)
            globoAmbiente(Offset(size.width - 41.dp.toPx() - vaiven, 38.dp.toPx()), 25.dp.toPx(), 35.dp.toPx(), globoMenta, alfa)
            globoAmbiente(Offset(size.width - 81.dp.toPx() + vaiven * .6f, 6.dp.toPx()), 18.dp.toPx(), 26.dp.toPx(), globoOro, alfa * .7f)
            val destello = Color(0xFFD7AD62).copy(alpha = if (oscuro) .40f else .33f)
            repeat(9) { i ->
                val x = size.width * ((i * 31 + 11) % 100) / 100f
                val y = (12 + i * 17 % 109).dp.toPx()
                val r = (if (i % 3 == 0) 3f else 2f).dp.toPx()
                drawLine(destello, Offset(x - r, y), Offset(x + r, y), .7.dp.toPx(), StrokeCap.Round)
                drawLine(destello, Offset(x, y - r), Offset(x, y + r), .7.dp.toPx(), StrokeCap.Round)
            }
            repeat(12) { i ->
                val x = size.width * ((i * 47 + 7) % 100) / 100f
                val y = (20 + i * 29 % 123).dp.toPx() + if (reducido) 0f else sin(respira.value * vueltaAmbiente + i) * 3.dp.toPx()
                val tono = when (i % 3) { 0 -> Color(0xFFD7AD62); 1 -> Color(0xFFAF6580); else -> Color(0xFF8BBEAA) }
                drawLine(tono.copy(alpha = alfa), Offset(x, y), Offset(x + 3.dp.toPx(), y + 5.dp.toPx()), 1.2.dp.toPx(), StrokeCap.Round)
            }
        }
    }
}

// Globos tenues detrás de la pantalla; no reciben gestos ni se superponen a los controles.
private fun DrawScope.globoAmbiente(origen: Offset, ancho: Float, alto: Float, relleno: Brush, alfa: Float) {
    drawOval(relleno, topLeft = origen, size = Size(ancho, alto), alpha = alfa)
    drawOval(Color.White.copy(alpha = alfa * .7f), topLeft = origen + Offset(ancho * .23f, alto * .15f), size = Size(ancho * .13f, alto * .27f))
    val nudo = Offset(origen.x + ancho * .5f, origen.y + alto)
    drawLine(Color(0xFFD7AD62).copy(alpha = alfa * .85f), nudo, nudo + Offset(0f, alto * 1.7f), .7.dp.toPx())
    drawCircle(Color(0xFFD7AD62).copy(alpha = alfa), 1.3.dp.toPx(), nudo)
}
