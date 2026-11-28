package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** Conversación entre el técnico del taller y un cliente. Hay una sola por cliente (D-11). */
@Entity
@Table(name = "conversacion")
public class Conversacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false, unique = true)
    private Cliente cliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tecnico_id", nullable = false)
    private Tecnico tecnico;

    private Instant ultimoMensajeFecha;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Tecnico getTecnico() { return tecnico; }
    public void setTecnico(Tecnico tecnico) { this.tecnico = tecnico; }

    public Instant getUltimoMensajeFecha() { return ultimoMensajeFecha; }
    public void setUltimoMensajeFecha(Instant ultimoMensajeFecha) { this.ultimoMensajeFecha = ultimoMensajeFecha; }
}
