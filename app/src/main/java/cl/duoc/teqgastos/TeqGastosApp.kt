package cl.duoc.teqgastos

import android.app.Application
import android.content.Context
import cl.duoc.teqgastos.data.local.AppDatabase
import cl.duoc.teqgastos.data.remote.ApiClient
import cl.duoc.teqgastos.data.repository.AuthRepositoryImpl
import cl.duoc.teqgastos.data.repository.GastosRepositoryImpl
import cl.duoc.teqgastos.data.repository.IndicadoresRepositoryImpl
import cl.duoc.teqgastos.data.session.SessionManager
import cl.duoc.teqgastos.data.settings.SettingsRepository
import cl.duoc.teqgastos.domain.AuthRepository
import cl.duoc.teqgastos.domain.GastosRepository
import cl.duoc.teqgastos.domain.IndicadoresRepository

/** Contenedor simple de dependencias (inyección manual). */
class AppContainer(context: Context) {
    val settingsRepository = SettingsRepository(context)
    val sessionManager = SessionManager(context)
    private val apiClient = ApiClient(settingsRepository)

    val authRepository: AuthRepository = AuthRepositoryImpl(apiClient)
    val gastosRepository: GastosRepository = GastosRepositoryImpl(AppDatabase.obtener(context), apiClient)
    val indicadoresRepository: IndicadoresRepository = IndicadoresRepositoryImpl(apiClient)
}

class TeqGastosApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
