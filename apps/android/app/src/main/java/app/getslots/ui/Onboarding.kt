package app.getslots.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.ui.componentes.BotonPrimario
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.slotsText

private const val PREFS = "slots_onboarding"

/** Muestra la bienvenida de 3 páginas la primera vez; después deja pasar al contenido. */
@Composable
fun PuertaDeBienvenida(contenido: @Composable () -> Unit) {
    val contexto = LocalContext.current
    val prefs = remember { contexto.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var visto by remember { mutableStateOf(prefs.getBoolean("visto", false)) }
    if (visto) contenido() else Bienvenida { prefs.edit().putBoolean("visto", true).apply(); visto = true }
}

@Composable
private fun Bienvenida(alTerminar: () -> Unit) {
    var pagina by remember { mutableIntStateOf(0) }
    val titulos = listOf(R.string.onb1_title, R.string.onb2_title, R.string.onb3_title)
    val textos = listOf(R.string.onb1_body, R.string.onb2_body, R.string.onb3_body)
    Column(Modifier.fillMaxSize().background(SlotsColor.Papel).statusBarsPadding().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 16.dp)) {
        Box(Modifier.height(44.dp).background(SlotsColor.BotonSecundario, CircleShape).clickable(onClick = alTerminar).padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.onb_skip), style = slotsText(16f), color = SlotsColor.TextoSecundario)
        }
        Box(Modifier.weight(1f))
        Ilustracion()
        Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(titulos[pagina]), style = slotsText(44f, tracking = -0.04f, lineHeight = 1f))
            Text(stringResource(textos[pagina]), style = slotsText(18f, medium = false, lineHeight = 1.35f), color = SlotsColor.TextoSecundario)
        }
        Box(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            repeat(3) { i ->
                Box(Modifier.padding(horizontal = 4.dp).height(8.dp).width(if (i == pagina) 24.dp else 8.dp).background(if (i == pagina) SlotsColor.TextoSecundario else SlotsColor.BordePunteado, CircleShape))
            }
        }
        BotonPrimario(stringResource(if (pagina < 2) R.string.onb_next else R.string.onb_start), { if (pagina < 2) pagina++ else alTerminar() })
    }
}

@Composable
private fun MiniTarjeta(tipo: String, detalle: String, titulo: String, fondo: Color, oscuro: Boolean, modifier: Modifier = Modifier) {
    val texto = if (oscuro) Color.White else SlotsColor.TextoPrincipal
    val suave = if (oscuro) SlotsColor.TextoSobreOscuro else SlotsColor.TextoSecundario
    Column(modifier.height(120.dp).background(fondo, RoundedCornerShape(20.dp)).padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Text("$tipo\n$detalle", style = slotsText(12f, medium = false, lineHeight = 1.2f), color = suave)
        Text(titulo, style = slotsText(20f, tracking = -0.035f, lineHeight = 0.95f), color = texto, maxLines = 2)
    }
}

/** Cuatro tarjetas de ejemplo, como en la bienvenida de iPhone. */
@Composable
private fun Ilustracion() {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniTarjeta(stringResource(R.string.kind_link), "behance.net", stringResource(R.string.copied), SlotsColor.TarjetaSlot, false, Modifier.weight(1f))
            MiniTarjeta(stringResource(R.string.kind_text), androidx.compose.ui.res.pluralStringResource(R.plurals.words, 8, 8), "Gracias por escribir", SlotsColor.CardOscura, true, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MiniTarjeta(stringResource(R.string.kind_color), "#E2501D", "Naranja de marca", SlotsColor.Naranja, true, Modifier.weight(1f))
            MiniTarjeta(stringResource(R.string.kind_file), "PDF · 212 KB", "Contrato.pdf", SlotsColor.TarjetaSlot, false, Modifier.weight(1f))
        }
    }
}
