package app.getslots.ui

import androidx.compose.foundation.layout.size
import kotlinx.coroutines.delay
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Icon
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.Icons
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.AnimatedContent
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

object EstadoBienvenida {
    var visto by mutableStateOf<Boolean?>(null)
        internal set

    /** «Ver la bienvenida otra vez», desde Ajustes. */
    fun repetir(c: Context) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("visto", false).apply()
        visto = false
    }
}

/** Muestra la bienvenida la primera vez; después deja pasar al contenido. */
@Composable
fun PuertaDeBienvenida(contenido: @Composable () -> Unit) {
    val contexto = LocalContext.current
    val prefs = remember { contexto.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val visto = EstadoBienvenida.visto ?: prefs.getBoolean("visto", false)
    if (visto) contenido() else Bienvenida { prefs.edit().putBoolean("visto", true).apply(); EstadoBienvenida.visto = true }
}

@Composable
private fun Bienvenida(alTerminar: () -> Unit) {
    var pagina by remember { mutableIntStateOf(0) }
    val paginas = 2
    Column(Modifier.fillMaxSize().background(SlotsColor.Papel).statusBarsPadding().navigationBarsPadding().padding(16.dp)) {
        Box(Modifier.height(40.dp).background(SlotsColor.BotonSecundario, CircleShape).clickable(onClick = alTerminar).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.onb_skip), style = slotsText(15f), color = SlotsColor.TextoSecundario)
        }
        AnimatedContent(
            pagina, Modifier.weight(1f), label = "pagina",
            transitionSpec = {
                val sentido = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it * sentido } + fadeIn()) togetherWith (slideOutHorizontally { -it * sentido } + fadeOut())
            },
        ) { p ->
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)) {
                if (p == 0) {
                    Demo()
                    Texto(R.string.onb1_title, R.string.onb1_body)
                } else {
                    Texto(R.string.onb3_title, R.string.onb3_body)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Fila(Icons.Outlined.Widgets, R.string.quick_widget, R.string.quick_widget_detail)
                        Fila(Icons.Outlined.Dashboard, R.string.tile_label, R.string.quick_tile_detail)
                        Fila(Icons.Outlined.Share, R.string.quick_share, R.string.quick_share_detail)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(bottom = 18.dp), horizontalArrangement = Arrangement.Center) {
            repeat(paginas) { i ->
                Box(Modifier.padding(horizontal = 3.dp).height(7.dp).width(if (i == pagina) 18.dp else 7.dp).background(SlotsColor.TextoPrincipal.copy(alpha = if (i == pagina) 0.55f else 0.15f), CircleShape))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (pagina > 0) Box(Modifier.height(64.dp).background(SlotsColor.BotonSecundario, CircleShape).clickable { pagina-- }.padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.onb_back), style = slotsText(17f))
            }
            BotonPrimario(
                stringResource(if (pagina < paginas - 1) R.string.onb_next else R.string.onb_start),
                { if (pagina < paginas - 1) pagina++ else alTerminar() }, modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun Texto(titulo: Int, cuerpo: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(titulo), style = slotsText(40f, tracking = -0.04f, lineHeight = 1f))
        Text(stringResource(cuerpo), style = slotsText(16f, medium = false, lineHeight = 1.4f), color = SlotsColor.TextoTerciario)
    }
}

@Composable
private fun Fila(icono: ImageVector, titulo: Int, detalle: Int) {
    Row(
        Modifier.fillMaxWidth().background(SlotsColor.Tarjeta, RoundedCornerShape(20.dp)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(Modifier.size(40.dp).background(SlotsColor.AccionFondo, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icono, null, Modifier.size(20.dp), tint = SlotsColor.AccionTexto)
        }
        Column {
            Text(stringResource(titulo), style = slotsText(16f))
            Text(stringResource(detalle), style = slotsText(13f, medium = false), color = SlotsColor.TextoSecundario)
        }
    }
}

private data class Ejemplo(val detalle: String, val titulo: String, val fondo: Color?, val oscuro: Boolean)

/** Mini grilla de ejemplo: una card se «copia» sola cada tanto, como al tocar un slot. */
@Composable
private fun Demo() {
    var copiada by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(1600); copiada = (copiada + 1) % 4 } }
    val ejemplos = listOf(
        Ejemplo("Link\nbehance.net", stringResource(R.string.demo_portfolio), null, false),
        Ejemplo("${stringResource(R.string.kind_text)}\n${pluralStringResource(R.plurals.words, 8, 8)}", stringResource(R.string.demo_thanks), SlotsColor.CardOscura, true),
        Ejemplo("Color\n#E2501D", stringResource(R.string.demo_color), SlotsColor.Naranja, true),
        Ejemplo("${stringResource(R.string.kind_file)}\nPDF · 212 KB", stringResource(R.string.demo_contract), null, false),
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ejemplos.chunked(2).forEachIndexed { fila, par ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                par.forEachIndexed { col, e ->
                    val activa = fila * 2 + col == copiada
                    val escala by animateFloatAsState(if (activa) 0.97f else 1f, label = "demo")
                    Column(
                        Modifier.weight(1f).height(112.dp).scale(escala).background(e.fondo ?: SlotsColor.TarjetaSlot, RoundedCornerShape(20.dp)).padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(e.detalle, style = slotsText(11f, lineHeight = 1.2f), color = if (e.oscuro) Color.White.copy(alpha = 0.72f) else SlotsColor.TextoSecundario)
                            if (activa) Box(Modifier.size(22.dp).background(if (e.oscuro) Color.White else SlotsColor.Naranja, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Check, null, Modifier.size(13.dp), tint = if (e.oscuro) SlotsColor.Naranja else Color.White)
                            }
                        }
                        Text(
                            if (activa) stringResource(R.string.copied) else e.titulo, style = slotsText(20f, tracking = -0.03f, lineHeight = 0.95f),
                            color = if (e.oscuro) Color.White else SlotsColor.TextoPrincipal, maxLines = 2,
                        )
                    }
                }
            }
        }
    }
}
