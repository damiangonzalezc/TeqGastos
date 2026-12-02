package cl.duoc.teqgastos.ui.screens.detail

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.teqgastos.domain.Conversor
import cl.duoc.teqgastos.domain.EstadoGasto
import cl.duoc.teqgastos.domain.EventoHistorial
import cl.duoc.teqgastos.domain.FlujoAprobacion
import cl.duoc.teqgastos.domain.Gasto
import cl.duoc.teqgastos.domain.GastoValidator
import cl.duoc.teqgastos.domain.GastosRepository
import cl.duoc.teqgastos.domain.Indicadores
import cl.duoc.teqgastos.domain.IndicadoresRepository
import cl.duoc.teqgastos.domain.Sesion
import cl.duoc.teqgastos.domain.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RevisionForm(
    val observacion: String = "",
    val error: String? = null,
    val intentosFallidos: Int = 0,
    val confirmando: EstadoGasto? = null,
    val resultado: EstadoGasto? = null,
    val enviando: Boolean = false,
    val errorServidor: String? = null,
    val confirmandoEliminar: Boolean = false,
    val eliminado: Boolean = false,
    val indicadores: Indicadores? = null
)

data class DetalleUiState(
    val gasto: Gasto? = null,
    val usuario: Usuario? = null,
    val historial: List<EventoHistorial> = emptyList(),
    val revision: RevisionForm = RevisionForm()
) {
    /** Las acciones disponibles salen del flujo de aprobación, no de la pantalla. */
    val acciones: List<EstadoGasto>
        get() = if (gasto == null || usuario == null) emptyList()
        else FlujoAprobacion.accionesPermitidas(usuario.rol, gasto.estado)

    val pideComentario: Boolean get() = acciones.any(FlujoAprobacion::requiereComentario)

    val puedeCorregir: Boolean
        get() = gasto != null && usuario != null && FlujoAprobacion.puedeCorregir(usuario, gasto)

    val puedeEliminar: Boolean
        get() = gasto != null && usuario != null && FlujoAprobacion.puedeEliminar(usuario, gasto)

    /** "≈ 0,0812 UF · US$ 3,41" con los valores del día (API externa). */
    val equivalencias: String?
        get() {
            val g = gasto ?: return null
            val ind = revision.indicadores ?: return null
            return Conversor.equivalencias(g.monto, ind)
        }
}

class DetalleViewModel(
    savedStateHandle: SavedStateHandle,
    private val repo: GastosRepository,
    private val session: Sesion,
    private val indicadores: IndicadoresRepository
) : ViewModel() {

    private val id: Long = checkNotNull(savedStateHandle["id"])
    private val revision = MutableStateFlow(RevisionForm())

    val ui: StateFlow<DetalleUiState> = combine(
        repo.observarPorId(id), session.usuario, repo.observarHistorial(id), revision
    ) { g, u, h, r ->
        DetalleUiState(gasto = g, usuario = u, historial = h, revision = r)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetalleUiState())

    init {
        viewModelScope.launch {
            repo.sincronizarDetalle(id).onFailure { e -> revision.update { it.copy(errorServidor = e.message) } }
        }
        viewModelScope.launch {
            indicadores.obtener().onSuccess { ind -> revision.update { it.copy(indicadores = ind) } }
        }
    }

    fun onObservacion(texto: String) = revision.update {
        it.copy(observacion = texto.take(200), error = null, resultado = null, errorServidor = null)
    }

    /**
     * El jefe toca Aprobar / Observar / Rechazar (o Finanzas "Registrar pago"):
     * se abre un diálogo de confirmación; si la decisión exige motivo, se escribe ahí mismo.
     */
    fun solicitar(destino: EstadoGasto) {
        if (destino !in ui.value.acciones || revision.value.enviando) return
        if (FlujoAprobacion.requiereConfirmacion(destino)) {
            revision.update { it.copy(confirmando = destino, error = null, resultado = null, errorServidor = null) }
        } else {
            validarYAplicar(destino)
        }
    }

    /** Botón "Confirmar" del diálogo: valida el motivo y recién entonces envía la decisión. */
    fun confirmar() {
        revision.value.confirmando?.let(::validarYAplicar)
    }

    fun cancelarConfirmacion() = revision.update { it.copy(confirmando = null, error = null) }

    private fun validarYAplicar(destino: EstadoGasto) {
        val error = GastoValidator.validarRevision(destino, revision.value.observacion)
        if (error != null) {
            revision.update { it.copy(error = error, intentosFallidos = it.intentosFallidos + 1) }
            return
        }
        aplicar(destino)
    }

    private fun aplicar(destino: EstadoGasto) {
        revision.update { it.copy(confirmando = null) }
        val autor = session.usuario.value?.email ?: return
        // Se vuelve a verificar contra el flujo por si el estado cambió mientras tanto
        if (destino !in ui.value.acciones || revision.value.enviando) return
        revision.update { it.copy(enviando = true, errorServidor = null) }
        viewModelScope.launch {
            repo.cambiarEstado(id, destino, revision.value.observacion.ifBlank { null }, autor)
                .onSuccess { revision.update { RevisionForm(resultado = destino, indicadores = it.indicadores) } }
                .onFailure { e ->
                    revision.update {
                        it.copy(enviando = false, errorServidor = e.message, intentosFallidos = it.intentosFallidos + 1)
                    }
                }
        }
    }

    // ---------- eliminar (técnico, gasto pendiente u observado) ----------
    fun pedirEliminar() {
        if (ui.value.puedeEliminar) revision.update { it.copy(confirmandoEliminar = true) }
    }

    fun cancelarEliminar() = revision.update { it.copy(confirmandoEliminar = false) }

    fun eliminar() {
        val autor = session.usuario.value?.email ?: return
        revision.update { it.copy(confirmandoEliminar = false, enviando = true, errorServidor = null) }
        viewModelScope.launch {
            repo.eliminar(id, autor)
                .onSuccess { revision.update { it.copy(enviando = false, eliminado = true) } }
                .onFailure { e -> revision.update { it.copy(enviando = false, errorServidor = e.message) } }
        }
    }
}
