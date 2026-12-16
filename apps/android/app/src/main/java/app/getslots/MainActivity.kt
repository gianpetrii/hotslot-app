package app.getslots

import android.os.Bundle
import androidx.activity.ComponentActivity
import app.getslots.data.Muestra
import kotlinx.coroutines.launch
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.getslots.licencia.PuertaDeLicencia
import app.getslots.ui.slots.SlotsScreen
import app.getslots.ui.theme.SlotsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (BuildConfig.DEBUG && intent.getBooleanExtra("muestra", false)) {
            val app = application as SlotsApplication
            kotlinx.coroutines.MainScope().launch { app.repositorio.asegurarBibliotecaInicial("Mis slots"); app.repositorio.slotsActivos().isEmpty(); Muestra.cargar(this@MainActivity, app.repositorio) }
        }
        setContent { SlotsTheme { app.getslots.ui.PuertaDeBienvenida { PuertaDeLicencia { SlotsScreen() } } } }
    }
}
