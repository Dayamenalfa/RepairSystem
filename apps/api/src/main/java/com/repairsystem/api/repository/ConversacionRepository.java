package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Conversacion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversacionRepository extends JpaRepository<Conversacion, Long> {

    Optional<Conversacion> findByClienteId(Long clienteId);
}
