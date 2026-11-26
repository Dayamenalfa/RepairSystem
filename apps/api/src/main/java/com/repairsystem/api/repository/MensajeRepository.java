package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Mensaje;
import com.repairsystem.api.domain.Rol;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MensajeRepository extends JpaRepository<Mensaje, Long> {

    Page<Mensaje> findByConversacionIdOrderByFechaDescIdDesc(Long conversacionId, Pageable pageable);

    Optional<Mensaje> findFirstByConversacionIdOrderByFechaDescIdDesc(Long conversacionId);

    long countByConversacionIdAndRemitenteRolAndLeidoFalse(Long conversacionId, Rol remitenteRol);

    /** Pares [id de conversación, cantidad] de mensajes sin leer enviados por ese rol. */
    @Query("""
            select m.conversacion.id, count(m) from Mensaje m
            where m.remitenteRol = :rol and m.leido = false
            group by m.conversacion.id
            """)
    List<Object[]> noLeidosPorConversacion(@Param("rol") Rol rol);

    long countByRemitenteRolAndLeidoFalse(Rol remitenteRol);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update Mensaje m set m.leido = true
            where m.conversacion.id = :conversacionId and m.remitenteRol = :rol and m.leido = false
            """)
    int marcarLeidos(@Param("conversacionId") Long conversacionId, @Param("rol") Rol remitenteRol);
}
