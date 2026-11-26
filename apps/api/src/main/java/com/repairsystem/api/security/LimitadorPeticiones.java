package com.repairsystem.api.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limita cuántas peticiones puede hacer cada dirección en una ventana de tiempo (ventana fija, en memoria).
 * Frena a quien prueba contraseñas o códigos sin parar. Con un máximo de 0 no limita nada.
 */
public class LimitadorPeticiones {

    private static final int LIMITE_DE_ENTRADAS = 10_000;

    private record Ventana(Instant inicio, int cuenta) {
    }

    private final int maximo;
    private final Duration duracion;
    private final Clock reloj;
    private final int limiteDeEntradas;
    private final ConcurrentHashMap<String, Ventana> ventanas = new ConcurrentHashMap<>();

    public LimitadorPeticiones(int maximo, Duration duracion) {
        this(maximo, duracion, Clock.systemUTC());
    }

    public LimitadorPeticiones(int maximo, Duration duracion, Clock reloj) {
        this(maximo, duracion, reloj, LIMITE_DE_ENTRADAS);
    }

    LimitadorPeticiones(int maximo, Duration duracion, Clock reloj, int limiteDeEntradas) {
        this.maximo = maximo;
        this.duracion = duracion;
        this.reloj = reloj;
        this.limiteDeEntradas = limiteDeEntradas;
    }

    /** {@code true} si la petición puede seguir; {@code false} si esa dirección ya llegó al máximo. */
    public boolean permitir(String clave) {
        if (maximo <= 0) {
            return true;
        }
        Instant ahora = reloj.instant();
        if (ventanas.size() > limiteDeEntradas) {
            ventanas.values().removeIf(v -> !v.inicio().plus(duracion).isAfter(ahora));
        }
        Ventana actual = ventanas.merge(clave, new Ventana(ahora, 1), (anterior, nueva) ->
                anterior.inicio().plus(duracion).isAfter(ahora)
                        ? new Ventana(anterior.inicio(), anterior.cuenta() + 1)
                        : nueva);
        return actual.cuenta() <= maximo;
    }

    public long segundosDeEspera() {
        return duracion.toSeconds();
    }
}
