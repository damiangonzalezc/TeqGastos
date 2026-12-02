package cl.duoc.teqgastos.gastos.model;

import cl.duoc.teqgastos.gastos.model.Enums.EstadoGasto;
import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Registro de auditoría: quién cambió el estado de un gasto, cuándo y por qué. */
@Entity
@Table(name = "historial")
public class HistorialEvento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "gasto_id")
    private Gasto gasto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoGasto estado;

    @Column(name = "usuario_email", nullable = false, length = 120)
    private String usuarioEmail;

    @Column(length = 300)
    private String comentario;

    @Column(nullable = false)
    private LocalDateTime fecha;

    public HistorialEvento() {
    }

    public HistorialEvento(EstadoGasto estado, String usuarioEmail, String comentario) {
        this.estado = estado;
        this.usuarioEmail = usuarioEmail;
        this.comentario = comentario;
        this.fecha = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Gasto getGasto() { return gasto; }
    public void setGasto(Gasto gasto) { this.gasto = gasto; }
    public EstadoGasto getEstado() { return estado; }
    public String getUsuarioEmail() { return usuarioEmail; }
    public String getComentario() { return comentario; }
    public LocalDateTime getFecha() { return fecha; }
}
