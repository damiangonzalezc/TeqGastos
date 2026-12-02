package cl.duoc.teqgastos.data.remote

import cl.duoc.teqgastos.domain.Categoria
import cl.duoc.teqgastos.domain.EstadoGasto
import cl.duoc.teqgastos.domain.EventoHistorial
import cl.duoc.teqgastos.domain.Gasto
import cl.duoc.teqgastos.domain.Indicadores
import cl.duoc.teqgastos.domain.MedioPago
import cl.duoc.teqgastos.domain.Rol
import cl.duoc.teqgastos.domain.Usuario
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime

/** Conversión entre los JSON de la API y el modelo de dominio de la app. */
object Mapeos {

    fun usuario(dto: UsuarioDto): Usuario = Usuario(dto.email.lowercase(), Rol.valueOf(dto.rol))

    fun gasto(dto: GastoDto): Gasto = Gasto(
        id = dto.id,
        categoria = Categoria.valueOf(dto.categoria),
        medioPago = MedioPago.valueOf(dto.medioPago),
        monto = dto.monto,
        fecha = LocalDate.parse(dto.fecha),
        proveedor = dto.proveedor,
        numeroComprobante = dto.numeroComprobante,
        fotoUri = dto.fotoUri.orEmpty(),
        latitud = dto.latitud,
        longitud = dto.longitud,
        estado = EstadoGasto.valueOf(dto.estado),
        observacion = dto.observacion,
        tecnicoEmail = dto.tecnicoEmail,
        registradoEl = dto.registradoEl?.let(LocalDate::parse) ?: LocalDate.now()
    )

    fun request(g: Gasto): GastoRequestDto = GastoRequestDto(
        categoria = g.categoria.name,
        medioPago = g.medioPago.name,
        monto = g.monto,
        fecha = g.fecha.toString(),
        proveedor = g.proveedor.trim(),
        numeroComprobante = g.numeroComprobante.trim(),
        fotoUri = g.fotoUri,
        latitud = g.latitud,
        longitud = g.longitud,
        tecnicoEmail = g.tecnicoEmail
    )

    fun evento(dto: HistorialDto): EventoHistorial = EventoHistorial(
        estado = EstadoGasto.valueOf(dto.estado),
        usuarioEmail = dto.usuarioEmail,
        comentario = dto.comentario,
        fecha = LocalDateTime.parse(dto.fecha)
    )

    /** mindicador entrega fechas como "2026-11-17T03:00:00.000Z". */
    fun indicadores(dto: IndicadoresDto): Indicadores {
        val uf = dto.uf?.valor ?: error("La respuesta no trae el valor de la UF")
        val dolar = dto.dolar?.valor ?: error("La respuesta no trae el valor del dólar")
        val fecha = (dto.uf?.fecha ?: dto.fecha)?.let { runCatching { OffsetDateTime.parse(it).toLocalDate() }.getOrNull() }
        return Indicadores(uf = uf, dolar = dolar, fecha = fecha ?: LocalDate.now())
    }
}
