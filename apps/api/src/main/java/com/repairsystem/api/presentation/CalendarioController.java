package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.CalendarioDtos.DisponibilidadResponse;
import com.repairsystem.api.presentation.dto.CalendarioDtos.EventoCalendarioResponse;
import com.repairsystem.api.service.AgendaService;
import com.repairsystem.api.service.PlanificadorEntrega;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/calendario")
public class CalendarioController {

    private static final int DIAS_POR_DEFECTO = 30;

    private final AgendaService agenda;

    public CalendarioController(AgendaService agenda) {
        this.agenda = agenda;
    }

    /** Sin parámetros devuelve los próximos 30 días. Las fechas son AAAA-MM-DD. */
    @GetMapping
    public List<EventoCalendarioResponse> calendario(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        LocalDate inicio = desde == null ? LocalDate.now(PlanificadorEntrega.ZONA) : desde;
        LocalDate fin = hasta == null ? inicio.plusDays(DIAS_POR_DEFECTO) : hasta;
        return agenda.calendario(inicio, fin);
    }

    @GetMapping("/disponibilidad")
    public DisponibilidadResponse disponibilidad(@RequestParam BigDecimal horas) {
        return agenda.disponibilidad(horas);
    }
}
