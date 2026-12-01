package com.example.dinex.ui.temporada

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dinex.DinexThemeState
import com.example.dinex.LocalDinexReducedMotion
import com.example.dinex.t
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

// Mascota Dinex dibujada en 2D: billetera turquesa con chullo, audífonos y billetes.
// Todo se dibuja en una caja de 100 x 100 unidades que se escala al tamaño pedido.

private val cuerpoClaro = Color(0xFF7DE8EC)
private val cuerpoMedio = Color(0xFF2CC6CF)
private val cuerpoOscuro = Color(0xFF138A93)
private val piernaMascota = Color(0xFF17656D)
private val irisMascota = Color(0xFF0E5964)
private val tintaMascota = Color(0xFF10303A)
private val rojoLana = Color(0xFFD7262E)
private val rojoLanaOscuro = Color(0xFF9E161D)
private val blancoLana = Color(0xFFFFF6EA)
private val verdeLana = Color(0xFF23805A)
private val billeteClaro = Color(0xFFA6E45F)
private val billeteOscuro = Color(0xFF5DBB3A)
private val guanteMascota = Color(0xFFFDFDFD)
private val bordeGuante = Color(0xFFCAD5DA)
private val grisAudifono = Color(0xFF2E3A44)
private val cianAudifono = Color(0xFF4FE3EA)
private val bocaMascota = Color(0xFF7A1F2B)
private val lenguaMascota = Color(0xFFFF7A8A)
private val vueltaMascota = (2.0 * PI).toFloat()
private const val CICLO_MASCOTA = 12f

private class Lienzo(val ox: Float, val oy: Float, val k: Float) {
    fun p(x: Float, y: Float) = Offset(ox + x * k, oy + y * k)
    fun s(w: Float, h: Float) = Size(w * k, h * k)
    fun d(v: Float) = v * k
}

private class Trazo(private val l: Lienzo) {
    val path = Path()
    fun m(x: Float, y: Float) = path.moveTo(l.ox + x * l.k, l.oy + y * l.k)
    fun a(x: Float, y: Float) = path.lineTo(l.ox + x * l.k, l.oy + y * l.k)
    fun q(cx: Float, cy: Float, x: Float, y: Float) =
        path.quadraticTo(l.ox + cx * l.k, l.oy + cy * l.k, l.ox + x * l.k, l.oy + y * l.k)
    fun c(c1x: Float, c1y: Float, c2x: Float, c2y: Float, x: Float, y: Float) =
        path.cubicTo(l.ox + c1x * l.k, l.oy + c1y * l.k, l.ox + c2x * l.k, l.oy + c2y * l.k, l.ox + x * l.k, l.oy + y * l.k)
    fun z() = path.close()
}

private fun Lienzo.trazo(dibujo: Trazo.() -> Unit): Path = Trazo(this).apply(dibujo).path

private fun suave(x: Float): Float { val v = x.coerceIn(0f, 1f); return v * v * (3f - 2f * v) }

// Parpadeos en momentos fijos del ciclo; uno es doble para que se vea natural.
private fun parpadeo(s: Float): Float {
    listOf(2.1f, 6.6f, 6.86f, 10.3f).forEach { inicio ->
        val d = s - inicio
        if (d in 0f..0.18f) return 1f - abs(d - .09f) / .09f
    }
    return 0f
}

private val miradas = listOf(
    0f to Offset(0f, 0f), 1.6f to Offset(0f, 0f), 2f to Offset(1f, -.3f), 3.8f to Offset(1f, -.3f),
    4.2f to Offset(-1f, .1f), 5.8f to Offset(-1f, .1f), 6.2f to Offset(0f, 0f), 8.2f to Offset(0f, 0f),
    8.6f to Offset(.2f, .9f), 9.6f to Offset(.2f, .9f), 10f to Offset(0f, 0f), 12f to Offset(0f, 0f),
)

private fun mirada(s: Float): Offset {
    for (i in 0 until miradas.lastIndex) {
        val (t0, a) = miradas[i]
        val (t1, b) = miradas[i + 1]
        if (s in t0..t1) {
            val f = suave((s - t0) / (t1 - t0))
            return a + (b - a) * f
        }
    }
    return Offset.Zero
}

private class Pose(
    val s: Float, val salto: Float, val giro: Float, val parpadeo: Float, val mirada: Offset,
    val brazo: Float, val boca: Float, val vaiven: Float, val saludo: Float = 0f,
)

private fun pose(s: Float, hablando: Boolean, feliz: Boolean, reducido: Boolean): Pose {
    if (reducido) return Pose(0f, 0f, 0f, 0f, Offset.Zero, 0f, if (hablando) .6f else .35f, 0f)
    val ritmo = if (feliz) 1.2f else 2.4f
    val salto = if (feliz) -abs(sin(s * vueltaMascota / ritmo)) * 3.2f else sin(s * vueltaMascota / ritmo) * 1.1f
    val giro = sin(s * vueltaMascota / 4f) * 2.5f
    // Cada 12 s levanta el pulgar tres veces; el resto del tiempo lo mueve poquito.
    val brazo = if (s < 1.3f || feliz) sin(s * vueltaMascota / .43f) * 12f else sin(s * vueltaMascota / 3f) * 3f
    val boca = when {
        hablando -> .25f + .75f * abs(sin(s * PI.toFloat() * 6.5f)) * (.6f + .4f * abs(sin(s * 2.3f)))
        feliz -> .85f
        else -> .35f
    }
    // Entre los segundos 4.6 y 6.4 levanta la otra mano y saluda.
    val saludo = if (feliz) -50f + sin(s * vueltaMascota / .45f) * 10f
    else if (s in 4.6f..6.4f) -suave((s - 4.6f) / .3f) * suave((6.4f - s) / .3f) * (55f + sin(s * vueltaMascota / .45f) * 10f)
    else sin(s * vueltaMascota / 3.4f) * 2f
    return Pose(s, salto, giro, parpadeo(s), mirada(s), brazo, boca, sin(s * vueltaMascota / 2.4f), saludo)
}

@Composable
private fun tiempoMascota(): State<Float> =
    if (LocalDinexReducedMotion.current) remember { mutableFloatStateOf(0f) }
    else rememberInfiniteTransition(label = "mascota Dinex")
        .animateFloat(0f, CICLO_MASCOTA, infiniteRepeatable(tween((CICLO_MASCOTA * 1000).toInt(), easing = LinearEasing)), label = "tiempo")

@Composable
fun MascotaDinex(
    modifier: Modifier = Modifier,
    temporada: Temporada? = LocalDinexTemporada.current,
    hablando: Boolean = false,
    feliz: Boolean = false,
    descripcion: String? = null,
) {
    val reducido = LocalDinexReducedMotion.current
    val tiempo = tiempoMascota()
    val semantica = if (descripcion != null) Modifier.semantics { contentDescription = descripcion } else Modifier
    Canvas(modifier.then(semantica)) {
        val lado = min(size.width, size.height)
        val l = Lienzo((size.width - lado) / 2f, (size.height - lado) / 2f, lado / 100f)
        dibujarMascota(l, pose(tiempo.value, hablando, feliz, reducido), temporada)
    }
}

