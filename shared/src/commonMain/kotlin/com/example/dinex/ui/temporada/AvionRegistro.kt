package com.example.dinex.ui.temporada

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.dinex.LocalDinexReducedMotion
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Al registrar un movimiento sale del botón + una moneda (gasto) o un billete (ingreso)
 * que vuela hasta arriba, como confirmación visual de que se guardó.
 */
object AvionRegistro {
    var vuelos by mutableIntStateOf(0)
        private set
    var ingreso by mutableStateOf(false)
        private set

    fun lanzar(esIngreso: Boolean) {
        ingreso = esIngreso
        vuelos++
    }
}

private fun colorVuelo(ingreso: Boolean): Color = if (ingreso) Color(0xFF34C26A) else Color(0xFFF2B53A)

private fun bezier(t: Float, a: Offset, b: Offset, c: Offset, d: Offset): Offset {
    val u = 1f - t
    return a * (u * u * u) + b * (3f * u * u * t) + c * (3f * u * t * t) + d * (t * t * t)
}

// Sube rápido y frena al llegar.
private fun frenado(x: Float): Float { val u = 1f - x.coerceIn(0f, 1f); return 1f - u * u * u }

// Moneda de sol dorada; "giro" la achata de lado para que parezca que da vueltas.
private fun DrawScope.monedaSol(centro: Offset, radio: Float, giro: Float, texto: TextLayoutResult) {
    scale(scaleX = giro.coerceIn(.12f, 1f), scaleY = 1f, pivot = centro) {
        drawCircle(Color(0xFF9C6510), radio, centro + Offset(0f, radio * .08f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF1A8), Color(0xFFF5C343), Color(0xFFD99A1E)),
            center = centro - Offset(radio * .35f, radio * .4f), radius = radio * 1.5f), radio, centro)
        drawCircle(Color(0xFFB57A12), radio * .78f, centro, style = Stroke(radio * .07f))
        repeat(20) { i ->
            val a = (2.0 * PI).toFloat() * i / 20f
            drawCircle(Color(0xFFB57A12).copy(alpha = .6f), radio * .035f, centro + Offset(cos(a) * radio * .9f, sin(a) * radio * .9f))
        }
        if (giro > .35f) drawText(texto, topLeft = centro - Offset(texto.size.width / 2f, texto.size.height / 2f))
        drawArc(Color.White.copy(alpha = .55f), 200f, 70f, false, centro - Offset(radio * .62f, radio * .62f),
            Size(radio * 1.24f, radio * 1.24f), style = Stroke(radio * .09f, cap = StrokeCap.Round))
    }
}

// Billete verde que se ondula mientras vuela.
private fun DrawScope.billeteSol(centro: Offset, ancho: Float, grados: Float, onda: Float, texto: TextLayoutResult) {
    val alto = ancho * .5f
    rotate(grados, centro) {
        scale(scaleX = 1f, scaleY = .82f + .18f * onda, pivot = centro) {
            val esquina = centro - Offset(ancho / 2f, alto / 2f)
            drawRoundRect(Color(0xFF1B6B3A), esquina + Offset(0f, alto * .08f), Size(ancho, alto), CornerRadius(alto * .12f))
            drawRoundRect(Brush.linearGradient(listOf(Color(0xFF8EE07A), Color(0xFF3FAE5A), Color(0xFF2A8C47)), esquina, esquina + Offset(ancho, alto)),
                esquina, Size(ancho, alto), CornerRadius(alto * .12f))
            drawRoundRect(Color.White.copy(alpha = .55f), esquina + Offset(alto * .1f, alto * .1f), Size(ancho - alto * .2f, alto * .8f),
                CornerRadius(alto * .08f), style = Stroke(alto * .05f))
            drawOval(Color(0xFFD8F5C8), centro - Offset(alto * .42f, alto * .34f), Size(alto * .84f, alto * .68f))
            drawText(texto, topLeft = centro - Offset(texto.size.width / 2f, texto.size.height / 2f))
            listOf(-1f, 1f).forEach { lado ->
                drawCircle(Color(0xFFD8F5C8).copy(alpha = .8f), alto * .1f, centro + Offset(lado * ancho * .36f, 0f))
            }
        }
    }
}

private fun lerpColor(a: Color, b: Color, f: Float) = Color(
    a.red + (b.red - a.red) * f, a.green + (b.green - a.green) * f, a.blue + (b.blue - a.blue) * f, a.alpha,
)

