package app.getslots.ui.slots

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.getslots.R
import app.getslots.data.Biblioteca
import app.getslots.data.Slot
import app.getslots.data.TipoSlot
import app.getslots.ui.theme.SlotsColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SlotsScreen(vm: SlotsViewModel = viewModel()) {
    val ui by vm.ui.collectAsState()
    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val nombreInicial = stringResource(R.string.library_default)
    val copiado = stringResource(R.string.copied)

    var editando by remember { mutableStateOf<Slot?>(null) }
    var nuevaBiblioteca by remember { mutableStateOf(false) }
    var gestionando by remember { mutableStateOf<Biblioteca?>(null) }

    val consulta by vm.consulta.collectAsState()
    val resultados by vm.resultados.collectAsState()

    LaunchedEffect(Unit) { vm.iniciar(nombreInicial) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            OutlinedTextField(
                consulta, { vm.consulta.value = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                singleLine = true, placeholder = { Text(stringResource(R.string.search)) },
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ui.bibliotecas, key = { it.id }) { b ->
                    Box(Modifier.combinedClickable(onClick = { vm.elegir(b) }, onLongClick = { gestionando = b })) {
                        FilterChip(
                            selected = b.id == ui.activa?.id,
                            onClick = { vm.elegir(b) },
                            label = { Text(b.nombre, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
                item { TextButton(onClick = { nuevaBiblioteca = true }) { Text("+") } }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(if (consulta.isBlank()) ui.slots else resultados, key = { it.id }) { slot ->
                    TarjetaSlot(
                        slot,
                        onTocar = {
                            if (slot.vacio) editando = slot else {
                                copiarAlPortapapeles(context, slot)
                                scope.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(copiado) }
                            }
                        },
                        onEditar = { editando = slot },
                    )
                }
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter))
    }

    editando?.let { slot ->
        EditarSlotSheet(
            slot,
            onGuardar = { t, c -> vm.guardar(slot, t, c); editando = null },
            onVaciar = { vm.vaciar(slot); editando = null },
            onCerrar = { editando = null },
        )
    }
    if (nuevaBiblioteca) {
        NombreDialog(R.string.library_new, "", R.string.create,
            onOk = { vm.crearBiblioteca(it); nuevaBiblioteca = false }, onCerrar = { nuevaBiblioteca = false })
    }
    gestionando?.let { b ->
        GestionarBibliotecaDialog(
            b, puedeBorrar = ui.bibliotecas.size > 1,
            onRenombrar = { vm.renombrar(b, it); gestionando = null },
            onBorrar = { vm.borrar(b); gestionando = null },
            onCerrar = { gestionando = null },
        )
    }
}

private fun copiarAlPortapapeles(context: Context, slot: Slot) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(slot.titulo.ifBlank { "Slots" }, slot.contenido.orEmpty()))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TarjetaSlot(slot: Slot, onTocar: () -> Unit, onEditar: () -> Unit) {
    val colorSlot = if (slot.tipo == TipoSlot.COLOR) runCatching { Color(android.graphics.Color.parseColor(slot.contenido)) }.getOrNull() else null
    Row(
        Modifier.fillMaxWidth().heightIn(min = 72.dp)
            .clip(RoundedCornerShape(16.dp)).background(SlotsColor.Arena)
            .combinedClickable(onClick = onTocar, onLongClick = onEditar)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("${slot.orden}", style = MaterialTheme.typography.titleLarge, color = SlotsColor.Naranja)
        Column(Modifier.weight(1f)) {
            val titulo = slot.titulo.ifBlank { stringResource(R.string.slot_number, slot.orden) }
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = SlotsColor.Tinta)
            Text(
                if (slot.vacio) stringResource(R.string.slot_empty) else slot.contenido.orEmpty().replace('\n', ' '),
                style = MaterialTheme.typography.bodyMedium, color = SlotsColor.TextoSecundario,
                maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
        }
        if (colorSlot != null) Box(Modifier.padding(start = 4.dp).clip(CircleShape).background(colorSlot).padding(14.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditarSlotSheet(slot: Slot, onGuardar: (String, String) -> Unit, onVaciar: () -> Unit, onCerrar: () -> Unit) {
    var titulo by remember(slot.id) { mutableStateOf(slot.titulo) }
    var contenido by remember(slot.id) { mutableStateOf(slot.contenido.orEmpty()) }
    ModalBottomSheet(onDismissRequest = onCerrar) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.slot_number, slot.orden), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(titulo, { titulo = it }, label = { Text(stringResource(R.string.slot_title)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(contenido, { contenido = it }, label = { Text(stringResource(R.string.slot_content)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (!slot.vacio) TextButton(onClick = onVaciar) { Text(stringResource(R.string.clear)) }
                Box(Modifier.weight(1f))
                Button(onClick = { onGuardar(titulo, contenido) }) { Text(stringResource(R.string.save)) }
            }
        }
    }
}

@Composable
private fun NombreDialog(titulo: Int, inicial: String, boton: Int, onOk: (String) -> Unit, onCerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(inicial) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(stringResource(titulo)) },
        text = { OutlinedTextField(nombre, { nombre = it }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onOk(nombre) }, enabled = nombre.isNotBlank()) { Text(stringResource(boton)) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
private fun GestionarBibliotecaDialog(b: Biblioteca, puedeBorrar: Boolean, onRenombrar: (String) -> Unit, onBorrar: () -> Unit, onCerrar: () -> Unit) {
    var nombre by remember(b.id) { mutableStateOf(b.nombre) }
    var confirmar by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(stringResource(R.string.library_manage)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nombre, { nombre = it }, singleLine = true)
                if (puedeBorrar) {
                    TextButton(onClick = { if (confirmar) onBorrar() else confirmar = true }) {
                        Text(stringResource(if (confirmar) R.string.library_delete_confirm else R.string.library_delete), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { onRenombrar(nombre) }, enabled = nombre.isNotBlank()) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton(onClick = onCerrar) { Text(stringResource(R.string.cancel)) } },
    )
}
