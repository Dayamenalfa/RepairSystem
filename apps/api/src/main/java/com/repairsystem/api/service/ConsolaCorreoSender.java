package com.repairsystem.api.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** No envía nada: escribe el correo en la consola. Sirve para desarrollar sin un proveedor de correo. */
public class ConsolaCorreoSender implements CorreoSender {

    private static final Logger log = LoggerFactory.getLogger(ConsolaCorreoSender.class);

    private final boolean mostrarContenido;

    /** @param mostrarContenido solo en desarrollo: en producción el contenido (códigos) no se escribe en el registro */
    public ConsolaCorreoSender(boolean mostrarContenido) {
        this.mostrarContenido = mostrarContenido;
    }

    @Override
    public void enviar(String para, String asunto, String texto) {
        if (mostrarContenido) {
            log.info("[CORREO SIMULADO] Para: {} | Asunto: {}\n{}", para, asunto, texto);
        } else {
            log.warn("No hay proveedor de correo configurado: no se envió \"{}\" a {}", asunto, para);
        }
    }
}
