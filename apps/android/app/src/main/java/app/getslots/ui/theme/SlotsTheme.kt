package app.getslots.ui.theme

import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.material3.darkColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import android.content.Context
import android.app.Activity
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

/** Apariencia elegida en Ajustes. Automático sigue al sistema. Se guarda solo en el dispositivo. */
enum class Apariencia { AUTOMATICO, CLARO, OSCURO }

object PreferenciaApariencia {
    private var cargada = false
    private var estado by mutableStateOf(Apariencia.AUTOMATICO)

    private fun prefs(c: Context) = c.getSharedPreferences("slots_ajustes", Context.MODE_PRIVATE)

    fun leer(c: Context): Apariencia {
        if (!cargada) {
            estado = Apariencia.entries.firstOrNull { it.name == prefs(c).getString("apariencia", null) } ?: Apariencia.AUTOMATICO
            cargada = true
        }
        return estado
    }

    fun elegir(c: Context, a: Apariencia) {
        estado = a
        cargada = true
        prefs(c).edit().putString("apariencia", a.name).apply()
    }
}

/**
 * Colores por rol. Fuente de verdad: shared/design/tokens.json y shared/design/dark-theme.md.
 * Los que tienen `get()` cambian con el tema; el resto es fijo (colores de marca y de slots elegidos por la persona).
 */
object SlotsColor {
    var oscuro by mutableStateOf(false)
        internal set

    private fun rol(claro: Long, enOscuro: Long) = Color(if (oscuro) enOscuro else claro)

    // Fijos
    val Naranja = Color(0xFFE2501D)
    val NaranjaClaro = Color(0xFFF2804F)
    val Tinta = Color(0xFF111111)
    /** Texto secundario sobre fondos que siguen claros en ambos temas (colores de slot). */
    val TintaSecundaria = Color(0xFF5E5A56)
    val TextoSobreOscuro = Color(0xFFCFCAC4)

    // Por rol
    val Acento get() = rol(0xFFE2501D, 0xFFF26A3A)
    val Oxido get() = rol(0xFFA8431A, 0xFFE08A63)
    val Papel get() = rol(0xFFF2F2F0, 0xFF0F0E0D)
    val Piedra get() = rol(0xFFE6E3DE, 0xFF4A453F)
    val CardOscura get() = rol(0xFF1C1C1C, 0xFF151413)
    val TextoPrincipal get() = rol(0xFF111111, 0xFFF2F2F0)
    val TextoSecundario get() = rol(0xFF5E5A56, 0xFFA9A39C)
    val TextoTerciario get() = rol(0xFF3A3734, 0xFFC9C4BD)
    val BordePunteado get() = rol(0xFFB5B5B0, 0x47FFFFFF)
    val BotonSecundario get() = rol(0xFFE2E2DF, 0x1FFFFFFF)
    /** Cards de Ajustes, historial, campos y menús. */
    val Tarjeta get() = rol(0xFFFFFFFF, 0xFF2C2A27)
    /** Card de un slot sin color propio. */
    val TarjetaSlot get() = rol(0xFFFFFFFF, 0xFF4A453F)
    val PillInactiva get() = rol(0xFFFFFFFF, 0x1AFFFFFF)
    val PillActivaFondo get() = rol(0xFF111111, 0xFFF2F2F0)
    val PillActivaTexto get() = rol(0xFFFFFFFF, 0xFF111111)
    val AccionFondo get() = rol(0xFF1C1C1C, 0xFFF2F2F0)
    val AccionTexto get() = rol(0xFFFFFFFF, 0xFF111111)
    val BordeCardOscura get() = rol(0x00FFFFFF, 0x1FFFFFFF)
    val Rosado get() = rol(0xFFFFE3D7, 0xFF3D2218)
    val RosadoTexto get() = rol(0xFFA3330A, 0xFFF5A88A)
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

private fun esquema(oscuro: Boolean) = (if (oscuro) darkColorScheme() else lightColorScheme()).copy(
    primary = SlotsColor.Naranja,
    onPrimary = Color.White,
    secondary = SlotsColor.Oxido,
    background = SlotsColor.Papel,
    onBackground = SlotsColor.TextoPrincipal,
    surface = SlotsColor.Papel,
    onSurface = SlotsColor.TextoPrincipal,
    surfaceVariant = SlotsColor.Piedra,
    onSurfaceVariant = SlotsColor.TextoSecundario,
    surfaceContainer = SlotsColor.Tarjeta,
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
    val vista = LocalView.current
    val oscuro = when (PreferenciaApariencia.leer(vista.context)) {
        Apariencia.AUTOMATICO -> isSystemInDarkTheme()
        Apariencia.CLARO -> false
        Apariencia.OSCURO -> true
    }
    SlotsColor.oscuro = oscuro
    // Íconos de las barras del sistema según el tema de la app, no solo el del teléfono.
    SideEffect {
        val ventana = (vista.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(ventana, vista).apply {
            isAppearanceLightStatusBars = !oscuro
            isAppearanceLightNavigationBars = !oscuro
        }
    }
    MaterialTheme(colorScheme = esquema(oscuro), typography = Tipografia) {
        ProvideTextStyle(slotsText(15f, medium = false).copy(color = SlotsColor.TextoPrincipal), content)
    }
}
