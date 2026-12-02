package cl.duoc.teqgastos.data

import cl.duoc.teqgastos.data.remote.ApiErrores
import cl.duoc.teqgastos.data.remote.ApiException
import cl.duoc.teqgastos.data.remote.GastoDto
import cl.duoc.teqgastos.data.remote.HistorialDto
import cl.duoc.teqgastos.data.remote.IndicadorDto
import cl.duoc.teqgastos.data.remote.IndicadoresDto
import cl.duoc.teqgastos.data.remote.Mapeos
import cl.duoc.teqgastos.data.remote.UsuarioDto
import cl.duoc.teqgastos.domain.Categoria
import cl.duoc.teqgastos.domain.EstadoGasto
import cl.duoc.teqgastos.domain.Rol
import cl.duoc.teqgastos.fakes.gasto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import java.time.LocalDate

class RemotoTest {

    private val dto = GastoDto(
        id = 7, categoria = "PEAJE", medioPago = "DINERO_PROPIO", monto = 3200, fecha = "2026-11-15",
        proveedor = "AUTOPISTA DEL ITATA", numeroComprobante = "48213", fotoUri = null, latitud = -36.8,
        longitud = -73.0, estado = "OBSERVADO", observacion = "Falta RUT", tecnicoEmail = "tecnico@teqmed.cl",
        registradoEl = "2026-11-16"
    )

    @Test fun `mapea un gasto del servidor al dominio`() {
        val g = Mapeos.gasto(dto)
        assertEquals(Categoria.PEAJE, g.categoria)
        assertEquals(EstadoGasto.OBSERVADO, g.estado)
        assertEquals(LocalDate.of(2026, 11, 15), g.fecha)
        assertEquals(LocalDate.of(2026, 11, 16), g.registradoEl)
        assertEquals("", g.fotoUri)
    }

    @Test fun `gasto sin fecha de registro usa hoy`() {
        assertEquals(LocalDate.now(), Mapeos.gasto(dto.copy(registradoEl = null)).registradoEl)
    }

    @Test fun `arma la solicitud con fecha ISO y textos limpios`() {
        val r = Mapeos.request(gasto(proveedor = "  Copec  ", numero = " 123 "))
        assertEquals("Copec", r.proveedor)
        assertEquals("123", r.numeroComprobante)
        assertEquals(LocalDate.now().toString(), r.fecha)
        assertEquals("PEAJE", r.categoria)
    }

    @Test fun `mapea usuario e historial`() {
        val u = Mapeos.usuario(UsuarioDto(1, "Jefe@TEQMED.cl", "Jefe", "JEFATURA", true))
        assertEquals("jefe@teqmed.cl", u.email)
        assertEquals(Rol.JEFATURA, u.rol)
        val e = Mapeos.evento(HistorialDto("APROBADO", "jefe@teqmed.cl", null, "2026-11-17T14:58:00.123456"))
        assertEquals(EstadoGasto.APROBADO, e.estado)
        assertEquals(14, e.fecha.hour)
    }

    @Test fun `mapea indicadores de mindicador`() {
        val ind = Mapeos.indicadores(
            IndicadoresDto(
                fecha = "2026-11-17T20:00:00.000Z",
                uf = IndicadorDto("uf", "2026-11-17T03:00:00.000Z", 39_600.5),
                dolar = IndicadorDto("dolar", null, 950.2)
            )
        )
        assertEquals(39_600.5, ind.uf, 0.0)
        assertEquals(950.2, ind.dolar, 0.0)
        assertEquals(LocalDate.of(2026, 11, 17), ind.fecha)
    }

    @Test(expected = IllegalStateException::class)
    fun `indicadores sin UF fallan`() {
        Mapeos.indicadores(IndicadoresDto(null, null, IndicadorDto("dolar", null, 950.0)))
    }

    @Test fun `error HTTP usa el mensaje del servidor`() {
        val cuerpo = """{"status":409,"mensaje":"Este comprobante ya fue rendido"}""".toResponseBody("application/json".toMediaType())
        val e = ApiErrores.traducir(HttpException(Response.error<Any>(409, cuerpo)), "10.0.2.2")
        assertEquals(409, e.codigo)
        assertTrue(e.esDuplicado)
        assertFalse(e.sinConexion)
        assertEquals("Este comprobante ya fue rendido", e.message)
    }

    @Test fun `error HTTP sin cuerpo usa un mensaje por codigo`() {
        val e = ApiErrores.traducir(HttpException(Response.error<Any>(403, "".toResponseBody(null))), "x")
        assertEquals("No tienes permiso para esta acción", e.message)
    }

    @Test fun `sin red indica revisar la IP`() {
        val e = ApiErrores.traducir(IOException("timeout"), "192.168.1.20")
        assertTrue(e.sinConexion)
        assertTrue(e.message!!.contains("192.168.1.20"))
    }

    @Test fun `otros errores se conservan`() {
        val original = ApiException(400, "Datos")
        assertSame(original, ApiErrores.traducir(original, "x"))
        assertEquals(-1, ApiErrores.traducir(IllegalStateException("raro"), "x").codigo)
        assertNull(ApiErrores.traducir(IllegalStateException(), "x").message.takeIf { it != "Error inesperado" })
    }

    @Test fun `mensajes por codigo`() {
        listOf(400, 401, 403, 404, 409, 503, 500).forEach {
            assertTrue(ApiErrores.mensajePorCodigo(it).isNotBlank())
        }
        assertEquals("Error del servidor (500)", ApiErrores.mensajePorCodigo(500))
    }
}
