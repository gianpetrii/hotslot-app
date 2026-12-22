package app.getslots.ui.hojas

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.ui.componentes.bordePunteado
import androidx.compose.material.icons.outlined.PhotoCamera
import app.getslots.data.Adjuntos
import app.getslots.data.Contenido
import app.getslots.data.FONDO_DEGRADE
import app.getslots.data.Portapapeles
import app.getslots.data.Slot
import app.getslots.data.TipoSlot
import app.getslots.ui.componentes.BotonPrimario
import app.getslots.ui.componentes.CabeceraHoja
import app.getslots.ui.componentes.CampoSlots
import app.getslots.ui.componentes.EtiquetaCampo
import app.getslots.ui.componentes.HojaSlots
import app.getslots.ui.componentes.SelectorBiblioteca
import app.getslots.ui.slots.SlotsViewModel
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsRadio
import app.getslots.ui.theme.slotsText

private enum class Entrada(val icono: ImageVector, val etiqueta: Int) {
    TEXTO(Icons.AutoMirrored.Outlined.Notes, R.string.kind_text),
    IMAGEN(Icons.Outlined.Image, R.string.kind_image),
    ARCHIVO(Icons.Outlined.InsertDriveFile, R.string.kind_file),
}

private fun adjuntoDe(s: Slot): Contenido? = when {
    s.tipo == TipoSlot.IMAGEN && s.archivo != null -> Contenido.Imagen(s.archivo, s.ancho ?: 0, s.alto ?: 0, s.tamano ?: 0)
    s.tipo == TipoSlot.ARCHIVO && s.archivo != null -> Contenido.Archivo(s.archivo, s.nombreArchivo ?: s.archivo, s.tamano ?: 0)
    else -> null
}

