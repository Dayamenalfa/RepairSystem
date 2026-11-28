package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** Foto del equipo tomada al recibirlo, durante la reparación o al entregarlo. */
@Entity
@Table(name = "foto_orden")
public class FotoOrden {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "orden_id", nullable = false)
    private OrdenReparacion orden;

    /** Ruta relativa dentro de la carpeta de archivos, por ejemplo {@code fotos/3f2a....jpg}. */
    @Column(nullable = false, length = 500)
    private String ruta;

    @Column(length = 200)
    private String descripcion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 15)
    private MomentoFoto momento;

    @Column(nullable = false)
    private Instant fechaCarga;

    @PrePersist
    void alCrear() {
        if (fechaCarga == null) {
            fechaCarga = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public OrdenReparacion getOrden() { return orden; }
    public void setOrden(OrdenReparacion orden) { this.orden = orden; }

    public String getRuta() { return ruta; }
    public void setRuta(String ruta) { this.ruta = ruta; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public MomentoFoto getMomento() { return momento; }
    public void setMomento(MomentoFoto momento) { this.momento = momento; }

    public Instant getFechaCarga() { return fechaCarga; }
    public void setFechaCarga(Instant fechaCarga) { this.fechaCarga = fechaCarga; }
}
