package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** Mensaje de texto dentro de una conversación. {@code remitenteRol} es CLIENTE o TECNICO. */
@Entity
@Table(name = "mensaje")
public class Mensaje {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversacion_id", nullable = false)
    private Conversacion conversacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Rol remitenteRol;

    @Column(nullable = false, length = 2000)
    private String texto;

    @Column(nullable = false)
    private Instant fecha;

    @Column(nullable = false)
    private boolean leido;

    @PrePersist
    void alCrear() {
        if (fecha == null) {
            fecha = Instant.now();
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Conversacion getConversacion() { return conversacion; }
    public void setConversacion(Conversacion conversacion) { this.conversacion = conversacion; }

    public Rol getRemitenteRol() { return remitenteRol; }
    public void setRemitenteRol(Rol remitenteRol) { this.remitenteRol = remitenteRol; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }

    public Instant getFecha() { return fecha; }
    public void setFecha(Instant fecha) { this.fecha = fecha; }

    public boolean isLeido() { return leido; }
    public void setLeido(boolean leido) { this.leido = leido; }
}
