package app.getslots.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import kotlinx.coroutines.flow.Flow

data class CantidadPorBiblioteca(val id: String, val cantidad: Int)

class Convertidores {
    @TypeConverter fun tipoAString(t: TipoSlot): String = t.name
    @TypeConverter fun stringATipo(s: String): TipoSlot = runCatching { TipoSlot.valueOf(s) }.getOrDefault(TipoSlot.VACIO)
}

@Dao
interface SlotsDao {
    @Query("SELECT * FROM bibliotecas ORDER BY orden")
    fun bibliotecas(): Flow<List<Biblioteca>>

    @Query("SELECT * FROM slots WHERE bibliotecaId = :bibliotecaId ORDER BY orden")
    fun slots(bibliotecaId: String): Flow<List<Slot>>

    @Query("SELECT COUNT(*) FROM bibliotecas")
    suspend fun cantidadBibliotecas(): Int

    @Query("SELECT COALESCE(MAX(orden), 0) FROM bibliotecas")
    suspend fun ultimoOrdenBiblioteca(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarBiblioteca(b: Biblioteca)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarSlots(s: List<Slot>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarSlot(s: Slot)

    @Query("SELECT * FROM slots WHERE bibliotecaId = :bibliotecaId AND orden = :orden")
    suspend fun slot(bibliotecaId: String, orden: Int): Slot?

    @Query("UPDATE bibliotecas SET nombre = :nombre, actualizada = :ahora WHERE id = :id")
    suspend fun renombrar(id: String, nombre: String, ahora: Long)

    @Query("UPDATE bibliotecas SET orden = :orden WHERE id = :id")
    suspend fun guardarOrdenBiblioteca(id: String, orden: Int)

    @Query("SELECT COALESCE(MAX(orden), 0) FROM slots WHERE bibliotecaId = :bibliotecaId")
    suspend fun ultimoOrdenSlot(bibliotecaId: String): Int

    @Query("DELETE FROM slots WHERE id = :id")
    suspend fun borrarSlot(id: String)

    @Query("UPDATE slots SET orden = orden - 1 WHERE bibliotecaId = :bibliotecaId AND orden > :desde")
    suspend fun subirDesde(bibliotecaId: String, desde: Int)

    @Query("UPDATE slots SET orden = orden + 1 WHERE bibliotecaId = :bibliotecaId AND orden >= :desde")
    suspend fun bajarDesde(bibliotecaId: String, desde: Int)

    @Query("SELECT COUNT(*) FROM slots WHERE bibliotecaId = :bibliotecaId AND tipo != 'VACIO'")
    fun llenos(bibliotecaId: String): Flow<Int>

    @Query("SELECT bibliotecaId AS id, COUNT(*) AS cantidad FROM slots WHERE tipo != 'VACIO' GROUP BY bibliotecaId")
    fun cantidadesLlenas(): Flow<List<CantidadPorBiblioteca>>

    @Query("DELETE FROM bibliotecas WHERE id = :id")
    suspend fun borrarBiblioteca(id: String)

    @Query("SELECT * FROM slots WHERE bibliotecaId = :bibliotecaId ORDER BY orden")
    suspend fun slotsUnaVez(bibliotecaId: String): List<Slot>

    @Query("SELECT * FROM slots WHERE id = :id")
    suspend fun slotPorId(id: String): Slot?

    @Query("SELECT * FROM bibliotecas ORDER BY orden LIMIT 1")
    suspend fun primeraBiblioteca(): Biblioteca?

    @Query("SELECT * FROM bibliotecas WHERE id = :id")
    suspend fun biblioteca(id: String): Biblioteca?

    @Query("SELECT * FROM slots WHERE tipo != 'VACIO' AND (titulo LIKE '%' || :q || '%' OR contenido LIKE '%' || :q || '%') ORDER BY bibliotecaId, orden")
    fun buscarSlots(q: String): Flow<List<Slot>>

    @Query("SELECT * FROM historial ORDER BY creado DESC")
    fun historial(): Flow<List<HistorialItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarHistorial(i: HistorialItem)

    @Query("DELETE FROM historial WHERE texto = :texto")
    suspend fun borrarHistorialIgual(texto: String)

    @Query("DELETE FROM historial WHERE id = :id")
    suspend fun borrarHistorial(id: String)

    @Query("DELETE FROM historial")
    suspend fun vaciarHistorial()

    @Query("DELETE FROM historial WHERE id NOT IN (SELECT id FROM historial ORDER BY creado DESC LIMIT :limite)")
    suspend fun recortarHistorial(limite: Int)
}

@Database(entities = [Biblioteca::class, Slot::class, HistorialItem::class], version = 3, exportSchema = false)
@TypeConverters(Convertidores::class)
abstract class SlotsDatabase : RoomDatabase() {
    abstract fun dao(): SlotsDao

    companion object {
        fun crear(context: Context): SlotsDatabase =
            Room.databaseBuilder(context, SlotsDatabase::class.java, "slots.db").addMigrations(MIGRACION_1_2, MIGRACION_2_3).build()

        private val MIGRACION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE slots ADD COLUMN archivo TEXT")
                db.execSQL("ALTER TABLE slots ADD COLUMN nombreArchivo TEXT")
                db.execSQL("ALTER TABLE slots ADD COLUMN ancho INTEGER")
                db.execSQL("ALTER TABLE slots ADD COLUMN alto INTEGER")
                db.execSQL("ALTER TABLE slots ADD COLUMN tamano INTEGER")
                db.execSQL("ALTER TABLE slots ADD COLUMN fondo TEXT")
                db.execSQL("DROP INDEX IF EXISTS index_slots_bibliotecaId_orden")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_slots_bibliotecaId_orden ON slots (bibliotecaId, orden)")
            }
        }

        private val MIGRACION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `historial` (`id` TEXT NOT NULL, `texto` TEXT NOT NULL, `creado` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            }
        }
    }
}
