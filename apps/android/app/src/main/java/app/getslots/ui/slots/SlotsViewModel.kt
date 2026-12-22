package app.getslots.ui.slots

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.getslots.SlotsApplication
import app.getslots.data.Biblioteca
import app.getslots.data.Contenido
import app.getslots.data.HistorialItem
import app.getslots.data.Slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SlotsUi(
    val bibliotecas: List<Biblioteca> = emptyList(),
    val activa: Biblioteca? = null,
    val slots: List<Slot> = emptyList(),
    val llenos: Map<String, Int> = emptyMap(),
    val cargado: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SlotsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as SlotsApplication).repositorio
    private val activaId = MutableStateFlow(repo.activaId)

    private val activa = combine(repo.bibliotecas, activaId) { lista, id ->
        lista.firstOrNull { it.id == id } ?: lista.firstOrNull()
    }

    val ui: StateFlow<SlotsUi> = combine(
        repo.bibliotecas, activa,
        activa.flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repo.slots(b.id) },
        repo.llenosPorBiblioteca,
    ) { lista, a, slots, llenos -> SlotsUi(lista, a, slots, llenos, cargado = lista.isNotEmpty()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SlotsUi())

    val historial: StateFlow<List<HistorialItem>> = repo.historial
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val limiteHistorial = MutableStateFlow(repo.limiteHistorial)

    fun iniciar(nombreInicial: String) = viewModelScope.launch { repo.asegurarBibliotecaInicial(nombreInicial) }

    fun elegir(b: Biblioteca) { activaId.value = b.id; repo.activaId = b.id }

    fun crearBiblioteca(nombre: String) = viewModelScope.launch {
        if (nombre.isNotBlank()) elegir(repo.crearBiblioteca(nombre))
    }

    fun renombrar(b: Biblioteca, nombre: String) = viewModelScope.launch { repo.renombrar(b.id, nombre) }

    fun borrarBiblioteca(b: Biblioteca) = viewModelScope.launch {
        if (ui.value.bibliotecas.size > 1) {
            activaId.value = null; repo.activaId = null
            repo.borrarBiblioteca(b.id)
        }
    }

    /** Slot nuevo al final de una biblioteca. */
    fun agregarSlot(bibliotecaId: String, contenido: Contenido?, titulo: String?, fondo: String? = null, alTerminar: (Slot) -> Unit = {}) =
        viewModelScope.launch { alTerminar(repo.agregarSlot(bibliotecaId, contenido, titulo, fondo)) }

    fun actualizarSlot(id: String, titulo: String?, contenido: Contenido?, fondo: String?, cambiarContenido: Boolean) =
        viewModelScope.launch { repo.actualizarSlot(id, titulo, contenido, fondo, cambiarContenido) }

    /** Pone contenido en un slot existente sin tocar su título (desde historial, mosaico o compartir). */
    fun ponerContenido(slot: Slot, contenido: Contenido, alTerminar: () -> Unit = {}) = viewModelScope.launch {
        repo.ponerContenido(slot.bibliotecaId, slot.orden, contenido)
        alTerminar()
    }

    fun puedeQuitar(slot: Slot) = repo.puedeQuitar(slot)

    /** Vacía (o quita) un slot; devuelve cómo estaba para poder deshacer. */
    fun borrarSlot(id: String, alTerminar: (Slot?) -> Unit) = viewModelScope.launch { alTerminar(repo.borrarSlot(id)) }

    fun mover(id: String, destinoId: String) = viewModelScope.launch { repo.mover(id, destinoId) }

    fun agregarSlotVacio(bibliotecaId: String, alTerminar: (Slot) -> Unit) = viewModelScope.launch { alTerminar(repo.agregarSlotVacio(bibliotecaId)) }
    fun intercambiar(a: String, b: String) = viewModelScope.launch { repo.intercambiar(a, b) }
    fun moverABiblioteca(id: String, bibliotecaId: String) = viewModelScope.launch { repo.moverABiblioteca(id, bibliotecaId) }
    fun ponerFondo(id: String, fondo: String?) = viewModelScope.launch { repo.ponerFondo(id, fondo) }
    fun renombrarSlot(id: String, titulo: String) = viewModelScope.launch { repo.renombrarSlot(id, titulo) }
    fun reordenarBibliotecas(enOrden: List<Biblioteca>) = viewModelScope.launch { repo.reordenarBibliotecas(enOrden) }
    fun nombreRepetido(nombre: String, excepto: String? = null) =
        ui.value.bibliotecas.any { it.id != excepto && it.nombre.equals(nombre.trim(), ignoreCase = true) }

    fun deshacer(slot: Slot) = viewModelScope.launch { repo.restaurar(slot) }

    fun agregarAlHistorial(texto: String, alTerminar: (Boolean) -> Unit = {}) = viewModelScope.launch {
        val yaEstaba = historial.value.any { it.texto == texto.trim() }
        repo.agregarAlHistorial(texto)
        alTerminar(!yaEstaba)
    }
    fun borrarDelHistorial(i: HistorialItem) = viewModelScope.launch { repo.borrarDelHistorial(i.id) }
    fun vaciarHistorial() = viewModelScope.launch { repo.vaciarHistorial() }

    fun cambiarLimite(nuevo: Int) = viewModelScope.launch {
        repo.limiteHistorial = nuevo
        limiteHistorial.value = repo.limiteHistorial
        repo.aplicarLimiteHistorial()
    }
}
