package app.getslots.ui.slots

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.data.Adjuntos
import app.getslots.data.Biblioteca
import app.getslots.data.FONDO_DEGRADE
import app.getslots.data.Slot
import app.getslots.data.TipoSlot
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.slotsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AccionesSlot(
    val editar: () -> Unit,
    val verContenido: () -> Unit,
    val renombrar: () -> Unit,
    val fondo: (String?) -> Unit,
    val pegar: () -> Unit,
    val mover: (String) -> Unit,
    val vaciar: () -> Unit,
)

private enum class Pagina { PRINCIPAL, FONDO, MOVER }

/** Menú al mantener presionado un slot, con la vista previa arriba (el «peek» de iPhone). */
@Composable
fun MenuSlot(
    abierto: Boolean, slot: Slot, otras: List<Biblioteca>, hayPortapapeles: Boolean, puedeQuitar: Boolean,
    acciones: AccionesSlot, onCerrar: () -> Unit,
) {
    var pagina by remember(abierto) { mutableStateOf(Pagina.PRINCIPAL) }
    DropdownMenu(abierto, onCerrar, containerColor = SlotsColor.Tarjeta, modifier = Modifier.width(260.dp)) {
        @Composable
        fun item(texto: String, icono: androidx.compose.ui.graphics.vector.ImageVector, destructivo: Boolean = false, cerrar: Boolean = true, alTocar: () -> Unit) {
            val color = if (destructivo) SlotsColor.RosadoTexto else SlotsColor.TextoPrincipal
            DropdownMenuItem(
                text = { Text(texto, style = slotsText(15f), color = color) },
                leadingIcon = { Icon(icono, null, Modifier.size(20.dp), tint = color) },
                onClick = { if (cerrar) onCerrar(); alTocar() },
            )
        }
        when (pagina) {
            Pagina.FONDO -> {
                val opciones = listOf(
                    null to R.string.bg_default, FONDO_DEGRADE to R.string.bg_gradient,
                    "#111111" to R.string.bg_ink, "#E2501D" to R.string.bg_orange, "#E7DED2" to R.string.bg_sand,
                )
                opciones.forEach { (hex, nombre) ->
                    val punto = when (hex) {
                        null -> SlotsColor.Piedra
                        FONDO_DEGRADE -> SlotsColor.NaranjaClaro
                        else -> Color(0xFF000000 or hex.removePrefix("#").toLong(16))
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(nombre), style = slotsText(15f)) },
                        leadingIcon = { Box(Modifier.size(16.dp).background(punto, CircleShape).border(0.5.dp, SlotsColor.BordePunteado, CircleShape)) },
                        trailingIcon = { if (slot.fondo == hex) Icon(Icons.Outlined.Check, null, Modifier.size(16.dp)) },
                        onClick = { onCerrar(); acciones.fondo(hex) },
                    )
                }
            }
            Pagina.MOVER -> otras.forEach { b ->
                item(b.nombre, Icons.AutoMirrored.Outlined.ArrowForward) { acciones.mover(b.id) }
            }
            Pagina.PRINCIPAL -> if (!slot.vacio) {
                VistaPrevia(slot)
                item(stringResource(R.string.edit), Icons.Outlined.Edit) { acciones.editar() }
                val texto = slot.contenido.orEmpty()
                if (slot.tipo == TipoSlot.TEXTO && (texto.length > 120 || '\n' in texto)) {
                    item(stringResource(R.string.view_content), Icons.AutoMirrored.Outlined.Notes) { acciones.verContenido() }
                }
                item(stringResource(R.string.rename), Icons.Outlined.DriveFileRenameOutline) { acciones.renombrar() }
                item(stringResource(R.string.bg_color), Icons.Outlined.Palette, cerrar = false) { pagina = Pagina.FONDO }
                if (hayPortapapeles) item(stringResource(R.string.replace_clipboard), Icons.Outlined.SwapHoriz) { acciones.pegar() }
                if (otras.size == 1) item(stringResource(R.string.move_to, otras[0].nombre), Icons.AutoMirrored.Outlined.ArrowForward) { acciones.mover(otras[0].id) }
                else if (otras.isNotEmpty()) item(stringResource(R.string.move_to_more), Icons.AutoMirrored.Outlined.ArrowForward, cerrar = false) { pagina = Pagina.MOVER }
                HorizontalDivider(color = SlotsColor.BordePunteado.copy(alpha = 0.3f))
                item(stringResource(R.string.slot_clear), Icons.Outlined.DeleteOutline, destructivo = true) { acciones.vaciar() }
            } else {
                item(stringResource(R.string.add_content), Icons.Outlined.Add) { acciones.editar() }
                item(stringResource(R.string.rename), Icons.Outlined.DriveFileRenameOutline) { acciones.renombrar() }
                if (hayPortapapeles) item(stringResource(R.string.paste_clipboard), Icons.Outlined.ContentPaste) { acciones.pegar() }
                if (puedeQuitar) {
                    HorizontalDivider(color = SlotsColor.BordePunteado.copy(alpha = 0.3f))
                    item(stringResource(R.string.slot_remove), Icons.Outlined.DeleteOutline, destructivo = true) { acciones.vaciar() }
                }
            }
        }
    }
}

@Composable
private fun VistaPrevia(slot: Slot) {
    val contexto = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        when (slot.tipo) {
            TipoSlot.IMAGEN -> {
                var bmp by remember(slot.archivo) { mutableStateOf<ImageBitmap?>(null) }
                LaunchedEffect(slot.archivo) {
                    bmp = withContext(Dispatchers.IO) { slot.archivo?.let { Adjuntos.miniatura(contexto, it, 600)?.asImageBitmap() } }
                }
                bmp?.let { Image(it, null, Modifier.fillMaxWidth().heightIn(max = 180.dp), contentScale = ContentScale.Fit) }
            }
            else -> Text(
                slot.nombreArchivo ?: slot.contenido.orEmpty().trim(),
                style = slotsText(14f, medium = false, lineHeight = 1.35f), color = SlotsColor.TextoSecundario,
                maxLines = 8, overflow = TextOverflow.Ellipsis,
            )
        }
    }
    HorizontalDivider(color = SlotsColor.BordePunteado.copy(alpha = 0.3f))
}
