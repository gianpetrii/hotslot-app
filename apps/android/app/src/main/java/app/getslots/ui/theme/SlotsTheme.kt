package app.getslots.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import app.getslots.R

/** Colores de marca. Fuente de verdad: shared/design/tokens.json (si cambia allá, cambiarlo acá). Iguales a SlotsTheme.swift. */
object SlotsColor {
    val Naranja = Color(0xFFE2501D)
    val Oxido = Color(0xFFA8431A)
    val Tinta = Color(0xFF111111)
    val Arena = Color(0xFFE7DED2)
    val Papel = Color(0xFFF2F2F0)
    val Piedra = Color(0xFFE6E3DE)
    val CardOscura = Color(0xFF1C1C1C)
    val TextoSecundario = Color(0xFF5E5A56)
    val TextoTerciario = Color(0xFF3A3734)
    val TeclaFondo = Color(0xFFF1EDE8)
    val BordePunteado = Color(0xFFB5B5B0)
    val BotonSecundario = Color(0xFFE2E2DF)
    val Rosado = Color(0xFFFFE3D7)
    val RosadoTexto = Color(0xFFA3330A)
    val NaranjaClaro = Color(0xFFF2804F)
    val TextoSobreOscuro = Color(0xFFCFCAC4)
}

object SlotsRadio {
    const val Card = 20
    const val Hoja = 34
    const val ControlAlto = 48
}

val InterTight = FontFamily(
    Font(R.font.inter_tight_regular, FontWeight.Normal),
    Font(R.font.inter_tight_medium, FontWeight.Medium),
)

/**
 * Texto con la tipografía del diseño (mismos números que `slotsText` en iOS):
 * tracking en `em` y interlineado como múltiplo del tamaño.
 */
fun slotsText(size: Float, medium: Boolean = true, tracking: Float = 0f, lineHeight: Float = 1.2f) = TextStyle(
    fontFamily = InterTight,
    fontWeight = if (medium) FontWeight.Medium else FontWeight.Normal,
    fontSize = size.sp,
    letterSpacing = tracking.em,
    lineHeight = (size * lineHeight).sp,
)

private val Esquema = lightColorScheme(
    primary = SlotsColor.Naranja,
    onPrimary = Color.White,
    secondary = SlotsColor.Oxido,
    background = SlotsColor.Papel,
    onBackground = SlotsColor.Tinta,
    surface = SlotsColor.Papel,
    onSurface = SlotsColor.Tinta,
    surfaceVariant = SlotsColor.Piedra,
    onSurfaceVariant = SlotsColor.TextoSecundario,
    outline = SlotsColor.BordePunteado,
    error = SlotsColor.RosadoTexto,
)

private val Tipografia = Typography().let { t ->
    fun TextStyle.inter() = copy(fontFamily = InterTight)
    t.copy(
        displayLarge = t.displayLarge.inter(), displayMedium = t.displayMedium.inter(), displaySmall = t.displaySmall.inter(),
        headlineLarge = t.headlineLarge.inter(), headlineMedium = t.headlineMedium.inter(), headlineSmall = t.headlineSmall.inter(),
        titleLarge = t.titleLarge.inter(), titleMedium = t.titleMedium.inter(), titleSmall = t.titleSmall.inter(),
        bodyLarge = t.bodyLarge.inter(), bodyMedium = t.bodyMedium.inter(), bodySmall = t.bodySmall.inter(),
        labelLarge = t.labelLarge.inter(), labelMedium = t.labelMedium.inter(), labelSmall = t.labelSmall.inter(),
    )
}

@Composable
fun SlotsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Esquema, typography = Tipografia) {
        ProvideTextStyle(slotsText(15f, medium = false).copy(color = SlotsColor.Tinta), content)
    }
}
