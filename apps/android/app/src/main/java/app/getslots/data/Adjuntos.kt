package app.getslots.data

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/** Imágenes y archivos que van a un slot: se copian a la carpeta de la app. */
object Adjuntos {
    const val AUTORIDAD = "app.getslots.fileprovider"

    private fun carpeta(context: Context) = File(context.filesDir, "adjuntos").also { it.mkdirs() }
    fun archivo(context: Context, nombre: String) = File(carpeta(context), nombre)

    private fun nombreYTamano(context: Context, uri: Uri): Pair<String?, Long> {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0) to (if (c.isNull(1)) 0L else c.getLong(1))
        }
        return null to 0L
    }

    private fun copiar(context: Context, uri: Uri, extension: String): Pair<String, Long>? = runCatching {
        val destino = "${UUID.randomUUID()}.$extension"
        val f = archivo(context, destino)
        context.contentResolver.openInputStream(uri)!!.use { entrada -> f.outputStream().use { entrada.copyTo(it) } }
        destino to f.length()
    }.getOrNull()

    /** Imagen elegida en el selector de fotos. PNG, JPEG y GIF se guardan tal cual; el resto pasa a JPEG. */
    fun importarImagen(context: Context, uri: Uri): Contenido.Imagen? {
        val mime = context.contentResolver.getType(uri).orEmpty()
        val ext = when (mime) { "image/png" -> "png"; "image/gif" -> "gif"; "image/jpeg" -> "jpg"; else -> null }
        val guardado: Pair<String, Long> = if (ext != null) {
            copiar(context, uri, ext) ?: return null
        } else {
            val bmp = runCatching { context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it) } }.getOrNull() ?: return null
            val nombre = "${UUID.randomUUID()}.jpg"
            val f = archivo(context, nombre)
            f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            nombre to f.length()
        }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(archivo(context, guardado.first).path, opts)
        return Contenido.Imagen(guardado.first, opts.outWidth, opts.outHeight, guardado.second)
    }

    fun importarArchivo(context: Context, uri: Uri): Contenido.Archivo? {
        val (nombre, _) = nombreYTamano(context, uri)
        val ext = nombre?.substringAfterLast('.', "")?.take(8)?.ifEmpty { "bin" } ?: "bin"
        val (guardado, tamano) = copiar(context, uri, ext) ?: return null
        return Contenido.Archivo(guardado, nombre ?: guardado, tamano)
    }

    /** Miniatura liviana para las tarjetas. */
    fun miniatura(context: Context, nombre: String, maxPx: Int): Bitmap? {
        val f = archivo(context, nombre)
        if (!f.exists()) return null
        val b = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, b)
        var muestra = 1
        while (b.outWidth / muestra > maxPx * 2 || b.outHeight / muestra > maxPx * 2) muestra *= 2
        return BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = muestra })
    }
}

/** Pone un slot en el portapapeles: texto como texto; imágenes y archivos como contenido compartible. */
object Portapapeles {
    fun copiar(context: Context, slot: Slot): Boolean {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val etiqueta = slot.titulo.ifBlank { "Slots" }
        val clip = when (slot.tipo) {
            TipoSlot.IMAGEN, TipoSlot.ARCHIVO -> {
                val nombre = slot.archivo ?: return false
                val f = Adjuntos.archivo(context, nombre)
                if (!f.exists()) return false
                val uri = FileProvider.getUriForFile(context, Adjuntos.AUTORIDAD, f)
                ClipData.newUri(context.contentResolver, etiqueta, uri)
            }
            TipoSlot.VACIO -> return false
            else -> ClipData.newPlainText(etiqueta, slot.contenido.orEmpty())
        }
        cm.setPrimaryClip(clip)
        return true
    }

    fun copiarTexto(context: Context, texto: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Slots", texto))
    }

    /** Hay algo copiado (no lo lee, así que no dispara avisos del sistema). */
    fun hayContenido(context: Context): Boolean =
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).hasPrimaryClip()

    /** Lo que hay copiado como contenido de slot: imagen, archivo o texto. */
    fun leerContenido(context: Context): Contenido? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val item = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0) ?: return null
        item.uri?.let { uri ->
            val mime = context.contentResolver.getType(uri).orEmpty()
            val importado = if (mime.startsWith("image/")) Adjuntos.importarImagen(context, uri) else Adjuntos.importarArchivo(context, uri)
            if (importado != null) return importado
        }
        return item.coerceToText(context)?.toString()?.trim()?.ifEmpty { null }?.let { Contenido.Texto(it) }
    }

    /** Lee el portapapeles. Solo desde la app en primer plano y cuando la persona lo pidió. */
    fun leerTexto(context: Context): String? {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        return cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()?.ifEmpty { null }
    }
}
