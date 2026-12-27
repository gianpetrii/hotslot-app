package app.getslots.ui.slots

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.data.Adjuntos
import app.getslots.data.FONDO_DEGRADE
import app.getslots.data.Slot
import app.getslots.data.TipoSlot
import app.getslots.ui.componentes.bordePunteado
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsRadio
import app.getslots.ui.theme.slotsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Las imágenes verticales ocupan dos filas. */
fun filasDe(slot: Slot): Int {
    val a = slot.ancho ?: return 1
    val h = slot.alto ?: return 1
    return if (slot.tipo == TipoSlot.IMAGEN && a > 0 && h.toFloat() / a > 1.15f) 2 else 1
}

private fun colorDe(hex: String?): Color? =
    hex?.removePrefix("#")?.takeIf { it.length == 6 }?.toLongOrNull(16)?.let { Color(0xFF000000 or it) }

/** Card de un slot en la grilla (mismas medidas que SlotCardView en iOS). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TarjetaSlot(
    slot: Slot,
    copiada: Boolean,
    editando: Boolean,
    alTocar: () -> Unit,
    alEditar: () -> Unit,
    alVaciar: () -> Unit,
    puedeVaciar: Boolean,
    modifier: Modifier = Modifier,
    alMantener: (() -> Unit)? = null,
    esDestino: Boolean = false,
) {
    val contexto = LocalContext.current
    val vacia = slot.vacio
    val fuente = remember { MutableInteractionSource() }
    val apoyada by fuente.collectIsPressedAsState()
    val escala by animateFloatAsState(if (copiada) 0.97f else if (apoyada) 0.96f else 1f, label = "escala")

    val hexColor = if (slot.tipo == TipoSlot.COLOR) slot.contenido else null
    val fondoHex = hexColor ?: slot.fondo
    val esImagen = slot.tipo == TipoSlot.IMAGEN && !vacia
    val claro = esImagen || fondoHex == FONDO_DEGRADE || TextosTarjeta.esOscuro(fondoHex)
    // Sin color propio: usa el fondo predeterminado, que cambia con el tema (igual que iOS).
    val predeterminada = !esImagen && fondoHex != FONDO_DEGRADE && colorDe(fondoHex) == null
    val primario = if (claro) Color.White else if (predeterminada) SlotsColor.TextoPrincipal else SlotsColor.Tinta
    val secundario = if (esImagen) Color.White else if (claro) Color.White.copy(alpha = 0.72f)
    else if (predeterminada) SlotsColor.TextoSecundario else SlotsColor.TintaSecundaria
    // Cruz de editar: pastilla clara sobre colores propios, del tema sobre el resto.
    val sobreColor = claro || (!vacia && !predeterminada)
    val forma = RoundedCornerShape(SlotsRadio.Card.dp)

    Box(
        modifier.scale(escala)
            .then(if (copiada) Modifier.shadow(15.dp, forma, ambientColor = Color(0xFFE2470F), spotColor = Color(0xFFE2470F)) else Modifier)
            .clip(forma)
            .then(if (vacia) Modifier.bordePunteado(SlotsRadio.Card.dp, trazo = 5f, hueco = 4f) else Modifier)
            .then(if (!vacia && !esImagen && TextosTarjeta.esOscuro(fondoHex)) Modifier.border(1.dp, SlotsColor.BordeCardOscura, forma) else Modifier)
            .then(if (esDestino) Modifier.bordePunteado(SlotsRadio.Card.dp, color = SlotsColor.Naranja, grosor = 2.dp, trazo = 6f, hueco = 4f) else Modifier)
            .combinedClickable(interactionSource = fuente, indication = null, onClick = alTocar, onLongClick = alMantener),
    ) {
        // Fondo
        when {
            vacia -> Unit
            esImagen -> {
                var bmp by remember(slot.archivo) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
                LaunchedEffect(slot.archivo) {
                    bmp = withContext(Dispatchers.IO) { slot.archivo?.let { Adjuntos.miniatura(contexto, it, 900)?.asImageBitmap() } }
                }
                Box(Modifier.fillMaxSize().background(SlotsColor.CardOscura))
                bmp?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.35f), 0.35f to Color.Transparent, 0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.5f),
                        ),
                    ),
                )
            }
            fondoHex == FONDO_DEGRADE -> Image(painterResource(R.drawable.degrade_naranja), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else -> Box(Modifier.fillMaxSize().background(colorDe(fondoHex) ?: SlotsColor.TarjetaSlot))
        }

        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                if (editando && !copiada && (!vacia || puedeVaciar)) {
                    Box(
                        Modifier.size(28.dp).clip(RoundedCornerShape(9.dp))
                            .background(if (sobreColor) Color.White.copy(alpha = 0.9f) else SlotsColor.BotonSecundario)
                            .clickable(onClick = alVaciar),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.Close, stringResource(if (vacia) R.string.slot_remove else R.string.slot_clear), Modifier.size(14.dp), tint = if (sobreColor) SlotsColor.Tinta else SlotsColor.TextoPrincipal) }
                }
                // En modo Editar no se repite el tipo y el detalle: ya se ven en la vista normal.
                val previa = if (vacia) null else TextosTarjeta.vistaPrevia(slot)
                if (!editando && previa != null) {
                    // Texto: se ve el contenido; sin nombre ocupa más líneas.
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(TextosTarjeta.tipo(contexto, slot), style = slotsText(12f, lineHeight = 1.2f), color = secundario)
                        Text(
                            previa, style = slotsText(13f, medium = false, lineHeight = 1.25f), color = primario,
                            maxLines = if (slot.titulo.isBlank()) 6 else 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else if (!editando) {
                    Text(
                        if (vacia) "Slot ${slot.orden}\n${stringResource(R.string.slot_empty)}"
                        else "${TextosTarjeta.tipo(contexto, slot)}\n${TextosTarjeta.detalle(contexto, slot)}",
                        style = slotsText(12f, lineHeight = 1.2f), color = secundario, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                } else Spacer(Modifier.weight(1f))
                if (copiada) {
                    Box(
                        Modifier.size(24.dp).clip(RoundedCornerShape(9.dp)).background(if (claro) Color.White else SlotsColor.Naranja),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Outlined.Check, null, Modifier.size(14.dp), tint = if (claro) SlotsColor.Naranja else Color.White) }
                } else if (editando) {
                    Box(
                        Modifier.size(28.dp).clip(RoundedCornerShape(9.dp))
                            .background(if (sobreColor) Color.White.copy(alpha = 0.9f) else SlotsColor.BotonSecundario),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Filled.DragIndicator, null, Modifier.size(16.dp), tint = if (sobreColor) SlotsColor.Tinta else SlotsColor.TextoPrincipal) }
                } else if (!vacia) {
                    // Lápiz: abre el editor sin pasar por el toque principal.
                    Box(Modifier.size(32.dp).clickable(onClick = alEditar), contentAlignment = Alignment.TopEnd) {
                        Icon(Icons.Outlined.Edit, stringResource(R.string.edit), Modifier.padding(top = 2.dp).size(15.dp), tint = primario)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            val titulo = if (copiada) stringResource(R.string.copied)
            else if (vacia) (slot.tituloPropio ?: stringResource(R.string.slot_empty))
            else TextosTarjeta.titulo(contexto, slot)
            if (titulo.isNotEmpty()) TituloTarjeta(titulo, if (vacia) SlotsColor.TextoSecundario else primario)
        }
    }
}

/** Título de 26 pt con tracking apretado; se achica hasta 0,8 si no entra en 3 líneas (como minimumScaleFactor). */
@Composable
private fun TituloTarjeta(texto: String, color: Color) {
    var escala by remember(texto) { mutableFloatStateOf(1f) }
    Text(
        texto,
        style = slotsText(26f * escala, tracking = -0.035f, lineHeight = 0.95f),
        color = color, maxLines = 3, overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (it.hasVisualOverflow && escala > 0.8f) escala = (escala - 0.05f).coerceAtLeast(0.8f) },
    )
}
