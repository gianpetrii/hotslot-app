package app.getslots.captura

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.ui.slots.SelectorSlot
import app.getslots.ui.slots.SlotsViewModel
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsTheme

/**
 * Pantalla transparente para guardar algo en un slot. Se abre de dos formas:
 *  - desde el mosaico de ajustes rápidos: lee el portapapeles (hay que estar en primer plano, desde Android 10);
 *  - desde «Compartir → Slots»: guarda el texto compartido.
 */
@OptIn(ExperimentalMaterial3Api::class)
class GuardarActivity : ComponentActivity() {
    private val vm: SlotsViewModel by viewModels()
    private var texto by mutableStateOf<String?>(null)
    private var desdePortapapeles = false
    private var leido = false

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
                if (t != null) {
                    ModalBottomSheet(onDismissRequest = { finish() }) {
                        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(stringResource(R.string.save_in_slot), style = MaterialTheme.typography.titleMedium)
                            Text(t.replace('\n', ' '), maxLines = 2, overflow = TextOverflow.Ellipsis, color = SlotsColor.TextoSecundario)
                            SelectorSlot(vm) { slot ->
                                vm.ponerTexto(slot, t) {
                                    Toast.makeText(this@GuardarActivity, getString(R.string.saved_in, slot.orden), Toast.LENGTH_SHORT).show()
                                    finish()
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
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val leida = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()?.trim()
        if (leida.isNullOrEmpty()) {
            Toast.makeText(this, R.string.clipboard_empty, Toast.LENGTH_SHORT).show()
            finish()
        } else {
            vm.agregarAlHistorial(leida)
            texto = leida
        }
    }
}
