package cl.duoc.teqgastos.ui

import androidx.lifecycle.SavedStateHandle
import cl.duoc.teqgastos.data.remote.ApiException
import cl.duoc.teqgastos.domain.EstadoGasto
import cl.duoc.teqgastos.domain.Usuario
import cl.duoc.teqgastos.fakes.FINANZAS
import cl.duoc.teqgastos.fakes.FakeGastosRepository
import cl.duoc.teqgastos.fakes.FakeIndicadores
import cl.duoc.teqgastos.fakes.FakeSesion
import cl.duoc.teqgastos.fakes.JEFE
import cl.duoc.teqgastos.fakes.MainDispatcherRule
import cl.duoc.teqgastos.fakes.TECNICO
import cl.duoc.teqgastos.fakes.gasto
import cl.duoc.teqgastos.ui.screens.detail.DetalleViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetalleViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val repo = FakeGastosRepository(gasto(1, EstadoGasto.PENDIENTE))

    private fun TestScope.vm(usuario: Usuario, ind: FakeIndicadores = FakeIndicadores()): DetalleViewModel {
        val vm = DetalleViewModel(SavedStateHandle(mapOf("id" to 1L)), repo, FakeSesion(usuario), ind)
        backgroundScope.launch { vm.ui.collect() }
        return vm
    }

    @Test fun `jefatura tiene tres acciones y pide comentario`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(JEFE)
        assertEquals(3, vm.ui.value.acciones.size)
        assertTrue(vm.ui.value.pideComentario)
        assertFalse(vm.ui.value.puedeCorregir)
        assertFalse(vm.ui.value.puedeEliminar)
    }

    @Test fun `muestra la equivalencia en UF y dolares`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(JEFE)
        assertEquals("≈ 0,0800 UF · US$ 3,37", vm.ui.value.equivalencias)
    }

    @Test fun `aprobar pide confirmacion y luego queda registrado`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(JEFE)
        vm.solicitar(EstadoGasto.APROBADO)
        assertEquals(EstadoGasto.APROBADO, vm.ui.value.revision.confirmando)
        assertTrue(repo.cambios.isEmpty())
        vm.confirmar()
        assertNull(vm.ui.value.revision.confirmando)
        assertEquals(EstadoGasto.APROBADO, repo.cambios.single().second)
        assertEquals(EstadoGasto.APROBADO, vm.ui.value.revision.resultado)
        assertEquals(EstadoGasto.APROBADO, vm.ui.value.gasto!!.estado)
        assertEquals(1, vm.ui.value.historial.size)
    }

    @Test fun `observar sin motivo da error en el dialogo y sacude`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(JEFE)
        vm.solicitar(EstadoGasto.OBSERVADO)
        assertEquals(EstadoGasto.OBSERVADO, vm.ui.value.revision.confirmando)
        assertNull(vm.ui.value.revision.error)
        vm.confirmar()
        assertNotNull(vm.ui.value.revision.error)
        assertEquals(1, vm.ui.value.revision.intentosFallidos)
        assertEquals(EstadoGasto.OBSERVADO, vm.ui.value.revision.confirmando) // el diálogo sigue abierto
        assertTrue(repo.cambios.isEmpty())
        vm.onObservacion("Falta el RUT del proveedor")
        assertNull(vm.ui.value.revision.error)
        vm.confirmar()
        assertEquals("Falta el RUT del proveedor", repo.cambios.single().third)
    }

    @Test fun `rechazar pide confirmacion`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(JEFE)
        vm.onObservacion("Boleta ilegible, no corresponde")
        vm.solicitar(EstadoGasto.RECHAZADO)
        assertEquals(EstadoGasto.RECHAZADO, vm.ui.value.revision.confirmando)
        vm.cancelarConfirmacion()
        assertNull(vm.ui.value.revision.confirmando)
        assertTrue(repo.cambios.isEmpty())
        vm.solicitar(EstadoGasto.RECHAZADO)
        vm.confirmar()
        assertEquals(EstadoGasto.RECHAZADO, repo.cambios.single().second)
    }

    @Test fun `finanzas registra el pago de un aprobado`() = runTest(UnconfinedTestDispatcher()) {
        repo.gastos.value = listOf(gasto(1, EstadoGasto.APROBADO))
        val vm = vm(FINANZAS)
        assertEquals(listOf(EstadoGasto.PAGADO), vm.ui.value.acciones)
        assertFalse(vm.ui.value.pideComentario)
        vm.solicitar(EstadoGasto.PAGADO)
        vm.confirmar()
        assertEquals(EstadoGasto.PAGADO, vm.ui.value.gasto!!.estado)
    }

    @Test fun `error del servidor al decidir se muestra`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(JEFE)
        repo.errorServidor = ApiException(403, "No tienes permiso para esta acción")
        vm.solicitar(EstadoGasto.APROBADO)
        vm.confirmar()
        assertEquals("No tienes permiso para esta acción", vm.ui.value.revision.errorServidor)
        assertFalse(vm.ui.value.revision.enviando)
    }

    @Test fun `error al sincronizar el detalle se informa`() = runTest(UnconfinedTestDispatcher()) {
        repo.errorServidor = ApiException(0, "Sin conexión")
        val vm = vm(TECNICO)
        assertEquals("Sin conexión", vm.ui.value.revision.errorServidor)
    }

    @Test fun `el tecnico puede eliminar su gasto pendiente`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(TECNICO)
        assertTrue(vm.ui.value.puedeEliminar)
        assertTrue(vm.ui.value.acciones.isEmpty())
        vm.pedirEliminar()
        assertTrue(vm.ui.value.revision.confirmandoEliminar)
        vm.cancelarEliminar()
        assertFalse(vm.ui.value.revision.confirmandoEliminar)
        vm.pedirEliminar()
        vm.eliminar()
        assertTrue(vm.ui.value.revision.eliminado)
        assertEquals(listOf(1L), repo.eliminados)
    }

    @Test fun `eliminar con error del servidor muestra el mensaje`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(TECNICO)
        repo.errorServidor = ApiException(400, "No se puede eliminar un gasto APROBADO")
        vm.eliminar()
        assertFalse(vm.ui.value.revision.eliminado)
        assertEquals("No se puede eliminar un gasto APROBADO", vm.ui.value.revision.errorServidor)
    }

    @Test fun `tecnico con gasto observado puede corregir`() = runTest(UnconfinedTestDispatcher()) {
        repo.gastos.value = listOf(gasto(1, EstadoGasto.OBSERVADO))
        val vm = vm(TECNICO)
        assertTrue(vm.ui.value.puedeCorregir)
    }

    @Test fun `cancelar el dialogo limpia el error y no envia nada`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(JEFE)
        vm.solicitar(EstadoGasto.RECHAZADO)
        vm.confirmar()
        assertNotNull(vm.ui.value.revision.error)
        vm.cancelarConfirmacion()
        assertNull(vm.ui.value.revision.confirmando)
        assertNull(vm.ui.value.revision.error)
        assertTrue(repo.cambios.isEmpty())
    }

    @Test fun `una accion que el rol no tiene no abre confirmacion`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(TECNICO)
        vm.solicitar(EstadoGasto.APROBADO)
        assertNull(vm.ui.value.revision.confirmando)
        vm.confirmar()
        assertTrue(repo.cambios.isEmpty())
    }
}
