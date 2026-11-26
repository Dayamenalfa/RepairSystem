package com.repairsystem.api.service;

/**
 * Envío de correos. En desarrollo el mensaje se escribe en la consola; en producción sale por un proveedor
 * (ver {@code app.mail.*}). Un fallo de envío nunca debe tumbar la petición: se anota en el registro.
 */
public interface CorreoSender {

    void enviar(String para, String asunto, String texto);
}
