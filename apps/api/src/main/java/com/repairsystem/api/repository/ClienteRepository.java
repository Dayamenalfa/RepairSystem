package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Cliente;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    boolean existsByDocumento(String documento);

    Optional<Cliente> findByUsuarioId(Long usuarioId);

    /** Busca por nombre, apellido, documento o correo. El parámetro llega ya en minúsculas y con %. */
    @Query("""
            select c from Cliente c join c.usuario u
            where lower(u.nombres) like :q or lower(u.apellidos) like :q
               or lower(c.documento) like :q or lower(u.email) like :q
            order by u.nombres, u.apellidos
            """)
    Page<Cliente> buscar(@Param("q") String q, Pageable pageable);
}
