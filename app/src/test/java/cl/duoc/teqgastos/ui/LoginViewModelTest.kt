package cl.duoc.teqgastos.ui

import cl.duoc.teqgastos.data.remote.ApiException
import cl.duoc.teqgastos.domain.Rol
import cl.duoc.teqgastos.fakes.FakeAuth
import cl.duoc.teqgastos.fakes.FakeServidor
import cl.duoc.teqgastos.fakes.FakeSesion
import cl.duoc.teqgastos.fakes.MainDispatcherRule
import cl.duoc.teqgastos.ui.screens.login.LoginViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LoginViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val sesion = FakeSesion()
    private val servidor = FakeServidor()
    private val auth = FakeAuth()
    private val vm = LoginViewModel(auth, sesion, servidor)

    @Test fun `campos vacios muestran errores y no llaman al servidor`() {
        vm.ingresar()
        val ui = vm.ui.value
        assertNotNull(ui.errores.email)
        assertNotNull(ui.errores.password)
        assertEquals(1, ui.intentosFallidos)
        assertEquals(0, auth.llamadas)
    }

    @Test fun `tras el primer intento revalida al escribir`() {
        vm.ingresar()
        vm.onEmail("jefe@teqmed.cl")
        assertNull(vm.ui.value.errores.email)
        assertNotNull(vm.ui.value.errores.password)
    }

    @Test fun `login correcto inicia sesion con el rol elegido`() {
        vm.onEmail("Jefe@teqmed.cl")
        vm.onPassword("clave123")
        vm.onRol(Rol.JEFATURA)
        vm.ingresar()
        assertTrue(vm.ui.value.ingresado)
        assertFalse(vm.ui.value.cargando)
        assertEquals(Rol.JEFATURA, sesion.usuario.value?.rol)
    }

    @Test fun `login rechazado muestra el mensaje del servidor`() {
        auth.resultado = Result.failure(ApiException(401, "Correo o contraseña incorrectos"))
        vm.onEmail("tecnico@teqmed.cl")
        vm.onPassword("clave999")
        vm.ingresar()
        assertEquals("Correo o contraseña incorrectos", vm.ui.value.errorServidor)
        assertFalse(vm.ui.value.ingresado)
        assertNull(sesion.usuario.value)
        // al volver a escribir, el mensaje se limpia
        vm.onPassword("clave123")
        assertNull(vm.ui.value.errorServidor)
    }

    @Test fun `configurar servidor valida y guarda la IP`() {
        assertEquals("10.0.2.2", vm.ui.value.servidor)
        vm.abrirServidor()
        assertTrue(vm.ui.value.editandoServidor)
        vm.onServidorBorrador("http://192.168.1.20")
        vm.guardarServidor()
        assertNotNull(vm.ui.value.errorServidorCampo)
        vm.onServidorBorrador(" 192.168.1.20 ")
        vm.guardarServidor()
        assertFalse(vm.ui.value.editandoServidor)
        assertEquals("192.168.1.20", servidor.servidor.value)
        assertEquals("192.168.1.20", vm.ui.value.servidor)
    }

    @Test fun `cancelar la edicion del servidor no cambia nada`() {
        vm.abrirServidor()
        vm.onServidorBorrador("10.0.0.9")
        vm.cerrarServidor()
        assertFalse(vm.ui.value.editandoServidor)
        assertEquals("10.0.2.2", servidor.servidor.value)
    }
}
