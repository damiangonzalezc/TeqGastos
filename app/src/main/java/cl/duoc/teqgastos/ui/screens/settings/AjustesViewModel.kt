package cl.duoc.teqgastos.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.duoc.teqgastos.data.settings.ModoTema
import cl.duoc.teqgastos.data.settings.AjustesStore
import cl.duoc.teqgastos.domain.ServidorValidator
import cl.duoc.teqgastos.domain.Sesion
import cl.duoc.teqgastos.domain.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class ServidorForm(val texto: String = "", val error: String? = null, val guardado: Boolean = false)

data class AjustesUiState(
    val usuario: Usuario? = null,
    val modoTema: ModoTema = ModoTema.SISTEMA,
    val servidor: String = "",
    val form: ServidorForm = ServidorForm()
)

class AjustesViewModel(
    private val session: Sesion,
    private val settings: AjustesStore
) : ViewModel() {

    private val form = MutableStateFlow(ServidorForm(texto = settings.servidor.value))

    val ui: StateFlow<AjustesUiState> = combine(session.usuario, settings.modoTema, settings.servidor, form) { u, m, s, f ->
        AjustesUiState(u, m, s, f)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AjustesUiState(session.usuario.value, settings.modoTema.value, settings.servidor.value, form.value)
    )

    fun onModoTema(modo: ModoTema) = settings.cambiarModoTema(modo)

    fun onServidor(texto: String) = form.update { it.copy(texto = texto, error = null, guardado = false) }

    fun guardarServidor() {
        val error = ServidorValidator.validar(form.value.texto)
        if (error != null) {
            form.update { it.copy(error = error) }
            return
        }
        settings.cambiarServidor(form.value.texto)
        form.update { it.copy(texto = it.texto.trim(), guardado = true) }
    }

    fun cerrarSesion() = session.cerrar()
}
