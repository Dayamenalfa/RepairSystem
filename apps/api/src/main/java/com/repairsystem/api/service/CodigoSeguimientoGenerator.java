package com.repairsystem.api.service;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/** Genera códigos de seguimiento aleatorios (sin letras ni números que se confunden: 0/O, 1/I/L). */
@Component
public class CodigoSeguimientoGenerator {

    public static final String ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    public static final int LONGITUD = 10;

    private final SecureRandom azar = new SecureRandom();

    public String generar() {
        StringBuilder sb = new StringBuilder(LONGITUD);
        for (int i = 0; i < LONGITUD; i++) {
            sb.append(ALFABETO.charAt(azar.nextInt(ALFABETO.length())));
        }
        return sb.toString();
    }
}