/** Hoja «Nuevo slot» (slot = null o vacío) y «Editar slot» (con contenido). */
@Composable
fun HojaSlot(vm: SlotsViewModel, slot: Slot?, prefill: String?, usarPortapapeles: Boolean, bibliotecaInicial: String?, onCerrar: () -> Unit) {
    val contexto = LocalContext.current
    val ui by vm.ui.collectAsState()
    val esNuevo = slot == null || slot.vacio

    var entrada by remember { mutableStateOf(when (slot?.tipo) { TipoSlot.IMAGEN -> Entrada.IMAGEN; TipoSlot.ARCHIVO -> Entrada.ARCHIVO; else -> Entrada.TEXTO }) }
    var texto by remember { mutableStateOf(slot?.takeIf { !it.vacio }?.contenido ?: prefill ?: "") }
    var adjunto by remember { mutableStateOf(slot?.let(::adjuntoDe)) }
    var titulo by remember { mutableStateOf(slot?.tituloPropio.orEmpty()) }
    var bibliotecaId by remember { mutableStateOf(bibliotecaInicial) }
    var fondo by remember { mutableStateOf(slot?.fondo) }
    var nuevaBiblioteca by remember { mutableStateOf(false) }

    val fotos = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { Adjuntos.importarImagen(contexto, it) }?.let { adjunto = it; entrada = Entrada.IMAGEN }
    }
    val archivos = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { Adjuntos.importarArchivo(contexto, it) }?.let { adjunto = it; entrada = Entrada.ARCHIVO }
    }

    var fotoPendiente by remember { mutableStateOf<java.io.File?>(null) }
    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = fotoPendiente ?: return@rememberLauncherForActivityResult
        if (ok) Adjuntos.importarImagen(contexto, androidx.core.content.FileProvider.getUriForFile(contexto, Adjuntos.AUTORIDAD, f))
            ?.let { adjunto = it; entrada = Entrada.IMAGEN }
        f.delete()
    }
    fun sacarFoto() {
        val f = Adjuntos.archivo(contexto, "foto-temporal.jpg")
        fotoPendiente = f
        runCatching { camara.launch(androidx.core.content.FileProvider.getUriForFile(contexto, Adjuntos.AUTORIDAD, f)) }
    }
    fun usarCopiado() {
        when (val c = Portapapeles.leerContenido(contexto)) {
            is Contenido.Texto -> { entrada = Entrada.TEXTO; texto = c.texto }
            is Contenido.Imagen -> { entrada = Entrada.IMAGEN; adjunto = c }
            is Contenido.Archivo -> { entrada = Entrada.ARCHIVO; adjunto = c }
            null -> Unit
        }
    }
    val hayCopiado = remember { Portapapeles.hayContenido(contexto) }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (usarPortapapeles) usarCopiado() }

    val contenido: Contenido? = when (entrada) {
        Entrada.TEXTO -> texto.trim().takeIf { it.isNotEmpty() }?.let { Contenido.Texto(it) }
        Entrada.IMAGEN -> adjunto as? Contenido.Imagen
        Entrada.ARCHIVO -> adjunto as? Contenido.Archivo
    }

    val textoImagen = stringResource(R.string.kind_image)
    val sugerido = nombreSugerido(contenido, textoImagen)

    fun guardar() {
        val c = contenido ?: return
        val t = titulo.trim().ifEmpty { sugerido.ifEmpty { null } }
        if (slot == null) {
            val destino = bibliotecaId ?: return
            vm.agregarSlot(destino, c, t, fondo) { onCerrar() }
        } else {
            vm.actualizarSlot(slot.id, t ?: "", c, fondo, cambiarContenido = true)
            onCerrar()
        }
    }

    HojaSlots(onCerrar) {
        CabeceraHoja(stringResource(if (esNuevo) R.string.slot_new_title else R.string.slot_edit_title), onCerrar)
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (esNuevo && hayCopiado && contenido == null) TarjetaPortapapeles(::usarCopiado)
            // Contenido
            when (entrada) {
                Entrada.TEXTO -> CampoSlots(texto, { texto = it }, stringResource(R.string.slot_text_placeholder), alto = 140.dp, unaLinea = false)
                Entrada.IMAGEN -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (adjunto == null) BotonElegir(stringResource(R.string.take_photo), Icons.Outlined.PhotoCamera, Modifier.fillMaxWidth(), ::sacarFoto)
                    TarjetaAdjunto(adjunto, true, alElegir = { fotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
                }
                else -> TarjetaAdjunto(adjunto, entrada == Entrada.IMAGEN, alElegir = {
                    if (entrada == Entrada.IMAGEN) fotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    else archivos.launch(arrayOf("*/*"))
                })
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EtiquetaCampo(stringResource(R.string.field_type))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Entrada.entries.forEach { e ->
                        val activa = e == entrada
                        Column(
                            Modifier.weight(1f).height(96.dp)
                                .background(if (activa) SlotsColor.Naranja else SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp))
                                .clickable {
                                    entrada = e
                                    if (e == Entrada.IMAGEN && adjunto !is Contenido.Imagen) { adjunto = null; fotos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                                    if (e == Entrada.ARCHIVO && adjunto !is Contenido.Archivo) { adjunto = null; archivos.launch(arrayOf("*/*")) }
                                },
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(e.icono, null, Modifier.size(24.dp), tint = if (activa) Color.White else SlotsColor.TextoPrincipal)
                            Text(stringResource(e.etiqueta), style = slotsText(15f), color = if (activa) Color.White else SlotsColor.TextoPrincipal, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                EtiquetaCampo(stringResource(R.string.field_card_name))
                CampoSlots(titulo, { titulo = it }, sugerido)
            }
            if (slot == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EtiquetaCampo(stringResource(R.string.field_library))
                    SelectorBiblioteca(ui.bibliotecas, bibliotecaId, { bibliotecaId = it }, { nuevaBiblioteca = true })
                }
            } else if (slot.tipo != TipoSlot.COLOR) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EtiquetaCampo(stringResource(R.string.field_background))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        listOf<String?>(null, "#111111", "#E2501D", "#E7DED2", FONDO_DEGRADE).forEach { f ->
                            val color = when (f) { null -> SlotsColor.TarjetaSlot; FONDO_DEGRADE -> SlotsColor.NaranjaClaro; else -> Color(0xFF000000 or f.removePrefix("#").toLong(16)) }
                            Box(
                                Modifier.size(40.dp).background(color, CircleShape)
                                    .border(if (fondo == f) 2.dp else 1.dp, if (fondo == f) SlotsColor.TextoPrincipal else SlotsColor.BordePunteado, CircleShape)
                                    .clickable { fondo = f },
                            )
                        }
                    }
                }
            }
        }
        BotonPrimario(stringResource(if (esNuevo) R.string.slot_save_new else R.string.save), ::guardar, habilitado = contenido != null && (slot != null || bibliotecaId != null))
        if (slot != null && !slot.vacio) {
            Text(
                stringResource(R.string.slot_clear), style = slotsText(15f), color = SlotsColor.RosadoTexto,
                modifier = Modifier.fillMaxWidth().height(44.dp).clickable {
                    vm.borrarSlot(slot.id) { }
                    onCerrar()
                }.padding(top = 12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    if (nuevaBiblioteca) HojaBiblioteca(null, vm, alCrear = { bibliotecaId = it }) { nuevaBiblioteca = false }
}

/** Nombre propuesto según el contenido (igual que en iPhone). */
internal fun nombreSugerido(c: Contenido?, textoImagen: String): String = when (c) {
    null -> ""
    is Contenido.Imagen -> textoImagen
    is Contenido.Archivo -> c.nombre
    is Contenido.Texto -> {
        val t = c.texto.trim()
        val host = if (t.startsWith("http", ignoreCase = true) && t.none { it.isWhitespace() }) t.substringAfter("://").substringBefore('/').removePrefix("www.") else ""
        val palabras = t.split(Regex("\\s+"))
        val nombre = palabras.take(4).joinToString(" ")
        when {
            host.isNotEmpty() -> host
            Regex("^#[0-9a-fA-F]{6}$").matches(t) -> t.uppercase()
            palabras.size > 4 || nombre.length > 28 -> nombre.take(28).trim() + "…"
            else -> nombre
        }
    }
}

/** «En tu portapapeles · Tenés algo copiado». */
@Composable
private fun TarjetaPortapapeles(alUsar: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(SlotsColor.AccionFondo, RoundedCornerShape(SlotsRadio.Card.dp)).clickable(onClick = alUsar).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.in_clipboard), style = slotsText(13f), color = SlotsColor.AccionTexto.copy(alpha = 0.75f))
            Text(stringResource(R.string.use), style = slotsText(13f), color = SlotsColor.Naranja)
        }
        Text(stringResource(R.string.something_copied), style = slotsText(22f, tracking = -0.02f, lineHeight = 1.1f), color = SlotsColor.AccionTexto)
    }
}

