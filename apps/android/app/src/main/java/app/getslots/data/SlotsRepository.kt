package app.getslots.data

import android.content.SharedPreferences
import kotlinx.coroutines.flow.Flow

class SlotsRepository(
    private val dao: SlotsDao,
    private val prefs: SharedPreferences,
    /** Se llama cuando cambian los slots (para refrescar el widget). */
    private val alCambiar: () -> Unit = {},
) {
    val bibliotecas: Flow<List<Biblioteca>> = dao.bibliotecas()
    val historial: Flow<List<HistorialItem>> = dao.historial()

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
        dao.guardarSlots((1..SLOTS_POR_BIBLIOTECA).map { Slot(bibliotecaId = b.id, orden = it) })
        return b
    }

    suspend fun renombrar(id: String, nombre: String) {
        val limpio = nombre.trim()
        if (limpio.isNotEmpty()) dao.renombrar(id, limpio, System.currentTimeMillis())
        alCambiar()
    }

    suspend fun borrarBiblioteca(id: String) { dao.borrarBiblioteca(id); alCambiar() }

    /** Guarda texto en un slot; el tipo se deduce solo. Texto vacío = vaciar. */
    suspend fun guardarEnSlot(bibliotecaId: String, orden: Int, titulo: String, texto: String?) {
        val actual = dao.slot(bibliotecaId, orden) ?: Slot(bibliotecaId = bibliotecaId, orden = orden)
        val limpio = texto?.trim()
        val tipo = detectarTipo(limpio)
        dao.guardarSlot(
            actual.copy(
                titulo = titulo.trim(),
                tipo = tipo,
                contenido = if (tipo == TipoSlot.VACIO) null else limpio,
                actualizado = System.currentTimeMillis(),
            ),
        )
        alCambiar()
    }

    /** Pone texto en un slot conservando su título. */
    suspend fun ponerTexto(bibliotecaId: String, orden: Int, texto: String) {
        val titulo = dao.slot(bibliotecaId, orden)?.titulo.orEmpty()
        guardarEnSlot(bibliotecaId, orden, titulo, texto)
    }

    suspend fun vaciarSlot(bibliotecaId: String, orden: Int) = guardarEnSlot(bibliotecaId, orden, "", null)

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
