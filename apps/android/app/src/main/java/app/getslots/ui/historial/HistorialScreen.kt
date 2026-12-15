package app.getslots.ui.historial

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.getslots.R
import app.getslots.data.HistorialItem
import app.getslots.ui.slots.SelectorSlot
import app.getslots.ui.slots.SlotsViewModel
import app.getslots.ui.theme.SlotsColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun HistorialScreen(vm: SlotsViewModel = viewModel()) {
    val items by vm.historial.collectAsState()
    val context = LocalContext.current
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiado = stringResource(R.string.copied)
    val guardado = stringResource(R.string.saved)
    var consulta by remember { mutableStateOf("") }
    var elegido by remember { mutableStateOf<HistorialItem?>(null) }
    val filtrados = if (consulta.isBlank()) items else items.filter { it.texto.contains(consulta.trim(), ignoreCase = true) }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(consulta, { consulta = it }, Modifier.weight(1f), singleLine = true, placeholder = { Text(stringResource(R.string.search)) })
                if (items.isNotEmpty()) TextButton(onClick = { vm.vaciarHistorial() }) { Text(stringResource(R.string.clear)) }
            }
            if (filtrados.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.history_empty), color = SlotsColor.TextoSecundario)
                }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(filtrados, key = { it.id }) { item ->
                    Column(
                        Modifier.fillMaxWidth()
                            .combinedClickable(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Slots", item.texto))
                                    scope.launch { snack.currentSnackbarData?.dismiss(); snack.showSnackbar(copiado) }
                                },
                                onLongClick = { elegido = item },
                            ).padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(item.texto.replace('\n', ' '), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyLarge)
                    }
                    HorizontalDivider(color = SlotsColor.Piedra)
                }
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter))
    }

    elegido?.let { item ->
        ModalBottomSheet(onDismissRequest = { elegido = null }) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.save_in_slot), style = MaterialTheme.typography.titleMedium)
                SelectorSlot(vm) { slot ->
                    vm.ponerTexto(slot, item.texto) { scope.launch { snack.showSnackbar(guardado) } }
                    elegido = null
                }
                TextButton(onClick = { vm.borrarDelHistorial(item); elegido = null }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
