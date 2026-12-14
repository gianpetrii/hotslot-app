package com.hotslot.app.ui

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
import com.hotslot.app.R
import com.hotslot.app.ui.slots.SlotsScreen

private enum class Destino(val ruta: String, @StringRes val titulo: Int) {
    Slots("slots", R.string.tab_slots),
    Historial("historial", R.string.tab_history),
    Ajustes("ajustes", R.string.tab_settings),
}

@Composable
fun SlotsApp() {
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
            composable(Destino.Historial.ruta) { Pendiente() }
            composable(Destino.Ajustes.ruta) { Pendiente() }
        }
    }
}

@Composable
private fun Pendiente() {
    Box(Modifier, contentAlignment = Alignment.Center) { Text(stringResource(R.string.soon)) }
}
