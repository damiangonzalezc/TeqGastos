package cl.duoc.teqgastos.data.repository

import androidx.room.withTransaction
import cl.duoc.teqgastos.data.local.AppDatabase
import cl.duoc.teqgastos.data.local.GastoEntity
import cl.duoc.teqgastos.data.local.HistorialEntity
import cl.duoc.teqgastos.data.remote.ApiClient
import cl.duoc.teqgastos.data.remote.ApiErrores
import cl.duoc.teqgastos.data.remote.CambioEstadoDto
import cl.duoc.teqgastos.data.remote.GastoDto
import cl.duoc.teqgastos.data.remote.HistorialDto
import cl.duoc.teqgastos.data.remote.Mapeos
import cl.duoc.teqgastos.domain.Categoria
import cl.duoc.teqgastos.domain.EstadoGasto
import cl.duoc.teqgastos.domain.EventoHistorial
import cl.duoc.teqgastos.domain.FlujoAprobacion
import cl.duoc.teqgastos.domain.Gasto
import cl.duoc.teqgastos.domain.GastosRepository
import cl.duoc.teqgastos.domain.MedioPago
import cl.duoc.teqgastos.domain.Rol
import cl.duoc.teqgastos.domain.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * ms-gastos es la fuente de verdad. Cada operación va primero al servidor y,
 * si responde bien, se actualiza la copia en Room. Las pantallas observan Room.
 */
class GastosRepositoryImpl(
    private val db: AppDatabase,
    private val api: ApiClient
) : GastosRepository {

    private val dao = db.gastoDao()

    override fun observarTodos(): Flow<List<Gasto>> = dao.observarTodos().map { it.map(::aDominio) }

    override fun observarPorTecnico(email: String): Flow<List<Gasto>> =
        dao.observarPorTecnico(email).map { it.map(::aDominio) }

    override fun observarPorEstados(estados: Set<EstadoGasto>): Flow<List<Gasto>> =
        dao.observarPorEstados(estados.map { it.name }).map { it.map(::aDominio) }

    override fun observarPorId(id: Long): Flow<Gasto?> = dao.observarPorId(id).map { it?.let(::aDominio) }

    override fun observarHistorial(id: Long): Flow<List<EventoHistorial>> =
        dao.observarHistorial(id).map { lista ->
            lista.map {
                EventoHistorial(EstadoGasto.valueOf(it.estado), it.usuarioEmail, it.comentario, LocalDateTime.parse(it.fecha))
            }
        }

    override suspend fun sincronizar(usuario: Usuario): Result<Unit> = llamar {
        val gastos = when (usuario.rol) {
            Rol.TECNICO -> api.gastos().listar(tecnico = usuario.email)
            Rol.JEFATURA -> api.gastos().listar()
            Rol.FINANZAS -> api.gastos().listar(estados = FlujoAprobacion.estadosVisibles(Rol.FINANZAS)!!.map { it.name })
        }
        db.withTransaction {
            dao.borrarTodos()
            dao.upsertTodos(gastos.map(::aEntidad))
        }
    }

    override suspend fun sincronizarDetalle(id: Long): Result<Unit> = llamar {
        val dto = api.gastos().obtener(id)
        val historial = api.gastos().historial(id)
        guardar(dto, historial)
    }

    override suspend fun obtener(id: Long): Gasto? = dao.obtenerPorId(id)?.let(::aDominio)

    override suspend fun comprobanteYaRendido(proveedor: String, numero: String, excluirId: Long): Boolean =
        dao.contarComprobante(proveedor.trim().uppercase(), numero.trim(), excluirId) > 0

    override suspend fun registrar(gasto: Gasto): Result<Gasto> = llamar {
        val dto = api.gastos().crear(Mapeos.request(gasto))
        dao.upsert(aEntidad(dto))
        Mapeos.gasto(dto)
    }

    override suspend fun corregir(gasto: Gasto, autor: String): Result<Gasto> = llamar {
        val dto = api.gastos().corregir(gasto.id, autor, Mapeos.request(gasto))
        guardar(dto, api.gastos().historial(gasto.id))
        Mapeos.gasto(dto)
    }

    override suspend fun cambiarEstado(id: Long, estado: EstadoGasto, comentario: String?, autor: String): Result<Gasto> =
        llamar {
            val dto = api.gastos().cambiarEstado(id, CambioEstadoDto(estado.name, comentario?.trim(), autor))
            guardar(dto, api.gastos().historial(id))
            Mapeos.gasto(dto)
        }

    override suspend fun eliminar(id: Long, autor: String): Result<Unit> = llamar {
        val r = api.gastos().eliminar(id, autor)
        if (!r.isSuccessful) throw retrofit2.HttpException(r)
        db.withTransaction {
            dao.borrarHistorial(id)
            dao.borrar(id)
        }
    }

    override suspend fun exportarCsv(): Result<String> = llamar { api.gastos().exportar().string() }

    // ------------------------------------------------------------------

    private suspend fun guardar(dto: GastoDto, historial: List<HistorialDto>) = db.withTransaction {
        dao.upsert(aEntidad(dto))
        dao.borrarHistorial(dto.id)
        dao.insertarHistorial(historial.map {
            HistorialEntity(gastoId = dto.id, estado = it.estado, usuarioEmail = it.usuarioEmail, comentario = it.comentario, fecha = it.fecha)
        })
    }

    /** Ejecuta una llamada a la API y convierte cualquier error en un mensaje entendible. */
    private suspend fun <T> llamar(bloque: suspend () -> T): Result<T> = try {
        Result.success(bloque())
    } catch (e: Exception) {
        if (e is kotlinx.coroutines.CancellationException) throw e
        Result.failure<T>(ApiErrores.traducir(e, api.servidor))
    }

    private fun aEntidad(d: GastoDto) = GastoEntity(
        id = d.id,
        categoria = d.categoria,
        medioPago = d.medioPago,
        monto = d.monto,
        fechaEpochDay = LocalDate.parse(d.fecha).toEpochDay(),
        proveedor = d.proveedor,
        numeroComprobante = d.numeroComprobante,
        fotoUri = d.fotoUri.orEmpty(),
        latitud = d.latitud,
        longitud = d.longitud,
        estado = d.estado,
        observacion = d.observacion,
        tecnicoEmail = d.tecnicoEmail,
        registradoEpochDay = (d.registradoEl?.let(LocalDate::parse) ?: LocalDate.now()).toEpochDay()
    )

    private fun aDominio(e: GastoEntity) = Gasto(
        id = e.id,
        categoria = Categoria.valueOf(e.categoria),
        medioPago = MedioPago.valueOf(e.medioPago),
        monto = e.monto,
        fecha = LocalDate.ofEpochDay(e.fechaEpochDay),
        proveedor = e.proveedor,
        numeroComprobante = e.numeroComprobante,
        fotoUri = e.fotoUri,
        latitud = e.latitud,
        longitud = e.longitud,
        estado = EstadoGasto.valueOf(e.estado),
        observacion = e.observacion,
        tecnicoEmail = e.tecnicoEmail,
        registradoEl = LocalDate.ofEpochDay(e.registradoEpochDay)
    )
}
