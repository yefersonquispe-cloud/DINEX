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
import androidx.compose.ui.graphics.StrokeCap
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

private val solAmarillo = Color(0xFFFFCE40)
private val solNaranja = Color(0xFFFFA726)
private val coralVerano = Color(0xFFFF7043)
private val coralOscuro = Color(0xFFD84315)
private val turquesaVerano = Color(0xFF26C6DA)
private val marVerano = Color(0xFF0097A7)
private val arenaVerano = Color(0xFFF6D7A7)
private val blancoVerano = Color(0xFFFFFDF8)
private val hojaVerano = Color(0xFF43A047)
private val hojaClara = Color(0xFF7CC576)
private val troncoVerano = Color(0xFF8D5A2B)
private val lenteVerano = Color(0xFF1E2A33)
private val vueltaVerano = (2.0 * PI).toFloat()

@Composable
private fun faseVerano(nombre: String, duracion: Int): State<Float> =
    if (LocalDinexReducedMotion.current) remember { mutableFloatStateOf(0f) }
    else rememberInfiniteTransition(label = nombre)
        .animateFloat(0f, 1f, infiniteRepeatable(tween(duracion, easing = LinearEasing)), label = "fase")

fun textoCuentaVerano(anio: Int, mes: Int, dia: Int): Pair<String, Int?> {
    val hoy = diasDesdeEpoch(anio, mes, dia)
    if (esVerano(mes, dia)) {
        val quedan = (diasDesdeEpoch(anio, 3, 15) - hoy).toInt()
        return when (quedan) {
            0 -> "¡Último día de verano!" to null
            1 -> "Queda 1 día de verano" to null
            else -> "Quedan {0} días de verano" to quedan
        }
    }
    val inicio = diasDesdeEpoch(anio, 1, 2)
    val proximo = if (hoy < inicio) inicio else diasDesdeEpoch(anio + 1, 1, 2)
    val faltan = (proximo - hoy).toInt()
    return if (faltan == 1) "Falta 1 día para el verano" to null else "Faltan {0} días para el verano" to faltan
}

private fun DrawScope.destelloVerano(centro: Offset, radio: Float, alfa: Float) {
    val p = Path().apply {
        moveTo(centro.x, centro.y - radio)
        quadraticTo(centro.x, centro.y, centro.x + radio, centro.y)
        quadraticTo(centro.x, centro.y, centro.x, centro.y + radio)
        quadraticTo(centro.x, centro.y, centro.x - radio, centro.y)
        quadraticTo(centro.x, centro.y, centro.x, centro.y - radio)
        close()
    }
    drawPath(p, solAmarillo.copy(alpha = alfa))
    drawCircle(blancoVerano.copy(alpha = alfa), radio * .22f, centro)
}

// Ola rellena entre x0 y x1; el relleno baja hasta "fondo".
private fun DrawScope.olaVerano(
    x0: Float, x1: Float, y: Float, amplitud: Float, largo: Float, fase: Float, color: Color, fondo: Float,
    cresta: Color? = null,
    pincel: Brush? = null,
) {
    val paso = 3.dp.toPx()
    val linea = Path()
    val relleno = Path().apply { moveTo(x0, fondo) }
    var x = x0
    var primero = true
    while (true) {
        val px = x.coerceAtMost(x1)
        val py = y + sin((px - x0) / largo * vueltaVerano + fase * vueltaVerano) * amplitud
        relleno.lineTo(px, py)
        if (primero) linea.moveTo(px, py) else linea.lineTo(px, py)
        primero = false
        if (px >= x1) break
        x += paso
    }
    relleno.lineTo(x1, fondo)
    relleno.close()
    if (pincel != null) drawPath(relleno, pincel) else drawPath(relleno, color)
    if (cresta != null) drawPath(linea, cresta, style = Stroke(1.dp.toPx(), cap = StrokeCap.Round))
}

