package cl.duoc.teqgastos.domain

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

/*
 * Contratos (interfaces) que usan los ViewModels. Las implementaciones reales viven en data/;
 * en los tests se reemplazan por versiones falsas, sin red ni base de datos.
 */

/** Usuario con sesión iniciada. */
interface Sesion {
    val usuario: StateFlow<Usuario?>
    fun iniciar(usuario: Usuario)
    fun cerrar()
}

/** IP o nombre del computador donde corren los microservicios. */
interface ServidorConfig {
    val servidor: StateFlow<String>
    fun cambiarServidor(host: String)
}

/** Autenticación contra ms-usuarios. */
interface AuthRepository {
    suspend fun login(email: String, password: String, rol: Rol): Result<Usuario>
}

/**
 * Gastos: la fuente de verdad es ms-gastos; Room guarda una copia local
 * para que las pantallas se dibujen al instante y la app funcione sin señal.
 */
interface GastosRepository {
    fun observarTodos(): Flow<List<Gasto>>
    fun observarPorTecnico(email: String): Flow<List<Gasto>>
    fun observarPorEstados(estados: Set<EstadoGasto>): Flow<List<Gasto>>
    fun observarPorId(id: Long): Flow<Gasto?>
    fun observarHistorial(id: Long): Flow<List<EventoHistorial>>

    /** Descarga desde el servidor los gastos que le corresponden al usuario. */
    suspend fun sincronizar(usuario: Usuario): Result<Unit>
    suspend fun sincronizarDetalle(id: Long): Result<Unit>

    suspend fun obtener(id: Long): Gasto?
    suspend fun comprobanteYaRendido(proveedor: String, numero: String, excluirId: Long = 0): Boolean

    suspend fun registrar(gasto: Gasto): Result<Gasto>
    suspend fun corregir(gasto: Gasto, autor: String): Result<Gasto>
    suspend fun cambiarEstado(id: Long, estado: EstadoGasto, comentario: String?, autor: String): Result<Gasto>
    suspend fun eliminar(id: Long, autor: String): Result<Unit>
    suspend fun exportarCsv(): Result<String>
}

/** Indicadores económicos del día (API externa mindicador.cl). */
data class Indicadores(val uf: Double, val dolar: Double, val fecha: LocalDate)

interface IndicadoresRepository {
    suspend fun obtener(): Result<Indicadores>
}
