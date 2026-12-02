package cl.duoc.teqgastos.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.teqgastos.domain.ErpExporter
import cl.duoc.teqgastos.domain.EstadoGasto
import cl.duoc.teqgastos.domain.FlujoAprobacion
import cl.duoc.teqgastos.domain.Gasto
import cl.duoc.teqgastos.domain.GastosRepository
import cl.duoc.teqgastos.domain.Indicadores
import cl.duoc.teqgastos.domain.IndicadoresRepository
import cl.duoc.teqgastos.domain.Rol
import cl.duoc.teqgastos.domain.Sesion
import cl.duoc.teqgastos.domain.Usuario
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la conexión con el servidor e indicadores, separado de los datos de la lista. */
data class RedEstado(
    val sincronizando: Boolean = false,
    val error: String? = null,
    val indicadores: Indicadores? = null,
    val errorIndicadores: Boolean = false,
    val csvParaCompartir: String? = null,
    val mensaje: String? = null,
    /** Gasto que el técnico pidió eliminar desde la lista (espera confirmación). */
    val porEliminar: Gasto? = null,
    val eliminando: Boolean = false
)

data class HomeUiState(
    val usuario: Usuario? = null,
    val gastos: List<Gasto> = emptyList(),
    val filtro: EstadoGasto? = null,
    val cargando: Boolean = true,
    val red: RedEstado = RedEstado()
) {
    val rol: Rol get() = usuario?.rol ?: Rol.TECNICO
    val puedeRegistrar: Boolean get() = rol == Rol.TECNICO
    val puedeExportar: Boolean get() = rol == Rol.FINANZAS

    val titulo: String
        get() = when (rol) {
            Rol.TECNICO -> "Mis rendiciones"
            Rol.JEFATURA -> "Rendiciones del equipo"
            Rol.FINANZAS -> "Pagos y exportación"
        }

    val estadosFiltrables: List<EstadoGasto>
        get() = FlujoAprobacion.estadosVisibles(rol)?.let { v -> EstadoGasto.entries.filter { it in v } }
            ?: EstadoGasto.entries

    val gastosFiltrados: List<Gasto> get() = if (filtro == null) gastos else gastos.filter { it.estado == filtro }

    fun cantidad(estado: EstadoGasto) = gastos.count { it.estado == estado }
    fun total(estado: EstadoGasto) = gastos.filter { it.estado == estado }.sumOf { it.monto }

    val observadosPropios: Int get() = if (rol == Rol.TECNICO) cantidad(EstadoGasto.OBSERVADO) else 0

    /** El técnico puede borrar desde la lista sus gastos pendientes u observados. */
    fun puedeEliminar(gasto: Gasto): Boolean = usuario?.let { FlujoAprobacion.puedeEliminar(it, gasto) } ?: false

    val hayEliminables: Boolean get() = gastosFiltrados.any(::puedeEliminar)
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModel(
    private val repo: GastosRepository,
    private val sesion: Sesion,
    private val indicadores: IndicadoresRepository
) : ViewModel() {

    private val filtro = MutableStateFlow<EstadoGasto?>(null)
    private val red = MutableStateFlow(RedEstado())

    /** Técnico: solo sus gastos · Jefatura: todo el equipo · Finanzas: aprobados y pagados. */
    private val gastos = sesion.usuario.flatMapLatest { u ->
        when (u?.rol) {
            null -> flowOf(emptyList())
            Rol.TECNICO -> repo.observarPorTecnico(u.email)
            Rol.JEFATURA -> repo.observarTodos()
            Rol.FINANZAS -> repo.observarPorEstados(FlujoAprobacion.estadosVisibles(Rol.FINANZAS)!!)
        }
    }

    val ui: StateFlow<HomeUiState> = combine(sesion.usuario, gastos, filtro, red) { u, g, f, r ->
        HomeUiState(usuario = u, gastos = g, filtro = f, cargando = false, red = r)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    /** Descarga los gastos desde ms-gastos y los indicadores del día desde mindicador.cl. */
    fun refrescar() {
        val usuario = sesion.usuario.value ?: return
        if (red.value.sincronizando) return
        red.update { it.copy(sincronizando = true, error = null) }
        viewModelScope.launch {
            val r = repo.sincronizar(usuario)
            red.update { it.copy(sincronizando = false, error = r.exceptionOrNull()?.message) }
        }
        viewModelScope.launch {
            indicadores.obtener()
                .onSuccess { ind -> red.update { it.copy(indicadores = ind, errorIndicadores = false) } }
                .onFailure { red.update { it.copy(errorIndicadores = true) } }
        }
    }

    fun onFiltro(estado: EstadoGasto?) {
        filtro.value = if (filtro.value == estado) null else estado
    }

    /** Pide el CSV a ms-gastos; si el servidor no responde, lo genera con los datos locales. */
    fun exportar() {
        viewModelScope.launch {
            repo.exportarCsv()
                .onSuccess { csv -> red.update { it.copy(csvParaCompartir = csv) } }
                .onFailure {
                    val locales = ErpExporter.exportables(ui.value.gastos)
                    if (locales.isEmpty()) {
                        red.update { it.copy(mensaje = "No hay gastos aprobados o pagados para exportar") }
                    } else {
                        red.update {
                            it.copy(
                                csvParaCompartir = ErpExporter.generarCsv(locales),
                                mensaje = "Sin conexión: se exportaron los datos guardados en el teléfono"
                            )
                        }
                    }
                }
        }
    }

    // ---------- eliminar desde la lista (deslizar a la izquierda) ----------
    fun pedirEliminar(gasto: Gasto) {
        if (ui.value.puedeEliminar(gasto)) red.update { it.copy(porEliminar = gasto) }
    }

    fun cancelarEliminar() = red.update { it.copy(porEliminar = null) }

    fun confirmarEliminar() {
        val gasto = red.value.porEliminar ?: return
        val autor = sesion.usuario.value?.email ?: return
        red.update { it.copy(porEliminar = null, eliminando = true) }
        viewModelScope.launch {
            repo.eliminar(gasto.id, autor)
                .onSuccess { red.update { it.copy(eliminando = false, mensaje = "Gasto de ${gasto.proveedor} eliminado") } }
                .onFailure { e ->
                    red.update { it.copy(eliminando = false, mensaje = e.message ?: "No se pudo eliminar el gasto") }
                }
        }
    }

    fun csvCompartido() = red.update { it.copy(csvParaCompartir = null) }
    fun mensajeMostrado() = red.update { it.copy(mensaje = null) }
}
