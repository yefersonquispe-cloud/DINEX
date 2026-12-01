package com.example.dinex.ui.temporada

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.dinex.*
import kotlin.math.sin

private val rosa = Color(0xFF9A365C)
private val rosaClaro = Color(0xFFD8819A)
private val oro = Color(0xFFD7AD62)
private val crema = Color(0xFFFFF1DD)
private val menta = Color(0xFF8BBEAA)
private val tintaOscura = Color(0xFFF9F2ED)

@Composable
internal fun GuirnaldaCumpleanos(modifier: Modifier = Modifier) {
    Box(modifier.drawWithCache {
        val unidad = 1.dp.toPx()
        val cuerda = Path().apply {
            moveTo(0f, 2 * unidad)
            quadraticTo(size.width * .5f, 7 * unidad, size.width, 2 * unidad)
        }
        val banderines = (0 until 11).map { i ->
            val x = size.width * (i + .5f) / 11f
            val y = (3f + (1f - kotlin.math.abs(i - 5) / 5f) * 2f) * unidad
            val p = Path().apply {
                moveTo(x - 6 * unidad, y)
                lineTo(x + 6 * unidad, y)
                lineTo(x, y + 10 * unidad)
                close()
            }
            val color = if (i % 3 == 0) oro else if (i % 2 == 0) rosaClaro else menta
            Triple(p, Brush.verticalGradient(listOf(color.copy(alpha = .88f), color.copy(alpha = .5f)), y, y + 10 * unidad), Offset(x, y))
        }
        val trazo = Stroke(unidad)
        onDrawBehind {
            drawPath(cuerda, oro.copy(alpha = .7f), style = trazo)
            banderines.forEach { (p, relleno, centro) ->
                drawPath(p, relleno)
                drawLine(crema.copy(alpha = .48f), centro + Offset(-3 * unidad, 2 * unidad),
                    centro + Offset(0f, 7 * unidad), .6f * unidad)
            }
            repeat(5) { i ->
                val x = size.width * (i + .4f) / 5f
                drawCircle(oro.copy(alpha = .7f), .8f * unidad, Offset(x, (1 + i % 2) * unidad))
            }
        }
    })
}

@Composable
internal fun CumpleanosFechaDialog(inicial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    val hoy = civilDateFromEpochDays()
    val anterior = leerNacimiento(inicial)
    var dia by remember(inicial) { mutableIntStateOf(anterior?.day ?: 1) }
    var mes by remember(inicial) { mutableIntStateOf(anterior?.month ?: 1) }
    var anio by remember(inicial) { mutableIntStateOf(anterior?.year ?: hoy.year - 21) }
    var error by remember { mutableStateOf("") }
    val oscuro = DinexThemeState.dark
    val fondo = if (oscuro) Color(0xFF202932) else Color(0xFFFFFCF8)
    val acento = if (oscuro) Color(0xFFF0B7C8) else rosa
    val gradiente = remember { Brush.horizontalGradient(listOf(Color(0xFF81304F), Color(0xFFB75C76), Color(0xFFC89858))) }
    val mesPreview = currentMonthName(mes).let { if (DinexI18n.language == DinexLanguage.ES) it.lowercase() else it }
    Dialog(onDismissRequest = onDismiss) {
        Surface(Modifier.fillMaxWidth().widthIn(max = 440.dp), shape = RoundedCornerShape(30.dp), color = fondo,
            border = androidx.compose.foundation.BorderStroke(1.dp, oro.copy(alpha = if (oscuro) .4f else .28f)), shadowElevation = 18.dp) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(82.dp).clip(CircleShape).background(Brush.radialGradient(listOf(oro.copy(alpha = .24f), rosaClaro.copy(alpha = .08f))))) {
                    PastelCumpleanos(false, 0f, Modifier.fillMaxSize())
                }
                Text(t("¿Cuándo es tu cumpleaños?"), color = if (oscuro) tintaOscura else Night,
                    fontWeight = FontWeight.Black, fontSize = 22.sp, textAlign = TextAlign.Center)
                Text(t("Así Dinex te sorprende ese día 🎂"), color = if (oscuro) Color(0xFFD2C8C5) else Gray,
                    fontSize = 13.sp, textAlign = TextAlign.Center)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PasoFecha(t("Día"), dia.toString(), dia, 1, 31, { dia = it }, Modifier.weight(1f))
                    PasoFecha(t("Mes"), currentMonthName(mes), mes, 1, 12, { mes = it }, Modifier.weight(1.35f))
                    PasoFecha(t("Año"), anio.toString(), anio, hoy.year - 110, hoy.year - 18, { anio = it }, Modifier.weight(1.1f))
                }
                Surface(shape = CircleShape, color = if (oscuro) Color.White.copy(alpha = .07f) else rosa.copy(alpha = .055f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, oro.copy(alpha = .25f))) {
                    Text(t("Tu cumpleaños: {0} de {1}", dia, mesPreview),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp), color = acento, fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }
                if (error.isNotBlank()) Text(t(error), color = if (oscuro) Color(0xFFFF9BA3) else Color(0xFFB32632), fontSize = 12.sp, textAlign = TextAlign.Center)
                Button(onClick = {
                    val fecha = DinexDate(anio, mes, dia)
                    error = when {
                        !fechaReal(anio, mes, dia) -> "Elige una fecha real."
                        diasDesdeEpoch(anio, mes, dia) >= diasDesdeEpoch(hoy.year, hoy.month, hoy.day) -> "Elige una fecha anterior a hoy."
                        edadEn(fecha, hoy) < 18 -> "Dinex es para mayores de 18. Puedes seguir usando la app."
                        edadEn(fecha, hoy) > 110 -> "Revisa el año de nacimiento."
                        else -> ""
                    }
                    if (error.isBlank()) onSave(fechaNacimiento(fecha))
                }, modifier = Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).background(gradiente),
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White), shape = CircleShape) {
                    Text(t("Guardar"), fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onDismiss) { Text(t("Ahora no"), color = if (oscuro) Color(0xFFD2C8C5) else Gray) }
            }
        }
    }
}

