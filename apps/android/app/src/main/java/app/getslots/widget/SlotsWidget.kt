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
import androidx.glance.unit.ColorProvider
import app.getslots.R
import app.getslots.SlotsApplication
import app.getslots.data.Slot

private val Blanco = Color(0xFFFFFFFF)
private val Arena = Color(0xFFE7DED2)
private val Papel = Color(0xFFF2F2F0)
private val Tinta = Color(0xFF111111)
private val Gris = Color(0xFF5E5A56)
private val SlotId = ActionParameters.Key<String>("slotId")

/** Widget con los slots de la biblioteca activa: tocar uno lo copia. */
class SlotsWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = (context.applicationContext as SlotsApplication).repositorio
        val slots = repo.slotsActivos()
        val vacio = context.getString(R.string.slot_empty)
        provideContent {
            Column(GlanceModifier.fillMaxSize().background(Papel).padding(8.dp).cornerRadius(28.dp)) {
                slots.forEach { s -> FilaSlot(s, vacio, context) }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun FilaSlot(s: Slot, vacio: String, context: Context) {
    val titulo = s.titulo.ifBlank { context.getString(R.string.slot_number, s.orden) }
    Column(
        GlanceModifier.fillMaxWidth().padding(vertical = 3.dp)
            .clickable(actionRunCallback<CopiarSlotAction>(actionParametersOf(SlotId to s.id))),
    ) {
        Column(GlanceModifier.fillMaxWidth().background(if (s.vacio) Arena else Blanco).cornerRadius(16.dp).padding(horizontal = 12.dp, vertical = 7.dp)) {
            Text(titulo, style = TextStyle(color = ColorProvider(Tinta), fontSize = 15.sp, fontWeight = FontWeight.Medium), maxLines = 1)
            Text(
                if (s.vacio) vacio else (s.contenido ?: s.nombreArchivo ?: "").replace('\n', ' '),
                style = TextStyle(color = ColorProvider(Gris), fontSize = 11.sp), maxLines = 1,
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
            Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }
}

class SlotsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SlotsWidget()
}
