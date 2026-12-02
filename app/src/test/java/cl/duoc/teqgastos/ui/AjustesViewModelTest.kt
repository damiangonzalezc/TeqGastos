package cl.duoc.teqgastos.ui

import cl.duoc.teqgastos.data.settings.AjustesStore
import cl.duoc.teqgastos.data.settings.ModoTema
import cl.duoc.teqgastos.fakes.FakeSesion
import cl.duoc.teqgastos.fakes.MainDispatcherRule
import cl.duoc.teqgastos.fakes.TECNICO
import cl.duoc.teqgastos.ui.screens.settings.AjustesViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private class FakeAjustes : AjustesStore {
    private val _modo = MutableStateFlow(ModoTema.SISTEMA)
    private val _servidor = MutableStateFlow("10.0.2.2")
    override val modoTema: StateFlow<ModoTema> = _modo
    override val servidor: StateFlow<String> = _servidor
    override fun cambiarModoTema(modo: ModoTema) { _modo.value = modo }
    override fun cambiarServidor(host: String) { _servidor.value = host.trim() }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AjustesViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    @Test fun `cambia el tema, guarda el servidor y cierra sesion`() = runTest(UnconfinedTestDispatcher()) {
        val sesion = FakeSesion(TECNICO)
        val ajustes = FakeAjustes()
        val vm = AjustesViewModel(sesion, ajustes)
        backgroundScope.launch { vm.ui.collect() }

        assertEquals(TECNICO, vm.ui.value.usuario)
        vm.onModoTema(ModoTema.OSCURO)
        assertEquals(ModoTema.OSCURO, vm.ui.value.modoTema)

        vm.onServidor("")
        vm.guardarServidor()
        assertNotNull(vm.ui.value.form.error)
        assertFalse(vm.ui.value.form.guardado)

        vm.onServidor("192.168.1.20 ")
        assertNull(vm.ui.value.form.error)
        vm.guardarServidor()
        assertTrue(vm.ui.value.form.guardado)
        assertEquals("192.168.1.20", vm.ui.value.servidor)

        vm.cerrarSesion()
        assertNull(vm.ui.value.usuario)
    }
}
