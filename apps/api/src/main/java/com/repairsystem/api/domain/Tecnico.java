package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "tecnico")
public class Tecnico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false, length = 20, unique = true)
    private String documento;

    @Column(nullable = false, length = 15)
    private String telefono;

    @Column(length = 100)
    private String especialidad;

    @Column(nullable = false, length = 120)
    private String nombreTaller;

    @Column(length = 200)
    private String direccionTaller;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Verificacion verificacion;

    @Column(length = 300)
    private String motivoRechazo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verificado_por")
    private Usuario verificadoPor;

    private Instant fechaVerificacion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getDocumento() { return documento; }
    public void setDocumento(String documento) { this.documento = documento; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getEspecialidad() { return especialidad; }
    public void setEspecialidad(String especialidad) { this.especialidad = especialidad; }

    public String getNombreTaller() { return nombreTaller; }
    public void setNombreTaller(String nombreTaller) { this.nombreTaller = nombreTaller; }

    public String getDireccionTaller() { return direccionTaller; }
    public void setDireccionTaller(String direccionTaller) { this.direccionTaller = direccionTaller; }

    public Verificacion getVerificacion() { return verificacion; }
    public void setVerificacion(Verificacion verificacion) { this.verificacion = verificacion; }

    public String getMotivoRechazo() { return motivoRechazo; }
    public void setMotivoRechazo(String motivoRechazo) { this.motivoRechazo = motivoRechazo; }

    public Usuario getVerificadoPor() { return verificadoPor; }
    public void setVerificadoPor(Usuario verificadoPor) { this.verificadoPor = verificadoPor; }

    public Instant getFechaVerificacion() { return fechaVerificacion; }
    public void setFechaVerificacion(Instant fechaVerificacion) { this.fechaVerificacion = fechaVerificacion; }

}
