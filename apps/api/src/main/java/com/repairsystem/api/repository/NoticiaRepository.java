package com.repairsystem.api.repository;

import com.repairsystem.api.domain.Noticia;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticiaRepository extends JpaRepository<Noticia, Long> {

    /** Las no borradas, más recientes primero. El filtro de vigencia se aplica en el servicio. */
    List<Noticia> findByActivaTrueOrderByPublicadaDesdeDescIdDesc();
}
