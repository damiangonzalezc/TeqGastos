package cl.duoc.teqgastos.data.settings

import android.content.Context
import androidx.core.content.edit
import cl.duoc.teqgastos.domain.ServidorConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ModoTema(val etiqueta: String) {
    SISTEMA("Sistema"),
    CLARO("Claro"),
    OSCURO("Oscuro")
}

/** Lo que necesita la pantalla de Ajustes (permite usar una versión falsa en los tests). */
interface AjustesStore : ServidorConfig {
    val modoTema: StateFlow<ModoTema>
    fun cambiarModoTema(modo: ModoTema)
}

/** Preferencias de la app (tema e IP de los microservicios), persistidas en SharedPreferences. */
class SettingsRepository(context: Context) : AjustesStore {

    private val prefs = context.getSharedPreferences("ajustes", Context.MODE_PRIVATE)
    private val _modoTema = MutableStateFlow(leerModo())
    override val modoTema: StateFlow<ModoTema> = _modoTema.asStateFlow()

    override fun cambiarModoTema(modo: ModoTema) {
        prefs.edit { putString(KEY_TEMA, modo.name) }
        _modoTema.value = modo
    }

    private val _servidor = MutableStateFlow(prefs.getString(KEY_SERVIDOR, null) ?: SERVIDOR_POR_DEFECTO)
    override val servidor: StateFlow<String> = _servidor.asStateFlow()

    override fun cambiarServidor(host: String) {
        val limpio = host.trim()
        prefs.edit { putString(KEY_SERVIDOR, limpio) }
        _servidor.value = limpio
    }

    private fun leerModo(): ModoTema =
        prefs.getString(KEY_TEMA, null)
            ?.let { runCatching { ModoTema.valueOf(it) }.getOrNull() }
            ?: ModoTema.SISTEMA

    private companion object {
        const val KEY_TEMA = "modo_tema"
        const val KEY_SERVIDOR = "servidor"
        /** 10.0.2.2 es el computador visto desde el emulador; en un teléfono real se usa la IP del PC. */
        const val SERVIDOR_POR_DEFECTO = "10.0.2.2"
    }
}