// Sol con rayos que giran; con cara lleva lentes oscuros y sonrisa.
private fun DrawScope.solVerano(centro: Offset, radio: Float, giro: Float, pulso: Float, cara: Boolean) {
    val largo = radio * (1.5f + pulso * .14f)
    rotate(giro * 360f, centro) {
        repeat(12) { i ->
            val a = vueltaVerano * i / 12f
            val punta = if (i % 2 == 0) largo else largo * .86f
            val p = Path().apply {
                moveTo(centro.x + cos(a - .14f) * radio * 1.08f, centro.y + sin(a - .14f) * radio * 1.08f)
                lineTo(centro.x + cos(a) * punta, centro.y + sin(a) * punta)
                lineTo(centro.x + cos(a + .14f) * radio * 1.08f, centro.y + sin(a + .14f) * radio * 1.08f)
                close()
            }
            drawPath(p, if (i % 2 == 0) solAmarillo else solNaranja)
        }
    }
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFFEB8A), solAmarillo, solNaranja),
            center = centro - Offset(radio * .3f, radio * .35f), radius = radio * 1.5f),
        radio, centro,
    )
    if (!cara) return
    val yLente = centro.y - radio * .1f
    val ancho = radio * .64f
    val alto = radio * .44f
    listOf(centro.x - radio * .76f, centro.x + radio * .12f).forEach { x ->
        drawRoundRect(lenteVerano, Offset(x, yLente - alto / 2f), Size(ancho, alto), CornerRadius(alto * .45f))
        drawLine(Color.White.copy(alpha = .75f), Offset(x + ancho * .2f, yLente - alto * .05f),
            Offset(x + ancho * .42f, yLente - alto * .28f), radio * .07f, StrokeCap.Round)
    }
    drawLine(lenteVerano, Offset(centro.x - radio * .14f, yLente - alto * .22f),
        Offset(centro.x + radio * .14f, yLente - alto * .22f), radio * .1f)
    drawLine(lenteVerano, Offset(centro.x - radio * .76f, yLente - alto * .2f),
        Offset(centro.x - radio * .96f, yLente - alto * .4f), radio * .08f, StrokeCap.Round)
    drawLine(lenteVerano, Offset(centro.x + radio * .76f, yLente - alto * .2f),
        Offset(centro.x + radio * .96f, yLente - alto * .4f), radio * .08f, StrokeCap.Round)
    drawArc(Color(0xFF8A3B12), 25f, 130f, false, Offset(centro.x - radio * .36f, centro.y + radio * .02f),
        Size(radio * .72f, radio * .5f), style = Stroke(radio * .1f, cap = StrokeCap.Round))
    drawCircle(coralVerano.copy(alpha = .5f), radio * .13f, Offset(centro.x - radio * .58f, centro.y + radio * .36f))
    drawCircle(coralVerano.copy(alpha = .5f), radio * .13f, Offset(centro.x + radio * .58f, centro.y + radio * .36f))
}

private fun DrawScope.sombrillaVerano(base: Offset, alto: Float, inclinacion: Float) {
    rotate(inclinacion, base) {
        val tope = Offset(base.x, base.y - alto)
        drawLine(Color(0xFF9A6A3A), base, tope, alto * .05f, StrokeCap.Round)
        val r = alto * .52f
        val esquina = Offset(tope.x - r, tope.y - r * .58f)
        val medida = Size(r * 2f, r * 1.16f)
        repeat(6) { i -> drawArc(if (i % 2 == 0) coralVerano else blancoVerano, 180f + i * 30f, 30f, true, esquina, medida) }
        drawArc(coralOscuro.copy(alpha = .7f), 180f, 180f, true, esquina, medida, style = Stroke(.6.dp.toPx()))
        drawCircle(coralOscuro, alto * .045f, Offset(tope.x, tope.y - r * .58f))
    }
}

private fun DrawScope.estrellaMarVerano(centro: Offset, radio: Float, color: Color) {
    val p = Path()
    repeat(10) { i ->
        val a = -PI.toFloat() / 2f + i * PI.toFloat() / 5f
        val r = if (i % 2 == 0) radio else radio * .48f
        val punto = centro + Offset(cos(a) * r, sin(a) * r)
        if (i == 0) p.moveTo(punto.x, punto.y) else p.lineTo(punto.x, punto.y)
    }
    p.close()
    drawPath(p, color)
    drawCircle(blancoVerano.copy(alpha = .8f), radio * .13f, centro)
}

