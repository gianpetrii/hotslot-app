package app.getslots.ui.slots

import androidx.compose.foundation.border
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.zIndex
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.getslots.R
import app.getslots.data.Portapapeles
import app.getslots.data.Slot
import app.getslots.ui.componentes.BotonPildora
import app.getslots.ui.componentes.BotonRedondo
import app.getslots.ui.componentes.bordePunteado
import app.getslots.ui.hojas.HojaAjustes
import app.getslots.ui.hojas.HojaBiblioteca
import app.getslots.ui.hojas.HojaConfirmar
import app.getslots.ui.hojas.HojaHistorial
import app.getslots.ui.hojas.HojaSlot
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsRadio
import app.getslots.ui.theme.slotsText
import kotlinx.coroutines.delay

private sealed interface PedidoSlot {
    data class Nuevo(val usarPortapapeles: Boolean = false) : PedidoSlot
    data class Editar(val slot: Slot) : PedidoSlot
}

private data class Aviso(val etiqueta: String, val detalle: String)

/** Pantalla principal: la grilla de la biblioteca activa y la barra de bibliotecas. */
@Composable
fun SlotsScreen(vm: SlotsViewModel = viewModel()) {
    val ui by vm.ui.collectAsState()
    val contexto = LocalContext.current
    val nombreInicial = stringResource(R.string.library_default)
    val copiadoTxt = stringResource(R.string.copied)

    var editando by remember { mutableStateOf(false) }
    var copiadoId by remember { mutableStateOf<String?>(null) }
    var aviso by remember { mutableStateOf<Aviso?>(null) }
    var deshacer by remember { mutableStateOf<Pair<Slot, String>?>(null) }
    var pedido by remember { mutableStateOf<PedidoSlot?>(null) }
    var historial by remember { mutableStateOf(false) }
    var ajustes by remember { mutableStateOf(false) }
    var nuevaBiblioteca by remember { mutableStateOf(false) }
    var renombrando by remember { mutableStateOf<app.getslots.data.Biblioteca?>(null) }
    var borrando by remember { mutableStateOf<app.getslots.data.Biblioteca?>(null) }
    var hayPortapapeles by remember { mutableStateOf(false) }
    val limites = remember { mutableMapOf<String, androidx.compose.ui.geometry.Rect>() }
    var arrastrando by remember { mutableStateOf<String?>(null) }
    var desplazamiento by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

    LaunchedEffect(Unit) { vm.iniciar(nombreInicial) }
    LaunchedEffect(historial, pedido, ui.activa?.id) { hayPortapapeles = Portapapeles.hayContenido(contexto) }
    LaunchedEffect(copiadoId) { if (copiadoId != null) { delay(1500); copiadoId = null } }
    LaunchedEffect(aviso) { if (aviso != null) { delay(2000); aviso = null } }
    LaunchedEffect(deshacer) { if (deshacer != null) { delay(4000); deshacer = null } }

    val hayContenido = ui.slots.any { !it.vacio }
    val textoSlotVaciado = stringResource(R.string.slot_cleared)

    fun tocar(slot: Slot) {
        if (editando) { pedido = PedidoSlot.Editar(slot); return }
        if (slot.vacio) { pedido = PedidoSlot.Editar(slot); return }
        if (Portapapeles.copiar(contexto, slot)) {
            copiadoId = slot.id
            aviso = Aviso(copiadoTxt, TextosTarjeta.titulo(contexto, slot))
        }
    }

    Box(Modifier.fillMaxSize().background(SlotsColor.Papel)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 16.dp).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Cabecera(
                titulo = if (editando) stringResource(R.string.edit_mode) else (ui.activa?.nombre ?: "Slots"),
                editando = editando,
                alTocarTitulo = { if (!editando) renombrando = ui.activa },
                alHistorial = { historial = true },
                alAjustes = { ajustes = true },
                alNuevo = { pedido = PedidoSlot.Nuevo() },
                alEditar = { editando = true },
                alListo = { editando = false },
            )
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (hayContenido || editando) {
                    GrillaSlots {
                        ui.slots.forEach { slot ->
                            key(slot.id) {
                                TarjetaSlot(
                                    slot = slot, copiada = copiadoId == slot.id, editando = editando,
                                    alTocar = { tocar(slot) }, alEditar = { pedido = PedidoSlot.Editar(slot) },
                                    puedeVaciar = vm.puedeQuitar(slot),
                                    alVaciar = { vm.borrarSlot(slot.id) { previo -> previo?.let { deshacer = it to textoSlotVaciado } } },
                                    modifier = Modifier.filas(filasDe(slot))
                                        .onGloballyPositioned { limites[slot.id] = it.boundsInRoot() }
                                        .zIndex(if (arrastrando == slot.id) 1f else 0f)
                                        .graphicsLayer {
                                            if (arrastrando == slot.id) { translationX = desplazamiento.x; translationY = desplazamiento.y; scaleX = 1.04f; scaleY = 1.04f }
                                        }
                                        .then(if (editando) Modifier.pointerInput(slot.id, ui.slots.size) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { arrastrando = slot.id; desplazamiento = androidx.compose.ui.geometry.Offset.Zero },
                                                onDrag = { c, d -> c.consume(); desplazamiento += d },
                                                onDragEnd = {
                                                    val centro = limites[slot.id]?.center?.plus(desplazamiento)
                                                    val destino = centro?.let { c -> limites.entries.firstOrNull { it.key != slot.id && it.value.contains(c) }?.key }
                                                    if (destino != null) vm.mover(slot.id, destino)
                                                    arrastrando = null; desplazamiento = androidx.compose.ui.geometry.Offset.Zero
                                                },
                                                onDragCancel = { arrastrando = null; desplazamiento = androidx.compose.ui.geometry.Offset.Zero },
                                            )
                                        } else Modifier),
                                )
                            }
                        }
                        NuevoSlotTile { pedido = PedidoSlot.Nuevo() }
                    }
                } else {
                    BibliotecaVacia(
                        nombre = if (ui.llenos.values.sum() == 0) null else ui.activa?.nombre,
                        hayPortapapeles = hayPortapapeles,
                        alUsarPortapapeles = { pedido = PedidoSlot.Nuevo(usarPortapapeles = true) },
                    )
                }
                if (editando) {
                    Text(stringResource(R.string.edit_hint), style = slotsText(13f, medium = false), color = SlotsColor.TextoSecundario, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                Box(Modifier.height(96.dp))
            }
        }

        // Barra de bibliotecas (y aviso de deshacer) abajo.
        Column(Modifier.align(Alignment.BottomCenter), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AnimatedVisibility(deshacer != null, enter = fadeIn() + slideInVertically { it }, exit = fadeOut() + slideOutVertically { it }) {
                deshacer?.let { (slot, texto) ->
                    Row(
                        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(48.dp).background(SlotsColor.AccionFondo, CircleShape).padding(start = 20.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(texto, style = slotsText(14f), color = SlotsColor.AccionTexto)
                        Box(Modifier.height(36.dp).background(SlotsColor.AccionTexto.copy(alpha = 0.14f), CircleShape).clickable { vm.deshacer(slot); deshacer = null }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.undo), style = slotsText(14f), color = SlotsColor.Naranja)
                        }
                    }
                }
            }
            BarraBibliotecas(
                bibliotecas = ui.bibliotecas, activaId = ui.activa?.id, cantidad = { ui.llenos[it] ?: 0 },
                alElegir = { vm.elegir(it) }, alAgregar = { nuevaBiblioteca = true },
                alRenombrar = { renombrando = it }, alBorrar = { borrando = it },
            )
        }

        // Aviso negro de «Copiado»
        AnimatedVisibility(aviso != null, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 8.dp), enter = fadeIn() + slideInVertically { -it }, exit = fadeOut() + slideOutVertically { -it }) {
            aviso?.let { AvisoCopiado(it.etiqueta, it.detalle) }
        }
    }

    pedido?.let { p ->
        when (p) {
            is PedidoSlot.Nuevo -> HojaSlot(vm, slot = null, prefill = null, usarPortapapeles = p.usarPortapapeles, bibliotecaInicial = ui.activa?.id, onCerrar = { pedido = null })
            is PedidoSlot.Editar -> HojaSlot(vm, slot = p.slot, prefill = null, usarPortapapeles = false, bibliotecaInicial = p.slot.bibliotecaId, onCerrar = { pedido = null })
        }
    }
    if (historial) HojaHistorial(vm) { historial = false }
    if (ajustes) HojaAjustes(vm) { ajustes = false }
    if (nuevaBiblioteca) HojaBiblioteca(null, vm) { nuevaBiblioteca = false }
    renombrando?.let { b -> HojaBiblioteca(b, vm) { renombrando = null } }
    borrando?.let { b ->
        HojaConfirmar(
            titulo = stringResource(R.string.library_delete_title, b.nombre),
            mensaje = stringResource(R.string.library_delete_message),
            confirmar = stringResource(R.string.library_delete),
            alConfirmar = { vm.borrarBiblioteca(b) },
            onCerrar = { borrando = null },
        )
    }
}

