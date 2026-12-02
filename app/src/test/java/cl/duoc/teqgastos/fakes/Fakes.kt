package cl.duoc.teqgastos.fakes

import cl.duoc.teqgastos.data.remote.ApiException
import cl.duoc.teqgastos.domain.AuthRepository
import cl.duoc.teqgastos.domain.Categoria
import cl.duoc.teqgastos.domain.EstadoGasto
import cl.duoc.teqgastos.domain.EventoHistorial
import cl.duoc.teqgastos.domain.Gasto
import cl.duoc.teqgastos.domain.GastosRepository
import cl.duoc.teqgastos.domain.Indicadores
import cl.duoc.teqgastos.domain.IndicadoresRepository
import cl.duoc.teqgastos.domain.MedioPago
import cl.duoc.teqgastos.domain.Rol
import cl.duoc.teqgastos.domain.ServidorConfig
import cl.duoc.teqgastos.domain.Sesion
import cl.duoc.teqgastos.domain.Usuario
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import java.time.LocalDate
import java.time.LocalDateTime

/** Reemplaza Dispatchers.Main (que en los tests JVM no existe) por uno de prueba. */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(val dispatcher: TestDispatcher = UnconfinedTestDispatcher()) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

val TECNICO = Usuario("tecnico@teqmed.cl", Rol.TECNICO)
val JEFE = Usuario("jefe@teqmed.cl", Rol.JEFATURA)
val FINANZAS = Usuario("finanzas@teqmed.cl", Rol.FINANZAS)

fun gasto(
    id: Long = 1,
    estado: EstadoGasto = EstadoGasto.PENDIENTE,
    monto: Int = 3_200,
    tecnico: String = TECNICO.email,
    proveedor: String = "AUTOPISTA DEL ITATA",
    numero: String = "48213"
) = Gasto(
    id = id,
    categoria = Categoria.PEAJE,
    medioPago = MedioPago.DINERO_PROPIO,
    monto = monto,
    fecha = LocalDate.now(),
    proveedor = proveedor,
    numeroComprobante = numero,
    fotoUri = "content://foto",
    latitud = null,
    longitud = null,
    estado = estado,
    tecnicoEmail = tecnico
)

class FakeSesion(inicial: Usuario? = null) : Sesion {
    private val _u = MutableStateFlow(inicial)
    override val usuario: StateFlow<Usuario?> = _u
    override fun iniciar(usuario: Usuario) { _u.value = usuario }
    override fun cerrar() { _u.value = null }
}

class FakeServidor(inicial: String = "10.0.2.2") : ServidorConfig {
    private val _s = MutableStateFlow(inicial)
    override val servidor: StateFlow<String> = _s
    override fun cambiarServidor(host: String) { _s.value = host.trim() }
}

class FakeAuth(var resultado: Result<Usuario> = Result.success(TECNICO)) : AuthRepository {
    var llamadas = 0
    override suspend fun login(email: String, password: String, rol: Rol): Result<Usuario> {
        llamadas++
        return resultado.map { it.copy(rol = rol) }
    }
}

class FakeIndicadores(var resultado: Result<Indicadores> = Result.success(Indicadores(40_000.0, 950.0, LocalDate.now()))) :
    IndicadoresRepository {
    override suspend fun obtener(): Result<Indicadores> = resultado
}

/** Repositorio en memoria que imita a ms-gastos + Room. */
class FakeGastosRepository(vararg iniciales: Gasto) : GastosRepository {

    val gastos = MutableStateFlow(iniciales.toList())
    val historial = MutableStateFlow<Map<Long, List<EventoHistorial>>>(emptyMap())

    /** Si no es null, todas las llamadas "al servidor" fallan con este error. */
    var errorServidor: ApiException? = null
    var errorExportar: ApiException? = null
    var csv = "id;fecha\n1;hoy\n"

    val registrados = mutableListOf<Gasto>()
    val corregidos = mutableListOf<Gasto>()
    val cambios = mutableListOf<Triple<Long, EstadoGasto, String?>>()
    val eliminados = mutableListOf<Long>()
    var sincronizaciones = 0

    override fun observarTodos(): Flow<List<Gasto>> = gastos
    override fun observarPorTecnico(email: String): Flow<List<Gasto>> = gastos.map { l -> l.filter { it.tecnicoEmail == email } }
    override fun observarPorEstados(estados: Set<EstadoGasto>): Flow<List<Gasto>> = gastos.map { l -> l.filter { it.estado in estados } }
    override fun observarPorId(id: Long): Flow<Gasto?> = gastos.map { l -> l.firstOrNull { it.id == id } }
    override fun observarHistorial(id: Long): Flow<List<EventoHistorial>> = historial.map { it[id].orEmpty() }

    private fun <T> servidor(bloque: () -> T): Result<T> =
        errorServidor?.let { Result.failure(it) } ?: Result.success(bloque())

    override suspend fun sincronizar(usuario: Usuario): Result<Unit> = servidor { sincronizaciones++; Unit }
    override suspend fun sincronizarDetalle(id: Long): Result<Unit> = servidor { }

    override suspend fun obtener(id: Long): Gasto? = gastos.value.firstOrNull { it.id == id }

    override suspend fun comprobanteYaRendido(proveedor: String, numero: String, excluirId: Long): Boolean =
        gastos.value.any { it.proveedor.equals(proveedor.trim(), true) && it.numeroComprobante == numero.trim() && it.id != excluirId }

    override suspend fun registrar(gasto: Gasto): Result<Gasto> = servidor {
        val nuevo = gasto.copy(id = (gastos.value.maxOfOrNull { it.id } ?: 0) + 1, proveedor = gasto.proveedor.uppercase())
        registrados += nuevo
        gastos.value = gastos.value + nuevo
        nuevo
    }

    override suspend fun corregir(gasto: Gasto, autor: String): Result<Gasto> = servidor {
        val c = gasto.copy(estado = EstadoGasto.PENDIENTE, observacion = null)
        corregidos += c
        gastos.value = gastos.value.map { if (it.id == c.id) c else it }
        c
    }

    override suspend fun cambiarEstado(id: Long, estado: EstadoGasto, comentario: String?, autor: String): Result<Gasto> =
        servidor {
            cambios += Triple(id, estado, comentario)
            val g = gastos.value.first { it.id == id }.copy(estado = estado, observacion = comentario)
            gastos.value = gastos.value.map { if (it.id == id) g else it }
            historial.value = historial.value + (id to (historial.value[id].orEmpty() +
                EventoHistorial(estado, autor, comentario, LocalDateTime.now())))
            g
        }

    override suspend fun eliminar(id: Long, autor: String): Result<Unit> = servidor {
        eliminados += id
        gastos.value = gastos.value.filterNot { it.id == id }
    }

    override suspend fun exportarCsv(): Result<String> =
        errorExportar?.let { Result.failure(it) } ?: Result.success(csv)
}