@Composable
fun AvionRegistroCapa(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val medidor = rememberTextMeasurer()
    val vuelo = remember { Animatable(0f) }
    var activo by remember { mutableStateOf(false) }
    val abajo = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LaunchedEffect(AvionRegistro.vuelos) {
        if (AvionRegistro.vuelos == 0 || reducido) return@LaunchedEffect
        activo = true
        vuelo.snapTo(0f)
        vuelo.animateTo(1f, tween(1650, easing = LinearEasing))
        activo = false
    }
    if (!activo) return
    val ingreso = AvionRegistro.ingreso
    val valentin = LocalDinexTemporada.current == Temporada.SAN_VALENTIN && ingreso
    val color = colorVuelo(ingreso)
    val textoMoneda = remember(medidor) {
        medidor.measure("S/", TextStyle(color = Color(0xFF8A560B), fontSize = 13.sp, fontWeight = FontWeight.Black))
    }
    val textoBillete = remember(medidor) {
        medidor.measure("S/", TextStyle(color = Color(0xFF1B6B3A), fontSize = 10.sp, fontWeight = FontWeight.Black))
    }
    val corazonVuelo = remember { Path().apply {
        moveTo(0f, 5f)
        cubicTo(-13f, -2f, -5f, -9f, 0f, -4f)
        cubicTo(5f, -9f, 13f, -2f, 0f, 5f)
        close()
    } }
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val inicio = Offset(w / 2f, h - abajo.toPx() - 46f * density)
        val fin = Offset(w * .5f, h * .3f)
        val c1 = Offset(w * 1.02f, h * .78f)
        val c2 = Offset(w * .9f, h * .16f)
        val v = vuelo.value
        val tramo = .74f
        val t = frenado(v / tramo)
        // Estela de brillitos que se desvanece detrás de la moneda o el billete.
        repeat(16) { i ->
            val ti = t - i * .022f
            if (ti > 0f) {
                val punto = bezier(ti, inicio, c1, c2, fin)
                val alfa = (1f - i / 16f) * .55f * (if (v > tramo) (1f - (v - tramo) / (1f - tramo)) else 1f)
                drawCircle(color.copy(alpha = alfa), (2.6f - i * .12f) * density, punto)
            }
        }
        if (v <= tramo + .06f) {
            val posicion = bezier(t, inicio, c1, c2, fin)
            val adelante = bezier((t + .01f).coerceAtMost(1f), inicio, c1, c2, fin)
            val grados = if (t >= .995f) -90f else (atan2(adelante.y - posicion.y, adelante.x - posicion.x) * 180f / PI.toFloat())
            val tam = (17f - t * 3f) * density
            val desvanece = if (v > tramo) 1f - (v - tramo) / .06f else 1f
            // Sombra suave y despegue con un pequeño salto de escala.
            val despegue = if (v < .08f) .6f + v / .08f * .4f else 1f
            scale(despegue * desvanece.coerceAtLeast(0f), posicion) {
                drawCircle(color.copy(alpha = .2f * desvanece), tam * 1.3f, posicion)
                if (ingreso) {
                    val inclinado = (grados + 90f) * .25f
                    billeteSol(posicion, tam * 2.6f, inclinado, abs(sin(v * 18f)), textoBillete)
                } else {
                    monedaSol(posicion, tam * .95f, abs(cos(v * 14f)), textoMoneda)
                }
            }
        }
        // Al llegar: un anillo y chispitas, como un "listo".
        if (v > tramo) {
            val f = (v - tramo) / (1f - tramo)
            val alfa = 1f - f
            drawCircle(color.copy(alpha = .55f * alfa), (8f + f * 34f) * density, fin, style = Stroke(2.2f * density * alfa + .5f))
            repeat(8) { i ->
                val a = (2.0 * PI).toFloat() * i / 8f
                val r = (10f + f * 30f) * density
                val p = fin + Offset(cos(a) * r, sin(a) * r)
                drawLine(color.copy(alpha = alfa), p, p + Offset(cos(a) * 5f * density, sin(a) * 5f * density), 2f * density, StrokeCap.Round)
            }
            if (valentin) repeat(5) { i ->
                val a = (2.0 * PI).toFloat() * i / 5f
                val centro = fin + Offset(cos(a) * (12f + f * 42f) * density, sin(a) * (12f + f * 42f) * density)
                drawCircle(Color(0xFFFF8FB8).copy(alpha = .14f * alfa), 11f * density, centro)
                val escala = density
                withTransform({ translate(centro.x, centro.y); scale(escala, escala, Offset.Zero) }) {
                    drawPath(corazonVuelo, Color(0xFFFF8FB8).copy(alpha = .8f * alfa))
                }
            }
            if (f < .7f) {
                val check = Path().apply {
                    moveTo(fin.x - 7f * density, fin.y)
                    lineTo(fin.x - 2f * density, fin.y + 5f * density)
                    lineTo(fin.x + 8f * density, fin.y - 6f * density)
                }
                drawCircle(color.copy(alpha = .95f * (1f - f / .7f)), 13f * density, fin)
                drawPath(check, Color.White.copy(alpha = 1f - f / .7f), style = Stroke(2.6f * density, cap = StrokeCap.Round))
            }
        }
    }
}
