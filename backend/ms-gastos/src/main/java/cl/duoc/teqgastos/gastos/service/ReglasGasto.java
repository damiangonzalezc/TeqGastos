package cl.duoc.teqgastos.gastos.service;

import cl.duoc.teqgastos.gastos.dto.Dtos.GastoRequest;
import cl.duoc.teqgastos.gastos.model.Enums.EstadoGasto;
import cl.duoc.teqgastos.gastos.model.Enums.Rol;

import java.time.LocalDate;
import java.util.List;

/**
 * Reglas de negocio del caso TEQMED, iguales a las que valida la app.
 * Se repiten en el servidor porque nunca se confía solo en el cliente.
 */
public final class ReglasGasto {

    public static final int PLAZO_DIAS = 30;

    private ReglasGasto() {
    }

    /** Valida tope por categoría y plazo de rendición. Lanza ReglaNegocio si algo no cumple. */
    public static void validar(GastoRequest req, LocalDate referencia) {
        if (req.monto() > req.categoria().getTope()) {
            throw new Excepciones.ReglaNegocio("Supera el tope de " + req.categoria().getEtiqueta()
                    + " ($" + req.categoria().getTope() + ")");
        }
        if (req.fecha().isAfter(referencia)) {
            throw new Excepciones.ReglaNegocio("La fecha no puede ser futura");
        }
        if (req.fecha().isBefore(referencia.minusDays(PLAZO_DIAS))) {
            throw new Excepciones.ReglaNegocio("Fuera de plazo: máximo " + PLAZO_DIAS + " días para rendir");
        }
    }

    /** Máquina de estados: a qué estados puede mover un rol un gasto que está en {@code actual}. */
    public static List<EstadoGasto> accionesPermitidas(Rol rol, EstadoGasto actual) {
        return switch (rol) {
            case JEFATURA -> actual == EstadoGasto.PENDIENTE
                    ? List.of(EstadoGasto.APROBADO, EstadoGasto.OBSERVADO, EstadoGasto.RECHAZADO)
                    : List.of();
            case FINANZAS -> actual == EstadoGasto.APROBADO ? List.of(EstadoGasto.PAGADO) : List.of();
            case TECNICO -> List.of();
        };
    }

    public static boolean requiereComentario(EstadoGasto destino) {
        return destino == EstadoGasto.OBSERVADO || destino == EstadoGasto.RECHAZADO;
    }

    /** El técnico solo puede corregir o eliminar sus gastos que aún no tienen decisión positiva. */
    public static boolean editablePorTecnico(EstadoGasto estado) {
        return estado == EstadoGasto.PENDIENTE || estado == EstadoGasto.OBSERVADO;
    }

    public static String normalizarProveedor(String proveedor) {
        return proveedor.trim().toUpperCase();
    }
}