private fun DrawScope.gorroFiesta(l: Lienzo) {
    // La base descansa sobre la cabeza y deja libres los ojos.
    val cono = l.trazo { m(57f, 5f); q(63f, 17f, 70f, 31f); q(54f, 29f, 37f, 33f); z() }
    drawPath(cono, Brush.linearGradient(listOf(Color(0xFF6E294C), Color(0xFFD57690), Color(0xFF8D3659)), l.p(39f, 10f), l.p(70f, 33f)))
    clipPath(cono) {
        repeat(5) { i ->
            val y = 12f + i * 5f
            drawLine(Color(0xFFFFE5B3).copy(alpha = .48f), l.p(40f, y + 9f), l.p(70f, y - 4f), l.d(1.2f))
        }
        drawPath(l.trazo { m(57f, 8f); q(55f, 21f, 45f, 31f) }, Color.White.copy(alpha = .24f), style = Stroke(l.d(1.2f)))
    }
    drawPath(cono, Color(0xFF6A2D4C).copy(alpha = .65f), style = Stroke(l.d(.7f)))
    val banda = l.trazo { m(37f, 32f); q(53f, 28f, 70f, 30f); a(72f, 34f); q(53f, 32f, 37f, 36f); z() }
    drawPath(banda, Brush.verticalGradient(listOf(Color(0xFFFFE4AA), Color(0xFFC99B50), Color(0xFF9D7139)), l.p(0f, 29f).y, l.p(0f, 36f).y))
    drawPath(l.trazo { m(38f, 32f); q(53f, 29f, 69f, 31f) }, Color.White.copy(alpha = .6f), style = Stroke(l.d(.7f)))
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFFAED), Color(0xFFE6C98E), Color(0xFFC39958)),
        center = l.p(55.5f, 2.5f), radius = l.d(5f)), l.d(4.8f), l.p(57f, 4f))
    repeat(8) { i ->
        val a = vueltaMascota * i / 8f
        drawCircle(Color(0xFFFFF1D8).copy(alpha = .8f), l.d(1.15f), l.p(57f + cos(a) * 3.6f, 4f + sin(a) * 3.6f))
    }
}

private fun DrawScope.regaloFiesta(l: Lienzo) {
    drawRoundRect(Color.Black.copy(alpha = .13f), l.p(72f, 81f), l.s(19f, 3f), CornerRadius(l.d(1.5f)))
    drawRoundRect(Brush.linearGradient(listOf(Color(0xFF4D8D81), Color(0xFFA4D2B8), Color(0xFF5B9F91)), l.p(72f, 68f), l.p(90f, 82f)),
        l.p(72f, 68f), l.s(18f, 14f), CornerRadius(l.d(2f)))
    drawRect(Brush.horizontalGradient(listOf(Color(0xFFB88D4A), Color(0xFFFFE5A7), Color(0xFFBB8C48))), l.p(79.5f, 68f), l.s(3f, 14f))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFF9E4AF), Color(0xFFD2A45B))), l.p(71f, 67f), l.s(20f, 4f), CornerRadius(l.d(1.2f)))
    drawRect(Color(0xFFFFF0C6), l.p(79.5f, 67f), l.s(3f, 4f))
    drawPath(l.trazo { m(81f, 68f); c(75f, 67f, 75f, 61f, 79f, 62f); q(82f, 63f, 81f, 68f); z() },
        Brush.linearGradient(listOf(Color(0xFFFFEDC2), Color(0xFFC99A55))))
    drawPath(l.trazo { m(81f, 68f); c(87f, 67f, 88f, 61f, 84f, 62f); q(81f, 63f, 81f, 68f); z() },
        Brush.linearGradient(listOf(Color(0xFFFFEDC2), Color(0xFFC99A55))))
    drawCircle(Color(0xFFFFF1CE), l.d(1.2f), l.p(81f, 67f))
}

private fun DrawScope.dibujarMascota(l: Lienzo, p: Pose, temporada: Temporada?) {
    drawOval(Brush.radialGradient(listOf(Color.Black.copy(alpha = .3f), Color.Transparent), center = l.p(50f, 95f), radius = l.d(22f + p.salto * .4f)),
        l.p(28f - p.salto * .4f, 92f), l.s(44f + p.salto * .8f, 6f))
    withTransform({
        translate(0f, l.d(p.salto))
        rotate(p.giro, l.p(50f, 90f))
    }) {
        if (temporada == Temporada.HALLOWEEN) capaHalloween(l, p)
        piernas(l)
        billetes(l, p)
        brazoDerecho(l, p, temporada)
        cuerpo(l)
        cara(l, p, temporada)
        audifonos(l)
        when (temporada) {
            Temporada.NAVIDAD -> gorroNavidad(l, p)
            Temporada.HALLOWEEN -> sombreroBruja(l, p)
            Temporada.VERANO -> sombreroPaja(l, p)
            Temporada.CUMPLEANOS -> gorroFiesta(l)
            else -> chullo(l, p)
        }
        if (temporada == Temporada.FIESTAS_PATRIAS) escarapela(l, p)
        if (temporada == Temporada.SAN_VALENTIN) ramoDeRosas(l, p) else brazoPulgar(l, p)
        if (temporada == Temporada.CUMPLEANOS) regaloFiesta(l)
        if (temporada == Temporada.VERANO) lentesDeSol(l, p)
    }
    when (temporada) {
        Temporada.SAN_VALENTIN -> corazonesFlotando(l, p)
        Temporada.NAVIDAD -> coposMascota(l, p)
        Temporada.CUMPLEANOS -> confetiMascotaCumpleanos(l, p)
        else -> Unit
    }
}

// Confeti pequeño alrededor del regalo y del gorro; con movimiento reducido queda quieto.
private fun DrawScope.confetiMascotaCumpleanos(l: Lienzo, p: Pose) {
    repeat(9) { i ->
        val x = when (i % 3) { 0 -> 8f + i * 2f; 1 -> 78f + i * 1.2f; else -> 27f + i * 5f }
        val y = when (i % 3) { 0 -> 26f + i * 5f; 1 -> 13f + i * 7f; else -> 3f + i * 3f }
        val dy = sin(p.s * .7f + i) * 1.2f
        val color = when (i % 3) { 0 -> Color(0xFFD7AD62); 1 -> Color(0xFFB96383); else -> Color(0xFF8BBEAA) }
        if (i % 2 == 0) drawCircle(color.copy(alpha = .75f), l.d(1.2f), l.p(x, y + dy))
        else drawLine(color.copy(alpha = .72f), l.p(x, y + dy), l.p(x + 2f, y + dy + 3f), l.d(1f), StrokeCap.Round)
    }
}