private fun DrawScope.conchaVerano(bisagra: Offset, radio: Float) {
    val esquina = Offset(bisagra.x - radio, bisagra.y - radio)
    val medida = Size(radio * 2f, radio * 2f)
    drawArc(arenaVerano, 25f, 130f, true, esquina, medida)
    repeat(4) { i ->
        val a = (40f + i * 33f) / 180f * PI.toFloat()
        drawLine(Color(0xFFD9895B), bisagra, bisagra + Offset(cos(a) * radio * .92f, sin(a) * radio * .92f), .6.dp.toPx())
    }
    drawArc(Color(0xFFD9895B), 25f, 130f, true, esquina, medida, style = Stroke(.5.dp.toPx()))
}

private fun DrawScope.burbujasVerano(fase: Float, reducido: Boolean, cantidad: Int, alfa: Float) {
    val borde = if (DinexThemeState.dark) Color.White else marVerano
    repeat(cantidad) { i ->
        val radio = (3f + (i * 7 % 5)).dp.toPx()
        val sube = if (reducido) 0f else fase * (.7f + i % 4 * .1f)
        val y = ((((i * 37 + 23) % 97) / 97f - sube) % 1f + 1f) % 1f * (size.height + radio * 4f) - radio * 2f
        val x = ((i * 53 + 7) % 101) / 101f * size.width + (if (reducido) 0f else sin(fase * vueltaVerano * 2f + i) * 5.dp.toPx())
        val centro = Offset(x, y)
        drawCircle(borde.copy(alpha = alfa * .35f), radio, centro)
        drawCircle(borde.copy(alpha = alfa), radio, centro, style = Stroke(.8.dp.toPx()))
        drawCircle(Color.White.copy(alpha = alfa * 1.6f), radio * .24f, centro + Offset(-radio * .38f, -radio * .38f))
    }
}

@Composable
fun SaludoVerano() {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DinexPageHeading(
                "TEMPORADA DE VERANO", "Verano con propósito.", "Arma tu fondo para la playa.",
                accent = if (DinexThemeState.dark) Color(0xFFFFA270) else coralVerano,
                modifier = Modifier.weight(1f),
            )
            PlayaSaludoVerano(Modifier.size(width = 72.dp, height = 80.dp))
        }
        val hoy = civilDateFromEpochDays()
        val (clave, dias) = textoCuentaVerano(hoy.year, hoy.month, hoy.day)
        Row(
            Modifier.background(if (DinexThemeState.dark) Color(0xFF3A2A22) else Color(0xFFFFECD6), RoundedCornerShape(50))
                .drawWithContent {
                    drawContent()
                    drawRoundRect(coralVerano.copy(alpha = .65f), cornerRadius = CornerRadius(size.height / 2f), style = Stroke(.8.dp.toPx()))
                }.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            MiniSolVerano(Modifier.size(16.dp))
            Text(if (dias == null) t(clave) else t(clave, dias),
                color = if (DinexThemeState.dark) Color(0xFFFFB38A) else Color(0xFFE65A2E), fontSize = 11.sp)
        }
    }
}

@Composable
private fun PlayaSaludoVerano(modifier: Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val giro = faseVerano("giro del sol", 24000)
    val pulso = faseVerano("pulso del sol", 2600)
    val mar = faseVerano("ola del saludo", 3200)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val latido = if (reducido) .5f else (sin(pulso.value * vueltaVerano) + 1f) / 2f
        sombrillaVerano(Offset(w * .2f, h * .86f), h * .5f, -14f)
        solVerano(Offset(w * .6f, h * .32f), w * (.18f + latido * .012f), giro.value, latido, true)
        val sube = if (reducido) 0f else sin(mar.value * vueltaVerano) * 1.5.dp.toPx()
        // Las puntas se desvanecen para que el mar no parezca un bloque cortado.
        fun desvanecer(color: Color) = Brush.horizontalGradient(listOf(Color.Transparent, color, color, Color.Transparent))
        olaVerano(0f, w, h * .82f + sube, 2.dp.toPx(), w * .55f, mar.value, turquesaVerano, h,
            pincel = desvanecer(turquesaVerano.copy(alpha = .9f)))
        olaVerano(0f, w, h * .9f - sube * .6f, 1.5.dp.toPx(), w * .4f, -mar.value, marVerano, h,
            pincel = desvanecer(marVerano.copy(alpha = .85f)))
        destelloVerano(Offset(w * .92f, h * .1f), 3.dp.toPx(), if (reducido) .7f else .35f + .55f * latido)
    }
}

