package cl.duoc.teqgastos.gastos;

import cl.duoc.teqgastos.gastos.dto.Dtos.GastoRequest;
import cl.duoc.teqgastos.gastos.model.Enums.Categoria;
import cl.duoc.teqgastos.gastos.model.Enums.EstadoGasto;
import cl.duoc.teqgastos.gastos.model.Enums.MedioPago;
import cl.duoc.teqgastos.gastos.model.Enums.Rol;
import cl.duoc.teqgastos.gastos.service.Excepciones;
import cl.duoc.teqgastos.gastos.service.ReglasGasto;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReglasGastoTest {

    static final LocalDate HOY = LocalDate.of(2026, 11, 20);

    static GastoRequest req(Categoria c, int monto, LocalDate fecha) {
        return new GastoRequest(c, MedioPago.DINERO_PROPIO, monto, fecha, "Autopista del Itata", "48213",
                "content://foto", null, null, "tecnico@teqmed.cl");
    }

    @Test
    void gastoValidoNoLanza() {
        assertDoesNotThrow(() -> ReglasGasto.validar(req(Categoria.PEAJE, 3200, HOY.minusDays(2)), HOY));
    }

    @Test
    void superaTope() {
        var e = assertThrows(Excepciones.ReglaNegocio.class,
                () -> ReglasGasto.validar(req(Categoria.PEAJE, 20_000, HOY), HOY));
        assertTrue(e.getMessage().contains("tope"));
    }

    @Test
    void fechaFutura() {
        assertThrows(Excepciones.ReglaNegocio.class,
                () -> ReglasGasto.validar(req(Categoria.PEAJE, 3200, HOY.plusDays(1)), HOY));
    }

    @Test
    void fueraDePlazo() {
        assertThrows(Excepciones.ReglaNegocio.class,
                () -> ReglasGasto.validar(req(Categoria.PEAJE, 3200, HOY.minusDays(31)), HOY));
    }

    @Test
    void justoEnElLimiteDePlazoEsValido() {
        assertDoesNotThrow(() -> ReglasGasto.validar(req(Categoria.PEAJE, 3200, HOY.minusDays(30)), HOY));
    }

    @Test
    void maquinaDeEstados() {
        assertEquals(3, ReglasGasto.accionesPermitidas(Rol.JEFATURA, EstadoGasto.PENDIENTE).size());
        assertTrue(ReglasGasto.accionesPermitidas(Rol.JEFATURA, EstadoGasto.APROBADO).isEmpty());
        assertEquals(List.of(EstadoGasto.PAGADO), ReglasGasto.accionesPermitidas(Rol.FINANZAS, EstadoGasto.APROBADO));
        assertTrue(ReglasGasto.accionesPermitidas(Rol.FINANZAS, EstadoGasto.PENDIENTE).isEmpty());
        for (EstadoGasto e : EstadoGasto.values()) {
            assertTrue(ReglasGasto.accionesPermitidas(Rol.TECNICO, e).isEmpty());
        }
    }

    @Test
    void comentarioYEdicion() {
        assertTrue(ReglasGasto.requiereComentario(EstadoGasto.OBSERVADO));
        assertTrue(ReglasGasto.requiereComentario(EstadoGasto.RECHAZADO));
        assertFalse(ReglasGasto.requiereComentario(EstadoGasto.APROBADO));
        assertTrue(ReglasGasto.editablePorTecnico(EstadoGasto.PENDIENTE));
        assertFalse(ReglasGasto.editablePorTecnico(EstadoGasto.PAGADO));
        assertEquals("COPEC RUTA 160", ReglasGasto.normalizarProveedor("  Copec Ruta 160 "));
    }
}
