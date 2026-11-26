-- Archivos subidos (fotos de órdenes y certificados) cuando se guardan en la base de datos.
-- En producción el disco del servidor se borra al reiniciar; la base de datos no.
CREATE TABLE archivo_almacenado (
    ruta           VARCHAR(500) PRIMARY KEY,
    contenido      BYTEA       NOT NULL,
    fecha_creacion TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