@Composable
fun MiniSolVerano(modifier: Modifier = Modifier) {
    val giro = faseVerano("mini sol", 16000)
    Canvas(modifier) {
        solVerano(Offset(size.width / 2f, size.height / 2f), size.minDimension * .3f, giro.value, .5f, false)
    }
}

@Composable
fun OlasVerano(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = faseVerano("línea de olas", 3600)
    Canvas(modifier) {
        val y = 3.dp.toPx()
        val largo = 34.dp.toPx()
        val amplitud = 1.6.dp.toPx()
        fun alto(x: Float) = y + sin(x / largo * vueltaVerano + fase.value * vueltaVerano) * amplitud
        val linea = Path().apply {
            moveTo(0f, alto(0f))
            var x = 0f
            while (x < size.width) { x = (x + 3.dp.toPx()).coerceAtMost(size.width); lineTo(x, alto(x)) }
        }
        drawPath(linea, Brush.horizontalGradient(listOf(solAmarillo, coralVerano, turquesaVerano, marVerano)),
            style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        val paso = 62.dp.toPx()
        val cantidad = (size.width / paso).toInt()
        repeat(cantidad) { i ->
            val x = (i + .5f) * paso
            val arriba = alto(x)
            val giro = if (reducido) 0f else sin(fase.value * vueltaVerano + i * 1.1f) * 8f
            rotate(giro, Offset(x, arriba)) {
                drawLine(arenaVerano.copy(alpha = .8f), Offset(x, arriba), Offset(x, arriba + 3.dp.toPx()), .6.dp.toPx())
                if (i % 2 == 0) estrellaMarVerano(Offset(x, arriba + 7.5.dp.toPx()), 4.5.dp.toPx(), coralVerano)
                else conchaVerano(Offset(x, arriba + 3.dp.toPx()), 6.dp.toPx())
            }
        }
    }
}

@Composable
fun BurbujasVerano(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = faseVerano("burbujas de verano", 16000)
    val brillo = faseVerano("destellos de verano", 5000)
    Canvas(modifier) {
        burbujasVerano(fase.value, reducido, if (reducido) 4 else if (size.width < 500.dp.toPx()) 9 else 14, .22f)
        repeat(4) { i ->
            val alfa = if (reducido) .3f else .1f + .3f * (sin(brillo.value * vueltaVerano + i * 1.6f) + 1f) / 2f
            destelloVerano(Offset(size.width * ((i * 31 + 12) % 89) / 89f,
                size.height * ((i * 43 + 9) % 83) / 83f), 3.dp.toPx(), alfa)
        }
    }
}

val botonVerano = Brush.linearGradient(listOf(Color(0xFFFF8A65), Color(0xFFF4511E)), Offset.Zero, Offset.Infinite)

fun Modifier.botonMasVerano(): Modifier = drawWithContent {
    val radio = size.minDimension / 2f
    val luz = Offset(size.width * .34f, size.height * .24f)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .22f), Color.Transparent), center = luz,
        radius = radio * .75f), radius = radio * .75f, center = luz)
    // Ola mini abajo, lejos del "+".
    val ola = Path().apply {
        val y = size.height * .82f
        val x0 = size.width * .3f
        val x1 = size.width * .7f
        moveTo(x0, y)
        quadraticTo(x0 + (x1 - x0) * .25f, y - 2.5.dp.toPx(), x0 + (x1 - x0) * .5f, y)
        quadraticTo(x0 + (x1 - x0) * .75f, y + 2.5.dp.toPx(), x1, y)
    }
    drawPath(ola, Color.White.copy(alpha = .75f), style = Stroke(1.3.dp.toPx(), cap = StrokeCap.Round))
    drawContent()
    drawCircle(solAmarillo, radio - .75.dp.toPx(), style = Stroke(1.5.dp.toPx()))
}

