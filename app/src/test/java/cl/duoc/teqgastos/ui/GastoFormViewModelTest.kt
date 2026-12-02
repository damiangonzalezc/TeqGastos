package cl.duoc.teqgastos.ui

import androidx.lifecycle.SavedStateHandle
import cl.duoc.teqgastos.data.remote.ApiException
import cl.duoc.teqgastos.domain.Categoria
import cl.duoc.teqgastos.domain.EstadoGasto
import cl.duoc.teqgastos.domain.GastoInput
import cl.duoc.teqgastos.domain.MedioPago
import cl.duoc.teqgastos.fakes.FakeGastosRepository
import cl.duoc.teqgastos.fakes.FakeSesion
import cl.duoc.teqgastos.fakes.MainDispatcherRule
import cl.duoc.teqgastos.fakes.TECNICO
import cl.duoc.teqgastos.fakes.gasto
import cl.duoc.teqgastos.ui.screens.form.GastoFormViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class GastoFormViewModelTest {

    @get:Rule val main = MainDispatcherRule()

    private val repo = FakeGastosRepository()
    private fun nuevo(id: Long? = null) =
        GastoFormViewModel(SavedStateHandle(if (id != null) mapOf("id" to id) else emptyMap()), repo, FakeSesion(TECNICO))

    private fun GastoFormViewModel.completar(numero: String = "48213") {
        onCategoria(Categoria.PEAJE)
        onMedioPago(MedioPago.DINERO_PROPIO)
        onMonto("3.200")          // los puntos se filtran
        onFechaSeleccionada(LocalDate.now())
        onProveedor("Autopista del Itata")
        onNumero(numero)
        onFotoTomada("content://foto")
    }

    @Test fun `guardar vacio marca todos los errores`() {
        val vm = nuevo()
        vm.guardar()
        val ui = vm.ui.value
        assertTrue(ui.errores.hayErrores)
        assertEquals(6, ui.errores.cantidad)   // la fecha de hoy ya viene puesta
        assertEquals(1, ui.intentosFallidos)
        assertTrue(repo.registrados.isEmpty())
    }

    @Test fun `progreso cuenta los campos completos`() {
        val vm = nuevo()
        assertEquals(1f / GastoInput.TOTAL_CAMPOS, vm.ui.value.progreso, 0.001f)
        vm.completar()
        assertEquals(1f, vm.ui.value.progreso, 0.001f)
        assertEquals("3200", vm.ui.value.monto)
    }

    @Test fun `gasto valido se registra en el servidor`() {
        val vm = nuevo()
        vm.completar()
        vm.guardar()
        assertTrue(vm.ui.value.guardado)
        assertEquals(1, repo.registrados.size)
        assertEquals(TECNICO.email, repo.registrados[0].tecnicoEmail)
        assertFalse(vm.ui.value.esEdicion)
    }

    @Test fun `comprobante ya guardado en el telefono se avisa sin llamar al servidor`() {
        repo.gastos.value = listOf(gasto(1))
        val vm = nuevo()
        vm.completar()
        vm.guardar()
        assertEquals("Este comprobante ya fue rendido", vm.ui.value.errores.numeroComprobante)
        assertTrue(repo.registrados.isEmpty())
    }

    @Test fun `duplicado detectado por el servidor va al campo del comprobante`() {
        repo.errorServidor = ApiException(409, "Este comprobante ya fue rendido")
        val vm = nuevo()
        vm.completar("99999")
        vm.guardar()
        assertEquals("Este comprobante ya fue rendido", vm.ui.value.errores.numeroComprobante)
        assertFalse(vm.ui.value.guardando)
    }

    @Test fun `otro error del servidor se muestra como aviso general`() {
        repo.errorServidor = ApiException(0, "No se pudo conectar con el servidor")
        val vm = nuevo()
        vm.completar("12345")
        vm.guardar()
        assertEquals("No se pudo conectar con el servidor", vm.ui.value.errorServidor)
        assertFalse(vm.ui.value.guardado)
        vm.errorMostrado()
        assertNull(vm.ui.value.errorServidor)
    }

    @Test fun `revalida en vivo tras el primer intento`() {
        val vm = nuevo()
        vm.guardar()
        assertNotNull(vm.ui.value.errores.monto)
        vm.onMonto("3200")
        assertNull(vm.ui.value.errores.monto)
        vm.onCategoria(Categoria.ESTACIONAMIENTO)
        vm.onMonto("20000")
        assertNotNull(vm.ui.value.errores.monto)   // supera el tope
    }

    @Test fun `modo correccion carga el gasto observado y lo reenvia`() {
        repo.gastos.value = listOf(gasto(5, EstadoGasto.OBSERVADO).copy(observacion = "Falta el RUT del proveedor"))
        val vm = nuevo(5)
        val ui = vm.ui.value
        assertTrue(ui.esEdicion)
        assertEquals("Falta el RUT del proveedor", ui.observacionJefatura)
        assertEquals("3200", ui.monto)
        vm.guardar()
        assertTrue(vm.ui.value.guardado)
        assertEquals(1, repo.corregidos.size)
        assertEquals(EstadoGasto.PENDIENTE, repo.gastos.value.first().estado)
    }

    @Test fun `ubicacion se registra, falla y se quita`() {
        val vm = nuevo()
        vm.onBuscandoUbicacion()
        assertTrue(vm.ui.value.buscandoUbicacion)
        vm.onUbicacion(-36.82, -73.05)
        assertEquals(-36.82, vm.ui.value.latitud!!, 0.0)
        assertFalse(vm.ui.value.buscandoUbicacion)
        vm.quitarUbicacion()
        assertNull(vm.ui.value.latitud)
        vm.onUbicacion(null, null)
        assertNotNull(vm.ui.value.mensajeUbicacion)
        vm.onPermisoUbicacionDenegado()
        assertTrue(vm.ui.value.mensajeUbicacion!!.contains("denegado"))
    }

    @Test fun `lugar elegido en el mapa guarda coordenadas y direccion`() {
        val vm = nuevo()
        vm.onPermisoUbicacionDenegado()
        vm.onLugarElegido(-33.4378, -70.6504, "Plaza de Armas, Santiago")
        val ui = vm.ui.value
        assertEquals(-33.4378, ui.latitud!!, 0.0)
        assertEquals("Plaza de Armas, Santiago", ui.direccion)
        assertNull(ui.mensajeUbicacion)
        vm.onUbicacion(-36.82, -73.05) // el GPS reemplaza el lugar y la dirección se recalcula
        assertNull(vm.ui.value.direccion)
        vm.onDireccion("Concepción, Biobío")
        assertEquals("Concepción, Biobío", vm.ui.value.direccion)
        vm.quitarUbicacion()
        assertNull(vm.ui.value.direccion)
        assertNull(vm.ui.value.longitud)
    }
}
