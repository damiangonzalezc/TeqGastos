package cl.duoc.teqgastos.ui

import cl.duoc.teqgastos.data.remote.ApiException
import cl.duoc.teqgastos.domain.EstadoGasto
import cl.duoc.teqgastos.domain.Rol
import cl.duoc.teqgastos.fakes.FINANZAS
import cl.duoc.teqgastos.fakes.FakeGastosRepository
import cl.duoc.teqgastos.fakes.FakeIndicadores
import cl.duoc.teqgastos.fakes.FakeSesion
import cl.duoc.teqgastos.fakes.JEFE
import cl.duoc.teqgastos.fakes.MainDispatcherRule
import cl.duoc.teqgastos.fakes.TECNICO
import cl.duoc.teqgastos.fakes.gasto
import cl.duoc.teqgastos.ui.screens.home.HomeViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val repo = FakeGastosRepository(
        gasto(1, EstadoGasto.PENDIENTE, 3_200),
        gasto(2, EstadoGasto.OBSERVADO, 9_000),
        gasto(3, EstadoGasto.APROBADO, 5_000, tecnico = "ana@teqmed.cl"),
        gasto(4, EstadoGasto.PAGADO, 41_500)
    )

    private fun vm(usuario: cl.duoc.teqgastos.domain.Usuario, ind: FakeIndicadores = FakeIndicadores()) =
        HomeViewModel(repo, FakeSesion(usuario), ind)

    @Test fun `el tecnico ve solo sus gastos y su resumen`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(TECNICO)
        backgroundScope.launch { vm.ui.collect() }
        val ui = vm.ui.value
        assertEquals(3, ui.gastos.size)
        assertEquals("Mis rendiciones", ui.titulo)
        assertTrue(ui.puedeRegistrar)
        assertFalse(ui.puedeExportar)
        assertEquals(1, ui.observadosPropios)
        assertEquals(3_200, ui.total(EstadoGasto.PENDIENTE))
        assertEquals(EstadoGasto.entries, ui.estadosFiltrables)
    }

    @Test fun `jefatura ve todo el equipo`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(JEFE)
        backgroundScope.launch { vm.ui.collect() }
        assertEquals(4, vm.ui.value.gastos.size)
        assertEquals("Rendiciones del equipo", vm.ui.value.titulo)
        assertEquals(0, vm.ui.value.observadosPropios)
    }

    @Test fun `finanzas ve aprobados y pagados`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(FINANZAS)
        backgroundScope.launch { vm.ui.collect() }
        val ui = vm.ui.value
        assertEquals(2, ui.gastos.size)
        assertTrue(ui.puedeExportar)
        assertEquals("Pagos y exportación", ui.titulo)
        assertEquals(listOf(EstadoGasto.APROBADO, EstadoGasto.PAGADO), ui.estadosFiltrables)
        assertEquals(Rol.FINANZAS, ui.rol)
    }

    @Test fun `filtro se activa y se quita al tocarlo de nuevo`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(JEFE)
        backgroundScope.launch { vm.ui.collect() }
        vm.onFiltro(EstadoGasto.PAGADO)
        assertEquals(1, vm.ui.value.gastosFiltrados.size)
        assertEquals(1, vm.ui.value.cantidad(EstadoGasto.PAGADO))
        vm.onFiltro(EstadoGasto.PAGADO)
        assertNull(vm.ui.value.filtro)
        assertEquals(4, vm.ui.value.gastosFiltrados.size)
    }

    @Test fun `refrescar sincroniza y trae indicadores`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(TECNICO)
        backgroundScope.launch { vm.ui.collect() }
        vm.refrescar()
        assertEquals(1, repo.sincronizaciones)
        assertFalse(vm.ui.value.red.sincronizando)
        assertNull(vm.ui.value.red.error)
        assertEquals(40_000.0, vm.ui.value.red.indicadores!!.uf, 0.0)
    }

    @Test fun `sin conexion muestra el error y marca los indicadores`() = runTest(UnconfinedTestDispatcher()) {
        repo.errorServidor = ApiException(0, "No se pudo conectar")
        val vm = vm(TECNICO, FakeIndicadores(Result.failure(ApiException(0, "sin red"))))
        backgroundScope.launch { vm.ui.collect() }
        vm.refrescar()
        assertEquals("No se pudo conectar", vm.ui.value.red.error)
        assertTrue(vm.ui.value.red.errorIndicadores)
        // los datos guardados se siguen mostrando
        assertEquals(3, vm.ui.value.gastos.size)
    }

    @Test fun `exportar entrega el CSV del servidor`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(FINANZAS)
        backgroundScope.launch { vm.ui.collect() }
        vm.exportar()
        assertEquals(repo.csv, vm.ui.value.red.csvParaCompartir)
        vm.csvCompartido()
        assertNull(vm.ui.value.red.csvParaCompartir)
    }

    @Test fun `exportar sin servidor usa los datos locales`() = runTest(UnconfinedTestDispatcher()) {
        repo.errorExportar = ApiException(0, "sin red")
        val vm = vm(FINANZAS)
        backgroundScope.launch { vm.ui.collect() }
        vm.exportar()
        assertTrue(vm.ui.value.red.csvParaCompartir!!.startsWith("id;fecha;tecnico"))
        assertNotNull(vm.ui.value.red.mensaje)
        vm.mensajeMostrado()
        assertNull(vm.ui.value.red.mensaje)
    }

    @Test fun `exportar sin servidor ni datos avisa`() = runTest(UnconfinedTestDispatcher()) {
        repo.errorExportar = ApiException(0, "sin red")
        repo.gastos.value = listOf(gasto(1, EstadoGasto.PENDIENTE))
        val vm = vm(FINANZAS)
        backgroundScope.launch { vm.ui.collect() }
        vm.exportar()
        assertNull(vm.ui.value.red.csvParaCompartir)
        assertEquals("No hay gastos aprobados o pagados para exportar", vm.ui.value.red.mensaje)
    }

    @Test fun `sin sesion no hay gastos ni sincronizacion`() = runTest(UnconfinedTestDispatcher()) {
        val vm = HomeViewModel(repo, FakeSesion(null), FakeIndicadores())
        backgroundScope.launch { vm.ui.collect() }
        vm.refrescar()
        assertTrue(vm.ui.value.gastos.isEmpty())
        assertEquals(0, repo.sincronizaciones)
    }

    @Test fun `el tecnico elimina un gasto pendiente desde la lista`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(TECNICO)
        backgroundScope.launch { vm.ui.collect() }
        val pendiente = vm.ui.value.gastos.first { it.id == 1L }
        assertTrue(vm.ui.value.hayEliminables)
        vm.pedirEliminar(pendiente)
        assertEquals(pendiente, vm.ui.value.red.porEliminar)
        vm.cancelarEliminar()
        assertNull(vm.ui.value.red.porEliminar)
        assertTrue(repo.eliminados.isEmpty())
        vm.pedirEliminar(pendiente)
        vm.confirmarEliminar()
        assertEquals(listOf(1L), repo.eliminados)
        assertFalse(vm.ui.value.red.eliminando)
        assertTrue(vm.ui.value.red.mensaje!!.contains("eliminado"))
        assertEquals(2, vm.ui.value.gastos.size)
    }

    @Test fun `no se puede eliminar un gasto pagado ni siendo jefatura`() = runTest(UnconfinedTestDispatcher()) {
        val tecnico = vm(TECNICO)
        backgroundScope.launch { tecnico.ui.collect() }
        val pagado = tecnico.ui.value.gastos.first { it.estado == EstadoGasto.PAGADO }
        tecnico.pedirEliminar(pagado)
        assertNull(tecnico.ui.value.red.porEliminar)
        tecnico.confirmarEliminar()
        assertTrue(repo.eliminados.isEmpty())

        val jefe = vm(JEFE)
        backgroundScope.launch { jefe.ui.collect() }
        assertFalse(jefe.ui.value.hayEliminables)
        jefe.pedirEliminar(jefe.ui.value.gastos.first())
        assertNull(jefe.ui.value.red.porEliminar)
    }

    @Test fun `error del servidor al eliminar se informa`() = runTest(UnconfinedTestDispatcher()) {
        val vm = vm(TECNICO)
        backgroundScope.launch { vm.ui.collect() }
        vm.pedirEliminar(vm.ui.value.gastos.first { it.id == 1L })
        repo.errorServidor = ApiException(400, "No se puede eliminar un gasto APROBADO")
        vm.confirmarEliminar()
        assertEquals("No se puede eliminar un gasto APROBADO", vm.ui.value.red.mensaje)
        assertTrue(repo.eliminados.isEmpty())
        assertFalse(vm.ui.value.red.eliminando)
    }
}
