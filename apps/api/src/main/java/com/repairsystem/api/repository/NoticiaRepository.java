package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Noticia;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NoticiaRepository extends JpaRepository<Noticia, Long> {

    /** Las no borradas, más recientes primero. El filtro de vigencia se aplica en el servicio. */
    List<Noticia> findByActivaTrueOrderByPublicadaDesdeDescIdDesc();

    /** Identificadores de las noticias que este usuario ya vio (tabla {@code noticia_vista}). */
    @Query(value = "SELECT noticia_id FROM noticia_vista WHERE usuario_id = :usuarioId", nativeQuery = true)
    List<Long> idsVistosPor(@Param("usuarioId") Long usuarioId);

    /** Marca una noticia como vista. Si ya lo estaba no pasa nada (sirve aunque lleguen dos peticiones a la vez). */
    @Modifying
    @Query(value = "INSERT INTO noticia_vista (usuario_id, noticia_id) VALUES (:usuarioId, :noticiaId) "
            + "ON CONFLICT DO NOTHING", nativeQuery = true)
    int marcarVista(@Param("usuarioId") Long usuarioId, @Param("noticiaId") Long noticiaId);
}
