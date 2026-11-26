package com.repairsystem.api.config;

import com.repairsystem.api.service.AlmacenArchivos;
import com.repairsystem.api.service.AlmacenBaseDeDatos;
import com.repairsystem.api.service.AlmacenDisco;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/** {@code app.storage.type=disk} (desarrollo) guarda en una carpeta; {@code db} (producción) guarda en PostgreSQL. */
@Configuration
public class AlmacenConfig {

    @Bean
    public AlmacenArchivos almacenArchivos(
            @Value("${app.storage.type:disk}") String tipo,
            @Value("${app.storage.dir}") String directorio,
            JdbcTemplate jdbc) {
        return switch (tipo.trim().toLowerCase()) {
            case "db" -> new AlmacenBaseDeDatos(jdbc);
            case "disk" -> new AlmacenDisco(directorio);
            default -> throw new IllegalStateException("app.storage.type debe ser 'disk' o 'db', no '" + tipo + "'");
        };
    }
}
