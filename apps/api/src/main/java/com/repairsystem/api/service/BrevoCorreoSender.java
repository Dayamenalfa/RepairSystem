package com.repairsystem.api.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Envía correos con la API HTTP de Brevo (plan gratuito). Se usa HTTP y no SMTP porque los servicios de
 * alojamiento gratuitos suelen bloquear los puertos de correo. El envío va en un hilo aparte para que la
 * respuesta al usuario no dependa de la velocidad del proveedor.
 */
public class BrevoCorreoSender implements CorreoSender {

    private static final Logger log = LoggerFactory.getLogger(BrevoCorreoSender.class);
    private static final URI URL = URI.create("https://api.brevo.com/v3/smtp/email");

    private final String apiKey;
    private final String remitenteCorreo;
    private final String remitenteNombre;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ExecutorService hilo = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "envio-correo");
        t.setDaemon(true);
        return t;
    });

    public BrevoCorreoSender(String apiKey, String remitenteCorreo, String remitenteNombre) {
        this.apiKey = apiKey;
        this.remitenteCorreo = remitenteCorreo;
        this.remitenteNombre = remitenteNombre;
    }

    @Override
    public void enviar(String para, String asunto, String texto) {
        String cuerpo = cuerpoJson(remitenteNombre, remitenteCorreo, para, asunto, texto);
        hilo.submit(() -> {
            try {
                HttpRequest peticion = HttpRequest.newBuilder(URL)
                        .timeout(Duration.ofSeconds(15))
                        .header("api-key", apiKey)
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(cuerpo, StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
                if (respuesta.statusCode() >= 300) {
                    log.warn("Brevo rechazó el correo (HTTP {}): {}", respuesta.statusCode(), respuesta.body());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.warn("No se pudo enviar el correo: {}", e.toString());
            }
        });
    }

    static String cuerpoJson(String nombreRemitente, String correoRemitente, String para, String asunto, String texto) {
        return "{\"sender\":{\"name\":" + texto(nombreRemitente) + ",\"email\":" + texto(correoRemitente) + "},"
                + "\"to\":[{\"email\":" + texto(para) + "}],"
                + "\"subject\":" + texto(asunto) + ",\"textContent\":" + texto(texto) + "}";
    }

    /** Texto como cadena JSON válida (con comillas y escapes). */
    static String texto(String valor) {
        StringBuilder sb = new StringBuilder("\"");
        for (char c : valor.toCharArray()) {
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }
}