// Pierna con luz al centro para que se vea redonda.
private fun DrawScope.piernas(l: Lienzo) {
    listOf(37f, 56f).forEach { x ->
        drawRoundRect(
            Brush.horizontalGradient(listOf(Color(0xFF0E4B52), Color(0xFF23848C), Color(0xFF0E4B52)), l.p(x, 0f).x, l.p(x + 7f, 0f).x),
            l.p(x, 74f), l.s(7f, 13f), CornerRadius(l.d(3f)),
        )
        // Zapatilla: suela blanca, capellada turquesa y pasadores.
        drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFD5DEE3)), l.p(0f, 86f).y, l.p(0f, 92f).y),
            l.p(x - 5.5f, 85.5f), l.s(16.5f, 6.8f), CornerRadius(l.d(3.4f)))
        drawLine(Color(0xFF9AA9B2), l.p(x - 4.5f, 91.7f), l.p(x + 10f, 91.7f), l.d(.9f), StrokeCap.Round)
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF2FB3BC), cuerpoOscuro, Color(0xFF0D6870)), l.p(0f, 82.5f).y, l.p(0f, 89f).y),
            l.p(x - 4.5f, 82.5f), l.s(12.5f, 6.2f), CornerRadius(l.d(3f)))
        drawRoundRect(Color.White, l.p(x - 1.8f, 82.8f), l.s(5.6f, 3.6f), CornerRadius(l.d(1.6f)))
        repeat(2) { i -> drawLine(Color(0xFF9AA9B2), l.p(x - 1f, 83.8f + i * 1.3f), l.p(x + 3f, 83.8f + i * 1.3f), l.d(.4f)) }
        drawLine(Color.White.copy(alpha = .5f), l.p(x + 4.5f, 84f), l.p(x + 7f, 84.6f), l.d(.6f), StrokeCap.Round)
    }
}

private fun DrawScope.billete(l: Lienzo, x: Float, y: Float, color: Color, oscuro: Color) {
    drawRoundRect(Brush.linearGradient(listOf(color, oscuro), l.p(x, y), l.p(x + 30f, y + 16f)),
        l.p(x, y), l.s(31f, 16.5f), CornerRadius(l.d(2.2f)))
    drawRoundRect(Color.White.copy(alpha = .4f), l.p(x + 2f, y + 2f), l.s(27f, 12.5f), CornerRadius(l.d(1.5f)), style = Stroke(l.d(.5f)))
    drawCircle(oscuro.copy(alpha = .8f), l.d(3.2f), l.p(x + 15.5f, y + 8.2f), style = Stroke(l.d(.8f)))
    drawLine(oscuro.copy(alpha = .6f), l.p(x + 4f, y + 12.5f), l.p(x + 9f, y + 12.5f), l.d(.6f))
}

private fun DrawScope.billetes(l: Lienzo, p: Pose) {
    val aleteo = p.vaiven * 2f
    rotate(12f + aleteo, l.p(64f, 36f)) { billete(l, 46f, 22f, billeteOscuro, Color(0xFF3E8E28)) }
    rotate(24f - aleteo, l.p(66f, 36f)) { billete(l, 50f, 20.5f, billeteClaro, billeteOscuro) }
}

private fun DrawScope.cuerpo(l: Lienzo) {
    val esquina = CornerRadius(l.d(10f))
    // Grosor de la billetera: un lado más oscuro para dar volumen.
    drawRoundRect(Color(0xFF0B6169), l.p(24.2f, 36.6f), l.s(56f, 44f), esquina)
    drawRoundRect(
        Brush.radialGradient(listOf(Color(0xFF9AF3F4), Color(0xFF3ED0D8), Color(0xFF1A9CA6), Color(0xFF117A83)),
            center = l.p(36f, 40f), radius = l.d(66f)),
        l.p(22f, 34f), l.s(56f, 44f), esquina,
    )
    // Sombra del gorro sobre la billetera.
    drawRect(Brush.verticalGradient(listOf(Color(0xFF07474E).copy(alpha = .5f), Color.Transparent), l.p(0f, 44f).y, l.p(0f, 51f).y),
        l.p(22.3f, 44f), l.s(55.4f, 7f))
    // Costura y brillo de plástico.
    drawRoundRect(Color.White.copy(alpha = .32f), l.p(25f, 37.5f), l.s(50f, 37.5f), CornerRadius(l.d(8f)),
        style = Stroke(l.d(.55f), pathEffect = PathEffect.dashPathEffect(floatArrayOf(l.d(1.6f), l.d(1.1f)))))
    drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = .7f), Color.White.copy(alpha = 0f)), l.p(0f, 46f).y, l.p(0f, 68f).y),
        l.p(25.6f, 46f), l.s(3f, 22f), CornerRadius(l.d(1.5f)))
    drawRoundRect(Color.White.copy(alpha = .22f), l.p(30f, 72.5f), l.s(22f, 1.6f), CornerRadius(l.d(.8f)))
    drawRoundRect(Color(0xFF0A5A62).copy(alpha = .85f), l.p(22f, 34f), l.s(56f, 44f), esquina, style = Stroke(l.d(.8f)))
    // Broche con relieve.
    drawRoundRect(Color(0xFF0A535A), l.p(71.6f, 55.6f), l.s(11f, 10f), CornerRadius(l.d(3f)))
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF1FA7B0), Color(0xFF0E6C74)), l.p(0f, 55f).y, l.p(0f, 65f).y),
        l.p(71f, 55f), l.s(11f, 10f), CornerRadius(l.d(3f)))
    drawCircle(Brush.radialGradient(listOf(Color.White, cianAudifono, Color(0xFF16A9B3)), center = l.p(76.8f, 59.2f), radius = l.d(3f)),
        l.d(2.3f), l.p(77.5f, 60f))
    // Barras de ahorro con sombrita.
    listOf(3f, 5f, 7.5f).forEachIndexed { i, alto ->
        drawRoundRect(Color(0xFF0A5A62).copy(alpha = .35f), l.p(56.5f + i * 3.6f, 74.5f - alto), l.s(2.6f, alto), CornerRadius(l.d(.8f)))
        drawRoundRect(Color.White.copy(alpha = .95f), l.p(56f + i * 3.6f, 74f - alto), l.s(2.6f, alto), CornerRadius(l.d(.8f)))
    }
}

