package com.repairsystem.api.domain;

/** Por dónde quiere recibir avisos una persona. Hoy solo APP se entrega; los otros se guardan como preferencia. */
public enum CanalNotificacion {
    APP, CORREO, TELEGRAM
}
