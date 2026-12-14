package app.getslots.data

import kotlinx.coroutines.flow.Flow

class SlotsRepository(private val dao: SlotsDao) {
    val bibliotecas: Flow<List<Biblioteca>> = dao.bibliotecas()

    fun slots(bibliotecaId: String): Flow<List<Slot>> = dao.slots(bibliotecaId)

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
    }

    suspend fun borrarBiblioteca(id: String) = dao.borrarBiblioteca(id)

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
    }

    suspend fun vaciarSlot(bibliotecaId: String, orden: Int) = guardarEnSlot(bibliotecaId, orden, "", null)
}