private fun DrawScope.cara(l: Lienzo, p: Pose, temporada: Temporada?) {
    val mejilla = if (temporada == Temporada.SAN_VALENTIN) Color(0xFFFF6F91) else Color(0xFFFF8FA3)
    listOf(32.5f, 67.5f).forEach { x ->
        drawOval(Brush.radialGradient(listOf(mejilla.copy(alpha = .6f), mejilla.copy(alpha = 0f)), center = l.p(x, 58f), radius = l.d(4.6f)),
            l.p(x - 4.6f, 55.4f), l.s(9.2f, 5.2f))
    }
    listOf(40f, 60f).forEach { x ->
        val alto = 14.5f * (1f - p.parpadeo * .92f)
        val ojo = l.trazo {
            m(x - 6.3f, 50f)
            c(x - 6.3f, 50f - alto * .72f, x + 6.3f, 50f - alto * .72f, x + 6.3f, 50f)
            c(x + 6.3f, 50f + alto * .72f, x - 6.3f, 50f + alto * .72f, x - 6.3f, 50f)
            z()
        }
        drawPath(ojo, Brush.radialGradient(listOf(Color.White, Color(0xFFEAF4F6), Color(0xFFC6D8DD)), center = l.p(x - 1f, 48.5f), radius = l.d(8f)))
        clipPath(ojo) {
            val centro = l.p(x + p.mirada.x * 2f, 50.5f + p.mirada.y * 2f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF4FC3CD), Color(0xFF17717B), Color(0xFF0A3A42)),
                center = centro + Offset(0f, l.d(1.8f)), radius = l.d(5.2f)), l.d(4.7f), centro)
            drawCircle(Color(0xFF03161B), l.d(2.6f), centro)
            drawCircle(Color.White, l.d(1.5f), centro + Offset(-l.d(1.5f), -l.d(1.7f)))
            drawCircle(Color.White.copy(alpha = .85f), l.d(.7f), centro + Offset(l.d(1.5f), l.d(1.4f)))
            // Sombra del párpado de arriba.
            drawRect(Brush.verticalGradient(listOf(Color(0xFF2A4A55).copy(alpha = .35f), Color.Transparent), l.p(0f, 42f).y, l.p(0f, 47f).y),
                l.p(x - 7f, 42f), l.s(14f, 5f))
        }
        drawPath(ojo, Color(0xFF0B2E36), style = Stroke(l.d(.9f)))
        drawPath(l.trazo { m(x - 5.5f, 47.5f - alto * .45f); q(x, 50f - alto * .78f, x + 5.5f, 47.5f - alto * .45f) },
            Color(0xFF0B2E36), style = Stroke(l.d(1.3f), cap = StrokeCap.Round))
    }
    val abre = p.boca * 4.5f
    val boca = l.trazo {
        m(43.5f, 60f)
        q(50f, 61.6f, 56.5f, 60f)
        q(55.5f, 63f + abre, 50f, 63.6f + abre)
        q(44.5f, 63f + abre, 43.5f, 60f)
        z()
    }
    drawPath(boca, Brush.verticalGradient(listOf(Color(0xFF4A0E18), bocaMascota), l.p(0f, 60f).y, l.p(0f, 64f + abre).y))
    clipPath(boca) {
        drawOval(Brush.verticalGradient(listOf(Color(0xFFFF9AA6), Color(0xFFE85A6E)), l.p(0f, 61.6f + abre * .55f).y, l.p(0f, 65f + abre).y),
            l.p(46.5f, 61.6f + abre * .55f), l.s(7f, 2.6f + abre * .35f))
        drawRect(Color.White, l.p(44f, 59f), l.s(12f, 1.8f))
    }
    drawPath(boca, Color(0xFF3A0810).copy(alpha = .7f), style = Stroke(l.d(.6f)))
    if (temporada == Temporada.HALLOWEEN) {
        listOf(46.2f, 52.2f).forEach { x ->
            drawPath(l.trazo { m(x, 60.4f); a(x + 1.6f, 60.6f); a(x + .8f, 62.9f); z() }, Color.White)
        }
    }
}

private fun DrawScope.copaAudifono(l: Lienzo, c: Offset, r: Float) {
    drawCircle(Brush.radialGradient(listOf(Color(0xFF5B6B78), Color(0xFF2E3A44), Color(0xFF151C22)),
        center = l.p(c.x - r * .35f, c.y - r * .35f), radius = l.d(r * 1.4f)), l.d(r), l.p(c.x, c.y))
    drawCircle(cianAudifono.copy(alpha = .3f), l.d(r * .6f), l.p(c.x, c.y), style = Stroke(l.d(2.2f)))
    drawCircle(cianAudifono, l.d(r * .58f), l.p(c.x, c.y), style = Stroke(l.d(1.1f)))
    drawCircle(Color.White.copy(alpha = .35f), l.d(r * .2f), l.p(c.x - r * .45f, c.y - r * .45f))
}

private fun DrawScope.audifonos(l: Lienzo) {
    drawArc(Color(0xFF1B242B), 180f, 180f, false, l.p(21f, 25f), l.s(58f, 42f), style = Stroke(l.d(3f)))
    drawArc(Color(0xFF55636E), 190f, 70f, false, l.p(21.6f, 25.6f), l.s(56.8f, 40.8f), style = Stroke(l.d(.8f)))
    copaAudifono(l, Offset(22f, 51f), 6.6f)
    copaAudifono(l, Offset(78.5f, 46f), 5.4f)
    drawPath(l.trazo { m(21f, 56f); q(23f, 66f, 35.5f, 65.5f) }, Color(0xFF1B242B), style = Stroke(l.d(1.5f), cap = StrokeCap.Round))
    drawCircle(cianAudifono.copy(alpha = .35f), l.d(3f), l.p(36.5f, 65.4f))
    drawCircle(cianAudifono, l.d(1.8f), l.p(36.5f, 65.4f))
}

private fun DrawScope.trenza(l: Lienzo, x: Float, oscila: Float) {
    rotate(oscila, l.p(x, 42f)) {
        repeat(7) { i ->
            val y = 42f + i * 3.6f
            val color = if (i % 2 == 0) blancoLana else rojoLana
            val sombra = if (i % 2 == 0) Color(0xFFD9CBB8) else rojoLanaOscuro
            drawOval(Brush.radialGradient(listOf(color, sombra), center = l.p(x - .8f, y + 1.4f), radius = l.d(3.2f)),
                l.p(x - 2.3f + (if (i % 2 == 0) -.3f else .3f), y), l.s(4.6f, 4.6f))
        }
        repeat(9) { i ->
            val dx = (i - 4) * .7f
            drawLine(if (i % 3 == 0) rojoLanaOscuro else rojoLana, l.p(x, 67f), l.p(x + dx, 74.5f - abs(i - 4) * .3f), l.d(.8f), StrokeCap.Round)
        }
        drawRoundRect(blancoLana, l.p(x - 2.4f, 66f), l.s(4.8f, 2f), CornerRadius(l.d(1f)))
    }
}

