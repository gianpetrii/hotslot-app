package app.getslots.widget

import android.content.Context
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.color.ColorProvider
import app.getslots.ui.theme.Apariencia
import app.getslots.ui.theme.PreferenciaApariencia
import app.getslots.R
import app.getslots.SlotsApplication
import app.getslots.data.Slot

/** Colores del widget: siguen al sistema, o el tema elegido en Ajustes. */
private class Paleta(context: Context) {
    private val modo = PreferenciaApariencia.leer(context)
    private fun rol(claro: Long, oscuro: Long) = when (modo) {
        Apariencia.AUTOMATICO -> ColorProvider(day = Color(claro), night = Color(oscuro))
        Apariencia.CLARO -> ColorProvider(day = Color(claro), night = Color(claro))
        Apariencia.OSCURO -> ColorProvider(day = Color(oscuro), night = Color(oscuro))
    }
    val tarjeta = rol(0xFFFFFFFF, 0xFF4A453F)
    val vacia = rol(0xFFE7DED2, 0xFF2A2420)
    val fondo = rol(0xFFF2F2F0, 0xFF0F0E0D)
    val texto = rol(0xFF111111, 0xFFF2F2F0)
    val secundario = rol(0xFF5E5A56, 0xFFC9C4BD)
}

private val SlotId = ActionParameters.Key<String>("slotId")

/** Widget con los slots de la biblioteca activa: tocar uno lo copia. */
class SlotsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = (context.applicationContext as SlotsApplication).repositorio
        val slots = repo.slotsActivos()
        val textos = app.getslots.ui.Preferencias.conIdioma(context)
        val vacio = textos.getString(R.string.slot_empty)
        provideContent {
            val paleta = Paleta(context)
            Column(GlanceModifier.fillMaxSize().background(paleta.fondo).padding(8.dp).cornerRadius(28.dp)) {
                slots.forEach { s -> FilaSlot(s, vacio, textos, paleta) }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun FilaSlot(s: Slot, vacio: String, context: Context, paleta: Paleta) {
    // Sin nombre: se muestra el comienzo del contenido, para reconocerlo.
    val titulo = if (s.vacio) s.titulo.ifBlank { context.getString(R.string.slot_number, s.orden) }
    else app.getslots.ui.slots.TextosTarjeta.tituloHablado(context, s)
    Column(
        GlanceModifier.fillMaxWidth().padding(vertical = 3.dp)
            .clickable(actionRunCallback<CopiarSlotAction>(actionParametersOf(SlotId to s.id))),
    ) {
        Column(GlanceModifier.fillMaxWidth().background(if (s.vacio) paleta.vacia else paleta.tarjeta).cornerRadius(16.dp).padding(horizontal = 12.dp, vertical = 7.dp)) {
            Text(titulo, style = TextStyle(color = paleta.texto, fontSize = 15.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            Text(
                if (s.vacio) vacio else (s.contenido ?: s.nombreArchivo ?: "").replace('\n', ' '),
                style = TextStyle(color = paleta.secundario, fontSize = 11.sp), maxLines = 1,
            )
        }
    }
}

class CopiarSlotAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val repo = (context.applicationContext as SlotsApplication).repositorio
        val slot = parameters[SlotId]?.let { repo.slotPorId(it) } ?: return
        if (slot.vacio) return
        if (!app.getslots.data.Portapapeles.copiar(context, slot)) return
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            Toast.makeText(app.getslots.ui.Preferencias.conIdioma(context), R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }
}

class SlotsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SlotsWidget()
}
