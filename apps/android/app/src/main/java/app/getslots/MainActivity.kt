package app.getslots

import android.content.Context
import android.os.Bundle
import app.getslots.ui.Preferencias
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import app.getslots.ui.theme.SlotsColor
import androidx.activity.ComponentActivity
import app.getslots.data.Muestra
import kotlinx.coroutines.launch
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.getslots.licencia.PuertaDeLicencia
import app.getslots.ui.slots.SlotsScreen
import app.getslots.ui.theme.SlotsTheme

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(Preferencias.conIdioma(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (BuildConfig.DEBUG && intent.getBooleanExtra("muestra", false)) {
            val app = application as SlotsApplication
            kotlinx.coroutines.MainScope().launch { app.repositorio.asegurarBibliotecaInicial("Mis slots"); app.repositorio.slotsActivos().isEmpty(); Muestra.cargar(this@MainActivity, app.repositorio) }
        }
        setContent {
            SlotsTheme {
                // Fondo del tema elegido, aunque difiera del modo del teléfono.
                Surface(Modifier.fillMaxSize(), color = SlotsColor.Papel) {
                    // Solo en debug: probar sin iniciar sesión (--ez sinCuenta true).
                    val sinCuenta = BuildConfig.DEBUG && intent.getBooleanExtra("sinCuenta", false)
                    app.getslots.ui.PuertaDeBienvenida {
                        app.getslots.ui.cuenta.PuertaDeCuenta(sinCuenta) { PuertaDeLicencia { SlotsScreen() } }
                    }
                }
            }
        }
    }
}