// Pompón de lana: muchas hebras que salen del centro.
private fun DrawScope.pompon(l: Lienzo, centro: Offset, radio: Float, color: Color, brillo: Color) {
    val oscuro = if (color == Color.White) Color(0xFFCAD6DC) else rojoLanaOscuro
    drawCircle(Brush.radialGradient(listOf(color, oscuro), center = l.p(centro.x - radio * .3f, centro.y - radio * .3f), radius = l.d(radio * 1.3f)),
        l.d(radio * .95f), l.p(centro.x, centro.y))
    // Bolitas de lana en el borde para que se vea esponjoso, no con puntas.
    repeat(16) { i ->
        val a = vueltaMascota * i / 16f
        val r = radio * (.3f + (i % 3) * .04f)
        val c = Offset(centro.x + cos(a) * radio * .78f, centro.y + sin(a) * radio * .78f)
        drawCircle(Brush.radialGradient(listOf(color, oscuro), center = l.p(c.x - r * .3f, c.y - r * .4f), radius = l.d(r * 1.5f)),
            l.d(r), l.p(c.x, c.y))
    }
    repeat(24) { i ->
        val a = vueltaMascota * i / 24f + .13f
        val tono = if (i % 3 == 0) oscuro.copy(alpha = .6f) else brillo.copy(alpha = .35f)
        drawLine(tono, l.p(centro.x + cos(a) * radio * .35f, centro.y + sin(a) * radio * .35f),
            l.p(centro.x + cos(a) * radio * .8f, centro.y + sin(a) * radio * .8f), l.d(.5f), StrokeCap.Round)
    }
    drawCircle(brillo.copy(alpha = .45f), l.d(radio * .3f), l.p(centro.x - radio * .3f, centro.y - radio * .35f))
}

private fun DrawScope.llamita(l: Lienzo, x: Float, y: Float, color: Color) {
    drawOval(color, l.p(x - 2.2f, y - 1f), l.s(4.4f, 2.4f))
    drawLine(color, l.p(x + 1.6f, y - .4f), l.p(x + 2.2f, y - 3.6f), l.d(.9f), StrokeCap.Round)
    drawOval(color, l.p(x + 1.5f, y - 4.4f), l.s(2f, 1.3f))
    drawLine(color, l.p(x + 2f, y - 4.4f), l.p(x + 2f, y - 5.2f), l.d(.4f))
    listOf(-1.6f, -.6f, .8f, 1.6f).forEach { dx -> drawLine(color, l.p(x + dx, y + .8f), l.p(x + dx, y + 2.6f), l.d(.5f)) }
}

private fun DrawScope.chullo(l: Lienzo, p: Pose) {
    trenza(l, 25.5f, p.vaiven * 5f)
    trenza(l, 74.5f, -p.vaiven * 5f)
    val domo = l.trazo { m(19f, 44f); c(19f, 21f, 35f, 12f, 50f, 12f); c(65f, 12f, 81f, 21f, 81f, 44f); z() }
    drawPath(domo, Brush.radialGradient(listOf(Color(0xFFF45B5F), rojoLana, rojoLanaOscuro, Color(0xFF6E0F14)),
        center = l.p(40f, 18f), radius = l.d(40f)))
    clipPath(domo) {
        // Textura de punto: filas de "v" pequeñitas.
        var fila = 0
        var y = 14f
        while (y < 36f) {
            var x = 18f + (fila % 2) * 1.6f
            while (x < 82f) {
                drawLine(Color(0xFF7A0F15).copy(alpha = .28f), l.p(x, y), l.p(x + .8f, y + 1.3f), l.d(.45f))
                drawLine(Color(0xFF7A0F15).copy(alpha = .28f), l.p(x + .8f, y + 1.3f), l.p(x + 1.6f, y), l.d(.45f))
                x += 3.2f
            }
            y += 2.2f; fila++
        }
        // Franja blanca con llamitas.
        drawRect(blancoLana, l.p(18f, 24.5f), l.s(64f, 7.5f))
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFB9A88F).copy(alpha = .4f)), l.p(0f, 24.5f).y, l.p(0f, 32f).y),
            l.p(18f, 24.5f), l.s(64f, 7.5f))
        repeat(5) { i -> llamita(l, 26f + i * 12f, 29f, rojoLana) }
        drawPath(l.trazo {
            m(18f, 34f)
            repeat(17) { i -> a(18f + (i + 1) * 4f, if (i % 2 == 0) 32.6f else 34f) }
        }, verdeLana, style = Stroke(l.d(1f)))
        repeat(6) { i -> drawCircle(blancoLana, l.d(.9f), l.p(30f + i * 8f, 19f + abs(i - 2.5f) * 1.1f)) }
    }
    drawPath(domo, Color(0xFF5E0B10).copy(alpha = .6f), style = Stroke(l.d(.7f)))
    // Puño doblado con volumen y rombos.
    drawRoundRect(Color(0xFF8E7E6A).copy(alpha = .5f), l.p(18f, 37.4f), l.s(64f, 8.5f), CornerRadius(l.d(3f)))
    drawRoundRect(Brush.verticalGradient(listOf(Color.White, blancoLana, Color(0xFFE2D3BE)), l.p(0f, 36f).y, l.p(0f, 44.5f).y),
        l.p(18f, 36f), l.s(64f, 8.5f), CornerRadius(l.d(3f)))
    repeat(32) { i -> drawLine(Color(0xFFCBB89E).copy(alpha = .5f), l.p(19f + i * 2f, 36.6f), l.p(19f + i * 2f, 43.8f), l.d(.35f)) }
    repeat(7) { i ->
        val cx = 23f + i * 9f
        drawPath(l.trazo { m(cx, 37.6f); a(cx + 2.3f, 40.2f); a(cx, 42.8f); a(cx - 2.3f, 40.2f); z() },
            if (i % 2 == 0) rojoLana else verdeLana)
        drawCircle(Color.White.copy(alpha = .8f), l.d(.5f), l.p(cx, 40.2f))
    }
    val rebote = abs(p.vaiven) * 1.6f
    pompon(l, Offset(41f + p.vaiven, 9.5f - rebote), 7f, rojoLana, Color.White)
}

