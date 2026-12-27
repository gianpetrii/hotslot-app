package app.getslots.captura

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.data.Contenido
import app.getslots.data.Portapapeles
import app.getslots.ui.componentes.CabeceraHoja
import app.getslots.ui.componentes.HojaSlots
import app.getslots.ui.componentes.SelectorBiblioteca
import app.getslots.ui.slots.SlotsViewModel
import app.getslots.ui.slots.TextosTarjeta
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsRadio
import app.getslots.ui.theme.SlotsTheme
import app.getslots.ui.theme.slotsText

/**
 * Pantalla transparente para guardar algo en un slot. Se abre de dos formas:
 *  - desde el mosaico de ajustes rápidos: lee el portapapeles (hay que estar en primer plano, desde Android 10);
 *  - desde «Compartir → Slots»: guarda el texto compartido.
 */
class GuardarActivity : ComponentActivity() {
    private val vm: SlotsViewModel by viewModels()
    private var texto by mutableStateOf<String?>(null)
    private var desdePortapapeles = false
    private var leido = false

    override fun attachBaseContext(newBase: android.content.Context) = super.attachBaseContext(app.getslots.ui.Preferencias.conIdioma(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.action == Intent.ACTION_SEND) {
            texto = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
            leido = true
            if (texto.isNullOrEmpty()) { finish(); return }
        } else {
            desdePortapapeles = true
        }
        setContent {
            SlotsTheme {
                val t = texto
                val ui by vm.ui.collectAsState()
                if (t != null) {
                    HojaSlots(onCerrar = { finish() }) {
                        CabeceraHoja(stringResource(R.string.save_in_slot), { finish() }, tamano = 36f)
                        Text(t.replace('\n', ' '), style = slotsText(15f, medium = false), color = SlotsColor.TextoSecundario, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        SelectorBiblioteca(ui.bibliotecas, ui.activa?.id, { id -> ui.bibliotecas.firstOrNull { it.id == id }?.let(vm::elegir) }, {})
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ui.slots.forEach { slot ->
                                Column(
                                    Modifier.fillMaxWidth().background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp))
                                        .clickable {
                                            vm.ponerContenido(slot, Contenido.Texto(t)) {
                                                Toast.makeText(this@GuardarActivity, getString(R.string.saved_in, slot.orden), Toast.LENGTH_SHORT).show()
                                                finish()
                                            }
                                        }.padding(16.dp),
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text("${slot.orden}", style = slotsText(17f), color = SlotsColor.Acento)
                                        Column {
                                            Text(TextosTarjeta.tituloHablado(this@GuardarActivity, slot), style = slotsText(16f))
                                            Text(
                                                if (slot.vacio) stringResource(R.string.slot_empty) else stringResource(R.string.slot_replaces, TextosTarjeta.detalle(this@GuardarActivity, slot)),
                                                style = slotsText(13f, medium = false), color = SlotsColor.TextoSecundario, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    /** El portapapeles solo se puede leer cuando la ventana tiene el foco. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || !desdePortapapeles || leido) return
        leido = true
        val leida = Portapapeles.leerTexto(this)
        if (leida.isNullOrEmpty()) {
            Toast.makeText(this, R.string.clipboard_empty, Toast.LENGTH_SHORT).show()
            finish()
        } else {
            vm.agregarAlHistorial(leida)
            texto = leida
        }
    }
}
