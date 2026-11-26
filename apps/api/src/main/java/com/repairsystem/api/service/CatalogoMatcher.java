package com.repairsystem.api.service;

import com.repairsystem.api.domain.ServicioCatalogo;
import com.repairsystem.api.domain.TipoDispositivo;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Busca en el catálogo el servicio que corresponde a lo que pidió el cliente. Función pura. */
public final class CatalogoMatcher {

    private CatalogoMatcher() {
    }

    /**
     * Coincide por tipo, marca y problema, sin distinguir mayúsculas ni tildes. Si hay un servicio para el
     * modelo exacto se prefiere sobre el que vale para cualquier modelo de la marca.
     */
    public static Optional<ServicioCatalogo> buscar(
            List<ServicioCatalogo> activos, TipoDispositivo tipo, String marca, String modelo, String problema) {
        String m = normalizar(marca);
        String mo = normalizar(modelo);
        String p = normalizar(problema);
        ServicioCatalogo generico = null;
        for (ServicioCatalogo s : activos) {
            if (!s.isActivo() || s.getTipoDispositivo() != tipo
                    || !normalizar(s.getMarca()).equals(m) || !normalizar(s.getProblema()).equals(p)) {
                continue;
            }
            String modeloServicio = normalizar(s.getModelo());
            if (modeloServicio.equals(mo) && !modeloServicio.isEmpty()) {
                return Optional.of(s);
            }
            if (modeloServicio.isEmpty() && generico == null) {
                generico = s;
            }
        }
        return Optional.ofNullable(generico);
    }

    /** Minúsculas, sin tildes y sin espacios sobrantes. Un valor nulo equivale a vacío. */
    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return sinTildes.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