private fun DrawScope.gorroNavidad(l: Lienzo, p: Pose) {
    val punta = Offset(87f + p.vaiven * 1.5f, 31f + abs(p.vaiven) * 1.2f)
    val gorro = l.trazo {
        m(19f, 42f)
        c(21f, 18f, 48f, 6f, 70f, 12f)
        q(84f, 16f, punta.x, punta.y)
        q(78f, 22f, 69f, 22f)
        c(76f, 29f, 80f, 35f, 81f, 42f)
        z()
    }
    drawPath(gorro, Brush.verticalGradient(listOf(Color(0xFFF0414A), Color(0xFFC62828), Color(0xFF8E1219)), l.p(0f, 8f).y, l.p(0f, 42f).y))
    drawPath(l.trazo { m(32f, 22f); q(44f, 13f, 60f, 13f) }, Color.White.copy(alpha = .3f), style = Stroke(l.d(1.6f), cap = StrokeCap.Round))
    drawRoundRect(Color.White, l.p(17f, 36f), l.s(66f, 9f), CornerRadius(l.d(4.5f)))
    repeat(13) { i -> drawCircle(Color.White, l.d(2.3f), l.p(19.5f + i * 5f, 36.8f + (i % 2) * .6f)) }
    drawRoundRect(Color(0xFFD8E2E8), l.p(18f, 42.6f), l.s(64f, 2f), CornerRadius(l.d(1f)))
    // Acebo en la banda.
    drawOval(Color(0xFF2E7D32), l.p(24f, 36.5f), l.s(6f, 3f))
    drawOval(Color(0xFF388E3C), l.p(29f, 35.5f), l.s(6f, 3f))
    drawCircle(Color(0xFFE53935), l.d(1.3f), l.p(29.5f, 38.6f))
    drawCircle(Color(0xFFE53935), l.d(1.3f), l.p(31.6f, 39.3f))
    pompon(l, punta, 5.2f, Color.White, Color.White)
    drawCircle(Color(0xFFE3EEF3), l.d(2.2f), l.p(punta.x + 1.2f, punta.y + 1.4f))
}

private fun DrawScope.sombreroBruja(l: Lienzo, p: Pose) {
    val doblez = p.vaiven * 2f
    drawOval(Color(0xFF2A1445), l.p(12f, 36f), l.s(76f, 11f))
    drawOval(Color(0xFF4A2380), l.p(14f, 36.5f), l.s(72f, 8.5f))
    val cono = l.trazo {
        m(30f, 41f); a(70f, 41f)
        q(64f, 22f, 62f, 13f)
        q(61f, 4f, 72f + doblez, 3f)
        q(57f, 3f, 52f, 13f)
        q(41f, 27f, 30f, 41f)
        z()
    }
    drawPath(cono, Brush.verticalGradient(listOf(Color(0xFF6A35B0), Color(0xFF3D1C6B)), l.p(0f, 3f).y, l.p(0f, 41f).y))
    drawPath(l.trazo { m(31f, 40f); a(69.5f, 40f); a(67f, 33f); a(36.5f, 33f); z() }, Color(0xFFFF8C1A))
    drawRect(Color(0xFFFFD54F), l.p(46f, 33.4f), l.s(8f, 6.2f), style = Stroke(l.d(1.2f)))
    val brillo = .5f + .5f * sin(p.s * vueltaMascota / 1.5f)
    listOf(Offset(44f, 22f), Offset(57f, 27f)).forEachIndexed { i, c ->
        val r = 1.6f + (if (i == 0) brillo else 1f - brillo) * 1f
        drawLine(Color(0xFFFFE082), l.p(c.x - r, c.y), l.p(c.x + r, c.y), l.d(.6f))
        drawLine(Color(0xFFFFE082), l.p(c.x, c.y - r), l.p(c.x, c.y + r), l.d(.6f))
    }
}

private fun DrawScope.capaHalloween(l: Lienzo, p: Pose) {
    val ola = p.vaiven * 2.5f
    val capa = l.trazo {
        m(25f, 40f)
        c(15f, 55f, 12f, 72f, 9f, 85f + ola)
        q(30f, 80f - ola, 50f, 85f)
        q(70f, 80f + ola, 91f, 85f - ola)
        c(88f, 72f, 85f, 55f, 75f, 40f)
        z()
    }
    drawPath(capa, Color(0xFF3A1560))
    drawPath(capa, Color(0xFFFF8C1A), style = Stroke(l.d(1.1f)))
    drawPath(l.trazo { m(24f, 41f); a(13f, 30f); a(30f, 37f); z() }, Color(0xFF5B2496))
    drawPath(l.trazo { m(76f, 41f); a(87f, 30f); a(70f, 37f); z() }, Color(0xFF5B2496))
}

private fun DrawScope.sombreroPaja(l: Lienzo, p: Pose) {
    rotate(-4f + p.vaiven * 1.5f, l.p(50f, 38f)) {
        drawOval(Color(0xFFD9AE52), l.p(8f, 31f), l.s(84f, 14f))
        drawOval(Color(0xFFF0CF7A), l.p(10f, 31.5f), l.s(80f, 11.5f))
        repeat(9) { i ->
            val x = 16f + i * 8.5f
            drawLine(Color(0xFFC99A3E).copy(alpha = .55f), l.p(x, 33.5f), l.p(x + 3f, 41f), l.d(.5f))
        }
        val copa = l.trazo { m(29f, 38f); c(29f, 15f, 71f, 15f, 71f, 38f); z() }
        drawPath(copa, Brush.verticalGradient(listOf(Color(0xFFF7DC8F), Color(0xFFE3B95C)), l.p(0f, 18f).y, l.p(0f, 38f).y))
        drawPath(l.trazo { m(29.4f, 33f); q(50f, 30f, 70.6f, 33f); a(70.9f, 37.5f); q(50f, 34.5f, 29.1f, 37.5f); z() }, Color(0xFFFF7043))
        // Flor de hibisco.
        val flor = Offset(64f, 33f)
        repeat(5) { i ->
            val a = vueltaMascota * i / 5f + p.s * .2f
            drawCircle(Color(0xFFFF4F7B), l.d(2.4f), l.p(flor.x + cos(a) * 2.4f, flor.y + sin(a) * 2.4f))
        }
        drawCircle(Color(0xFFFFD54F), l.d(1.3f), l.p(flor.x, flor.y))
    }
}

private fun DrawScope.lentesDeSol(l: Lienzo, p: Pose) {
    // Cada ciclo baja los lentes y espía por encima.
    val baja = if (p.s in 7f..9.2f) suave((p.s - 7f) / .35f) * suave((9.2f - p.s) / .35f) else 0f
    val y = 44.5f + baja * 6.5f
    listOf(32.5f, 52f).forEach { x ->
        drawRoundRect(Color(0xFF15202A), l.p(x, y), l.s(15.5f, 10.5f), CornerRadius(l.d(4.5f)))
        drawRoundRect(Color(0xFFFF7043), l.p(x, y), l.s(15.5f, 10.5f), CornerRadius(l.d(4.5f)), style = Stroke(l.d(1f)))
        drawLine(Color.White.copy(alpha = .7f), l.p(x + 3f, y + 6.5f), l.p(x + 6.5f, y + 2.8f), l.d(1.1f), StrokeCap.Round)
    }
    drawLine(Color(0xFFFF7043), l.p(48f, y + 3f), l.p(52f, y + 3f), l.d(1.3f))
    drawLine(Color(0xFFFF7043), l.p(32.5f, y + 3f), l.p(24f, y + 1.5f), l.d(1.1f))
    drawLine(Color(0xFFFF7043), l.p(67.5f, y + 3f), l.p(75f, y + 1.5f), l.d(1.1f))
}

