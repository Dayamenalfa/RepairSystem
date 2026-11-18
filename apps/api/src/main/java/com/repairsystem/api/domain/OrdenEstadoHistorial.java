package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "orden_estado_historial")
public class OrdenEstadoHistorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "orden_id", nullable = false)
    private OrdenReparacion orden;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoOrden estado;

    @Column(nullable = false)
    private Instant fecha;

    @Column(length = 500)
    private String nota;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "usuario_id", nullable = true)
    private Usuario usuario;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OrdenReparacion getOrden() { return orden; }
    public void setOrden(OrdenReparacion orden) { this.orden = orden; }

    public EstadoOrden getEstado() { return estado; }
    public void setEstado(EstadoOrden estado) { this.estado = estado; }

    public Instant getFecha() { return fecha; }
    public void setFecha(Instant fecha) { this.fecha = fecha; }

    public String getNota() { return nota; }
    public void setNota(String nota) { this.nota = nota; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

}
