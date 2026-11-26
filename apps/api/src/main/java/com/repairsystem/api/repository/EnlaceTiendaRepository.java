package com.repairsystem.api.repository;

import com.repairsystem.api.domain.EnlaceTienda;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnlaceTiendaRepository extends JpaRepository<EnlaceTienda, Long> {

    /** Los no borrados, ordenados para mostrarlos por marca. Los filtros se aplican en el servicio. */
    List<EnlaceTienda> findByActivoTrueOrderByMarcaAscNombreAsc();
}
