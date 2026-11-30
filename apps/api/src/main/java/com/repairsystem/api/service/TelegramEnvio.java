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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Envía mensajes de Telegram con la API HTTP de los bots. Sin {@code app.telegram.bot-token} no hace nada.
 * El envío va en un hilo aparte y un fallo solo se anota en el registro: nunca tumba la petición del usuario.
 */
@Component
public class TelegramEnvio {

    private static final Logger log = LoggerFactory.getLogger(TelegramEnvio.class);

    private final String token;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final ExecutorService hilo = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "envio-telegram");
        t.setDaemon(true);
        return t;
    });

    public TelegramEnvio(@Value("${app.telegram.bot-token:}") String token) {
        this.token = token == null ? "" : token.trim();
    }

    /** Si hay un bot configurado. */
    public boolean disponible() {
        return !token.isEmpty();
    }

    public void enviar(String chatId, String texto) {
        if (!disponible() || chatId == null || chatId.isBlank()) {
            return;
        }
        String cuerpo = "{\"chat_id\":" + BrevoCorreoSender.texto(chatId.trim())
                + ",\"text\":" + BrevoCorreoSender.texto(texto) + "}";
        URI url = URI.create("https://api.telegram.org/bot" + token + "/sendMessage");
        hilo.submit(() -> {
            try {
                HttpRequest peticion = HttpRequest.newBuilder(url)
                        .timeout(Duration.ofSeconds(15))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(cuerpo, StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> respuesta = http.send(peticion, HttpResponse.BodyHandlers.ofString());
                if (respuesta.statusCode() >= 300) {
                    log.warn("Telegram rechazó el mensaje (HTTP {}): {}", respuesta.statusCode(), respuesta.body());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.warn("No se pudo enviar el mensaje de Telegram: {}", e.getClass().getSimpleName());
            }
        });
    }
}
