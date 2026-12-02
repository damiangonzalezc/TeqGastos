package cl.duoc.teqgastos.gastos;

import cl.duoc.teqgastos.gastos.client.UsuarioClient;
import cl.duoc.teqgastos.gastos.dto.Dtos.CambioEstadoRequest;
import cl.duoc.teqgastos.gastos.dto.Dtos.GastoRequest;
import cl.duoc.teqgastos.gastos.model.Enums.Categoria;
import cl.duoc.teqgastos.gastos.model.Enums.EstadoGasto;
import cl.duoc.teqgastos.gastos.model.Enums.MedioPago;
import cl.duoc.teqgastos.gastos.model.Enums.Rol;
import cl.duoc.teqgastos.gastos.model.Gasto;
import cl.duoc.teqgastos.gastos.repository.GastoRepository;
import cl.duoc.teqgastos.gastos.service.CsvExporter;
import cl.duoc.teqgastos.gastos.service.Excepciones;
import cl.duoc.teqgastos.gastos.service.GastoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class GastoServiceTest {

    private GastoRepository repo;
    private UsuarioClient usuarios;
    private GastoService service;

    @BeforeEach
    void setUp() {
        repo = mock(GastoRepository.class);
        usuarios = mock(UsuarioClient.class);
        service = new GastoService(repo, usuarios);
        when(repo.save(any(Gasto.class))).thenAnswer(inv -> inv.getArgument(0));
        when(usuarios.rolDe("tecnico@teqmed.cl")).thenReturn(Rol.TECNICO);
        when(usuarios.rolDe("jefe@teqmed.cl")).thenReturn(Rol.JEFATURA);
        when(usuarios.rolDe("finanzas@teqmed.cl")).thenReturn(Rol.FINANZAS);
    }

    private GastoRequest req() {
        return new GastoRequest(Categoria.PEAJE, MedioPago.DINERO_PROPIO, 3200, LocalDate.now(),
                " Autopista del Itata ", "48213", "content://foto", -36.8, -73.0, "tecnico@teqmed.cl");
    }

    private Gasto gasto(EstadoGasto estado) {
        Gasto g = new Gasto();
        g.setId(1L);
        g.setCategoria(Categoria.PEAJE);
        g.setMedioPago(MedioPago.DINERO_PROPIO);
        g.setMonto(3200);
        g.setFecha(LocalDate.now());
        g.setProveedor("AUTOPISTA DEL ITATA");
        g.setNumeroComprobante("48213");
        g.setTecnicoEmail("tecnico@teqmed.cl");
        g.setEstado(estado);
        g.setCreadoEn(LocalDateTime.now());
        when(repo.findById(1L)).thenReturn(Optional.of(g));
        return g;
    }

    // ---------------------------------------------------------------- crear

    @Test
    void crearGuardaPendienteNormalizadoYConHistorial() {
        Gasto g = service.crear(req());
        assertEquals(EstadoGasto.PENDIENTE, g.getEstado());
        assertEquals("AUTOPISTA DEL ITATA", g.getProveedor());
        assertEquals(1, g.getHistorial().size());
        assertEquals("Gasto registrado", g.getHistorial().get(0).getComentario());
    }

    @Test
    void crearDuplicadoFalla() {
        when(repo.existsByProveedorAndNumeroComprobante("AUTOPISTA DEL ITATA", "48213")).thenReturn(true);
        assertThrows(Excepciones.Duplicado.class, () -> service.crear(req()));
        verify(repo, never()).save(any());
    }

    @Test
    void crearPorJefaturaNoPermitido() {
        GastoRequest r = new GastoRequest(Categoria.PEAJE, MedioPago.DINERO_PROPIO, 3200, LocalDate.now(),
                "Autopista", "48213", "content://foto", null, null, "jefe@teqmed.cl");
        assertThrows(Excepciones.NoPermitido.class, () -> service.crear(r));
    }

    @Test
    void crearSobreElTopeFalla() {
        GastoRequest r = new GastoRequest(Categoria.PEAJE, MedioPago.DINERO_PROPIO, 99_000, LocalDate.now(),
                "Autopista", "48213", "content://foto", null, null, "tecnico@teqmed.cl");
        assertThrows(Excepciones.ReglaNegocio.class, () -> service.crear(r));
    }

    // ---------------------------------------------------------------- estados

    @Test
    void jefaturaApruebaPendiente() {
        gasto(EstadoGasto.PENDIENTE);
        Gasto g = service.cambiarEstado(1L, new CambioEstadoRequest(EstadoGasto.APROBADO, null, "jefe@teqmed.cl"));
        assertEquals(EstadoGasto.APROBADO, g.getEstado());
        assertEquals(1, g.getHistorial().size());
    }

    @Test
    void observarSinMotivoFalla() {
        gasto(EstadoGasto.PENDIENTE);
        assertThrows(Excepciones.ReglaNegocio.class,
                () -> service.cambiarEstado(1L, new CambioEstadoRequest(EstadoGasto.OBSERVADO, "corto", "jefe@teqmed.cl")));
    }

    @Test
    void observarConMotivoGuardaObservacion() {
        gasto(EstadoGasto.PENDIENTE);
        Gasto g = service.cambiarEstado(1L,
                new CambioEstadoRequest(EstadoGasto.OBSERVADO, "Falta el RUT del proveedor", "jefe@teqmed.cl"));
        assertEquals(EstadoGasto.OBSERVADO, g.getEstado());
        assertEquals("Falta el RUT del proveedor", g.getObservacion());
    }

    @Test
    void finanzasNoPuedePagarUnPendiente() {
        gasto(EstadoGasto.PENDIENTE);
        assertThrows(Excepciones.NoPermitido.class,
                () -> service.cambiarEstado(1L, new CambioEstadoRequest(EstadoGasto.PAGADO, null, "finanzas@teqmed.cl")));
    }

    @Test
    void finanzasPagaUnAprobado() {
        gasto(EstadoGasto.APROBADO);
        Gasto g = service.cambiarEstado(1L, new CambioEstadoRequest(EstadoGasto.PAGADO, "", "finanzas@teqmed.cl"));
        assertEquals(EstadoGasto.PAGADO, g.getEstado());
        assertNull(g.getObservacion());
    }

    @Test
    void tecnicoNoPuedeAprobar() {
        gasto(EstadoGasto.PENDIENTE);
        assertThrows(Excepciones.NoPermitido.class,
                () -> service.cambiarEstado(1L, new CambioEstadoRequest(EstadoGasto.APROBADO, null, "tecnico@teqmed.cl")));
    }

    // ---------------------------------------------------------------- corregir / eliminar

    @Test
    void corregirObservadoVuelveAPendiente() {
        Gasto original = gasto(EstadoGasto.OBSERVADO);
        original.setObservacion("Falta el RUT");
        Gasto g = service.corregir(1L, req(), "tecnico@teqmed.cl");
        assertEquals(EstadoGasto.PENDIENTE, g.getEstado());
        assertNull(g.getObservacion());
        assertEquals("Corregido y reenviado", g.getHistorial().get(0).getComentario());
    }

    @Test
    void corregirGastoAjenoFalla() {
        gasto(EstadoGasto.OBSERVADO);
        assertThrows(Excepciones.NoPermitido.class, () -> service.corregir(1L, req(), "ana@teqmed.cl"));
    }

    @Test
    void corregirGastoNoObservadoFalla() {
        gasto(EstadoGasto.APROBADO);
        assertThrows(Excepciones.ReglaNegocio.class, () -> service.corregir(1L, req(), "tecnico@teqmed.cl"));
    }

    @Test
    void corregirConComprobanteDeOtroGastoFalla() {
        gasto(EstadoGasto.OBSERVADO);
        when(repo.existsByProveedorAndNumeroComprobanteAndIdNot("AUTOPISTA DEL ITATA", "48213", 1L)).thenReturn(true);
        assertThrows(Excepciones.Duplicado.class, () -> service.corregir(1L, req(), "tecnico@teqmed.cl"));
    }

    @Test
    void eliminarPendientePropio() {
        Gasto g = gasto(EstadoGasto.PENDIENTE);
        service.eliminar(1L, "tecnico@teqmed.cl");
        verify(repo).delete(g);
    }

    @Test
    void eliminarPagadoFalla() {
        gasto(EstadoGasto.PAGADO);
        assertThrows(Excepciones.ReglaNegocio.class, () -> service.eliminar(1L, "tecnico@teqmed.cl"));
    }

    @Test
    void eliminarAjenoFalla() {
        gasto(EstadoGasto.PENDIENTE);
        assertThrows(Excepciones.NoPermitido.class, () -> service.eliminar(1L, "ana@teqmed.cl"));
    }

    // ---------------------------------------------------------------- lectura

    @Test
    void obtenerInexistenteFalla() {
        when(repo.findById(99L)).thenReturn(Optional.empty());
        assertThrows(Excepciones.NoEncontrado.class, () -> service.obtener(99L));
    }

    @Test
    void listarUsaElFiltroCorrecto() {
        service.listar("tecnico@teqmed.cl", null);
        verify(repo).findByTecnicoEmailIgnoreCaseOrderByCreadoEnDesc("tecnico@teqmed.cl");
        service.listar(null, List.of(EstadoGasto.APROBADO));
        verify(repo).findByEstadoInOrderByCreadoEnDesc(List.of(EstadoGasto.APROBADO));
        service.listar(null, null);
        verify(repo).findAllByOrderByCreadoEnDesc();
    }

    @Test
    void csvTieneEncabezadoYUnaLineaPorGasto() {
        String csv = CsvExporter.generar(List.of(gasto(EstadoGasto.APROBADO)));
        String[] lineas = csv.trim().split("\n");
        assertEquals(2, lineas.length);
        assertTrue(lineas[0].startsWith("id;fecha;tecnico"));
        assertTrue(lineas[1].endsWith(";3200;APROBADO"));
    }
}
