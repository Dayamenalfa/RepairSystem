package com.repairsystem.api.service;

import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;

/** Guarda los archivos en la tabla {@code archivo_almacenado} de PostgreSQL. No se pierden al reiniciar el servidor. */
public class AlmacenBaseDeDatos implements AlmacenArchivos {

    private final JdbcTemplate jdbc;

    public AlmacenBaseDeDatos(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void guardar(String ruta, byte[] contenido) {
        jdbc.update("INSERT INTO archivo_almacenado (ruta, contenido) VALUES (?, ?)", ruta, contenido);
    }

    @Override
    public Optional<byte[]> leer(String ruta) {
        return jdbc.query("SELECT contenido FROM archivo_almacenado WHERE ruta = ?", (rs, fila) -> rs.getBytes(1), ruta)
                .stream()
                .findFirst();
    }
}
