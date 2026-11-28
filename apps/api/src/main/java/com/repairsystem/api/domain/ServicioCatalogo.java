package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/** Servicio del catálogo: un problema típico de un tipo, marca y modelo, con horas y materiales (RF-008). */
@Entity
@Table(name = "servicio_catalogo")
public class ServicioCatalogo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tecnico_id", nullable = false)
    private Tecnico tecnico;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoDispositivo tipoDispositivo;

    @Column(nullable = false, length = 50)
    private String marca;

    /** Vacío significa "cualquier modelo de esa marca". */
    @Column(length = 80)
    private String modelo;

    @Column(nullable = false, length = 150)
    private String problema;

    @Column(nullable = false)
    private BigDecimal horasEstimadas;

    @Column(nullable = false)
    private boolean activo;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "servicio_material", joinColumns = @JoinColumn(name = "servicio_id"))
    private List<MaterialRequerido> materiales = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Tecnico getTecnico() { return tecnico; }
    public void setTecnico(Tecnico tecnico) { this.tecnico = tecnico; }

    public TipoDispositivo getTipoDispositivo() { return tipoDispositivo; }
    public void setTipoDispositivo(TipoDispositivo tipoDispositivo) { this.tipoDispositivo = tipoDispositivo; }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }

    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }

    public String getProblema() { return problema; }
    public void setProblema(String problema) { this.problema = problema; }

    public BigDecimal getHorasEstimadas() { return horasEstimadas; }
    public void setHorasEstimadas(BigDecimal horasEstimadas) { this.horasEstimadas = horasEstimadas; }

    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }

    public List<MaterialRequerido> getMateriales() { return materiales; }

}
