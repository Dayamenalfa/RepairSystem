package com.repairsystem.api.config;

import com.repairsystem.api.service.BrevoCorreoSender;
import com.repairsystem.api.service.ConsolaCorreoSender;
import com.repairsystem.api.service.CorreoSender;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Elige cómo salen los correos: con Brevo si hay llave configurada y, si no, a la consola. */
@Configuration
public class CorreoConfig {

    @Bean
    public CorreoSender correoSender(
            @Value("${app.mail.api-key:}") String apiKey,
            @Value("${app.mail.from-email:}") String remitenteCorreo,
            @Value("${app.mail.from-name:RepairSystem}") String remitenteNombre,
            @Value("${app.mail.log-body:false}") boolean mostrarContenido) {
        if (apiKey.isBlank() || remitenteCorreo.isBlank()) {
            return new ConsolaCorreoSender(mostrarContenido);
        }
        return new BrevoCorreoSender(apiKey, remitenteCorreo, remitenteNombre);
    }
}
