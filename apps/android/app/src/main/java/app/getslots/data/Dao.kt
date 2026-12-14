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
import android.content.Context
import kotlinx.coroutines.flow.Flow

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

    @Query("DELETE FROM bibliotecas WHERE id = :id")
    suspend fun borrarBiblioteca(id: String)
}

@Database(entities = [Biblioteca::class, Slot::class], version = 1, exportSchema = false)
@TypeConverters(Convertidores::class)
abstract class SlotsDatabase : RoomDatabase() {
    abstract fun dao(): SlotsDao

    companion object {
        fun crear(context: Context): SlotsDatabase =
            Room.databaseBuilder(context, SlotsDatabase::class.java, "slots.db").build()
    }
}