@Composable
private fun PasoFecha(titulo: String, texto: String, valor: Int, minimo: Int, maximo: Int, cambiar: (Int) -> Unit, modifier: Modifier) {
    val oscuro = DinexThemeState.dark
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(titulo, color = if (oscuro) Color(0xFFD2C8C5) else Gray, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp))
            .background(if (oscuro) Color(0xFF2C343D) else Color(0xFFF8F2ED))
            .border(1.dp, oro.copy(alpha = if (oscuro) .3f else .22f), RoundedCornerShape(20.dp))
            .padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            TextButton(onClick = { cambiar(if (valor >= maximo) minimo else valor + 1) }, modifier = Modifier.size(34.dp), contentPadding = PaddingValues(0.dp)) {
                Text("+", color = if (oscuro) Color(0xFFF0B7C8) else rosa, fontSize = 21.sp)
            }
            Text(texto, color = if (oscuro) tintaOscura else Night, fontWeight = FontWeight.Bold,
                fontSize = if (texto.length > 10) 10.sp else if (texto.length > 4) 12.sp else 16.sp,
                maxLines = 1, textAlign = TextAlign.Center)
            TextButton(onClick = { cambiar(if (valor <= minimo) maximo else valor - 1) }, modifier = Modifier.size(34.dp), contentPadding = PaddingValues(0.dp)) {
                Text("−", color = if (oscuro) Color(0xFFF0B7C8) else rosa, fontSize = 21.sp)
            }
        }
    }
}

private val frases = listOf(
    "Que este nuevo año traiga metas cumplidas y ahorros que te hagan sonreír.",
    "Cada paso que das hoy construye la tranquilidad de mañana.",
    "Celebra lo logrado y sueña con todo lo que viene.",
    "Tu mejor inversión sigue siendo creer en ti.",
    "Un año más para crear recuerdos y cuidar tus sueños.",
    "Que tus planes crezcan tanto como tus ganas de cumplirlos.",
    "Hoy brindamos por ti y por cada meta que viene.",
    "Guarda un poquito para tus sueños y disfruta mucho este día.",
)

