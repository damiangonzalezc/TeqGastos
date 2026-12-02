package cl.duoc.teqgastos.gastos.service;

import cl.duoc.teqgastos.gastos.client.UsuarioClient;
import cl.duoc.teqgastos.gastos.dto.Dtos.CambioEstadoRequest;
import cl.duoc.teqgastos.gastos.dto.Dtos.GastoRequest;
import cl.duoc.teqgastos.gastos.model.Enums.EstadoGasto;
import cl.duoc.teqgastos.gastos.model.Enums.Rol;
import cl.duoc.teqgastos.gastos.model.Gasto;
import cl.duoc.teqgastos.gastos.model.HistorialEvento;
import cl.duoc.teqgastos.gastos.repository.GastoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Set;

@Service
public class GastoService {

    private final GastoRepository repo;
    private final UsuarioClient usuarios;

    public GastoService(GastoRepository repo, UsuarioClient usuarios) {
        this.repo = repo;
        this.usuarios = usuarios;
    }

    // ------------------------------------------------------------ lectura

    @Transactional(readOnly = true)
    public List<Gasto> listar(String tecnico, Collection<EstadoGasto> estados) {
        if (tecnico != null && !tecnico.isBlank()) {
            return repo.findByTecnicoEmailIgnoreCaseOrderByCreadoEnDesc(tecnico.trim());
        }
        if (estados != null && !estados.isEmpty()) {
            return repo.findByEstadoInOrderByCreadoEnDesc(estados);
        }
        return repo.findAllByOrderByCreadoEnDesc();
    }

    @Transactional(readOnly = true)
    public Gasto obtener(Long id) {
        return repo.findById(id).orElseThrow(() -> new Excepciones.NoEncontrado("Gasto " + id + " no existe"));
    }

    @Transactional(readOnly = true)
    public List<HistorialEvento> historial(Long id) {
        List<HistorialEvento> h = obtener(id).getHistorial();
        h.size(); // inicializa la colección dentro de la transacción
        return h;
    }

    @Transactional(readOnly = true)
    public List<Gasto> exportables() {
        return repo.findByEstadoInOrderByCreadoEnDesc(Set.of(EstadoGasto.APROBADO, EstadoGasto.PAGADO));
    }

    // ------------------------------------------------------------ escritura

    @Transactional
    public Gasto crear(GastoRequest req) {
        if (usuarios.rolDe(req.tecnicoEmail()) != Rol.TECNICO) {
            throw new Excepciones.NoPermitido("Solo un técnico puede registrar gastos");
        }
        ReglasGasto.validar(req, LocalDate.now());
        String proveedor = ReglasGasto.normalizarProveedor(req.proveedor());
        if (repo.existsByProveedorAndNumeroComprobante(proveedor, req.numeroComprobante().trim())) {
            throw new Excepciones.Duplicado("Este comprobante ya fue rendido");
        }
        Gasto g = new Gasto();
        copiar(req, g);
        g.setTecnicoEmail(req.tecnicoEmail().trim().toLowerCase());
        g.setEstado(EstadoGasto.PENDIENTE);
        g.agregarEvento(new HistorialEvento(EstadoGasto.PENDIENTE, g.getTecnicoEmail(), "Gasto registrado"));
        return repo.save(g);
    }

    /** El técnico dueño corrige un gasto observado y vuelve a revisión. */
    @Transactional
    public Gasto corregir(Long id, GastoRequest req, String autor) {
        Gasto g = obtener(id);
        if (!g.getTecnicoEmail().equalsIgnoreCase(autor)) {
            throw new Excepciones.NoPermitido("Solo el técnico que registró el gasto puede corregirlo");
        }
        if (g.getEstado() != EstadoGasto.OBSERVADO) {
            throw new Excepciones.ReglaNegocio("Solo se pueden corregir gastos observados");
        }
        ReglasGasto.validar(req, g.getCreadoEn().toLocalDate());
        String proveedor = ReglasGasto.normalizarProveedor(req.proveedor());
        if (repo.existsByProveedorAndNumeroComprobanteAndIdNot(proveedor, req.numeroComprobante().trim(), id)) {
            throw new Excepciones.Duplicado("Este comprobante ya fue rendido");
        }
        copiar(req, g);
        g.setEstado(EstadoGasto.PENDIENTE);
        g.setObservacion(null);
        g.agregarEvento(new HistorialEvento(EstadoGasto.PENDIENTE, g.getTecnicoEmail(), "Corregido y reenviado"));
        return repo.save(g);
    }

    /** Jefatura aprueba/observa/rechaza; Finanzas registra el pago. El rol se consulta a ms-usuarios. */
    @Transactional
    public Gasto cambiarEstado(Long id, CambioEstadoRequest req) {
        Gasto g = obtener(id);
        Rol rol = usuarios.rolDe(req.autorEmail());
        if (!ReglasGasto.accionesPermitidas(rol, g.getEstado()).contains(req.estado())) {
            throw new Excepciones.NoPermitido("El rol " + rol + " no puede pasar un gasto de "
                    + g.getEstado() + " a " + req.estado());
        }
        String comentario = req.comentario() == null ? null : req.comentario().trim();
        if (ReglasGasto.requiereComentario(req.estado()) && (comentario == null || comentario.length() < 10)) {
            throw new Excepciones.ReglaNegocio("Indica el motivo (mín. 10 caracteres)");
        }
        g.setEstado(req.estado());
        g.setObservacion(comentario == null || comentario.isEmpty() ? null : comentario);
        g.agregarEvento(new HistorialEvento(req.estado(), req.autorEmail().trim().toLowerCase(), g.getObservacion()));
        return repo.save(g);
    }

    @Transactional
    public void eliminar(Long id, String autor) {
        Gasto g = obtener(id);
        if (!g.getTecnicoEmail().equalsIgnoreCase(autor)) {
            throw new Excepciones.NoPermitido("Solo el técnico que registró el gasto puede eliminarlo");
        }
        if (!ReglasGasto.editablePorTecnico(g.getEstado())) {
            throw new Excepciones.ReglaNegocio("No se puede eliminar un gasto " + g.getEstado());
        }
        repo.delete(g);
    }

    private void copiar(GastoRequest req, Gasto g) {
        g.setCategoria(req.categoria());
        g.setMedioPago(req.medioPago());
        g.setMonto(req.monto());
        g.setFecha(req.fecha());
        g.setProveedor(ReglasGasto.normalizarProveedor(req.proveedor()));
        g.setNumeroComprobante(req.numeroComprobante().trim());
        g.setFotoUri(req.fotoUri());
        g.setLatitud(req.latitud());
        g.setLongitud(req.longitud());
    }
}
