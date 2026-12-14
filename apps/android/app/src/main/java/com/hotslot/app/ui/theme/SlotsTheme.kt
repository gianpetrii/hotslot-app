package com.hotslot.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Colores de marca. Fuente de verdad: shared/design/tokens.json (si cambia allá, cambiarlo acá). */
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
}

private val Esquema = lightColorScheme(
    primary = SlotsColor.Naranja,
    onPrimary = Color.White,
    primaryContainer = SlotsColor.Arena,
    onPrimaryContainer = SlotsColor.Tinta,
    secondary = SlotsColor.Oxido,
    background = SlotsColor.Papel,
    onBackground = SlotsColor.Tinta,
    surface = SlotsColor.Papel,
    onSurface = SlotsColor.Tinta,
    surfaceVariant = SlotsColor.Piedra,
    onSurfaceVariant = SlotsColor.TextoSecundario,
    outline = SlotsColor.Piedra,
)

@Composable
fun SlotsTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Esquema, content = content)
}
