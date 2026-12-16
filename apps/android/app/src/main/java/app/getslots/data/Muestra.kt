package app.getslots.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import java.util.UUID

/** Datos de ejemplo para comparar con las capturas del diseño. Solo se usa en debug (`-e muestra true`). */
object Muestra {
    suspend fun cargar(context: Context, repo: SlotsRepository) {
        val trabajo = repo.bibliotecaActiva() ?: return
        repo.renombrar(trabajo.id, "Trabajo")
        repo.crearBiblioteca("Personal")
        repo.crearBiblioteca("Clientes")
        repo.activaId = trabajo.id
        val id = trabajo.id
        suspend fun slot(titulo: String, c: Contenido, fondo: String? = null) { repo.agregarSlot(id, c, titulo, fondo) }
        slot("Mi portfolio", Contenido.Texto("https://www.behance.net/gianluca"))
        slot("Gracias\npor escribir", Contenido.Texto("Gracias por escribir, te respondo en el día con lo que necesitás"), "#111111")
        slot("Pedido de presupuesto", Contenido.Texto("Hola, te paso el presupuesto del proyecto con los plazos de entrega y la forma de pago"), FONDO_DEGRADE)
        slot("Dirección estudio", Contenido.Texto("Av. Corrientes 1234 piso 5"), "#E7DED2")
        slot("Link de la reunión", Contenido.Texto("https://meet.google.com/abc-defg-hij"))
        // Imagen horizontal de 1920 × 1080
        val nombre = "${UUID.randomUUID()}.jpg"
        val bmp = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawRect(0f, 0f, 960f, 540f, Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 540f, intArrayOf(0xFFA6A3A1.toInt(), 0xFFE58F55.toInt(), 0xFF8A3A1E.toInt(), 0xFF150B0A.toInt()), null, Shader.TileMode.CLAMP)
        })
        val f = Adjuntos.archivo(context, nombre)
        f.parentFile?.mkdirs()
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        slot("Story Expo", Contenido.Imagen(nombre, 1920, 1080, f.length()))
        slot("Naranja de marca", Contenido.Texto("#E2501D"))
        val pdf = "${UUID.randomUUID()}.pdf"
        Adjuntos.archivo(context, pdf).writeBytes(ByteArray(10))
        slot("Contrato.pdf", Contenido.Archivo(pdf, "Contrato.pdf", 212_000))
        repo.agregarAlHistorial("https://www.figma.com/file/abc123/portfolio-2026")
        repo.agregarAlHistorial("Reunión del jueves a las 15:00 en la oficina de Palermo. Llevar la propuesta impresa.")
        repo.agregarAlHistorial("+54 11 5555-0123")
    }
}