@Composable
private fun Cabecera(
    titulo: String, editando: Boolean, alTocarTitulo: () -> Unit,
    alHistorial: () -> Unit, alAjustes: () -> Unit, alNuevo: () -> Unit, alEditar: () -> Unit, alListo: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            titulo, style = slotsText(44f, tracking = -0.04f, lineHeight = 1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).clickable(onClick = alTocarTitulo),
        )
        if (!editando) BotonRedondo(Icons.Outlined.History, stringResource(R.string.tab_history), alHistorial)
        if (editando) BotonRedondo(Icons.Outlined.Settings, stringResource(R.string.tab_settings), alAjustes)
        BotonRedondo(
            Icons.Outlined.Add, stringResource(R.string.slot_new), alNuevo,
            fondo = if (editando) SlotsColor.BotonSecundario else SlotsColor.AccionFondo, tinte = if (editando) SlotsColor.TextoPrincipal else SlotsColor.AccionTexto,
        )
        if (editando) BotonPildora(stringResource(R.string.done), alListo)
        else BotonRedondo(Icons.Outlined.Edit, stringResource(R.string.edit), alEditar)
    }
}

/** Card punteada «Nuevo slot» al final de la grilla. */
@Composable
private fun NuevoSlotTile(alTocar: () -> Unit) {
    Box(
        Modifier.clickable(onClick = alTocar).bordePunteado(SlotsRadio.Card.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Add, null, Modifier.size(22.dp), tint = SlotsColor.TextoSecundario)
            Text(stringResource(R.string.slot_new), style = slotsText(13f), color = SlotsColor.TextoSecundario)
        }
    }
}

