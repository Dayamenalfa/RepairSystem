package com.repairsystem.api.domain;

import jakarta.persistence.*;
import java.time.Instant;

/** Noticia o promoción que el técnico publica para sus clientes (RF-013). Borrar la desactiva. */
@Entity
@Table(name = "noticia")
public class Noticia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tecnico_id", nullable = false)
    private Tecnico tecnico;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, length = 1000)
    private String texto;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoNoticia tipo = TipoNoticia.NOVEDAD;

    @Column(length = 500)
    private String enlace;

    @Column(length = 500)
    private String imagenUrl;

    @Column(nullable = false)
    private Instant publicadaDesde;

    private Instant vigenteHasta;

    @Column(nullable = false)
    private boolean activa = true;

    @PrePersist
    void alCrear() {
        if (publicadaDesde == null) {
            publicadaDesde = Instant.now();
        }
    }

    /** Visible para los clientes: activa, ya publicada y dentro de su vigencia. */
    public boolean estaVigente(Instant ahora) {
        return activa
                && !publicadaDesde.isAfter(ahora)
                && (vigenteHasta == null || vigenteHasta.isAfter(ahora));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Tecnico getTecnico() { return tecnico; }
    public void setTecnico(Tecnico tecnico) { this.tecnico = tecnico; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getTexto() { return texto; }
    public void setTexto(String texto) { this.texto = texto; }

    public TipoNoticia getTipo() { return tipo; }
    public void setTipo(TipoNoticia tipo) { this.tipo = tipo; }

    public String getEnlace() { return enlace; }
    public void setEnlace(String enlace) { this.enlace = enlace; }

    public String getImagenUrl() { return imagenUrl; }
    public void setImagenUrl(String imagenUrl) { this.imagenUrl = imagenUrl; }

    public Instant getPublicadaDesde() { return publicadaDesde; }
    public void setPublicadaDesde(Instant publicadaDesde) { this.publicadaDesde = publicadaDesde; }

    public Instant getVigenteHasta() { return vigenteHasta; }
    public void setVigenteHasta(Instant vigenteHasta) { this.vigenteHasta = vigenteHasta; }

    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
}
