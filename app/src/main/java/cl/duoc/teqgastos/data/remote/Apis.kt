package cl.duoc.teqgastos.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** ms-usuarios (puerto 8081). */
interface UsuariosApi {
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequestDto): UsuarioDto
}

/** ms-gastos (puerto 8082): CRUD completo + cambios de estado + exportación. */
interface GastosApi {
    @GET("api/gastos")
    suspend fun listar(
        @Query("tecnico") tecnico: String? = null,
        @Query("estado") estados: List<String>? = null
    ): List<GastoDto>

    @GET("api/gastos/{id}")
    suspend fun obtener(@Path("id") id: Long): GastoDto

    @GET("api/gastos/{id}/historial")
    suspend fun historial(@Path("id") id: Long): List<HistorialDto>

    @POST("api/gastos")
    suspend fun crear(@Body body: GastoRequestDto): GastoDto

    @PUT("api/gastos/{id}")
    suspend fun corregir(@Path("id") id: Long, @Query("autor") autor: String, @Body body: GastoRequestDto): GastoDto

    @PATCH("api/gastos/{id}/estado")
    suspend fun cambiarEstado(@Path("id") id: Long, @Body body: CambioEstadoDto): GastoDto

    @DELETE("api/gastos/{id}")
    suspend fun eliminar(@Path("id") id: Long, @Query("autor") autor: String): Response<Unit>

    @GET("api/gastos/exportar")
    suspend fun exportar(): ResponseBody
}

/** API externa pública de indicadores económicos de Chile: https://mindicador.cl */
interface IndicadoresApi {
    @GET("api")
    suspend fun indicadores(): IndicadoresDto
}
