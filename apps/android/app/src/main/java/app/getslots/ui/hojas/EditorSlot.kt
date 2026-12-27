package app.getslots.ui.hojas

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import app.getslots.R
import app.getslots.data.Adjuntos
import app.getslots.data.Contenido
import app.getslots.data.Portapapeles
import app.getslots.data.Slot
import app.getslots.data.TipoSlot
import app.getslots.ui.componentes.BotonPildora
import app.getslots.ui.componentes.EtiquetaCampo
import app.getslots.ui.slots.SlotsViewModel
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsRadio
import app.getslots.ui.theme.slotsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun contenidoDe(s: Slot): Contenido? = when {
    s.vacio -> null
    s.tipo == TipoSlot.IMAGEN -> Contenido.Imagen(s.archivo!!, s.ancho ?: 0, s.alto ?: 0, s.tamano ?: 0)
    s.tipo == TipoSlot.ARCHIVO -> Contenido.Archivo(s.archivo!!, s.nombreArchivo ?: s.archivo, s.tamano ?: 0)
    else -> Contenido.Texto(s.contenido.orEmpty())
}

/** «Editar slot» a pantalla completa (igual que EditSlotSheet en iPhone). */
@Composable
fun EditorSlot(vm: SlotsViewModel, slot: Slot, alVaciar: () -> Unit, onCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val ui by vm.ui.collectAsState()
    var titulo by remember { mutableStateOf(slot.titulo) }
    var borrador by remember { mutableStateOf(contenidoDe(slot)) }
    var texto by remember { mutableStateOf((contenidoDe(slot) as? Contenido.Texto)?.texto.orEmpty()) }
    var biblioteca by remember { mutableStateOf(slot.bibliotecaId) }
    var descartar by remember { mutableStateOf(false) }
    var menuBibliotecas by remember { mutableStateOf(false) }

    val esTexto = borrador == null || borrador is Contenido.Texto
    val efectivo: Contenido? = if (esTexto) texto.trim().takeIf { it.isNotEmpty() }?.let { Contenido.Texto(it) } else borrador
    val cambioContenido = efectivo != contenidoDe(slot)
    val hayCambios = cambioContenido || titulo.trim() != slot.titulo || biblioteca != slot.bibliotecaId

    fun poner(c: Contenido) {
        borrador = c
        texto = (c as? Contenido.Texto)?.texto.orEmpty()
    }
    val fotos = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { Adjuntos.importarImagen(contexto, it) }?.let(::poner)
    }
    fun cerrar() { if (hayCambios) descartar = true else onCerrar() }
    fun guardar() {
        vm.actualizarSlot(slot.id, titulo, efectivo, slot.fondo, cambiarContenido = cambioContenido)
        if (biblioteca != slot.bibliotecaId) vm.moverABiblioteca(slot.id, biblioteca)
        onCerrar()
    }

    BackHandler { if (descartar) descartar = false else cerrar() }
    run {
        // Capa a pantalla completa sobre la grilla; se come los toques para que no pasen abajo.
        Box(Modifier.fillMaxSize().background(SlotsColor.Papel).pointerInput(Unit) { detectTapGestures { } }) {
            Column(
                Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    BotonPildora(stringResource(R.string.cancel), ::cerrar, fondo = SlotsColor.BotonSecundario, tinte = SlotsColor.TextoPrincipal)
                    Text(
                        ui.bibliotecas.firstOrNull { it.id == biblioteca }?.nombre.orEmpty(), style = slotsText(15f),
                        color = SlotsColor.TextoSecundario, maxLines = 1, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                    )
                    BotonPildora(stringResource(R.string.save), ::guardar)
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EtiquetaCampo(stringResource(R.string.field_card_title))
                    BasicTextField(
                        titulo, { titulo = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                        textStyle = slotsText(32f, tracking = -0.035f).copy(color = SlotsColor.TextoPrincipal),
                        cursorBrush = SolidColor(SlotsColor.Naranja),
                        decorationBox = { campo ->
                            if (titulo.isEmpty()) Text(stringResource(R.string.no_name), style = slotsText(32f, tracking = -0.035f), color = SlotsColor.TextoSecundario)
                            campo()
                        },
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(SlotsColor.BordePunteado))
                }
                // Contenido
                Column(
                    Modifier.weight(1f).fillMaxWidth().background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(resumen(efectivo), style = slotsText(12f), color = SlotsColor.TextoSecundario)
                        if (esTexto) Text(stringResource(R.string.tap_to_edit), style = slotsText(12f), color = SlotsColor.TextoSecundario)
                    }
                    when (val c = borrador) {
                        is Contenido.Imagen -> {
                            var bmp by remember(c.archivo) { mutableStateOf<ImageBitmap?>(null) }
                            LaunchedEffect(c.archivo) { bmp = withContext(Dispatchers.IO) { Adjuntos.miniatura(contexto, c.archivo, 1400)?.asImageBitmap() } }
                            bmp?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                        }
                        is Contenido.Archivo -> Text(c.nombre, style = slotsText(22f, tracking = -0.02f, lineHeight = 1.1f))
                        else -> BasicTextField(
                            texto, { texto = it }, modifier = Modifier.fillMaxSize(),
                            textStyle = slotsText(17f, medium = false, lineHeight = 1.4f).copy(color = SlotsColor.TextoPrincipal),
                            cursorBrush = SolidColor(SlotsColor.TextoPrincipal),
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Accion(stringResource(R.string.paste_two_lines), Icons.Outlined.ContentPaste, Modifier.weight(1f)) {
                        Portapapeles.leerContenido(contexto)?.let(::poner)
                    }
                    Accion(stringResource(R.string.to_image_two_lines), Icons.Outlined.Image, Modifier.weight(1f)) {
                        fotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    Box(Modifier.weight(1f)) {
                        Accion(stringResource(R.string.move_two_lines), Icons.AutoMirrored.Outlined.ArrowForward, Modifier.fillMaxWidth()) { menuBibliotecas = true }
                        DropdownMenu(menuBibliotecas, { menuBibliotecas = false }, containerColor = SlotsColor.Tarjeta) {
                            ui.bibliotecas.forEach { b ->
                                DropdownMenuItem(
                                    text = { Text(b.nombre, style = slotsText(15f)) },
                                    trailingIcon = { if (b.id == biblioteca) Icon(Icons.Outlined.Check, null, Modifier.size(16.dp)) },
                                    onClick = { biblioteca = b.id; menuBibliotecas = false },
                                )
                            }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth().height(56.dp).background(SlotsColor.Rosado, CircleShape).clickable { onCerrar(); alVaciar() },
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Outlined.DeleteOutline, null, Modifier.size(18.dp), tint = SlotsColor.RosadoTexto)
                    Text(stringResource(R.string.slot_clear), style = slotsText(16f), color = SlotsColor.RosadoTexto, modifier = Modifier.padding(start = 8.dp))
                }
            }
            if (descartar) {
                Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.32f)).clickable { descartar = false })
                Column(
                    Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(8.dp).fillMaxWidth()
                        .background(SlotsColor.Papel, RoundedCornerShape(32.dp)).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(R.string.discard_title), style = slotsText(24f, tracking = -0.02f, lineHeight = 1.1f))
                    Text(stringResource(R.string.discard_message), style = slotsText(15f, medium = false), color = SlotsColor.TextoTerciario)
                    BotonAncho(stringResource(R.string.discard), SlotsColor.Rosado, SlotsColor.RosadoTexto, onCerrar)
                    BotonAncho(stringResource(R.string.keep_editing), SlotsColor.AccionFondo, SlotsColor.AccionTexto) { descartar = false }
                }
            }
        }
    }
}