@Composable
private fun BotonElegir(texto: String, icono: ImageVector, modifier: Modifier, alTocar: () -> Unit) {
    Row(
        modifier.height(72.dp).bordePunteado(SlotsRadio.Card.dp).clickable(onClick = alTocar),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icono, null, Modifier.size(18.dp))
        Text(texto, style = slotsText(15f), modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun TarjetaAdjunto(adjunto: Contenido?, esImagen: Boolean, alElegir: () -> Unit) {
    val contexto = LocalContext.current
    val detalle = when (adjunto) {
        is Contenido.Imagen -> "${stringResource(R.string.kind_image)} · ${adjunto.ancho} × ${adjunto.alto}"
        is Contenido.Archivo -> adjunto.nombre
        else -> stringResource(if (esImagen) R.string.pick_image else R.string.pick_file)
    }
    Row(
        Modifier.fillMaxWidth().height(140.dp).background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp)).clickable(onClick = alElegir).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(detalle, style = slotsText(17f), color = if (adjunto == null) SlotsColor.TextoSecundario else SlotsColor.TextoPrincipal, modifier = Modifier.weight(1f))
        Text(stringResource(if (adjunto == null) R.string.pick else R.string.change), style = slotsText(13f), color = SlotsColor.Acento)
    }
    @Suppress("UNUSED_VARIABLE") val ctx = contexto
}
