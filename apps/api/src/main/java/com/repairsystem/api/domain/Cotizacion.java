package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

/** Cotización que el cliente solicita y aprueba o rechaza (RF-009). Solo una aprobada genera la orden. */
@Entity
@Table(name = "cotizacion")
public class Cotizacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "dispositivo_id", nullable = true)
    private Dispositivo dispositivo;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "servicio_id", nullable = true)
    private ServicioCatalogo servicio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoDispositivo tipoDispositivo;

    @Column(nullable = false, length = 50)
    private String marca;

    @Column(nullable = false, length = 80)
    private String modelo;

    @Column(nullable = false, length = 150)
    private String problema;

    @Column(length = 500)
    private String descripcion;

    @Column(nullable = false)
    private BigDecimal costoMateriales;

    @Column(nullable = false)
    private BigDecimal costoManoObra;

    @Column(nullable = false)
    private BigDecimal margenPorcentaje;

    @Column(nullable = false)
    private BigDecimal total;

    @Column(nullable = false)
    private BigDecimal horasEstimadas;

    private Instant fechaEntregaEstimada;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private EstadoCotizacion estado;

    private Instant vigenteHasta;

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

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Dispositivo getDispositivo() { return dispositivo; }
    public void setDispositivo(Dispositivo dispositivo) { this.dispositivo = dispositivo; }

    public ServicioCatalogo getServicio() { return servicio; }
    public void setServicio(ServicioCatalogo servicio) { this.servicio = servicio; }

    public TipoDispositivo getTipoDispositivo() { return tipoDispositivo; }
    public void setTipoDispositivo(TipoDispositivo tipoDispositivo) { this.tipoDispositivo = tipoDispositivo; }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }

    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }

    public String getProblema() { return problema; }
    public void setProblema(String problema) { this.problema = problema; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public BigDecimal getCostoMateriales() { return costoMateriales; }
    public void setCostoMateriales(BigDecimal costoMateriales) { this.costoMateriales = costoMateriales; }

    public BigDecimal getCostoManoObra() { return costoManoObra; }
    public void setCostoManoObra(BigDecimal costoManoObra) { this.costoManoObra = costoManoObra; }

    public BigDecimal getMargenPorcentaje() { return margenPorcentaje; }
    public void setMargenPorcentaje(BigDecimal margenPorcentaje) { this.margenPorcentaje = margenPorcentaje; }

    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }

    public BigDecimal getHorasEstimadas() { return horasEstimadas; }
    public void setHorasEstimadas(BigDecimal horasEstimadas) { this.horasEstimadas = horasEstimadas; }

    public Instant getFechaEntregaEstimada() { return fechaEntregaEstimada; }
    public void setFechaEntregaEstimada(Instant fechaEntregaEstimada) { this.fechaEntregaEstimada = fechaEntregaEstimada; }

    public EstadoCotizacion getEstado() { return estado; }
    public void setEstado(EstadoCotizacion estado) { this.estado = estado; }

    public Instant getVigenteHasta() { return vigenteHasta; }
    public void setVigenteHasta(Instant vigenteHasta) { this.vigenteHasta = vigenteHasta; }

    public Instant getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(Instant fechaCreacion) { this.fechaCreacion = fechaCreacion; }

}