@Composable
fun Modifier.haloBotonVerano(): Modifier {
    val reducido = LocalDinexReducedMotion.current
    val fase = faseVerano("halo de verano", 2400)
    return drawWithContent {
        val pulso = if (reducido) .5f else (sin(fase.value * vueltaVerano) + 1f) / 2f
        drawCircle(coralVerano.copy(alpha = .15f + pulso * .15f), 27.dp.toPx() + pulso * 3.dp.toPx(),
            Offset(size.width / 2f, size.height / 2f))
        drawContent()
    }
}

@Composable
fun LentesMascotaVerano(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val fase = faseVerano("lentes de la mascota", 2600)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val giro = if (reducido) -8f else -8f + sin(fase.value * vueltaVerano) * 7f
        rotate(giro, Offset(w / 2f, h / 2f)) {
            val y = h * .5f
            val ancho = w * .4f
            val alto = h * .32f
            listOf(w * .06f, w * .54f).forEach { x ->
                drawRoundRect(lenteVerano, Offset(x, y - alto / 2f), Size(ancho, alto), CornerRadius(alto * .45f))
                drawRoundRect(solAmarillo, Offset(x, y - alto / 2f), Size(ancho, alto), CornerRadius(alto * .45f),
                    style = Stroke(.7.dp.toPx()))
                drawLine(Color.White.copy(alpha = .8f), Offset(x + ancho * .2f, y), Offset(x + ancho * .42f, y - alto * .25f),
                    .8.dp.toPx(), StrokeCap.Round)
            }
            drawLine(solAmarillo, Offset(w * .46f, y - alto * .2f), Offset(w * .54f, y - alto * .2f), 1.dp.toPx())
        }
    }
}

@Composable
fun Modifier.adornoSandiaVerano(): Modifier {
    val fase = faseVerano("sandía", 2600)
    return drawWithContent {
        drawContent()
        val centro = Offset(size.width - 14.dp.toPx(), 9.dp.toPx() + sin(fase.value * vueltaVerano) * 1.5.dp.toPx())
        rotate(-28f, centro) {
            val r = 9.dp.toPx()
            fun tajada(radio: Float, color: Color) =
                drawArc(color, 0f, 180f, true, Offset(centro.x - radio, centro.y - radio), Size(radio * 2f, radio * 2f))
            tajada(r, Color(0xFF2E7D32))
            tajada(r * .86f, Color(0xFFDDF2C4))
            tajada(r * .76f, Color(0xFFF0475B))
            listOf(55f, 90f, 125f).forEach { grados ->
                val a = grados / 180f * PI.toFloat()
                drawOval(Color(0xFF2B1A12), centro + Offset(cos(a) * r * .45f - .8.dp.toPx(), sin(a) * r * .45f - 1.1.dp.toPx()),
                    Size(1.6.dp.toPx(), 2.2.dp.toPx()))
            }
        }
    }
}