private fun DrawScope.escarapela(l: Lienzo, p: Pose) {
    val e = Offset(33f, 70f)
    val mece = p.vaiven * 4f
    rotate(mece, l.p(e.x, e.y)) {
        drawPath(l.trazo { m(e.x - 1f, e.y); a(e.x - 5f, e.y + 10f); a(e.x - 3f, e.y + 8.6f); a(e.x - 1.6f, e.y + 10.4f); a(e.x + 1f, e.y); z() }, Color(0xFFD91023))
        drawPath(l.trazo { m(e.x + 1f, e.y); a(e.x + 5f, e.y + 10f); a(e.x + 3.2f, e.y + 8.6f); a(e.x + 1.4f, e.y + 10.4f); a(e.x - 1f, e.y); z() }, Color.White)
        drawPath(l.trazo { m(e.x + 1f, e.y); a(e.x + 5f, e.y + 10f); a(e.x + 3.2f, e.y + 8.6f); a(e.x + 1.4f, e.y + 10.4f); a(e.x - 1f, e.y); z() },
            Color(0xFFB9B7B4), style = Stroke(l.d(.4f)))
    }
    repeat(12) { i ->
        val a = vueltaMascota * i / 12f
        drawCircle(Color(0xFFD91023), l.d(1.5f), l.p(e.x + cos(a) * 4.6f, e.y + sin(a) * 4.6f))
    }
    drawCircle(Color(0xFFD91023), l.d(4.8f), l.p(e.x, e.y))
    drawCircle(Color.White, l.d(3.3f), l.p(e.x, e.y))
    drawCircle(Color(0xFFD91023), l.d(1.9f), l.p(e.x, e.y))
    drawCircle(Color(0xFFF2D48A), l.d(.7f), l.p(e.x, e.y))
}

private fun DrawScope.brazoDerecho(l: Lienzo, p: Pose, temporada: Temporada?) {
    val giroBrazo = if (temporada == Temporada.FIESTAS_PATRIAS) p.vaiven * 3f else p.saludo
    rotate(giroBrazo, l.p(74f, 66f)) {
        drawLine(Color(0xFF0E4B52), l.p(74f, 66f), l.p(83f, 72f), l.d(4.8f), StrokeCap.Round)
        drawLine(Color(0xFF2A8F98), l.p(74.3f, 65.4f), l.p(83f, 71.2f), l.d(1.4f), StrokeCap.Round)
        if (temporada == Temporada.FIESTAS_PATRIAS) {
            // Banderita del Perú en la mano.
            val onda = p.vaiven * 1.2f
            drawLine(Color(0xFF7A4E1E), l.p(86f, 77f), l.p(86f, 49f), l.d(1.3f), StrokeCap.Round)
            drawCircle(Color(0xFFF2D48A), l.d(1f), l.p(86f, 48.6f))
            repeat(3) { i ->
                val x = 86.6f + i * 3.6f
                drawPath(l.trazo {
                    m(x, 50f + i * onda * .35f); a(x + 3.6f, 50f + (i + 1) * onda * .35f)
                    a(x + 3.6f, 57f + (i + 1) * onda * .35f); a(x, 57f + i * onda * .35f); z()
                }, if (i == 1) Color.White else Color(0xFFD91023))
            }
            drawPath(l.trazo { m(86.6f, 50f); a(97.4f, 50f + 3f * onda * .35f); a(97.4f, 57f + 3f * onda * .35f); a(86.6f, 57f); z() },
                Color(0xFF9E9A96), style = Stroke(l.d(.35f)))
        }
        // Guante con dedos y pulgar.
        val guante = Brush.radialGradient(listOf(Color.White, Color(0xFFD7E0E5)), center = l.p(82f, 71f), radius = l.d(8f))
        drawRoundRect(guante, l.p(80.2f, 70.2f), l.s(8.4f, 7.8f), CornerRadius(l.d(3.4f)))
        drawRoundRect(Color(0xFFAFC0C8), l.p(80.2f, 70.2f), l.s(8.4f, 7.8f), CornerRadius(l.d(3.4f)), style = Stroke(l.d(.55f)))
        rotate(-35f, l.p(81f, 71f)) {
            drawRoundRect(guante, l.p(78.4f, 68.4f), l.s(3.4f, 5.6f), CornerRadius(l.d(1.7f)))
            drawRoundRect(Color(0xFFAFC0C8), l.p(78.4f, 68.4f), l.s(3.4f, 5.6f), CornerRadius(l.d(1.7f)), style = Stroke(l.d(.5f)))
        }
        repeat(2) { i -> drawLine(Color(0xFFAFC0C8), l.p(83f + i * 2.2f, 74.6f), l.p(83f + i * 2.2f, 77.6f), l.d(.5f)) }
        drawRoundRect(Color(0xFF0E4B52), l.p(79.6f, 68.6f), l.s(4.2f, 2.6f), CornerRadius(l.d(1.2f)))
    }
}

private fun DrawScope.brazoPulgar(l: Lienzo, p: Pose) {
    rotate(p.brazo, l.p(25f, 63f)) {
        drawLine(Color(0xFF0E4B52), l.p(25f, 63f), l.p(15f, 59f), l.d(4.8f), StrokeCap.Round)
        drawLine(Color(0xFF2A8F98), l.p(24.6f, 62.2f), l.p(15.4f, 58.4f), l.d(1.4f), StrokeCap.Round)
        val guante = Brush.radialGradient(listOf(Color.White, Color(0xFFD7E0E5)), center = l.p(10f, 50f), radius = l.d(11f))
        drawRoundRect(guante, l.p(8f, 52f), l.s(10f, 9f), CornerRadius(l.d(3.2f)))
        drawRoundRect(guante, l.p(9.2f, 43.5f), l.s(4.4f, 10f), CornerRadius(l.d(2.2f)))
        drawRoundRect(Color(0xFF0E4B52), l.p(15.5f, 55f), l.s(3f, 5.6f), CornerRadius(l.d(1.4f)))
        drawRoundRect(bordeGuante, l.p(8f, 52f), l.s(10f, 9f), CornerRadius(l.d(3.2f)), style = Stroke(l.d(.6f)))
        drawRoundRect(bordeGuante, l.p(9.2f, 43.5f), l.s(4.4f, 10f), CornerRadius(l.d(2.2f)), style = Stroke(l.d(.6f)))
        repeat(3) { i -> drawLine(Color(0xFFAFC0C8), l.p(12f, 54.6f + i * 2f), l.p(17f, 54.6f + i * 2f), l.d(.5f)) }
        drawLine(Color.White, l.p(10.4f, 45f), l.p(10.4f, 50f), l.d(.7f), StrokeCap.Round)
    }
}

