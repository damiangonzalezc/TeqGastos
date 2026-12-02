package cl.duoc.teqgastos.data.remote

/*
 * Objetos tal como viajan en JSON. Los enums y fechas van como texto
 * y se convierten al modelo de dominio en Mapeos.kt.
 */

data class LoginRequestDto(val email: String, val password: String, val rol: String)

data class UsuarioDto(val id: Long, val email: String, val nombre: String, val rol: String, val activo: Boolean)

data class GastoRequestDto(
    val categoria: String,
    val medioPago: String,
    val monto: Int,
    val fecha: String,              // yyyy-MM-dd
    val proveedor: String,
    val numeroComprobante: String,
    val fotoUri: String,
    val latitud: Double?,
    val longitud: Double?,
    val tecnicoEmail: String
)

data class GastoDto(
    val id: Long,
    val categoria: String,
    val medioPago: String,
    val monto: Int,
    val fecha: String,
    val proveedor: String,
    val numeroComprobante: String,
    val fotoUri: String?,
    val latitud: Double?,
    val longitud: Double?,
    val estado: String,
    val observacion: String?,
    val tecnicoEmail: String,
    val registradoEl: String?
)

data class CambioEstadoDto(val estado: String, val comentario: String?, val autorEmail: String)

data class HistorialDto(val estado: String, val usuarioEmail: String, val comentario: String?, val fecha: String)

data class ErrorDto(val status: Int, val mensaje: String?)

// ---------- mindicador.cl ----------
data class IndicadorDto(val codigo: String?, val fecha: String?, val valor: Double?)

data class IndicadoresDto(val fecha: String?, val uf: IndicadorDto?, val dolar: IndicadorDto?)
