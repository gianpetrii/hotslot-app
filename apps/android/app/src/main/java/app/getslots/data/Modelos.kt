package app.getslots.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/** Cantidad de slots fijos por biblioteca (igual que Mac y iPhone). */
const val SLOTS_POR_BIBLIOTECA = 5

enum class TipoSlot { VACIO, TEXTO, LINK, COLOR, IMAGEN }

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
    indices = [Index(value = ["bibliotecaId", "orden"], unique = true)],
)
data class Slot(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val bibliotecaId: String,
    /** Posición 1…5. */
    val orden: Int,
    val titulo: String = "",
    val tipo: TipoSlot = TipoSlot.VACIO,
    /** Texto, link o color (#RRGGBB) según el tipo. */
    val contenido: String? = null,
    val actualizado: Long = System.currentTimeMillis(),
) {
    val vacio: Boolean get() = tipo == TipoSlot.VACIO || contenido.isNullOrEmpty()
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
