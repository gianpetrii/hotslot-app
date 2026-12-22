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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import app.getslots.Features
import app.getslots.ui.hojas.HojaContenido
import app.getslots.ui.hojas.EditorSlot
import app.getslots.ui.hojas.HojaNombreSlot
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
    var menuDe by remember { mutableStateOf<String?>(null) }
    var viendo by remember { mutableStateOf<Slot?>(null) }
    var renombrandoSlot by remember { mutableStateOf<Pair<Slot, Boolean>?>(null) }
    val limitesPildoras = remember { mutableMapOf<String, androidx.compose.ui.geometry.Rect>() }
    var destino by remember { mutableStateOf<String?>(null) }
    var agarre by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val vibra = LocalHapticFeedback.current
    val limites = remember { mutableMapOf<String, androidx.compose.ui.geometry.Rect>() }
    var arrastrando by remember { mutableStateOf<String?>(null) }
    var desplazamiento by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

    LaunchedEffect(Unit) { vm.iniciar(nombreInicial) }
    LaunchedEffect(historial, pedido, ui.activa?.id) { hayPortapapeles = Portapapeles.hayContenido(contexto) }
    LaunchedEffect(copiadoId) { if (copiadoId != null) { delay(1500); copiadoId = null } }
    LaunchedEffect(aviso) { if (aviso != null) { delay(2000); aviso = null } }
    LaunchedEffect(deshacer) { if (deshacer != null) { delay(4000); deshacer = null } }

    val hayContenido = ui.slots.any { !it.vacio }
    val textoNoCopiado = stringResource(R.string.copy_failed)
    val idNuevo = "nuevo"

    fun borrar(slot: Slot) {
        val titulo = TextosTarjeta.titulo(contexto, slot)
        val mensaje = contexto.getString(if (slot.vacio) R.string.removed_named else R.string.cleared_named, titulo)
        vm.borrarSlot(slot.id) { previo -> previo?.let { deshacer = it to mensaje } }
    }

    fun pegarEn(slot: Slot) {
        Portapapeles.leerContenido(contexto)?.let { c -> vm.ponerContenido(slot, c); vibra.performHapticFeedback(HapticFeedbackType.LongPress) }
    }

    fun nuevoAlFinal() {
        ui.activa?.let { b -> vm.agregarSlotVacio(b.id) { renombrandoSlot = it to true } }
    }

    /** Sobre qué card, «Nuevo slot» o biblioteca está el dedo. Las pastillas tapan lo que queda debajo. */
    fun destinoDe(id: String): String? {
        val dedo = limites[id]?.topLeft?.plus(agarre)?.plus(desplazamiento) ?: return null
        val visibles = ui.slots.map { it.id }.toSet() + idNuevo
        return limitesPildoras.entries.firstOrNull { it.value.contains(dedo) && it.key != ui.activa?.id }?.key
            ?: limites.entries.firstOrNull { it.key != id && it.key in visibles && it.value.contains(dedo) }?.key
    }

    fun soltar(id: String) {
        val d = destinoDe(id)
        when {
            d == null -> Unit
            d == idNuevo -> ui.slots.lastOrNull()?.let { vm.mover(id, it.id) }
            ui.bibliotecas.any { it.id == d } -> vm.moverABiblioteca(id, d)
            else -> vm.intercambiar(id, d)
        }
        if (d != null) vibra.performHapticFeedback(HapticFeedbackType.LongPress)
        arrastrando = null; destino = null; desplazamiento = androidx.compose.ui.geometry.Offset.Zero
    }

    fun tocar(slot: Slot) {
        if (editando) { pedido = PedidoSlot.Editar(slot); return }
        if (slot.vacio) { pedido = PedidoSlot.Editar(slot); return }
        val titulo = TextosTarjeta.titulo(contexto, slot)
        if (Portapapeles.copiar(contexto, slot)) {
            vibra.performHapticFeedback(HapticFeedbackType.LongPress)
            copiadoId = slot.id
            aviso = Aviso(copiadoTxt, titulo)
        } else {
            aviso = Aviso(textoNoCopiado, titulo)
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
                                Box(
                                    Modifier.filas(filasDe(slot))
                                        .onGloballyPositioned { limites[slot.id] = it.boundsInRoot() }
                                        .zIndex(if (arrastrando == slot.id) 1f else 0f)
                                        .graphicsLayer {
                                            if (arrastrando == slot.id) { translationX = desplazamiento.x; translationY = desplazamiento.y; scaleX = 1.04f; scaleY = 1.04f }
                                            // Mientras una card dice «Copiado», las demás se atenúan.
                                            alpha = if (copiadoId != null && copiadoId != slot.id) 0.55f else 1f
                                        }
                                        .then(if (editando) Modifier.pointerInput(slot.id, ui.slots) {
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { donde -> arrastrando = slot.id; agarre = donde; desplazamiento = androidx.compose.ui.geometry.Offset.Zero; vibra.performHapticFeedback(HapticFeedbackType.LongPress) },
                                                onDrag = { c, d -> c.consume(); desplazamiento += d; destino = destinoDe(slot.id) },
                                                onDragEnd = { soltar(slot.id) },
                                                onDragCancel = { arrastrando = null; destino = null; desplazamiento = androidx.compose.ui.geometry.Offset.Zero },
                                            )
                                        } else Modifier),
                                    propagateMinConstraints = true,
                                ) {
                                    TarjetaSlot(
                                        slot = slot, copiada = copiadoId == slot.id, editando = editando,
                                        alTocar = { tocar(slot) }, alEditar = { pedido = PedidoSlot.Editar(slot) },
                                        puedeVaciar = vm.puedeQuitar(slot), alVaciar = { borrar(slot) },
                                        alMantener = if (editando) null else ({ menuDe = slot.id; vibra.performHapticFeedback(HapticFeedbackType.LongPress) }),
                                        esDestino = destino == slot.id,
                                    )
                                    Box {
                                        MenuSlot(
                                            abierto = menuDe == slot.id, slot = slot,
                                            otras = ui.bibliotecas.filter { it.id != slot.bibliotecaId },
                                            hayPortapapeles = hayPortapapeles, puedeQuitar = vm.puedeQuitar(slot),
                                            acciones = AccionesSlot(
                                                editar = { pedido = PedidoSlot.Editar(slot) },
                                                verContenido = { viendo = slot },
                                                renombrar = { renombrandoSlot = slot to false },
                                                fondo = { vm.ponerFondo(slot.id, it) },
                                                pegar = { pegarEn(slot) },
                                                mover = { vm.moverABiblioteca(slot.id, it) },
                                                vaciar = { borrar(slot) },
                                            ),
                                            onCerrar = { menuDe = null },
                                        )
                                    }
                                }
                            }
                        }
                        NuevoSlotTile(
                            esDestino = destino == idNuevo,
                            modifier = Modifier.onGloballyPositioned { limites[idNuevo] = it.boundsInRoot() },
                        ) { nuevoAlFinal() }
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
                        Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(56.dp).background(SlotsColor.AccionFondo, CircleShape).padding(start = 20.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(texto, style = slotsText(15f), color = SlotsColor.AccionTexto, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                        Box(Modifier.height(40.dp).background(SlotsColor.Naranja, CircleShape).clickable { vm.deshacer(slot); deshacer = null }.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                            Text(stringResource(R.string.undo), style = slotsText(14f), color = Color.White)
                        }
                    }
                }
            }
            BarraBibliotecas(
                bibliotecas = ui.bibliotecas, activaId = ui.activa?.id, cantidad = { ui.llenos[it] ?: 0 },
                alElegir = { vm.elegir(it) }, alAgregar = { nuevaBiblioteca = true },
                alRenombrar = { renombrando = it }, alBorrar = { if (app.getslots.ui.Preferencias.confirmarBorrado(contexto)) borrando = it else vm.borrarBiblioteca(it) },
                alMover = { b, i -> vm.reordenarBibliotecas(ui.bibliotecas.toMutableList().apply { remove(b); add(i, b) }) },
                resaltada = destino, limites = limitesPildoras,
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
            is PedidoSlot.Editar ->
                if (p.slot.vacio) HojaSlot(vm, slot = p.slot, prefill = null, usarPortapapeles = false, bibliotecaInicial = p.slot.bibliotecaId, onCerrar = { pedido = null })
                else EditorSlot(vm, p.slot, alVaciar = { borrar(p.slot) }, onCerrar = { pedido = null })
        }
    }
    if (historial) HojaHistorial(vm) { historial = false }
    if (ajustes) HojaAjustes(vm) { ajustes = false }
    if (nuevaBiblioteca) HojaBiblioteca(null, vm) { nuevaBiblioteca = false }
    renombrando?.let { b -> HojaBiblioteca(b, vm) { renombrando = null } }
    renombrandoSlot?.let { (slot, nuevo) -> HojaNombreSlot(slot, nuevo, vm) { renombrandoSlot = null } }
    viendo?.let { slot ->
        HojaContenido(TextosTarjeta.titulo(contexto, slot), slot.contenido.orEmpty(), alCopiar = { tocar(slot) }) { viendo = null }
    }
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
        if (!editando && Features.HISTORIAL) BotonRedondo(Icons.Outlined.History, stringResource(R.string.tab_history), alHistorial)
        BotonRedondo(Icons.Outlined.Settings, stringResource(R.string.tab_settings), alAjustes)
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
private fun NuevoSlotTile(esDestino: Boolean, modifier: Modifier = Modifier, alTocar: () -> Unit) {
    val color = if (esDestino) SlotsColor.Naranja else SlotsColor.TextoSecundario
    Box(
        modifier.clickable(onClick = alTocar).bordePunteado(SlotsRadio.Card.dp, color = if (esDestino) SlotsColor.Naranja else SlotsColor.BordePunteado),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Outlined.Add, null, Modifier.size(22.dp), tint = color)
            Text(stringResource(if (esDestino) R.string.drop_to_end else R.string.slot_new), style = slotsText(15f), color = color, textAlign = TextAlign.Center)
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
