package app.getslots.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/** Slots que trae cada biblioteca nueva. Se pueden agregar más (como en Mac y iPhone). */
const val SLOTS_INICIALES = 5

enum class TipoSlot { VACIO, TEXTO, LINK, COLOR, IMAGEN, ARCHIVO }

@Entity(tableName = "bibliotecas")
data class Biblioteca(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val nombre: String,
    val orden: Int,
    val creada: Long = System.currentTimeMillis(),
    val actualizada: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "slots",
    foreignKeys = [ForeignKey(entity = Biblioteca::class, parentColumns = ["id"], childColumns = ["bibliotecaId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["bibliotecaId", "orden"])],
)
data class Slot(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val bibliotecaId: String,
    /** Posición 1…n. */
    val orden: Int,
    val titulo: String = "",
    val tipo: TipoSlot = TipoSlot.VACIO,
    /** Texto, link o color (#RRGGBB) según el tipo. */
    val contenido: String? = null,
    val actualizado: Long = System.currentTimeMillis(),
    /** Nombre del archivo guardado dentro de la app (imágenes y archivos). */
    val archivo: String? = null,
    val nombreArchivo: String? = null,
    val ancho: Int? = null,
    val alto: Int? = null,
    val tamano: Long? = null,
    /** Fondo elegido: `#RRGGBB` o [FONDO_DEGRADE]. null = blanco. */
    val fondo: String? = null,
) {
    val vacio: Boolean
        get() = when (tipo) {
            TipoSlot.VACIO -> true
            TipoSlot.IMAGEN, TipoSlot.ARCHIVO -> archivo.isNullOrEmpty()
            else -> contenido.isNullOrEmpty()
        }
    val tituloPropio: String? get() = titulo.trim().takeIf { it.isNotEmpty() && it != "Slot $orden" }
}

const val FONDO_DEGRADE = "asset:degrade-naranja"

/** Lo que se guarda en un slot. */
sealed interface Contenido {
    data class Texto(val texto: String) : Contenido
    data class Imagen(val archivo: String, val ancho: Int, val alto: Int, val tamano: Long) : Contenido
    data class Archivo(val archivo: String, val nombre: String, val tamano: Long) : Contenido
}

fun Slot.conContenido(c: Contenido?): Slot = when (c) {
    null -> copy(tipo = TipoSlot.VACIO, contenido = null, archivo = null, nombreArchivo = null, ancho = null, alto = null, tamano = null)
    is Contenido.Texto -> {
        val t = c.texto.trim()
        copy(tipo = detectarTipo(t), contenido = t.ifEmpty { null }, archivo = null, nombreArchivo = null, ancho = null, alto = null, tamano = null)
    }
    is Contenido.Imagen -> copy(tipo = TipoSlot.IMAGEN, contenido = null, archivo = c.archivo, nombreArchivo = null, ancho = c.ancho, alto = c.alto, tamano = c.tamano)
    is Contenido.Archivo -> copy(tipo = TipoSlot.ARCHIVO, contenido = null, archivo = c.archivo, nombreArchivo = c.nombre, ancho = null, alto = null, tamano = c.tamano)
}

/** Decide el tipo según lo que se escribió o copió. */
fun detectarTipo(texto: String?): TipoSlot {
    val t = texto?.trim().orEmpty()
    return when {
        t.isEmpty() -> TipoSlot.VACIO
        Regex("^https?://\\S+$", RegexOption.IGNORE_CASE).matches(t) -> TipoSlot.LINK
        Regex("^#([0-9a-fA-F]{6})$").matches(t) -> TipoSlot.COLOR
        else -> TipoSlot.TEXTO
    }
}

@Entity(tableName = "historial")
data class HistorialItem(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val texto: String,
    val creado: Long = System.currentTimeMillis(),
)
