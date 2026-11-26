package com.repairsystem.api.service;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.EstadoOrden;
import com.repairsystem.api.domain.OrdenReparacion;
import com.repairsystem.api.domain.Prioridad;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoDispositivo;
import com.repairsystem.api.domain.Usuario;
import java.math.BigDecimal;
import java.time.Instant;

/** Objetos de dominio listos para las pruebas de servicios. */
final class TestDatos {

    private TestDatos() {
    }

    static Cliente cliente(long id, long usuarioId) {
        Usuario u = new Usuario();
        u.setId(usuarioId);
        u.setNombres("Carlos");
        u.setApellidos("Demo");
        Cliente c = new Cliente();
        c.setId(id);
        c.setUsuario(u);
        c.setTelefono("3001234567");
        return c;
    }

    static OrdenReparacion orden(long id, Cliente cliente, EstadoOrden estado, Prioridad prioridad, String horas) {
        Dispositivo d = new Dispositivo();
        d.setId(id * 10);
        d.setCliente(cliente);
        d.setTipo(TipoDispositivo.CELULAR);
        d.setMarca("Samsung");
        d.setModelo("Galaxy A54");
        d.setActivo(true);
        Tecnico t = new Tecnico();
        t.setId(1L);
        OrdenReparacion o = new OrdenReparacion();
        o.setId(id);
        o.setCodigoSeguimiento("RS-" + id);
        o.setDispositivo(d);
        o.setTecnico(t);
        o.setFallaReportada("No enciende");
        o.setEstado(estado);
        o.setPrioridad(prioridad);
        o.setHorasEstimadas(new BigDecimal(horas));
        o.setCostoManoObra(BigDecimal.ZERO);
        o.setFechaIngreso(Instant.parse("2026-11-20T15:00:00Z").plusSeconds(id));
        return o;
    }
}
