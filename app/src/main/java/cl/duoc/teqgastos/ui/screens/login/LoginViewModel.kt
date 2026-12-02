package cl.duoc.teqgastos.ui.screens.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.teqgastos.domain.AuthRepository
import cl.duoc.teqgastos.domain.LoginErrores
import cl.duoc.teqgastos.domain.LoginValidator
import cl.duoc.teqgastos.domain.Rol
import cl.duoc.teqgastos.domain.ServidorConfig
import cl.duoc.teqgastos.domain.ServidorValidator
import cl.duoc.teqgastos.domain.Sesion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val rol: Rol = Rol.TECNICO,
    val errores: LoginErrores = LoginErrores(),
    val intentado: Boolean = false,
    val intentosFallidos: Int = 0,
    val cargando: Boolean = false,
    val errorServidor: String? = null,
    val servidor: String = "",
    val editandoServidor: Boolean = false,
    val servidorBorrador: String = "",
    val errorServidorCampo: String? = null,
    val ingresado: Boolean = false
)

class LoginViewModel(
    private val auth: AuthRepository,
    private val sesion: Sesion,
    private val config: ServidorConfig
) : ViewModel() {

    private val _ui = MutableStateFlow(LoginUiState(servidor = config.servidor.value))
    val ui: StateFlow<LoginUiState> = _ui.asStateFlow()

    fun onEmail(valor: String) = actualizar { it.copy(email = valor) }
    fun onPassword(valor: String) = actualizar { it.copy(password = valor) }
    fun onRol(rol: Rol) = _ui.update { it.copy(rol = rol, errorServidor = null) }

    fun ingresar() {
        val s = _ui.value
        if (s.cargando) return
        val errores = LoginValidator.validar(s.email, s.password)
        if (errores.hayErrores) {
            _ui.update { it.copy(errores = errores, intentado = true, intentosFallidos = it.intentosFallidos + 1) }
            return
        }
        _ui.update { it.copy(errores = errores, cargando = true, errorServidor = null) }
        viewModelScope.launch {
            auth.login(s.email.trim().lowercase(), s.password, s.rol)
                .onSuccess { usuario ->
                    sesion.iniciar(usuario)
                    _ui.update { it.copy(cargando = false, ingresado = true) }
                }
                .onFailure { e ->
                    _ui.update {
                        it.copy(cargando = false, errorServidor = e.message, intentosFallidos = it.intentosFallidos + 1)
                    }
                }
        }
    }

    // ---------- configuración de la IP del servidor ----------
    fun abrirServidor() = _ui.update {
        it.copy(editandoServidor = true, servidorBorrador = it.servidor, errorServidorCampo = null)
    }

    fun onServidorBorrador(valor: String) = _ui.update { it.copy(servidorBorrador = valor, errorServidorCampo = null) }

    fun cerrarServidor() = _ui.update { it.copy(editandoServidor = false) }

    fun guardarServidor() {
        val host = _ui.value.servidorBorrador
        val error = ServidorValidator.validar(host)
        if (error != null) {
            _ui.update { it.copy(errorServidorCampo = error) }
            return
        }
        config.cambiarServidor(host)
        _ui.update { it.copy(servidor = host.trim(), editandoServidor = false, errorServidor = null) }
    }

    /** Tras el primer intento, se revalida en cada tecla para que el error desaparezca al corregir. */
    private fun actualizar(cambio: (LoginUiState) -> LoginUiState) = _ui.update { actual ->
        val nuevo = cambio(actual).copy(errorServidor = null)
        if (nuevo.intentado) nuevo.copy(errores = LoginValidator.validar(nuevo.email, nuevo.password)) else nuevo
    }
}
