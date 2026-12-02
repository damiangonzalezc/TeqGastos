package cl.duoc.teqgastos.gastos.repository;

import cl.duoc.teqgastos.gastos.model.Enums.EstadoGasto;
import cl.duoc.teqgastos.gastos.model.Gasto;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface GastoRepository extends JpaRepository<Gasto, Long> {

    List<Gasto> findAllByOrderByCreadoEnDesc();

    List<Gasto> findByTecnicoEmailIgnoreCaseOrderByCreadoEnDesc(String tecnicoEmail);

    List<Gasto> findByEstadoInOrderByCreadoEnDesc(Collection<EstadoGasto> estados);

    boolean existsByProveedorAndNumeroComprobante(String proveedor, String numeroComprobante);

    boolean existsByProveedorAndNumeroComprobanteAndIdNot(String proveedor, String numeroComprobante, Long id);
}