private fun DrawScope.ramoDeRosas(l: Lienzo, p: Pose) {
    rotate(p.brazo * .4f - 4f, l.p(25f, 63f)) {
        drawLine(piernaMascota, l.p(25f, 63f), l.p(15f, 61f), l.d(4.6f), StrokeCap.Round)
        listOf(Offset(6f, 42f), Offset(22f, 43f), Offset(10f, 37f)).forEach { h ->
            drawOval(Color(0xFF2E7D32), l.p(h.x - 3f, h.y - 1.5f), l.s(6f, 3f))
        }
        val papel = l.trazo { m(14f, 69f); a(4f, 45f); q(14f, 48f, 25f, 45f); z() }
        drawPath(papel, Brush.verticalGradient(listOf(Color(0xFFFFD3E2), Color(0xFFF48FB1)), l.p(0f, 45f).y, l.p(0f, 69f).y))
        drawPath(papel, Color(0xFFE06A96), style = Stroke(l.d(.6f)))
        listOf(Offset(9f, 41.5f), Offset(15.5f, 38.5f), Offset(20.5f, 42.5f), Offset(13f, 44.5f)).forEachIndexed { i, r ->
            val radio = if (i == 3) 3.3f else 3.9f
            drawCircle(if (i % 2 == 0) Color(0xFFE53950) else Color(0xFFC2185B), l.d(radio), l.p(r.x, r.y))
            drawArc(Color(0xFF8E0E2E), 200f, 250f, false, l.p(r.x - radio * .55f, r.y - radio * .55f),
                l.s(radio * 1.1f, radio * 1.1f), style = Stroke(l.d(.6f)))
        }
        // Lazo y mano sujetando el ramo.
        drawCircle(Color(0xFFFF4F7B), l.d(1.6f), l.p(11.5f, 59f))
        drawCircle(Color(0xFFFF4F7B), l.d(1.6f), l.p(16f, 59f))
        drawCircle(guanteMascota, l.d(4.3f), l.p(14f, 62f))
        drawCircle(bordeGuante, l.d(4.3f), l.p(14f, 62f), style = Stroke(l.d(.6f)))
    }
}

private fun DrawScope.corazon(l: Lienzo, o: Offset, r: Float, color: Color) {
    drawPath(l.trazo {
        m(o.x, o.y + r * .9f)
        c(o.x - r * 1.4f, o.y, o.x - r * .8f, o.y - r * 1.1f, o.x, o.y - r * .4f)
        c(o.x + r * .8f, o.y - r * 1.1f, o.x + r * 1.4f, o.y, o.x, o.y + r * .9f)
        z()
    }, color)
}

private fun DrawScope.corazonesFlotando(l: Lienzo, p: Pose) {
    repeat(3) { i ->
        val f = ((p.s / 3f) + i / 3f) % 1f
        val x = 10f + i * 5f + sin(f * vueltaMascota + i) * 2.5f
        val y = 34f - f * 28f
        corazon(l, Offset(x, y), 2.2f + i * .4f, Color(0xFFFF4F7B).copy(alpha = (1f - f) * .9f))
    }
}

private fun DrawScope.coposMascota(l: Lienzo, p: Pose) {
    repeat(4) { i ->
        val f = ((p.s / 6f) + i / 4f) % 1f
        val x = 8f + i * 26f + sin(f * vueltaMascota * 2f + i) * 3f
        val y = f * 96f
        drawCircle(Color.White.copy(alpha = .85f * (1f - f * .5f)), l.d(1.3f), l.p(x, y))
    }
}

// Globito de diálogo de la mascota; la colita apunta hacia la derecha.
@Composable
fun GloboMascota(texto: String, modifier: Modifier = Modifier) {
    val oscuro = DinexThemeState.dark
    val fondo = if (oscuro) Color(0xFF26323B) else Color.White
    val borde = when (LocalDinexTemporada.current) {
        Temporada.NAVIDAD -> Color(0xFFC62828)
        Temporada.SAN_VALENTIN -> Color(0xFFE91E63)
        Temporada.HALLOWEEN -> Color(0xFFFF8C1A)
        Temporada.FIESTAS_PATRIAS -> Color(0xFFD91023)
        Temporada.VERANO -> Color(0xFFFF7043)
        Temporada.CUMPLEANOS -> Color(0xFFD34C78)
        null -> cuerpoMedio
    }
    val forma = RoundedCornerShape(14.dp)
    Box(
        modifier.widthIn(max = 210.dp)
            .drawWithContent {
                drawContent()
                val y = size.height / 2f
                val cola = Path().apply {
                    moveTo(size.width - 1.dp.toPx(), y - 6.dp.toPx())
                    lineTo(size.width + 7.dp.toPx(), y)
                    lineTo(size.width - 1.dp.toPx(), y + 6.dp.toPx())
                    close()
                }
                drawPath(cola, fondo)
                drawLine(borde, Offset(size.width - .5.dp.toPx(), y - 6.dp.toPx()), Offset(size.width + 7.dp.toPx(), y), 1.dp.toPx())
                drawLine(borde, Offset(size.width + 7.dp.toPx(), y), Offset(size.width - .5.dp.toPx(), y + 6.dp.toPx()), 1.dp.toPx())
            }
            .shadow(6.dp, forma).background(fondo, forma).border(1.dp, borde, forma)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(t(texto), color = if (oscuro) Color.White else Color(0xFF17262E), fontSize = 12.sp, lineHeight = 16.sp)
    }
}

fun frasesMascota(temporada: Temporada?): List<String> = when (temporada) {
    Temporada.NAVIDAD -> listOf("¡Jo, jo, jo! Ahorra para tus regalos.", "Que los gastos no se coman tu panetón.", "Tócame si necesitas ayuda.")
    Temporada.SAN_VALENTIN -> listOf("Ahorrar también es amor propio.", "¿Armamos una meta en pareja?", "Tócame si necesitas ayuda.")
    Temporada.HALLOWEEN -> listOf("¡Buu! Nada de gastos fantasma.", "Que fin de mes no te dé sustos.", "Tócame si necesitas ayuda.")
    Temporada.FIESTAS_PATRIAS -> listOf("¡Viva el Perú! Cuida tu grati.", "¡Arriba Perú y tus ahorros!", "Tócame si necesitas ayuda.")
    Temporada.VERANO -> listOf("¡Qué calor! Arma tu fondo playero.", "Bloqueador y presupuesto, siempre.", "Tócame si necesitas ayuda.")
    Temporada.CUMPLEANOS -> listOf("¡Hoy es tu día!", "Regálate una meta.", "Tócame si necesitas ayuda.")
    null -> listOf("¡Hola! Soy Dinex.", "¿Anotamos tu gasto de hoy?", "Cada sol cuenta.", "Tócame si necesitas ayuda.")
}
