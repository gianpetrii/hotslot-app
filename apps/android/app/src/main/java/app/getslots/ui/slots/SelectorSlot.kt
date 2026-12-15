package app.getslots.ui.slots

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.data.Slot
import app.getslots.ui.theme.SlotsColor

/** Elegir en qué slot (de qué biblioteca) guardar algo. */
@Composable
fun SelectorSlot(vm: SlotsViewModel, onElegido: (Slot) -> Unit) {
    val ui by vm.ui.collectAsState()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (ui.bibliotecas.size > 1) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ui.bibliotecas, key = { it.id }) { b ->
                    FilterChip(selected = b.id == ui.activa?.id, onClick = { vm.elegir(b) }, label = { Text(b.nombre, maxLines = 1) })
                }
            }
        }
        ui.slots.forEach { slot ->
            Row(
                Modifier.fillMaxWidth().clickable { onElegido(slot) }.padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("${slot.orden}", style = MaterialTheme.typography.titleMedium, color = SlotsColor.Naranja)
                Column {
                    Text(slot.titulo.ifBlank { stringResource(R.string.slot_number, slot.orden) }, style = MaterialTheme.typography.titleSmall)
                    Text(
                        if (slot.vacio) stringResource(R.string.slot_empty) else stringResource(R.string.slot_replaces, slot.contenido.orEmpty().replace('\n', ' ')),
                        style = MaterialTheme.typography.bodySmall, color = SlotsColor.TextoSecundario,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
