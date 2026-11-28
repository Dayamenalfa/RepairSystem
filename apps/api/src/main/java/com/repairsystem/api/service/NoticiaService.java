package com.repairsystem.api.service;

import com.repairsystem.api.domain.Noticia;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.TipoNotificacion;
import com.repairsystem.api.presentation.dto.NoticiaDtos.NoticiaRequest;
import com.repairsystem.api.presentation.dto.NoticiaDtos.NoticiaResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.NoticiaRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Noticias y promociones del taller para los clientes (RF-013). */
@Service
public class NoticiaService {

    static final int MAXIMO_CLIENTE = 50;
    static final int MAXIMO_TECNICO = 100;

    private final NoticiaRepository noticias;
    private final TecnicoRepository tecnicos;
    private final Notificador notificador;

    public NoticiaService(NoticiaRepository noticias, TecnicoRepository tecnicos, Notificador notificador) {
        this.noticias = noticias;
        this.tecnicos = tecnicos;
        this.notificador = notificador;
    }

    /** El cliente ve solo las vigentes; el técnico ve todas las que no ha borrado, con el aviso de si siguen vigentes. */
    @Transactional(readOnly = true)
    public List<NoticiaResponse> listar(AuthenticatedUser usuario) {
        Instant ahora = Instant.now();
        boolean esCliente = usuario.rol() == Rol.CLIENTE;
        Set<Long> vistas = esCliente ? new HashSet<>(noticias.idsVistosPor(usuario.id())) : Set.of();
        return noticias.findByActivaTrueOrderByPublicadaDesdeDescIdDesc().stream()
                .filter(n -> !esCliente || n.estaVigente(ahora))
                .limit(esCliente ? MAXIMO_CLIENTE : MAXIMO_TECNICO)
                .map(n -> NoticiaResponse.de(n, ahora, esCliente && !vistas.contains(n.getId())))
                .toList();
    }

    /** El cliente marca una noticia como vista: deja de salir como «nueva». Repetirlo no hace nada. */
    @Transactional
    public void marcarVista(AuthenticatedUser usuario, Long id) {
        Noticia n = noticias.findById(id)
                .filter(x -> x.estaVigente(Instant.now()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Noticia no encontrada"));
        noticias.marcarVista(usuario.id(), n.getId());
    }

    /** El cliente marca como vistas todas las noticias vigentes que le salen hoy. */
    @Transactional
    public void marcarTodasVistas(AuthenticatedUser usuario) {
        Instant ahora = Instant.now();
        noticias.findByActivaTrueOrderByPublicadaDesdeDescIdDesc().stream()
                .filter(n -> n.estaVigente(ahora))
                .limit(MAXIMO_CLIENTE)
                .forEach(n -> noticias.marcarVista(usuario.id(), n.getId()));
    }

    @Transactional
    public NoticiaResponse crear(AuthenticatedUser usuario, NoticiaRequest r) {
        Instant ahora = Instant.now();
        validarVigencia(r, ahora);
        Tecnico tecnico = tecnicos.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de técnico"));
        Noticia n = new Noticia();
        n.setTecnico(tecnico);
        n.setPublicadaDesde(ahora);
        n.setActiva(true);
        aplicar(n, r);
        n = noticias.save(n);
        notificador.aClientes(TipoNotificacion.NOTICIA, "Novedad del taller: " + n.getTitulo(),
                n.getTexto(), "/cliente/inicio");
        return NoticiaResponse.de(n, ahora, false);
    }

    @Transactional
    public NoticiaResponse actualizar(Long id, NoticiaRequest r) {
        Instant ahora = Instant.now();
        validarVigencia(r, ahora);
        Noticia n = activa(id);
        aplicar(n, r);
        return NoticiaResponse.de(n, ahora, false);
    }

    /** Borrar solo la desactiva: deja de verse, pero queda en la base de datos. */
    @Transactional
    public void eliminar(Long id) {
        activa(id).setActiva(false);
    }

    private Noticia activa(Long id) {
        return noticias.findById(id)
                .filter(Noticia::isActiva)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Noticia no encontrada"));
    }

    private static void validarVigencia(NoticiaRequest r, Instant ahora) {
        if (r.vigenteHasta() != null && !r.vigenteHasta().isAfter(ahora)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha de vigencia debe ser futura");
        }
    }

    private static void aplicar(Noticia n, NoticiaRequest r) {
        n.setTitulo(r.titulo().trim());
        n.setTexto(r.texto().trim());
        if (r.tipo() != null) {
            n.setTipo(r.tipo());
        }
        n.setEnlace(vacioANulo(r.enlace()));
        n.setImagenUrl(vacioANulo(r.imagenUrl()));
        n.setVigenteHasta(r.vigenteHasta());
    }

    private static String vacioANulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
