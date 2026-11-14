package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "certificado_tecnico")
public class CertificadoTecnico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tecnico_id", nullable = false)
    private Tecnico tecnico;

    @Column(nullable = false, length = 255)
    private String nombreArchivo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoArchivo tipoArchivo;

    @Column(nullable = false, length = 500)
    private String ruta;

    @Column(nullable = false, updatable = false)
    private Instant fechaCarga;

    @PrePersist
    void alCrear() {
        if (fechaCarga == null) {
            fechaCarga = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Tecnico getTecnico() { return tecnico; }
    public void setTecnico(Tecnico tecnico) { this.tecnico = tecnico; }

    public String getNombreArchivo() { return nombreArchivo; }
    public void setNombreArchivo(String nombreArchivo) { this.nombreArchivo = nombreArchivo; }

    public TipoArchivo getTipoArchivo() { return tipoArchivo; }
    public void setTipoArchivo(TipoArchivo tipoArchivo) { this.tipoArchivo = tipoArchivo; }

    public String getRuta() { return ruta; }
    public void setRuta(String ruta) { this.ruta = ruta; }

    public Instant getFechaCarga() { return fechaCarga; }
    public void setFechaCarga(Instant fechaCarga) { this.fechaCarga = fechaCarga; }

}
