package com.repairsystem.api.service;

import com.repairsystem.api.presentation.dto.DispositivoDtos.ClienteResumen;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.repository.ClienteRepository;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consulta de clientes para que el técnico registre recepciones. */
@Service
public class ClienteService {

    private final ClienteRepository clientes;

    public ClienteService(ClienteRepository clientes) {
        this.clientes = clientes;
    }

    @Transactional(readOnly = true)
    public PageResponse<ClienteResumen> buscar(String q, int page, int size) {
        String patron = "%" + (q == null ? "" : q.trim().toLowerCase(Locale.ROOT)) + "%";
        var paginacion = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100));
        return PageResponse.de(clientes.buscar(patron, paginacion), c -> new ClienteResumen(
                c.getId(),
                c.getUsuario().getNombres(),
                c.getUsuario().getApellidos(),
                c.getDocumento(),
                c.getTelefono(),
                c.getUsuario().getEmail()));
    }
}
