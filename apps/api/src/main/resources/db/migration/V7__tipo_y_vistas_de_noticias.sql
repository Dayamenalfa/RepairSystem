-- V7: tipo de noticia y noticias que cada usuario ya vio (RF-013)

ALTER TABLE noticia ADD COLUMN tipo VARCHAR(20) NOT NULL DEFAULT 'NOVEDAD';
ALTER TABLE noticia ADD CONSTRAINT ck_noticia_tipo CHECK (tipo IN ('PROMOCION', 'NOVEDAD', 'AVISO', 'CONSEJO'));

CREATE TABLE noticia_vista (
    usuario_id BIGINT      NOT NULL,
    noticia_id BIGINT      NOT NULL,
    fecha      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (usuario_id, noticia_id),
    CONSTRAINT fk_noticia_vista_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id) ON DELETE RESTRICT,
    CONSTRAINT fk_noticia_vista_noticia FOREIGN KEY (noticia_id) REFERENCES noticia (id) ON DELETE RESTRICT
);
