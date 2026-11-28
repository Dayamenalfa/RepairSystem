package com.repairsystem.api.service;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.Dispositivo;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.presentation.dto.DispositivoDtos.DispositivoRequest;
import com.repairsystem.api.presentation.dto.DispositivoDtos.DispositivoResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ClienteRepository;
import com.repairsystem.api.repository.DispositivoRepository;
import com.repairsystem.api.repository.OrdenReparacionRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Dispositivos de los clientes (RF-005). */
@Service
public class DispositivoService {

    private final DispositivoRepository dispositivos;
    private final ClienteRepository clientes;
    private final OrdenReparacionRepository ordenes;

    public DispositivoService(
            DispositivoRepository dispositivos, ClienteRepository clientes, OrdenReparacionRepository ordenes) {
        this.dispositivos = dispositivos;
        this.clientes = clientes;
        this.ordenes = ordenes;
    }

    /** Cliente: los suyos. Técnico: los del cliente indicado (clienteId obligatorio). */
    @Transactional(readOnly = true)
    public List<DispositivoResponse> listar(AuthenticatedUser usuario, Long clienteId) {
        Long id;
        if (usuario.rol() == Rol.CLIENTE) {
            id = clienteDe(usuario).getId();
        } else {
            if (clienteId == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Indica el cliente (clienteId)");
            }
            id = clienteId;
        }
        return dispositivos.findByClienteIdAndActivoTrueOrderByIdDesc(id).stream()
                .map(DispositivoResponse::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public DispositivoResponse obtener(AuthenticatedUser usuario, Long id) {
        return DispositivoResponse.de(buscarVisible(usuario, id));
    }

    @Transactional
    public DispositivoResponse crear(AuthenticatedUser usuario, DispositivoRequest r) {
        Cliente cliente = clienteDe(usuario);
        String serial = normalizarSerial(r.serial());
        if (serial != null && dispositivos.existsBySerial(serial)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe un dispositivo con ese serial");
        }
        Dispositivo d = new Dispositivo();
        d.setCliente(cliente);
        d.setActivo(true);
        aplicar(d, r, serial);
        return DispositivoResponse.de(dispositivos.save(d));
    }

    @Transactional
    public DispositivoResponse actualizar(AuthenticatedUser usuario, Long id, DispositivoRequest r) {
        Dispositivo d = propio(usuario, id);
        String serial = normalizarSerial(r.serial());
        if (serial != null && dispositivos.existsBySerialAndIdNot(serial, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe un dispositivo con ese serial");
        }
        aplicar(d, r, serial);
        return DispositivoResponse.de(d);
    }

    @Transactional
    public void eliminar(AuthenticatedUser usuario, Long id) {
        Dispositivo d = propio(usuario, id);
        if (ordenes.existsByDispositivoId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "No se puede eliminar un dispositivo que tiene reparaciones");
        }
        dispositivos.delete(d);
    }

    private Dispositivo buscarVisible(AuthenticatedUser usuario, Long id) {
        Dispositivo d = dispositivos.findById(id).orElseThrow(DispositivoService::noEncontrado);
        if (usuario.rol() == Rol.CLIENTE && !d.getCliente().getUsuario().getId().equals(usuario.id())) {
            throw noEncontrado();
        }
        return d;
    }

    private Dispositivo propio(AuthenticatedUser usuario, Long id) {
        Dispositivo d = dispositivos.findById(id).orElseThrow(DispositivoService::noEncontrado);
        if (!d.getCliente().getUsuario().getId().equals(usuario.id())) {
            throw noEncontrado();
        }
        return d;
    }

    private Cliente clienteDe(AuthenticatedUser usuario) {
        return clientes.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de cliente"));
    }

    private static void aplicar(Dispositivo d, DispositivoRequest r, String serial) {
        d.setTipo(r.tipo());
        d.setMarca(r.marca().trim());
        d.setModelo(r.modelo().trim());
        d.setSerial(serial);
        d.setDescripcion(r.descripcion() == null || r.descripcion().isBlank() ? null : r.descripcion().trim());
    }

    private static String normalizarSerial(String serial) {
        return serial == null || serial.isBlank() ? null : serial.trim();
    }

    private static ApiException noEncontrado() {
        return new ApiException(HttpStatus.NOT_FOUND, "Dispositivo no encontrado");
    }
}
