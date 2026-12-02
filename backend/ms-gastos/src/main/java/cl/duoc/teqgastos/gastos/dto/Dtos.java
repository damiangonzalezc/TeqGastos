package cl.duoc.teqgastos.gastos.dto;

import cl.duoc.teqgastos.gastos.model.Enums.Categoria;
import cl.duoc.teqgastos.gastos.model.Enums.EstadoGasto;
import cl.duoc.teqgastos.gastos.model.Enums.MedioPago;
import cl.duoc.teqgastos.gastos.model.Gasto;
import cl.duoc.teqgastos.gastos.model.HistorialEvento;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class Dtos {

    private Dtos() {
    }

    /** Datos que envía la app para crear o corregir un gasto. */
    public record GastoRequest(
            @NotNull(message = "La categoría es obligatoria") Categoria categoria,
            @NotNull(message = "El medio de pago es obligatorio") MedioPago medioPago,
            @NotNull(message = "El monto es obligatorio") @Positive(message = "El monto debe ser mayor a 0") Integer monto,
            @NotNull(message = "La fecha es obligatoria") LocalDate fecha,
            @NotBlank(message = "El proveedor es obligatorio") @Size(min = 3, max = 80, message = "Proveedor de 3 a 80 caracteres") String proveedor,
            @NotBlank(message = "El N° de comprobante es obligatorio") @Pattern(regexp = "\\d{3,20}", message = "El N° de comprobante debe tener solo dígitos (mín. 3)") String numeroComprobante,
            @NotBlank(message = "La foto del comprobante es obligatoria") String fotoUri,
            Double latitud,
            Double longitud,
            @NotBlank(message = "El técnico es obligatorio") @Email String tecnicoEmail) {
    }

    /** Decisión de jefatura o finanzas sobre un gasto. */
    public record CambioEstadoRequest(
            @NotNull(message = "El estado es obligatorio") EstadoGasto estado,
            @Size(max = 300) String comentario,
            @NotBlank(message = "El autor es obligatorio") @Email String autorEmail) {
    }

    public record GastoResponse(
            Long id, Categoria categoria, MedioPago medioPago, Integer monto, LocalDate fecha,
            String proveedor, String numeroComprobante, String fotoUri, Double latitud, Double longitud,
            EstadoGasto estado, String observacion, String tecnicoEmail, LocalDate registradoEl) {

        public static GastoResponse de(Gasto g) {
            return new GastoResponse(g.getId(), g.getCategoria(), g.getMedioPago(), g.getMonto(), g.getFecha(),
                    g.getProveedor(), g.getNumeroComprobante(), g.getFotoUri(), g.getLatitud(), g.getLongitud(),
                    g.getEstado(), g.getObservacion(), g.getTecnicoEmail(),
                    g.getCreadoEn() != null ? g.getCreadoEn().toLocalDate() : null);
        }
    }

    public record HistorialResponse(EstadoGasto estado, String usuarioEmail, String comentario, LocalDateTime fecha) {
        public static HistorialResponse de(HistorialEvento e) {
            return new HistorialResponse(e.getEstado(), e.getUsuarioEmail(), e.getComentario(), e.getFecha());
        }
    }

    public record ErrorResponse(int status, String mensaje) {
    }
}
