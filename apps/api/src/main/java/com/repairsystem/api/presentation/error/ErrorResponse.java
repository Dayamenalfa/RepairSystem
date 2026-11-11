package com.repairsystem.api.presentation.error;

import java.util.List;

/** Formato uniforme de errores de toda la API. */
public record ErrorResponse(
        int status,
        String error,
        String message,
        List<String> details,
        String timestamp,
        String path) {
}
