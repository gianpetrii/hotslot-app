package app.getslots.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.getslots.R
import app.getslots.licencia.PuertaDeLicencia
import app.getslots.ui.ajustes.AjustesScreen
import app.getslots.ui.historial.HistorialScreen
import app.getslots.ui.slots.SlotsScreen

private enum class Destino(val ruta: String, @StringRes val titulo: Int) {
    Slots("slots", R.string.tab_slots),
    Historial("historial", R.string.tab_history),
    Ajustes("ajustes", R.string.tab_settings),
}

@Composable
fun SlotsApp() = PuertaDeLicencia { Contenido() }

@Composable
private fun Contenido() {
    val nav = rememberNavController()
    val actual by nav.currentBackStackEntryAsState()
    Scaffold(
        bottomBar = {
            NavigationBar {
                Destino.entries.forEach { d ->
                    NavigationBarItem(
                        selected = actual?.destination?.route == d.ruta,
                        onClick = { nav.navigate(d.ruta) { launchSingleTop = true; popUpTo("slots") } },
                        icon = {},
                        label = { Text(stringResource(d.titulo)) },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(nav, startDestination = Destino.Slots.ruta, modifier = Modifier.padding(padding)) {
            composable(Destino.Slots.ruta) { SlotsScreen() }
            composable(Destino.Historial.ruta) { HistorialScreen() }
            composable(Destino.Ajustes.ruta) { AjustesScreen() }
        }
    }
}
