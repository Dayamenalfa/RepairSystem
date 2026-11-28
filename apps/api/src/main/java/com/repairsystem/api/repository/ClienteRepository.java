package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Cliente;
import com.repairsystem.api.domain.EstadoUsuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByDocumento(String documento);

    Optional<Cliente> findByUsuarioId(Long usuarioId);

    /** Ids de usuario de los clientes con cuenta en el estado indicado (para avisos a todos). */
    @Query("select c.usuario.id from Cliente c where c.usuario.estado = :estado")
    List<Long> idsDeUsuario(@Param("estado") EstadoUsuario estado);

    /** Busca por nombre, apellido, documento o correo. El parámetro llega ya en minúsculas y con %. */
    @Query("""
            select c from Cliente c join c.usuario u
            where lower(u.nombres) like :q or lower(u.apellidos) like :q
               or lower(c.documento) like :q or lower(u.email) like :q
            order by u.nombres, u.apellidos
            """)
    Page<Cliente> buscar(@Param("q") String q, Pageable pageable);
}
