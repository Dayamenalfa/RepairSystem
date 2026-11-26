package com.repairsystem.api.service;

import com.repairsystem.api.domain.CategoriaTienda;
import com.repairsystem.api.domain.EnlaceTienda;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.presentation.dto.TiendaDtos.EnlaceTiendaRequest;
import com.repairsystem.api.presentation.dto.TiendaDtos.EnlaceTiendaResponse;
import com.repairsystem.api.presentation.dto.TiendaDtos.MarcaTiendaResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.EnlaceTiendaRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Enlaces de la tienda recomendada, agrupados por marca de dispositivo (RF-014). */
@Service
public class TiendaService {

    private final EnlaceTiendaRepository enlaces;
    private final TecnicoRepository tecnicos;

    public TiendaService(EnlaceTiendaRepository enlaces, TecnicoRepository tecnicos) {
        this.enlaces = enlaces;
        this.tecnicos = tecnicos;
    }

    /** Marcas con enlaces activos y cuántos tiene cada una. "Samsung" y "samsung" cuentan como la misma. */
    @Transactional(readOnly = true)
    public List<MarcaTiendaResponse> marcas() {
        Map<String, String> nombres = new LinkedHashMap<>();
        Map<String, Long> cuenta = new LinkedHashMap<>();
        for (EnlaceTienda e : enlaces.findByActivoTrueOrderByMarcaAscNombreAsc()) {
            String clave = normalizar(e.getMarca());
            nombres.putIfAbsent(clave, e.getMarca());
            cuenta.merge(clave, 1L, Long::sum);
        }
        return nombres.entrySet().stream()
                .map(en -> new MarcaTiendaResponse(en.getValue(), cuenta.get(en.getKey())))
                .sorted((a, b) -> a.marca().compareToIgnoreCase(b.marca()))
                .toList();
    }

    /**
     * Todos los filtros son opcionales. Con {@code modelo} salen los enlaces de ese modelo y los generales de la
     * marca (los que no tienen modelo). {@code q} busca en nombre, marca, modelo y tienda.
     */
    @Transactional(readOnly = true)
    public List<EnlaceTiendaResponse> buscar(String marca, String modelo, CategoriaTienda categoria, String q) {
        String marcaN = normalizar(marca);
        String modeloN = normalizar(modelo);
        String qN = normalizar(q);
        return enlaces.findByActivoTrueOrderByMarcaAscNombreAsc().stream()
                .filter(e -> marcaN.isEmpty() || normalizar(e.getMarca()).equals(marcaN))
                .filter(e -> modeloN.isEmpty() || e.getModelo() == null || normalizar(e.getModelo()).equals(modeloN))
                .filter(e -> categoria == null || e.getCategoria() == categoria)
                .filter(e -> qN.isEmpty() || contiene(e, qN))
                .map(EnlaceTiendaResponse::de)
                .toList();
    }

    @Transactional
    public EnlaceTiendaResponse crear(AuthenticatedUser usuario, EnlaceTiendaRequest r) {
        Tecnico tecnico = tecnicos.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de técnico"));
        EnlaceTienda e = new EnlaceTienda();
        e.setTecnico(tecnico);
        e.setActivo(true);
        aplicar(e, r);
        return EnlaceTiendaResponse.de(enlaces.save(e));
    }

    @Transactional
    public EnlaceTiendaResponse actualizar(Long id, EnlaceTiendaRequest r) {
        EnlaceTienda e = activo(id);
        aplicar(e, r);
        return EnlaceTiendaResponse.de(e);
    }

    /** Borrar solo lo desactiva. */
    @Transactional
    public void eliminar(Long id) {
        activo(id).setActivo(false);
    }

    private EnlaceTienda activo(Long id) {
        return enlaces.findById(id)
                .filter(EnlaceTienda::isActivo)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enlace no encontrado"));
    }

    private static void aplicar(EnlaceTienda e, EnlaceTiendaRequest r) {
        e.setMarca(r.marca().trim());
        e.setModelo(r.modelo() == null || r.modelo().isBlank() ? null : r.modelo().trim());
        e.setCategoria(r.categoria());
        e.setNombre(r.nombre().trim());
        e.setUrl(r.url().trim());
        e.setTienda(r.tienda().trim());
    }

    private static boolean contiene(EnlaceTienda e, String q) {
        return normalizar(e.getNombre()).contains(q)
                || normalizar(e.getMarca()).contains(q)
                || normalizar(e.getModelo()).contains(q)
                || normalizar(e.getTienda()).contains(q);
    }

    private static String normalizar(String texto) {
        return texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
    }
}
