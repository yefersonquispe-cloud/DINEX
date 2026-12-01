package com.example.dinex.ui.temporada

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dinex.t

// Botón temporal para probar los temas. Poner en false (o borrar) antes de publicar.
internal const val BOTON_TEMAS_DE_PRUEBA = true

// En iPhone el botón de temas va en Mi perfil > Preferencias y no flota en la pantalla principal.
internal expect val selectorTemasEnPerfil: Boolean

internal enum class TemaElegido { NORMAL, NAVIDAD, SAN_VALENTIN, HALLOWEEN, FIESTAS_PATRIAS, VERANO, CUMPLEANOS }

internal object SelectorTemasState {
    var elegido by mutableStateOf<TemaElegido?>(null)
        private set

    fun siguiente(actual: Temporada?) {
        elegido = when (actual) {
            null -> TemaElegido.NAVIDAD
            Temporada.NAVIDAD -> TemaElegido.SAN_VALENTIN
            Temporada.SAN_VALENTIN -> TemaElegido.HALLOWEEN
            Temporada.HALLOWEEN -> TemaElegido.FIESTAS_PATRIAS
            Temporada.FIESTAS_PATRIAS -> TemaElegido.VERANO
            Temporada.VERANO -> TemaElegido.CUMPLEANOS
            Temporada.CUMPLEANOS -> TemaElegido.NORMAL
        }
    }
}

internal fun temaElegidoOFecha(elegido: TemaElegido?, fecha: Temporada?): Temporada? = when (elegido) {
    null -> fecha
    TemaElegido.NORMAL -> null
    TemaElegido.NAVIDAD -> Temporada.NAVIDAD
    TemaElegido.SAN_VALENTIN -> Temporada.SAN_VALENTIN
    TemaElegido.HALLOWEEN -> Temporada.HALLOWEEN
    TemaElegido.FIESTAS_PATRIAS -> Temporada.FIESTAS_PATRIAS
    TemaElegido.VERANO -> Temporada.VERANO
    TemaElegido.CUMPLEANOS -> Temporada.CUMPLEANOS
}

internal fun etiquetaTema(actual: Temporada?): String = when (actual) {
    null -> "Tema: Normal"
    Temporada.NAVIDAD -> "Tema: Navidad"
    Temporada.SAN_VALENTIN -> "Tema: San Valentín"
    Temporada.HALLOWEEN -> "Tema: Halloween"
    Temporada.FIESTAS_PATRIAS -> "Tema: Fiestas Patrias"
    Temporada.VERANO -> "Tema: Verano"
    Temporada.CUMPLEANOS -> "Tema: Cumpleaños"
}

@Composable
fun SelectorTemas(modifier: Modifier = Modifier) {
    if (!BOTON_TEMAS_DE_PRUEBA || selectorTemasEnPerfil) return
    val actual = LocalDinexTemporada.current
    val etiqueta = etiquetaTema(actual)
    val forma = RoundedCornerShape(50)
    Row(
        modifier.shadow(8.dp, forma).background(Color(0xDE172027), forma)
            .border(1.dp, Color.White.copy(alpha = .42f), forma)
            .clickable(onClickLabel = "Cambiar tema de prueba", onClick = { SelectorTemasState.siguiente(actual) })
            .padding(horizontal = 11.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(17.dp)) {
            val w = size.width
            val h = size.height
            val paleta = Path().apply {
                moveTo(w * .52f, h * .08f)
                cubicTo(w * .18f, h * .03f, w * .02f, h * .3f, w * .09f, h * .57f)
                cubicTo(w * .15f, h * .86f, w * .49f, h * .98f, w * .7f, h * .81f)
                cubicTo(w * .83f, h * .7f, w * .57f, h * .61f, w * .68f, h * .49f)
                cubicTo(w * .87f, h * .31f, w * .79f, h * .13f, w * .52f, h * .08f)
                close()
            }
            drawPath(paleta, Color.White, style = Stroke(1.5.dp.toPx()))
            listOf(Triple(.27f, .31f, Color(0xFFFF6FA5)), Triple(.53f, .24f, Color(0xFFFFD76C)), Triple(.3f, .59f, Color(0xFF6ED6C0))).forEach { (x, y, color) ->
                drawCircle(color, 1.5.dp.toPx(), Offset(w * x, h * y))
            }
        }
        Text(t(etiqueta), color = Color.White, fontSize = 11.sp, maxLines = 1)
    }
}