/** Biblioteca sin nada guardado. */
@Composable
private fun BibliotecaVacia(nombre: String?, hayPortapapeles: Boolean, alUsarPortapapeles: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 300.dp).bordePunteado(SlotsRadio.Card.dp).padding(16.dp),
        ) {
            Text("Slot 1\n${stringResource(R.string.slot_empty)}", style = slotsText(12f, lineHeight = 1.2f), color = SlotsColor.TextoSecundario)
            Box(Modifier.weight(1f))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (nombre == null) stringResource(R.string.empty_first) else stringResource(R.string.empty_library, nombre),
                    style = slotsText(32f, tracking = -0.035f, lineHeight = 0.95f),
                )
                Text(stringResource(R.string.empty_body), style = slotsText(15f, medium = false, lineHeight = 1.4f), color = SlotsColor.TextoTerciario)
            }
        }
        if (hayPortapapeles) {
            Column(
                Modifier.fillMaxWidth().background(SlotsColor.CardOscura, RoundedCornerShape(SlotsRadio.Card.dp)).border(1.dp, SlotsColor.BordeCardOscura, RoundedCornerShape(SlotsRadio.Card.dp)).clickable(onClick = alUsarPortapapeles).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.in_clipboard), style = slotsText(13f), color = SlotsColor.TextoSobreOscuro)
                    Text(stringResource(R.string.save_as_slot), style = slotsText(13f), color = SlotsColor.Naranja)
                }
                Text(stringResource(R.string.something_copied), style = slotsText(22f, tracking = -0.02f, lineHeight = 1.1f), color = Color.White)
            }
        }
        Text(
            stringResource(R.string.empty_hint), style = slotsText(13f, medium = false), color = SlotsColor.TextoSecundario,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
    }
}

/** Aviso negro: «✓ Copiado · título». */
@Composable
fun AvisoCopiado(etiqueta: String, detalle: String) {
    Row(
        Modifier.height(40.dp).background(Color.Black, CircleShape).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(26.dp).background(SlotsColor.Naranja, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.Check, null, Modifier.size(15.dp), tint = Color.White)
        }
        Text(etiqueta, style = slotsText(14f), color = Color.White)
        Text(detalle, style = slotsText(14f, medium = false), color = SlotsColor.TextoSobreOscuro, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp).padding(end = 8.dp))
    }
}
