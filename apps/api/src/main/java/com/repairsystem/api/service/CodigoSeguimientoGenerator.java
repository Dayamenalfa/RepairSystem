package com.repairsystem.api.service;

import java.security.SecureRandom;
import java.util.function.Predicate;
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

    /** Genera un código que no exista todavía. {@code yaExiste} consulta la base de datos. */
    public String generarUnico(Predicate<String> yaExiste) {
        for (int intento = 0; intento < 10; intento++) {
            String codigo = generar();
            if (!yaExiste.test(codigo)) {
                return codigo;
            }
        }
        throw new IllegalStateException("No se pudo generar un código de seguimiento único");
    }
}
