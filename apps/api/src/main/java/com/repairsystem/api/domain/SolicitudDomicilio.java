package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

/** Solicitud de recogida o entrega a domicilio. El contacto con la mensajería se hace por un enlace wa.me (D-07). */
@Entity
@Table(name = "solicitud_domicilio")
public class SolicitudDomicilio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "orden_id")
    private OrdenReparacion orden;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoDomicilio tipo;

    @Column(nullable = false, length = 200)
    private String direccion;

    @Column(length = 80)
    private String barrio;

    @Column(length = 300)
    private String referencias;

    @Column(length = 50)
    private String ventanaHoraria;

    private LocalDate fechaPreferida;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private EstadoDomicilio estado;

    @Column(length = 2000)
    private String whatsappUrl;

    @Column(length = 300)
    private String motivoCancelacion;

    @Column(nullable = false, updatable = false)
    private Instant fechaCreacion;

    @PrePersist
    void alCrear() {
        if (fechaCreacion == null) {
            fechaCreacion = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OrdenReparacion getOrden() { return orden; }
    public void setOrden(OrdenReparacion orden) { this.orden = orden; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public TipoDomicilio getTipo() { return tipo; }
    public void setTipo(TipoDomicilio tipo) { this.tipo = tipo; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    public String getBarrio() { return barrio; }
    public void setBarrio(String barrio) { this.barrio = barrio; }

    public String getReferencias() { return referencias; }
    public void setReferencias(String referencias) { this.referencias = referencias; }

    public String getVentanaHoraria() { return ventanaHoraria; }
    public void setVentanaHoraria(String ventanaHoraria) { this.ventanaHoraria = ventanaHoraria; }

    public LocalDate getFechaPreferida() { return fechaPreferida; }
    public void setFechaPreferida(LocalDate fechaPreferida) { this.fechaPreferida = fechaPreferida; }

    public EstadoDomicilio getEstado() { return estado; }
    public void setEstado(EstadoDomicilio estado) { this.estado = estado; }

    public String getWhatsappUrl() { return whatsappUrl; }
    public void setWhatsappUrl(String whatsappUrl) { this.whatsappUrl = whatsappUrl; }

    public String getMotivoCancelacion() { return motivoCancelacion; }
    public void setMotivoCancelacion(String motivoCancelacion) { this.motivoCancelacion = motivoCancelacion; }

    public Instant getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(Instant fechaCreacion) { this.fechaCreacion = fechaCreacion; }
}
