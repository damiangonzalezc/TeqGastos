package cl.duoc.teqgastos.gastos.model;

import cl.duoc.teqgastos.gastos.model.Enums.Categoria;
import cl.duoc.teqgastos.gastos.model.Enums.EstadoGasto;
import cl.duoc.teqgastos.gastos.model.Enums.MedioPago;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Gasto rendido por un técnico. La restricción única (proveedor, n° comprobante)
 * impide que una boleta se rinda dos veces, también a nivel de base de datos.
 */
@Entity
@Table(name = "gastos",
        uniqueConstraints = @UniqueConstraint(name = "uk_comprobante", columnNames = {"proveedor", "numero_comprobante"}))
public class Gasto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Categoria categoria;

    @Enumerated(EnumType.STRING)
    @Column(name = "medio_pago", nullable = false, length = 25)
    private MedioPago medioPago;

    @Column(nullable = false)
    private Integer monto;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false, length = 80)
    private String proveedor;

    @Column(name = "numero_comprobante", nullable = false, length = 20)
    private String numeroComprobante;

    @Column(name = "foto_uri", length = 500)
    private String fotoUri;

    private Double latitud;
    private Double longitud;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoGasto estado = EstadoGasto.PENDIENTE;

    @Column(length = 300)
    private String observacion;

    @Column(name = "tecnico_email", nullable = false, length = 120)
    private String tecnicoEmail;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @OneToMany(mappedBy = "gasto", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("fecha ASC, id ASC")
    private List<HistorialEvento> historial = new ArrayList<>();

    @PrePersist
    void alCrear() {
        if (creadoEn == null) creadoEn = LocalDateTime.now();
    }

    public void agregarEvento(HistorialEvento e) {
        e.setGasto(this);
        historial.add(e);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }
    public MedioPago getMedioPago() { return medioPago; }
    public void setMedioPago(MedioPago medioPago) { this.medioPago = medioPago; }
    public Integer getMonto() { return monto; }
    public void setMonto(Integer monto) { this.monto = monto; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public String getProveedor() { return proveedor; }
    public void setProveedor(String proveedor) { this.proveedor = proveedor; }
    public String getNumeroComprobante() { return numeroComprobante; }
    public void setNumeroComprobante(String numeroComprobante) { this.numeroComprobante = numeroComprobante; }
    public String getFotoUri() { return fotoUri; }
    public void setFotoUri(String fotoUri) { this.fotoUri = fotoUri; }
    public Double getLatitud() { return latitud; }
    public void setLatitud(Double latitud) { this.latitud = latitud; }
    public Double getLongitud() { return longitud; }
    public void setLongitud(Double longitud) { this.longitud = longitud; }
    public EstadoGasto getEstado() { return estado; }
    public void setEstado(EstadoGasto estado) { this.estado = estado; }
    public String getObservacion() { return observacion; }
    public void setObservacion(String observacion) { this.observacion = observacion; }
    public String getTecnicoEmail() { return tecnicoEmail; }
    public void setTecnicoEmail(String tecnicoEmail) { this.tecnicoEmail = tecnicoEmail; }
    public LocalDateTime getCreadoEn() { return creadoEn; }
    public void setCreadoEn(LocalDateTime creadoEn) { this.creadoEn = creadoEn; }
    public List<HistorialEvento> getHistorial() { return historial; }
}
