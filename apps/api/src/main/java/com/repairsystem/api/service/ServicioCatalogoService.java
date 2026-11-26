package com.repairsystem.api.service;

import com.repairsystem.api.domain.Material;
import com.repairsystem.api.domain.MaterialRequerido;
import com.repairsystem.api.domain.ServicioCatalogo;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoDispositivo;
import com.repairsystem.api.presentation.dto.ServicioDtos.MaterialRequeridoRequest;
import com.repairsystem.api.presentation.dto.ServicioDtos.MaterialRequeridoResponse;
import com.repairsystem.api.presentation.dto.ServicioDtos.OpcionesCatalogoResponse;
import com.repairsystem.api.presentation.dto.ServicioDtos.ServicioOpcion;
import com.repairsystem.api.presentation.dto.ServicioDtos.ServicioRequest;
import com.repairsystem.api.presentation.dto.ServicioDtos.ServicioResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.MaterialRepository;
import com.repairsystem.api.repository.ServicioCatalogoRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Catálogo de servicios del taller: problemas típicos con horas y materiales (RF-008). */
@Service
public class ServicioCatalogoService {

    private final ServicioCatalogoRepository servicios;
    private final MaterialRepository materiales;
    private final TecnicoRepository tecnicos;

    public ServicioCatalogoService(
            ServicioCatalogoRepository servicios, MaterialRepository materiales, TecnicoRepository tecnicos) {
        this.servicios = servicios;
        this.materiales = materiales;
        this.tecnicos = tecnicos;
    }

    @Transactional(readOnly = true)
    public List<ServicioResponse> listar(boolean incluirInactivos) {
        List<ServicioCatalogo> lista = incluirInactivos
                ? servicios.findAllByOrderByMarcaAscModeloAscProblemaAsc()
                : servicios.findByActivoTrueOrderByMarcaAscModeloAscProblemaAsc();
        return aRespuestas(lista);
    }

    @Transactional
    public ServicioResponse crear(AuthenticatedUser usuario, ServicioRequest r) {
        Tecnico tecnico = tecnicos.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de técnico"));
        ServicioCatalogo s = new ServicioCatalogo();
        s.setTecnico(tecnico);
        s.setActivo(r.activo() == null || r.activo());
        aplicar(s, r);
        return aRespuestas(List.of(servicios.save(s))).get(0);
    }

    @Transactional
    public ServicioResponse actualizar(Long id, ServicioRequest r) {
        ServicioCatalogo s = buscar(id);
        if (r.activo() != null) {
            s.setActivo(r.activo());
        }
        aplicar(s, r);
        return aRespuestas(List.of(s)).get(0);
    }

    /**
     * "Eliminar" desactiva el servicio: las cotizaciones ya hechas lo referencian, así que no se borra.
     * Se puede reactivar con PUT y {@code activo: true}.
     */
    @Transactional
    public void desactivar(Long id) {
        buscar(id).setActivo(false);
    }