@Composable
private fun resumen(c: Contenido?): String = when (c) {
    null -> stringResource(R.string.slot_empty)
    is Contenido.Imagen -> "${stringResource(R.string.kind_image)} · ${c.ancho} × ${c.alto}"
    is Contenido.Archivo -> stringResource(R.string.kind_file)
    is Contenido.Texto -> {
        val palabras = c.texto.split(Regex("\\s+")).count { it.isNotEmpty() }
        val tipo = stringResource(if (c.texto.startsWith("http", ignoreCase = true)) R.string.kind_link else R.string.kind_text)
        "$tipo · ${pluralStringResource(R.plurals.words, palabras, palabras)}"
    }
}

@Composable
private fun Accion(texto: String, icono: ImageVector, modifier: Modifier, alTocar: () -> Unit) {
    Column(
        modifier.height(76.dp).background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp)).clickable(onClick = alTocar),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(icono, null, Modifier.size(18.dp))
        Text(texto, style = slotsText(13f, lineHeight = 1.15f), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun BotonAncho(texto: String, fondo: androidx.compose.ui.graphics.Color, color: androidx.compose.ui.graphics.Color, alTocar: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(56.dp).background(fondo, CircleShape).clickable(onClick = alTocar), contentAlignment = Alignment.Center) {
        Text(texto, style = slotsText(16f), color = color)
    }
}
