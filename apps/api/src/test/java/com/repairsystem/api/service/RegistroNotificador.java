package com.repairsystem.api.service;

import com.repairsystem.api.domain.TipoNotificacion;
import java.util.ArrayList;
import java.util.List;

/** Notificador falso para las pruebas: anota cada aviso en lugar de guardarlo. */
final class RegistroNotificador implements Notificador {

    enum Destino { USUARIO, TECNICOS, CLIENTES }

    record Aviso(Destino destino, Long usuarioId, TipoNotificacion tipo, String titulo, String mensaje, String enlace) {
    }

    final List<Aviso> avisos = new ArrayList<>();

    @Override
    public void aUsuario(Long usuarioId, TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno) {
        avisos.add(new Aviso(Destino.USUARIO, usuarioId, tipo, titulo, mensaje, enlaceInterno));
    }

    @Override
    public void aTecnicos(TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno) {
        avisos.add(new Aviso(Destino.TECNICOS, null, tipo, titulo, mensaje, enlaceInterno));
    }

    @Override
    public void aClientes(TipoNotificacion tipo, String titulo, String mensaje, String enlaceInterno) {
        avisos.add(new Aviso(Destino.CLIENTES, null, tipo, titulo, mensaje, enlaceInterno));
    }

    /** Los avisos de un tipo. */
    List<Aviso> de(TipoNotificacion tipo) {
        return avisos.stream().filter(a -> a.tipo() == tipo).toList();
    }
}
