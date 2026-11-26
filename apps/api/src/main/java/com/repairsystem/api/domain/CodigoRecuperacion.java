package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** Código de 6 dígitos para recuperar la contraseña. Solo se guarda su hash. */
@Entity
@Table(name = "codigo_recuperacion")
public class CodigoRecuperacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private String codigoHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoCodigo estado = EstadoCodigo.PENDIENTE;

    @Column(nullable = false)
    private Instant fechaExpiracion;

    private Instant fechaUso;

    @Column(nullable = false)
    private Instant fechaCreacion;

    @Column(nullable = false)
    private int intentos;

    @PrePersist
    void alCrear() {
        if (fechaCreacion == null) {
            fechaCreacion = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }

    public String getCodigoHash() { return codigoHash; }
    public void setCodigoHash(String codigoHash) { this.codigoHash = codigoHash; }

    public EstadoCodigo getEstado() { return estado; }
    public void setEstado(EstadoCodigo estado) { this.estado = estado; }

    public Instant getFechaExpiracion() { return fechaExpiracion; }
    public void setFechaExpiracion(Instant fechaExpiracion) { this.fechaExpiracion = fechaExpiracion; }

    public Instant getFechaUso() { return fechaUso; }
    public void setFechaUso(Instant fechaUso) { this.fechaUso = fechaUso; }

    public Instant getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(Instant fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public int getIntentos() { return intentos; }
    public void setIntentos(int intentos) { this.intentos = intentos; }
}