    /** Opciones para el formulario de cotización del cliente, armadas con los servicios activos. */
    @Transactional(readOnly = true)
    public OpcionesCatalogoResponse opciones() {
        List<ServicioCatalogo> activos = servicios.findByActivoTrueOrderByMarcaAscModeloAscProblemaAsc();

        List<TipoDispositivo> tipos = activos.stream()
                .map(ServicioCatalogo::getTipoDispositivo).distinct().sorted().toList();

        // Una sola ortografía por marca, aunque se haya escrito distinto ("Samsung" / "samsung").
        Map<String, String> marcasPorClave = new TreeMap<>();
        Map<String, Map<String, String>> modelosPorClave = new TreeMap<>();
        Map<String, String> problemasPorClave = new TreeMap<>();
        for (ServicioCatalogo s : activos) {
            String claveMarca = CatalogoMatcher.normalizar(s.getMarca());
            marcasPorClave.putIfAbsent(claveMarca, s.getMarca().trim());
            Map<String, String> modelos = modelosPorClave.computeIfAbsent(claveMarca, k -> new TreeMap<>());
            String claveModelo = CatalogoMatcher.normalizar(s.getModelo());
            if (!claveModelo.isEmpty()) {
                modelos.putIfAbsent(claveModelo, s.getModelo().trim());
            }
            problemasPorClave.putIfAbsent(CatalogoMatcher.normalizar(s.getProblema()), s.getProblema().trim());
        }
        List<String> marcas = new ArrayList<>(marcasPorClave.values());
        Map<String, List<String>> modelosPorMarca = new LinkedHashMap<>();
        marcasPorClave.forEach((clave, nombre) ->
                modelosPorMarca.put(nombre, new ArrayList<>(modelosPorClave.get(clave).values())));

        List<ServicioOpcion> opciones = activos.stream()
                .map(s -> new ServicioOpcion(s.getId(), s.getTipoDispositivo(), s.getMarca(), s.getModelo(), s.getProblema()))
                .toList();
        return new OpcionesCatalogoResponse(
                tipos, marcas, modelosPorMarca, new ArrayList<>(problemasPorClave.values()), opciones);
    }

    // ---- auxiliares ----

    private void aplicar(ServicioCatalogo s, ServicioRequest r) {
        List<MaterialRequeridoRequest> pedidos = r.materiales() == null ? List.of() : r.materiales();
        Set<Long> ids = new HashSet<>();
        for (MaterialRequeridoRequest m : pedidos) {
            if (!ids.add(m.materialId())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Un material aparece repetido en el servicio",
                        List.of("materiales: el material " + m.materialId() + " está repetido"));
            }
        }
        if (materiales.findAllById(ids).size() != ids.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Alguno de los materiales no existe");
        }

        s.setTipoDispositivo(r.tipoDispositivo());
        s.setMarca(r.marca().trim());
        s.setModelo(r.modelo() == null || r.modelo().isBlank() ? null : r.modelo().trim());
        s.setProblema(r.problema().trim());
        s.setHorasEstimadas(r.horasEstimadas().setScale(1, RoundingMode.HALF_UP));
        s.getMateriales().clear();
        for (MaterialRequeridoRequest m : pedidos) {
            s.getMateriales().add(new MaterialRequerido(m.materialId(), m.cantidad().setScale(2, RoundingMode.HALF_UP)));
        }
    }

    private List<ServicioResponse> aRespuestas(List<ServicioCatalogo> lista) {
        Set<Long> ids = lista.stream()
                .flatMap(s -> s.getMateriales().stream())
                .map(MaterialRequerido::getMaterialId)
                .collect(Collectors.toSet());
        Map<Long, Material> inventario = materiales.findAllById(ids).stream()
                .collect(Collectors.toMap(Material::getId, Function.identity()));
        return lista.stream().map(s -> aRespuesta(s, inventario)).toList();
    }

    private static ServicioResponse aRespuesta(ServicioCatalogo s, Map<Long, Material> inventario) {
        List<MaterialRequeridoResponse> usados = s.getMateriales().stream()
                .map(r -> {
                    Material m = inventario.get(r.getMaterialId());
                    return new MaterialRequeridoResponse(
                            r.getMaterialId(), m == null ? null : m.getNombre(), r.getCantidad(),
                            m == null ? BigDecimal.ZERO : m.getCostoUnitario());
                })
                .sorted(Comparator.comparing(MaterialRequeridoResponse::materialId))
                .toList();
        BigDecimal costo = CostosServicio.materiales(s.getMateriales(), inventario);
        return new ServicioResponse(
                s.getId(), s.getTipoDispositivo(), s.getMarca(), s.getModelo(), s.getProblema(),
                s.getHorasEstimadas(), usados, costo.setScale(2, RoundingMode.HALF_UP), s.isActivo());
    }

    private ServicioCatalogo buscar(Long id) {
        return servicios.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Servicio no encontrado"));
    }
}
