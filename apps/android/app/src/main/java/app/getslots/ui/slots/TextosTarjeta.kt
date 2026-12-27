package app.getslots.ui.slots

import android.content.Context
import android.net.Uri
import app.getslots.R
import app.getslots.data.Slot
import app.getslots.data.TipoSlot
import java.util.Locale

/** Textos de una card de slot: el tipo, el dato y el título (igual que SlotCardText en iOS). */
object TextosTarjeta {
    fun tipo(c: Context, s: Slot): String = when (s.tipo) {
        TipoSlot.VACIO -> c.getString(R.string.slot_number, s.orden)
        TipoSlot.COLOR -> c.getString(R.string.kind_color)
        TipoSlot.LINK -> c.getString(R.string.kind_link)
        TipoSlot.IMAGEN -> c.getString(R.string.kind_image)
        TipoSlot.ARCHIVO -> c.getString(R.string.kind_file)
        TipoSlot.TEXTO -> c.getString(R.string.kind_text)
    }

    fun detalle(c: Context, s: Slot): String = when (s.tipo) {
        TipoSlot.VACIO -> c.getString(R.string.slot_empty)
        TipoSlot.COLOR -> s.contenido.orEmpty().uppercase(Locale.ROOT)
        TipoSlot.LINK -> runCatching { Uri.parse(s.contenido).host?.removePrefix("www.") }.getOrNull() ?: s.contenido.orEmpty()
        TipoSlot.IMAGEN -> if (s.ancho != null && s.alto != null) "${s.ancho} × ${s.alto}" else ""
        TipoSlot.ARCHIVO -> {
            val ext = s.nombreArchivo?.substringAfterLast('.', "")?.uppercase(Locale.ROOT).orEmpty()
            listOf(ext, tamano(s.tamano ?: 0)).filter { it.isNotEmpty() }.joinToString(" · ")
        }
        TipoSlot.TEXTO -> {
            val n = s.contenido.orEmpty().trim().split(Regex("\\s+")).count { it.isNotEmpty() }
            c.resources.getQuantityString(R.plurals.words, n, n)
        }
    }

    /** Vacío si el slot tiene contenido y se dejó sin nombre a propósito. */
    fun titulo(c: Context, s: Slot): String =
        s.titulo.trim().ifEmpty { if (s.vacio) c.getString(R.string.slot_number, s.orden) else "" }

    /** Para avisos, menús y lectores de pantalla: nunca vacío. */
    fun tituloHablado(c: Context, s: Slot): String =
        titulo(c, s).ifEmpty { vistaPrevia(s)?.replace('\n', ' ')?.take(40) ?: tipo(c, s) }

    /** El contenido que se muestra en la card en lugar del conteo de palabras. null si no es texto común. */
    fun vistaPrevia(s: Slot): String? =
        if (s.tipo != TipoSlot.TEXTO) null
        else s.contenido?.trim()?.replace(Regex("\n{2,}"), "\n")?.take(400)?.ifEmpty { null }

    private fun tamano(bytes: Long): String = when {
        bytes >= 1_000_000 -> String.format(Locale.getDefault(), "%.1f MB", bytes / 1_000_000.0)
        bytes >= 1_000 -> "${bytes / 1_000} KB"
        else -> "$bytes B"
    }

    /** Luminancia relativa sRGB; umbral 0,45 (igual que iOS): arena lleva texto oscuro, #1C1C1C texto claro. */
    fun esOscuro(hex: String?): Boolean {
        val h = hex?.removePrefix("#") ?: return false
        val v = h.toLongOrNull(16)?.takeIf { h.length == 6 } ?: return false
        fun lin(x: Double) = if (x <= 0.04045) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4)
        val r = lin(((v shr 16) and 0xFF) / 255.0); val g = lin(((v shr 8) and 0xFF) / 255.0); val b = lin((v and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b < 0.45
    }
}
