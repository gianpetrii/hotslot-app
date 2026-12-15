package app.getslots.ui.slots

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.getslots.SlotsApplication
import app.getslots.data.Biblioteca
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
)

@OptIn(ExperimentalCoroutinesApi::class)
class SlotsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as SlotsApplication).repositorio
    private val activaId = MutableStateFlow(repo.activaId)

    val consulta = MutableStateFlow("")
    private val bibliotecas = repo.bibliotecas
    private val activa = combine(bibliotecas, activaId) { lista, id ->
        lista.firstOrNull { it.id == id } ?: lista.firstOrNull()
    }

    val ui: StateFlow<SlotsUi> = combine(
        bibliotecas,
        activa,
        activa.flatMapLatest { b -> if (b == null) flowOf(emptyList()) else repo.slots(b.id) },
    ) { lista, a, slots -> SlotsUi(lista, a, slots) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SlotsUi())

    /** Resultados de buscar en todas las bibliotecas (vacío si no hay consulta). */
    val resultados: StateFlow<List<Slot>> = consulta
        .flatMapLatest { q -> if (q.isBlank()) flowOf(emptyList()) else repo.buscarSlots(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val historial: StateFlow<List<HistorialItem>> = repo.historial
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val limiteHistorial = MutableStateFlow(repo.limiteHistorial)

    fun iniciar(nombreInicial: String) = viewModelScope.launch { repo.asegurarBibliotecaInicial(nombreInicial) }

    fun elegir(b: Biblioteca) { activaId.value = b.id; repo.activaId = b.id }

    fun crearBiblioteca(nombre: String) = viewModelScope.launch {
        if (nombre.isNotBlank()) elegir(repo.crearBiblioteca(nombre))
    }

    fun renombrar(b: Biblioteca, nombre: String) = viewModelScope.launch { repo.renombrar(b.id, nombre) }

    fun borrar(b: Biblioteca) = viewModelScope.launch {
        if (ui.value.bibliotecas.size > 1) {
            activaId.value = null; repo.activaId = null
            repo.borrarBiblioteca(b.id)
        }
    }

    fun guardar(slot: Slot, titulo: String, texto: String) = viewModelScope.launch {
        repo.guardarEnSlot(slot.bibliotecaId, slot.orden, titulo, texto)
    }

    /** Guarda texto en un slot sin tocar su título (desde historial, mosaico o compartir). */
    fun ponerTexto(slot: Slot, texto: String, alTerminar: () -> Unit = {}) = viewModelScope.launch {
        repo.ponerTexto(slot.bibliotecaId, slot.orden, texto)
        alTerminar()
    }

    fun vaciar(slot: Slot) = viewModelScope.launch { repo.vaciarSlot(slot.bibliotecaId, slot.orden) }

    fun agregarAlHistorial(texto: String) = viewModelScope.launch { repo.agregarAlHistorial(texto) }
    fun borrarDelHistorial(i: HistorialItem) = viewModelScope.launch { repo.borrarDelHistorial(i.id) }
    fun vaciarHistorial() = viewModelScope.launch { repo.vaciarHistorial() }

    fun cambiarLimite(nuevo: Int) = viewModelScope.launch {
        repo.limiteHistorial = nuevo
        limiteHistorial.value = repo.limiteHistorial
        repo.aplicarLimiteHistorial()
    }
}
