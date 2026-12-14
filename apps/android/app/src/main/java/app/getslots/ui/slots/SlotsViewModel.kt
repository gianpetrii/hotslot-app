package app.getslots.ui.slots

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.getslots.SlotsApplication
import app.getslots.data.Biblioteca
import app.getslots.data.Slot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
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
    private val activaId = MutableStateFlow<String?>(null)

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

    fun iniciar(nombreInicial: String) = viewModelScope.launch { repo.asegurarBibliotecaInicial(nombreInicial) }

    fun elegir(b: Biblioteca) { activaId.value = b.id }

    fun crearBiblioteca(nombre: String) = viewModelScope.launch {
        if (nombre.isNotBlank()) activaId.value = repo.crearBiblioteca(nombre).id
    }

    fun renombrar(b: Biblioteca, nombre: String) = viewModelScope.launch { repo.renombrar(b.id, nombre) }

    fun borrar(b: Biblioteca) = viewModelScope.launch {
        if (ui.value.bibliotecas.size > 1) {
            activaId.value = null
            repo.borrarBiblioteca(b.id)
        }
    }

    fun guardar(slot: Slot, titulo: String, texto: String) = viewModelScope.launch {
        repo.guardarEnSlot(slot.bibliotecaId, slot.orden, titulo, texto)
    }

    fun vaciar(slot: Slot) = viewModelScope.launch { repo.vaciarSlot(slot.bibliotecaId, slot.orden) }
}
