package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalTime;

/** Tarifa, margen, horario y datos de contacto del taller (RF-008). Una fila por técnico. */
@Entity
@Table(name = "configuracion_taller")
public class ConfiguracionTaller {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tecnico_id", nullable = false)
    private Tecnico tecnico;

    @Column(nullable = false)
    private BigDecimal tarifaHora;

    @Column(nullable = false)
    private BigDecimal margenPorcentaje;

    @Column(nullable = false)
    private BigDecimal horasPorDia;

    /** Días separados por coma, por ejemplo "LUN,MAR,MIE,JUE,VIE". */
    @Column(nullable = false, length = 40)
    private String diasLaborales;

    @Column(nullable = false)
    private LocalTime horaInicio;

    @Column(nullable = false)
    private LocalTime horaFin;

    @Column(length = 20)
    private String telefonoWhatsapp;

    @Column(length = 80)
    private String mensajeriaNombre;

    @Column(length = 20)
    private String mensajeriaWhatsapp;

    @Column(nullable = false)
    private int garantiaDiasPorDefecto;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Tecnico getTecnico() { return tecnico; }
    public void setTecnico(Tecnico tecnico) { this.tecnico = tecnico; }

    public BigDecimal getTarifaHora() { return tarifaHora; }
    public void setTarifaHora(BigDecimal tarifaHora) { this.tarifaHora = tarifaHora; }

    public BigDecimal getMargenPorcentaje() { return margenPorcentaje; }
    public void setMargenPorcentaje(BigDecimal margenPorcentaje) { this.margenPorcentaje = margenPorcentaje; }

    public BigDecimal getHorasPorDia() { return horasPorDia; }
    public void setHorasPorDia(BigDecimal horasPorDia) { this.horasPorDia = horasPorDia; }

    public String getDiasLaborales() { return diasLaborales; }
    public void setDiasLaborales(String diasLaborales) { this.diasLaborales = diasLaborales; }

    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }

    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }

    public String getTelefonoWhatsapp() { return telefonoWhatsapp; }
    public void setTelefonoWhatsapp(String telefonoWhatsapp) { this.telefonoWhatsapp = telefonoWhatsapp; }

    public String getMensajeriaNombre() { return mensajeriaNombre; }
    public void setMensajeriaNombre(String mensajeriaNombre) { this.mensajeriaNombre = mensajeriaNombre; }

    public String getMensajeriaWhatsapp() { return mensajeriaWhatsapp; }
    public void setMensajeriaWhatsapp(String mensajeriaWhatsapp) { this.mensajeriaWhatsapp = mensajeriaWhatsapp; }

    public int getGarantiaDiasPorDefecto() { return garantiaDiasPorDefecto; }
    public void setGarantiaDiasPorDefecto(int garantiaDiasPorDefecto) { this.garantiaDiasPorDefecto = garantiaDiasPorDefecto; }

}