@Composable
internal fun CelebracionCumpleanos(nombre: String, edad: Int, anio: Int, onDismiss: () -> Unit) {
    val reducido = LocalDinexReducedMotion.current
    val oscuro = DinexThemeState.dark
    var apagado by remember { mutableStateOf(false) }
    val fase = if (reducido) 0f else rememberInfiniteTransition(label = "fiesta de cumpleaños")
        .animateFloat(0f, 1f, infiniteRepeatable(tween(8000, easing = LinearEasing)), label = "confeti").value
    val humo by androidx.compose.animation.core.animateFloatAsState(
        if (apagado && !reducido) 1f else 0f, tween(if (reducido) 0 else 1800), label = "humo de velas")
    val globoRosa = remember { Brush.linearGradient(listOf(Color(0xFF8D3659), Color(0xFFE7A8B9), Color(0xFF9D4F70))) }
    val globoMenta = remember { Brush.linearGradient(listOf(Color(0xFF5F9E8B), Color(0xFFCCE6D8), Color(0xFF75AD99))) }
    val globoOro = remember { Brush.linearGradient(listOf(Color(0xFFA87840), Color(0xFFFFE7AF), Color(0xFFC49B5D))) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(if (oscuro)
            listOf(Color(0xFF160F1E), Color(0xFF352033), Color(0xFF17252D))
            else listOf(Color(0xFFFFF8F4), Color(0xFFF9E7E6), Color(0xFFF4EFE6)))), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Brush.radialGradient(listOf(rosaClaro.copy(alpha = if (oscuro) .18f else .16f), Color.Transparent),
                    center = Offset(size.width * .85f, size.height * .08f), radius = size.width * .8f),
                    radius = size.width * .8f, center = Offset(size.width * .85f, size.height * .08f))
                drawCircle(Brush.radialGradient(listOf(oro.copy(alpha = .13f), Color.Transparent),
                    center = Offset(0f, size.height * .92f), radius = size.width * .7f),
                    radius = size.width * .7f, center = Offset(0f, size.height * .92f))
                // Globos a los lados del diálogo, con ascenso lento o quietos si se reduce el movimiento.
                repeat(5) { i ->
                    val avance = if (reducido) (i + 1f) / 6f else (fase * .58f + i * .23f) % 1f
                    val y = size.height * (1.07f - avance * 1.22f)
                    val x = if (i % 2 == 0) size.width * (.04f + i * .016f) else size.width * (.88f - i * .012f)
                    val deriva = if (reducido) 0f else sin(fase * 6.28f + i * 1.4f) * 7.dp.toPx()
                    val relleno = when (i % 3) { 0 -> globoRosa; 1 -> globoMenta; else -> globoOro }
                    val ancho = (22 + i % 3 * 4).dp.toPx()
                    val alto = ancho * 1.3f
                    globoCelebracion(Offset(x + deriva, y), ancho, alto, relleno, if (oscuro) .57f else .44f)
                }
                val cantidad = if (size.width < 500.dp.toPx()) 58 else 86
                repeat(cantidad) { i ->
                    val x = ((i * 73 % 97) / 97f) * size.width
                    val avance = (fase * .72f + i * .137f) % 1f
                    val y = avance * size.height
                    val deriva = if (reducido) 0f else sin(avance * 6.28f + i) * 17.dp.toPx()
                    val centro = Offset(x + deriva, y)
                    val color = when (i % 4) { 0 -> oro; 1 -> rosaClaro; 2 -> crema; else -> menta }
                    val alpha = if (reducido) .40f else .64f
                    when (i % 4) {
                        0 -> drawLine(color.copy(alpha = alpha), centro, centro + Offset(4.dp.toPx(), 8.dp.toPx()), 1.7.dp.toPx(), StrokeCap.Round)
                        1 -> drawCircle(color.copy(alpha = alpha), (1.3f + i % 3).dp.toPx(), centro)
                        2 -> rotate((i * 37f + if (reducido) 0f else fase * 85f) % 180f, centro) {
                            drawRoundRect(color.copy(alpha = alpha), centro - Offset(2.dp.toPx(), 3.dp.toPx()),
                                Size(4.dp.toPx(), 6.dp.toPx()), CornerRadius(.8.dp.toPx()))
                        }
                        else -> {
                            val brazo = 3.dp.toPx()
                            drawLine(color.copy(alpha = alpha), Offset(centro.x - brazo, centro.y), Offset(centro.x + brazo, centro.y), .8.dp.toPx())
                            drawLine(color.copy(alpha = alpha), Offset(centro.x, centro.y - brazo), Offset(centro.x, centro.y + brazo), .8.dp.toPx())
                        }
                    }
                }
            }
            Surface(Modifier.padding(18.dp).widthIn(max = 410.dp), shape = RoundedCornerShape(32.dp),
                color = if (oscuro) Color(0xFF252631) else Color(0xFFFFFCF8),
                border = androidx.compose.foundation.BorderStroke(1.dp, oro.copy(alpha = if (oscuro) .55f else .32f)), shadowElevation = 20.dp) {
                Column(Modifier.heightIn(max = 660.dp).verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(t("¡Feliz cumpleaños, {0}! 🎉", nombre), color = if (oscuro) tintaOscura else Night,
                        fontWeight = FontWeight.Black, fontSize = 25.sp, lineHeight = 30.sp, textAlign = TextAlign.Center)
                    Text(t("Hoy cumples {0} años", edad), color = if (oscuro) Color(0xFFF0B7C8) else rosa,
                        fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = .5.sp)
                    Box(Modifier.fillMaxWidth().height(225.dp).clickable(onClickLabel = t("Soplar las velas")) { apagado = true }) {
                        PastelCumpleanos(apagado, fase, Modifier.fillMaxSize(), humo)
                    }
                    if (!apagado) Text(t("Toca el pastel para soplar las velas"),
                        color = if (oscuro) Color(0xFFDCCBCD) else Color(0xFF806674),
                        fontSize = 12.sp, textAlign = TextAlign.Center)
                    MascotaDinex(Modifier.size(78.dp), temporada = Temporada.CUMPLEANOS, feliz = true)
                    Text(t(frases[(anio - 2000).mod(frases.size)]), color = if (oscuro) Color(0xFFD6C9C6) else Gray,
                        textAlign = TextAlign.Center, fontSize = 14.sp, lineHeight = 20.sp)
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth().height(48.dp).clip(CircleShape)
                        .background(Brush.horizontalGradient(listOf(Color(0xFF81304F), Color(0xFFB85E76), Color(0xFFC69B5C)))),
                        shape = CircleShape, colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White)) {
                        Text(t("¡Gracias, Dinex!"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.globoCelebracion(
    origen: Offset, ancho: Float, alto: Float, relleno: Brush, alfa: Float,
) {
    drawOval(relleno, origen, Size(ancho, alto), alpha = alfa)
    drawOval(Color.White.copy(alpha = alfa * .62f), origen + Offset(ancho * .20f, alto * .12f), Size(ancho * .12f, alto * .27f))
    val nudo = origen + Offset(ancho * .5f, alto)
    drawCircle(oro.copy(alpha = alfa), ancho * .045f, nudo)
    drawLine(oro.copy(alpha = alfa * .75f), nudo, nudo + Offset(0f, alto * 1.8f), .7.dp.toPx())
}

@Composable
private fun PastelCumpleanos(apagado: Boolean, fase: Float, modifier: Modifier = Modifier, humo: Float = 0f) {
    val reducido = LocalDinexReducedMotion.current
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val oscuro = DinexThemeState.dark
        drawOval(Color.Black.copy(alpha = if (oscuro) .22f else .12f), Offset(w * .16f, h * .87f), Size(w * .68f, h * .07f))
        drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFB78B4E), Color(0xFFF3DA9B), Color(0xFFB78B4E))),
            Offset(w * .17f, h * .82f), Size(w * .66f, h * .045f), CornerRadius(h * .02f))
        drawRoundRect(oro, Offset(w * .47f, h * .86f), Size(w * .06f, h * .035f), CornerRadius(h * .015f))
        // Capas de bizcocho con luz lateral y glaseado suave.
        repeat(3) { piso ->
            val ancho = w * (.62f - piso * .1f)
            val x = (w - ancho) / 2f
            val y = h * (.66f - piso * .17f)
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF9B405D), Color(0xFFD78598), Color(0xFFAF5670)), x, x + ancho),
                Offset(x, y), Size(ancho, h * .16f), CornerRadius(h * .035f))
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFFFFFAEE), crema, Color(0xFFF0D5B7)), x, x + ancho),
                Offset(x, y), Size(ancho, h * .045f), CornerRadius(h * .02f))
            repeat(6) { gota ->
                val gx = x + ancho * (gota + 1) / 7f
                val gy = y + h * (if (gota % 2 == 0) .065f else .055f)
                drawCircle(crema, h * .014f, Offset(gx, gy))
            }
            drawLine(oro.copy(alpha = .4f), Offset(x + ancho * .07f, y + h * .11f), Offset(x + ancho * .93f, y + h * .11f), h * .003f)
        }
        val llamaY = h * .16f
        repeat(2) { i ->
            val x = w * (if (i == 0) .44f else .56f)
            drawRoundRect(Brush.horizontalGradient(listOf(oro, crema, oro)), Offset(x - w * .008f, h * .22f),
                Size(w * .016f, h * .11f), CornerRadius(w * .006f))
            drawLine(rosa, Offset(x, h * .245f), Offset(x, h * .31f), h * .004f)
            if (!apagado) {
                val desplazamiento = sin(fase * 25f + i) * w * .004f
                drawCircle(Brush.radialGradient(listOf(oro.copy(alpha = .45f), Color.Transparent),
                    center = Offset(x, llamaY), radius = w * .055f), w * .055f, Offset(x, llamaY))
                drawOval(Color(0xFFF6B657), Offset(x - w * .013f + desplazamiento, llamaY - h * .036f), Size(w * .026f, h * .062f))
                drawOval(Color(0xFFFFF4C8), Offset(x - w * .006f + desplazamiento, llamaY - h * .01f), Size(w * .012f, h * .025f))
            } else {
                val opacidad = if (reducido) .38f else (1f - humo).coerceAtLeast(0f) * .38f
                repeat(3) { nube ->
                    val deriva = if (reducido) 0f else humo * h * .11f
                    drawCircle(Color(0xFFCED0D1).copy(alpha = opacidad * (1f - nube * .18f)),
                        w * (.012f + nube * .004f),
                        Offset(x + (nube - 1) * w * .016f, llamaY - h * (.02f + nube * .045f) - deriva))
                }
            }
        }
    }
}
