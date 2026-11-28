package com.repairsystem.api.presentation.dto;

import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Formato de paginación del contrato: { content, page, size, totalElements, totalPages }. */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <E, R> PageResponse<R> de(Page<E> pagina, Function<E, R> mapeo) {
        return new PageResponse<>(
                pagina.getContent().stream().map(mapeo).toList(),
                pagina.getNumber(),
                pagina.getSize(),
                pagina.getTotalElements(),
                pagina.getTotalPages());
    }
}
