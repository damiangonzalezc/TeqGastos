package cl.duoc.teqgastos.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class ConversorTest {

    @Test fun `convierte pesos a UF y dolares`() {
        assertEquals(0.08, Conversor.aUf(3_200, 40_000.0), 1e-9)
        assertEquals(3.3684, Conversor.aDolar(3_200, 950.0), 1e-4)
        assertEquals(0.0, Conversor.aUf(3_200, 0.0), 0.0)
        assertEquals(0.0, Conversor.aDolar(3_200, -1.0), 0.0)
    }

    @Test fun `formatos chilenos`() {
        assertEquals("0,0800 UF", Conversor.formatoUf(0.08))
        assertEquals("US$ 3,37", Conversor.formatoUsd(3.3684))
        assertEquals("$39.600,50", Conversor.formatoIndicador(39_600.5))
        assertEquals("$3.200", formatoClp(3_200))
    }

    @Test fun `texto de equivalencias`() {
        val ind = Indicadores(40_000.0, 950.0, LocalDate.now())
        assertEquals("≈ 0,0800 UF · US$ 3,37", Conversor.equivalencias(3_200, ind))
    }

    @Test fun `valida la IP del servidor`() {
        assertNotNull(ServidorValidator.validar(""))
        assertNotNull(ServidorValidator.validar("http://10.0.2.2"))
        assertNotNull(ServidorValidator.validar("192.168 .1.2"))
        assertNotNull(ServidorValidator.validar("ip_mala!"))
        assertNull(ServidorValidator.validar("192.168.1.20"))
        assertNull(ServidorValidator.validar(" mi-pc.local "))
    }

    @Test fun `usuario deriva nombre e iniciales del correo`() {
        val u = Usuario("juan.perez@teqmed.cl", Rol.TECNICO)
        assertEquals("Juan Perez", u.nombre)
        assertEquals("JP", u.iniciales)
    }

    @Test fun `exportador ERP limpia el proveedor`() {
        val g = Gasto(
            id = 1, categoria = Categoria.PEAJE, medioPago = MedioPago.FONDO_POR_RENDIR, monto = 100,
            fecha = LocalDate.of(2026, 11, 1), proveedor = "A;B", numeroComprobante = "123", fotoUri = "",
            latitud = null, longitud = null, estado = EstadoGasto.PAGADO, tecnicoEmail = "t@teqmed.cl"
        )
        val linea = ErpExporter.generarCsv(listOf(g)).trim().lines()[1]
        assertEquals("1;01/11/2026;t@teqmed.cl;PEAJE;FONDO_POR_RENDIR;A,B;123;100;PAGADO", linea)
    }
}
