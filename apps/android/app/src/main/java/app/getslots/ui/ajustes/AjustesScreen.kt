package app.getslots.ui.ajustes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.getslots.R
import app.getslots.ui.slots.SlotsViewModel
import app.getslots.ui.theme.SlotsColor

@Composable
fun AjustesScreen(vm: SlotsViewModel = viewModel()) {
    val limite by vm.limiteHistorial.collectAsState()
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(stringResource(R.string.tab_history), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.history_limit, limite))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { vm.cambiarLimite(limite - 10) }, enabled = limite > 10) { Text("−") }
                OutlinedButton(onClick = { vm.cambiarLimite(limite + 10) }, enabled = limite < 200) { Text("+") }
            }
        }
        app.getslots.licencia.SeccionCuenta()
        Text(stringResource(R.string.quick_tile_help), color = SlotsColor.TextoSecundario, style = MaterialTheme.typography.bodyMedium)
    }
}
