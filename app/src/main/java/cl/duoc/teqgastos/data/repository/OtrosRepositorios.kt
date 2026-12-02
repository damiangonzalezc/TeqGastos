package cl.duoc.teqgastos.data.repository

import cl.duoc.teqgastos.data.remote.ApiClient
import cl.duoc.teqgastos.data.remote.ApiErrores
import cl.duoc.teqgastos.data.remote.LoginRequestDto
import cl.duoc.teqgastos.data.remote.Mapeos
import cl.duoc.teqgastos.domain.AuthRepository
import cl.duoc.teqgastos.domain.Indicadores
import cl.duoc.teqgastos.domain.IndicadoresRepository
import cl.duoc.teqgastos.domain.Rol
import cl.duoc.teqgastos.domain.Usuario
import kotlinx.coroutines.CancellationException

/** Login contra ms-usuarios. */
class AuthRepositoryImpl(private val api: ApiClient) : AuthRepository {
    override suspend fun login(email: String, password: String, rol: Rol): Result<Usuario> = try {
        Result.success(Mapeos.usuario(api.usuarios().login(LoginRequestDto(email.trim(), password, rol.name))))
    } catch (e: Exception) {
        if (e is CancellationException) throw e
        Result.failure(ApiErrores.traducir(e, api.servidor))
    }
}

/** Valores del día desde mindicador.cl. Se guardan en memoria para no llamar en cada pantalla. */
class IndicadoresRepositoryImpl(private val api: ApiClient) : IndicadoresRepository {

    @Volatile private var cache: Indicadores? = null

    override suspend fun obtener(): Result<Indicadores> {
        cache?.let { return Result.success(it) }
        return try {
            val ind = Mapeos.indicadores(api.indicadores.indicadores())
            cache = ind
            Result.success(ind)
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Result.failure(ApiErrores.traducir(e, "mindicador.cl"))
        }
    }
}
