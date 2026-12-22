package app.getslots.ui.hojas

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.getslots.R
import app.getslots.data.Slot
import app.getslots.ui.componentes.BotonPrimario
import app.getslots.ui.componentes.CabeceraHoja
import app.getslots.ui.componentes.CampoSlots
import app.getslots.ui.componentes.EtiquetaCampo
import app.getslots.ui.componentes.HojaSlots
import app.getslots.ui.slots.SlotsViewModel
import app.getslots.ui.theme.SlotsColor
import app.getslots.ui.theme.SlotsRadio
import app.getslots.ui.theme.slotsText

/** Nombre de un slot. Si era recién creado y se cierra sin nombre, se descarta. */
@Composable
fun HojaNombreSlot(slot: Slot, esNuevo: Boolean, vm: SlotsViewModel, onCerrar: () -> Unit) {
    var nombre by remember { mutableStateOf(slot.tituloPropio.orEmpty()) }
    val cancelar = {
        if (esNuevo) vm.borrarSlot(slot.id) { }
        onCerrar()
    }
    HojaSlots(cancelar) {
        CabeceraHoja(stringResource(if (esNuevo) R.string.slot_new_title else R.string.slot_rename), cancelar, tamano = 36f)
        EtiquetaCampo(stringResource(R.string.slot_name))
        CampoSlots(nombre, { nombre = it }, "")
        BotonPrimario(stringResource(R.string.save), { vm.renombrarSlot(slot.id, nombre); onCerrar() }, habilitado = nombre.isNotBlank())
    }
}

/** El texto completo de un slot, para leerlo entero y seleccionar partes. */
@Composable
fun HojaContenido(titulo: String, texto: String, alCopiar: () -> Unit, onCerrar: () -> Unit) {
    HojaSlots(onCerrar) {
        CabeceraHoja(titulo, onCerrar, tamano = 32f)
        Box(Modifier.fillMaxWidth().heightIn(max = 420.dp).background(SlotsColor.Tarjeta, RoundedCornerShape(SlotsRadio.Card.dp)).verticalScroll(rememberScrollState()).padding(16.dp)) {
            SelectionContainer { Text(texto, style = slotsText(17f, medium = false, lineHeight = 1.4f)) }
        }
        BotonPrimario(stringResource(R.string.copy), { alCopiar(); onCerrar() })
    }
}
