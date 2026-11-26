package com.repairsystem.api.service;

import java.io.IOException;
import java.util.Optional;

/** Dónde se guardan los bytes de los archivos subidos: en disco (desarrollo) o en la base de datos (producción). */
public interface AlmacenArchivos {

    /** Guarda el contenido en la ruta indicada (por ejemplo {@code fotos/ab12.jpg}). */
    void guardar(String ruta, byte[] contenido) throws IOException;

    /** El contenido de la ruta, o vacío si no existe. */
    Optional<byte[]> leer(String ruta);
}