private fun DrawScope.palmeraVerano(base: Offset, alto: Float, vaiven: Float) {
    val tope = base + Offset(alto * .28f + vaiven, -alto)
    val control = base + Offset(-alto * .12f, -alto * .5f)
    val tronco = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(control.x, control.y, tope.x, tope.y)
    }
    drawPath(tronco, troncoVerano, style = Stroke(alto * .085f, cap = StrokeCap.Round))
    repeat(6) { i ->
        val t = .12f + i * .13f
        val u = 1f - t
        val p = Offset(u * u * base.x + 2 * u * t * control.x + t * t * tope.x, u * u * base.y + 2 * u * t * control.y + t * t * tope.y)
        drawLine(Color(0xFF5D3A1A), p - Offset(alto * .045f, 0f), p + Offset(alto * .045f, 0f), .6.dp.toPx())
    }
    listOf(-172f, -140f, -105f, -68f, -32f, 4f).forEachIndexed { i, grados ->
        val a = (grados + vaiven * .6f) / 180f * PI.toFloat()
        val largo = alto * (.5f + (i % 2) * .08f)
        val dir = Offset(cos(a), sin(a))
        val normal = Offset(-dir.y, dir.x)
        val punta = tope + dir * largo + Offset(0f, largo * .28f)
        val medio = tope + dir * (largo * .55f)
        val hoja = Path().apply {
            moveTo(tope.x, tope.y)
            quadraticTo((medio + normal * (largo * .2f)).x, (medio + normal * (largo * .2f)).y - largo * .1f, punta.x, punta.y)
            quadraticTo((medio - normal * (largo * .06f)).x, (medio - normal * (largo * .06f)).y, tope.x, tope.y)
            close()
        }
        drawPath(hoja, if (i % 2 == 0) hojaVerano else hojaClara)
    }
    drawCircle(Color(0xFF6D4C2F), alto * .06f, tope + Offset(-alto * .04f, alto * .06f))
    drawCircle(Color(0xFF6D4C2F), alto * .06f, tope + Offset(alto * .06f, alto * .07f))
}

@Composable
fun Modifier.decoracionTarjetaVerano(): Modifier {
    val reducido = LocalDinexReducedMotion.current
    val brillo = faseVerano("brillo tarjeta de verano", 10000)
    val mar = faseVerano("olas de la tarjeta", 5200)
    val palma = faseVerano("palmera de la tarjeta", 3400)
    return drawWithContent {
        val w = size.width
        val h = size.height
        // Olas, sol y palmera quedan debajo de los textos de la tarjeta.
        olaVerano(0f, w, h - 30.dp.toPx(), 3.dp.toPx(), w * .45f, mar.value, Color.White.copy(alpha = .08f), h)
        olaVerano(0f, w, h - 21.dp.toPx(), 2.5.dp.toPx(), w * .32f, -mar.value, Color.White.copy(alpha = .1f), h,
            Color.White.copy(alpha = .14f))
        val vaiven = if (reducido) 0f else sin(palma.value * vueltaVerano) * 1.6.dp.toPx()
        palmeraVerano(Offset(w - 34.dp.toPx(), h - 15.dp.toPx()), 36.dp.toPx(), vaiven)
        if (!reducido && brillo.value < .3f) {
            val x = brillo.value / .3f * (w + 150.dp.toPx()) - 75.dp.toPx()
            drawPath(Path().apply {
                moveTo(x - 35.dp.toPx(), 0f); lineTo(x + 16.dp.toPx(), 0f)
                lineTo(x + 70.dp.toPx(), h); lineTo(x + 19.dp.toPx(), h); close()
            }, Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .18f), Color.Transparent),
                x - 35.dp.toPx(), x + 70.dp.toPx()))
        }
        listOf(.7f to .15f, .9f to .24f, .8f to .5f).forEachIndexed { i, (x, y) ->
            val alfa = if (reducido) .5f else .2f + .5f * (sin(brillo.value * vueltaVerano * 3f + i * 1.8f) + 1f) / 2f
            destelloVerano(Offset(w * x, h * y), (2.5f + i % 2).dp.toPx(), alfa)
        }
        drawContent()
    }
}

@Composable
fun FondoFestejoVerano(modifier: Modifier = Modifier) {
    val reducido = LocalDinexReducedMotion.current
    val giro = faseVerano("sol del festejo", 20000)
    val mar = faseVerano("olas del festejo", 4000)
    val burbujas = faseVerano("burbujas del festejo", 9000)
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val pulso = if (reducido) .5f else (sin(mar.value * vueltaVerano) + 1f) / 2f
        solVerano(Offset(w * .82f, h * .16f), 18.dp.toPx(), giro.value, pulso, false)
        burbujasVerano(burbujas.value, reducido, 12, .4f)
        olaVerano(0f, w, h * .86f, 4.dp.toPx(), w * .4f, mar.value, turquesaVerano.copy(alpha = .35f), h, blancoVerano.copy(alpha = .6f))
        olaVerano(0f, w, h * .92f, 3.dp.toPx(), w * .3f, -mar.value, marVerano.copy(alpha = .35f), h)
    }
}
