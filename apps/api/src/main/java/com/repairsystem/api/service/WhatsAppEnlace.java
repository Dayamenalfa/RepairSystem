package com.repairsystem.api.service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** Arma enlaces wa.me (D-07): abren WhatsApp con el mensaje ya escrito, sin usar la API de pago. */
public final class WhatsAppEnlace {

    private static final int MIN_DIGITOS = 7;

    private WhatsAppEnlace() {
    }

    /** Deja solo los dígitos del número (con indicativo de país, sin "+"). Devuelve null si no parece un número. */
    public static String soloDigitos(String numero) {
        if (numero == null) {
            return null;
        }
        String digitos = numero.replaceAll("\\D", "");
        return digitos.length() >= MIN_DIGITOS ? digitos : null;
    }

    /** @throws IllegalArgumentException si el número no es válido */
    public static String url(String numero, String mensaje) {
        String digitos = soloDigitos(numero);
        if (digitos == null) {
            throw new IllegalArgumentException("Número de WhatsApp no válido");
        }
        // URLEncoder usa "+" para el espacio; en wa.me debe ir como %20.
        String texto = URLEncoder.encode(mensaje, StandardCharsets.UTF_8).replace("+", "%20");
        return "https://wa.me/" + digitos + "?text=" + texto;
    }
}
