package app.getslots.data

import android.content.Context
import android.content.SharedPreferences
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File

class SlotsRepository(
    private val dao: SlotsDao,
    private val db: SlotsDatabase,
    private val prefs: SharedPreferences,
    private val archivos: File,
    /** Se llama cuando cambian los slots (para refrescar el widget). */
    private val alCambiar: () -> Unit = {},
) {
    val bibliotecas: Flow<List<Biblioteca>> = dao.bibliotecas()
    val historial: Flow<List<HistorialItem>> = dao.historial()
    /** Cuántos slots con contenido tiene cada biblioteca (el número naranja de la barra). */
    val llenosPorBiblioteca: Flow<Map<String, Int>> = dao.cantidadesLlenas().map { l -> l.associate { it.id to it.cantidad } }

    var activaId: String?
        get() = prefs.getString("activaId", null)
        set(v) { prefs.edit().putString("activaId", v).apply(); alCambiar() }

    var limiteHistorial: Int
        get() = prefs.getInt("limiteHistorial", 50)
        set(v) { prefs.edit().putInt("limiteHistorial", v.coerceIn(10, 200)).apply() }

    fun slots(bibliotecaId: String): Flow<List<Slot>> = dao.slots(bibliotecaId)
    fun buscarSlots(q: String): Flow<List<Slot>> = dao.buscarSlots(q.trim())

    /** Biblioteca activa (la guardada, o la primera si ya no existe). */
    suspend fun bibliotecaActiva(): Biblioteca? =
        activaId?.let { dao.biblioteca(it) } ?: dao.primeraBiblioteca()

    suspend fun slotsActivos(): List<Slot> = bibliotecaActiva()?.let { dao.slotsUnaVez(it.id) }.orEmpty()
    suspend fun slotPorId(id: String): Slot? = dao.slotPorId(id)

    /** Primera vez: crea la biblioteca inicial (igual que en iPhone). */
    suspend fun asegurarBibliotecaInicial(nombre: String) {
        if (dao.cantidadBibliotecas() == 0) crearBiblioteca(nombre)
    }

    suspend fun crearBiblioteca(nombre: String): Biblioteca {
        val b = Biblioteca(nombre = nombre.trim(), orden = dao.ultimoOrdenBiblioteca() + 1)
        dao.guardarBiblioteca(b)
        dao.guardarSlots((1..SLOTS_INICIALES).map { Slot(bibliotecaId = b.id, orden = it) })
        return b
    }

    suspend fun renombrar(id: String, nombre: String) {
        val limpio = nombre.trim()
        if (limpio.isNotEmpty()) dao.renombrar(id, limpio, System.currentTimeMillis())
        alCambiar()
    }

    suspend fun borrarBiblioteca(id: String) { dao.borrarBiblioteca(id); alCambiar() }

    /** Cambia el contenido y/o el título de un slot. */
    suspend fun actualizarSlot(id: String, titulo: String?, contenido: Contenido?, fondo: String?, cambiarContenido: Boolean = true) {
        val actual = dao.slotPorId(id) ?: return
        var nuevo = if (cambiarContenido) actual.conContenido(contenido) else actual
        if (titulo != null) nuevo = nuevo.copy(titulo = titulo.trim())
        dao.guardarSlot(nuevo.copy(fondo = fondo, actualizado = System.currentTimeMillis()))
        alCambiar()
    }

    /** Pone contenido en el slot de esa posición, conservando su título. */
    suspend fun ponerContenido(bibliotecaId: String, orden: Int, contenido: Contenido?) {
        val actual = dao.slot(bibliotecaId, orden) ?: Slot(bibliotecaId = bibliotecaId, orden = orden)
        dao.guardarSlot(actual.conContenido(contenido).copy(actualizado = System.currentTimeMillis()))
        alCambiar()
    }

    /** Pone el slot nuevo en el primer lugar vacío de la biblioteca; si no hay, lo agrega al final. */
    suspend fun agregarSlot(bibliotecaId: String, contenido: Contenido?, titulo: String?, fondo: String? = null): Slot {
        val vacio = dao.slotsUnaVez(bibliotecaId).firstOrNull { it.vacio }
        val base = vacio ?: Slot(bibliotecaId = bibliotecaId, orden = dao.ultimoOrdenSlot(bibliotecaId) + 1)
        val slot = base.copy(titulo = titulo?.trim().orEmpty(), fondo = fondo).conContenido(contenido)
        dao.guardarSlot(slot)
        alCambiar()
        return slot
    }

    /** Un slot con contenido se vacía; uno vacío del 6 en adelante se quita. Devuelve cómo estaba, para deshacer. */
    suspend fun borrarSlot(id: String): Slot? {
        val slot = dao.slotPorId(id) ?: return null
        if (!slot.vacio) {
            dao.guardarSlot(slot.conContenido(null).copy(fondo = null))
            alCambiar()
            return slot
        }
        if (slot.orden <= SLOTS_INICIALES) return null
        db.withTransaction { dao.borrarSlot(slot.id); dao.subirDesde(slot.bibliotecaId, slot.orden) }
        alCambiar()
        return slot
    }

    /** Mueve un slot a la posición de otro y reacomoda el orden. */
    suspend fun mover(id: String, destinoId: String) {
        val lista = dao.slotsUnaVez(dao.slotPorId(id)?.bibliotecaId ?: return).sortedBy { it.orden }.toMutableList()
        val desde = lista.indexOfFirst { it.id == id }
        val hasta = lista.indexOfFirst { it.id == destinoId }
        if (desde < 0 || hasta < 0 || desde == hasta) return
        lista.add(hasta, lista.removeAt(desde))
        dao.guardarSlots(lista.mapIndexed { i, sl -> sl.copy(orden = i + 1) })
        alCambiar()
    }

    /** «Nuevo slot» de la grilla: uno vacío al final, para ponerle nombre. */
    suspend fun agregarSlotVacio(bibliotecaId: String): Slot {
        val slot = Slot(bibliotecaId = bibliotecaId, orden = dao.ultimoOrdenSlot(bibliotecaId) + 1)
        dao.guardarSlot(slot)
        alCambiar()
        return slot
    }

    /** Intercambia dos slots de la misma biblioteca (soltar una card sobre otra). */
    suspend fun intercambiar(a: String, b: String) {
        val uno = dao.slotPorId(a) ?: return
        val otro = dao.slotPorId(b) ?: return
        if (uno.bibliotecaId != otro.bibliotecaId) return
        dao.guardarSlots(listOf(uno.copy(orden = otro.orden), otro.copy(orden = uno.orden)))
        alCambiar()
    }

    /** Pasa el contenido a otra biblioteca: al primer slot vacío o a uno nuevo. El de origen queda vacío. */
    suspend fun moverABiblioteca(id: String, bibliotecaId: String) {
        val origen = dao.slotPorId(id) ?: return
        if (origen.bibliotecaId == bibliotecaId || origen.vacio) return
        db.withTransaction {
            val destino = dao.slotsUnaVez(bibliotecaId).firstOrNull { it.vacio }
                ?: Slot(bibliotecaId = bibliotecaId, orden = dao.ultimoOrdenSlot(bibliotecaId) + 1)
            dao.guardarSlot(origen.copy(id = destino.id, bibliotecaId = bibliotecaId, orden = destino.orden))
            dao.guardarSlot(Slot(id = origen.id, bibliotecaId = origen.bibliotecaId, orden = origen.orden))
        }
        alCambiar()
    }

    suspend fun ponerFondo(id: String, fondo: String?) {
        val actual = dao.slotPorId(id) ?: return
        dao.guardarSlot(actual.copy(fondo = fondo, actualizado = System.currentTimeMillis()))
        alCambiar()
    }

    suspend fun renombrarSlot(id: String, titulo: String) {
        val actual = dao.slotPorId(id) ?: return
        dao.guardarSlot(actual.copy(titulo = titulo.trim(), actualizado = System.currentTimeMillis()))
        alCambiar()
    }

    /** Guarda el orden nuevo de las bibliotecas. */
    suspend fun reordenarBibliotecas(enOrden: List<Biblioteca>) {
        db.withTransaction { enOrden.forEachIndexed { i, b -> dao.guardarOrdenBiblioteca(b.id, i + 1) } }
        alCambiar()
    }

    /** Deshace [borrarSlot]. */
    suspend fun restaurar(slot: Slot) {
        db.withTransaction {
            val actual = dao.slotPorId(slot.id)
            if (actual == null) {
                dao.bajarDesde(slot.bibliotecaId, slot.orden)
            }
            dao.guardarSlot(slot)
        }
        alCambiar()
    }

    fun puedeQuitar(slot: Slot) = slot.vacio && slot.orden > SLOTS_INICIALES

    /** Copia un archivo elegido a la carpeta de la app y devuelve su contenido. */
    fun carpetaArchivos(): File = archivos.also { it.mkdirs() }

    // Historial
    /** Agrega al tope; si ya estaba, lo sube. Respeta el límite. */
    suspend fun agregarAlHistorial(texto: String) {
        val limpio = texto.trim()
        if (limpio.isEmpty()) return
        dao.borrarHistorialIgual(limpio)
        dao.guardarHistorial(HistorialItem(texto = limpio))
        dao.recortarHistorial(limiteHistorial)
    }

    suspend fun borrarDelHistorial(id: String) = dao.borrarHistorial(id)
    suspend fun vaciarHistorial() = dao.vaciarHistorial()
    suspend fun aplicarLimiteHistorial() = dao.recortarHistorial(limiteHistorial)
}
