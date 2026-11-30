package com.repairsystem.api.repository;

import com.repairsystem.api.domain.CanalNotificacion;
import com.repairsystem.api.domain.PreferenciaNotificacion;
import com.repairsystem.api.domain.PreferenciaNotificacionId;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PreferenciaNotificacionRepository
        extends JpaRepository<PreferenciaNotificacion, PreferenciaNotificacionId> {

    @Query("select p from PreferenciaNotificacion p where p.id.usuarioId = :usuarioId")
    List<PreferenciaNotificacion> delUsuario(@Param("usuarioId") Long usuarioId);

    /** Quienes apagaron un canal. Quien nunca configuró nada no aparece: usa los valores por defecto. */
    @Query("select p.id.usuarioId from PreferenciaNotificacion p where p.id.canal = :canal and p.activo = false")
    List<Long> usuariosConCanalInactivo(@Param("canal") CanalNotificacion canal);

    /** Quienes encendieron un canal (CORREO o TELEGRAM). Es poca gente, así que se trae completa. */
    @Query("select p from PreferenciaNotificacion p where p.id.canal = :canal and p.activo = true")
    List<PreferenciaNotificacion> activasDelCanal(@Param("canal") CanalNotificacion canal);
}
