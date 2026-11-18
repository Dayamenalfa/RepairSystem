package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Dispositivo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DispositivoRepository extends JpaRepository<Dispositivo, Long> {

    List<Dispositivo> findByClienteIdAndActivoTrueOrderByIdDesc(Long clienteId);

    boolean existsBySerial(String serial);

    boolean existsBySerialAndIdNot(String serial, Long id);
}
