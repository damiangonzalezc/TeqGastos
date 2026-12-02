package cl.duoc.teqgastos.data.remote

import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

/** Error de la API ya traducido a un mensaje que se puede mostrar al usuario. */
class ApiException(val codigo: Int, mensaje: String) : Exception(mensaje) {
    val esDuplicado: Boolean get() = codigo == 409
    val sinConexion: Boolean get() = codigo == 0
}

object ApiErrores {

    private val gson = Gson()

    fun traducir(e: Throwable, servidor: String): ApiException = when (e) {
        is ApiException -> e
        is HttpException -> {
            val cuerpo = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
            val mensaje = cuerpo?.let { runCatching { gson.fromJson(it, ErrorDto::class.java)?.mensaje }.getOrNull() }
            ApiException(e.code(), mensaje ?: mensajePorCodigo(e.code()))
        }
        is IOException -> ApiException(0, "No se pudo conectar con el servidor ($servidor). Revisa la IP y que los microservicios estén encendidos.")
        else -> ApiException(-1, e.message ?: "Error inesperado")
    }

    fun mensajePorCodigo(codigo: Int): String = when (codigo) {
        400 -> "Datos inválidos"
        401 -> "Correo o contraseña incorrectos"
        403 -> "No tienes permiso para esta acción"
        404 -> "No encontrado"
        409 -> "Este comprobante ya fue rendido"
        503 -> "Un servicio no está disponible, intenta más tarde"
        else -> "Error del servidor ($codigo)"
    }
}
