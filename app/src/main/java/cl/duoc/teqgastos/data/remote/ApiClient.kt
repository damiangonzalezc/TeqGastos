package cl.duoc.teqgastos.data.remote

import cl.duoc.teqgastos.domain.ServidorConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea los clientes Retrofit. La IP de los microservicios se puede cambiar en la app,
 * así que los clientes se regeneran cuando cambia el servidor configurado.
 */
class ApiClient(private val config: ServidorConfig) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    private var hostActual: String? = null
    private var usuariosApi: UsuariosApi? = null
    private var gastosApi: GastosApi? = null

    val servidor: String get() = config.servidor.value

    @Synchronized
    private fun asegurar() {
        val host = config.servidor.value.trim()
        if (host != hostActual) {
            usuariosApi = retrofit("http://$host:$PUERTO_USUARIOS/").create(UsuariosApi::class.java)
            gastosApi = retrofit("http://$host:$PUERTO_GASTOS/").create(GastosApi::class.java)
            hostActual = host
        }
    }

    fun usuarios(): UsuariosApi { asegurar(); return usuariosApi!! }
    fun gastos(): GastosApi { asegurar(); return gastosApi!! }

    val indicadores: IndicadoresApi by lazy {
        retrofit("https://mindicador.cl/").create(IndicadoresApi::class.java)
    }

    private fun retrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    companion object {
        const val PUERTO_USUARIOS = 8081
        const val PUERTO_GASTOS = 8082
    }
}
