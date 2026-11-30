package com.repairsystem.api.service;

import com.repairsystem.api.domain.ConfiguracionTaller;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.TallerDtos.ConfiguracionRequest;
import com.repairsystem.api.presentation.dto.TallerDtos.ConfiguracionResponse;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ConfiguracionTallerRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tarifa, margen, horario y contacto del taller (RF-008). */
@Service
public class ConfiguracionService {

    /** Códigos de día, en el orden de la semana. */
    static final List<String> DIAS = List.of("LUN", "MAR", "MIE", "JUE", "VIE", "SAB", "DOM");
    private static final DayOfWeek[] SEMANA = {
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY
    };

    private final ConfiguracionTallerRepository configuraciones;
    private final TecnicoRepository tecnicos;

    public ConfiguracionService(ConfiguracionTallerRepository configuraciones, TecnicoRepository tecnicos) {
        this.configuraciones = configuraciones;
        this.tecnicos = tecnicos;
    }

    /** El técnico ve todo; el cliente ve la configuración del taller sin tarifa ni margen. */
    @Transactional
    public ConfiguracionResponse obtener(AuthenticatedUser usuario) {
        if (usuario.rol() == Rol.TECNICO) {
            return ConfiguracionResponse.completa(deTecnico(tecnicoDe(usuario)));
        }
        return ConfiguracionResponse.parcial(delTaller());
    }

    @Transactional
    public ConfiguracionResponse actualizar(AuthenticatedUser usuario, ConfiguracionRequest r) {
        Tecnico tecnico = tecnicoDe(usuario);
        ConfiguracionTaller c = deTecnico(tecnico);

        LocalTime inicio = LocalTime.parse(r.horaInicio());
        LocalTime fin = LocalTime.parse(r.horaFin());
        if (!inicio.isBefore(fin)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La hora de inicio debe ser anterior a la hora de fin");
        }
        BigDecimal horasPorDia = r.horasPorDia().setScale(1, RoundingMode.HALF_UP);
        BigDecimal horasDeJornada = BigDecimal.valueOf(Duration.between(inicio, fin).toMinutes())
                .divide(new BigDecimal("60"), 2, RoundingMode.HALF_UP);
        if (horasPorDia.compareTo(horasDeJornada) > 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Las horas por día (" + horasPorDia.toPlainString() + ") no caben en la jornada de "
                            + r.horaInicio() + " a " + r.horaFin());
        }

        c.setTarifaHora(r.tarifaHora().setScale(2, RoundingMode.HALF_UP));
        c.setMargenPorcentaje(r.margenPorcentaje().setScale(2, RoundingMode.HALF_UP));
        c.setHorasPorDia(horasPorDia);
        c.setHoraInicio(inicio);
        c.setHoraFin(fin);
        c.setDiasLaborales(String.join(",", normalizarDias(r.diasLaborales())));
        c.setTelefonoWhatsapp(vacioANulo(r.telefonoWhatsapp()));
        c.setMensajeriaNombre(vacioANulo(r.mensajeriaNombre()));
        c.setMensajeriaWhatsapp(vacioANulo(r.mensajeriaWhatsapp()));
        // La dirección vive en el perfil del técnico; el mensaje de domicilios la usa como destino o punto de recogida.
        tecnico.setDireccionTaller(vacioANulo(r.direccionTaller()));
        c.setGarantiaDiasPorDefecto(r.garantiaDiasPorDefecto());
        return ConfiguracionResponse.completa(configuraciones.save(c));
    }

    /** Técnico del taller (D-02: el aprobado más antiguo). Falla si todavía no hay ninguno aprobado. */
    @Transactional(readOnly = true)
    public Tecnico tecnicoDelTaller() {
        return tecnicos.findFirstByVerificacionOrderByIdAsc(Verificacion.APROBADO)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "El taller aún no está disponible"));
    }

    /** Configuración del taller; si el técnico todavía no la tiene, se crea con valores por defecto. */
    @Transactional
    public ConfiguracionTaller delTaller() {
        return deTecnico(tecnicoDelTaller());
    }

    /** Días laborales de la configuración como conjunto de {@link DayOfWeek}. */
    public static Set<DayOfWeek> diasLaborales(ConfiguracionTaller c) {
        Set<DayOfWeek> dias = EnumSet.noneOf(DayOfWeek.class);
        for (String codigo : c.getDiasLaborales().split(",")) {
            int posicion = DIAS.indexOf(codigo.trim().toUpperCase());
            if (posicion >= 0) {
                dias.add(SEMANA[posicion]);
            }
        }
        return dias;
    }

    private ConfiguracionTaller deTecnico(Tecnico tecnico) {
        return configuraciones.findByTecnicoId(tecnico.getId()).orElseGet(() -> {
            ConfiguracionTaller c = new ConfiguracionTaller();
            c.setTecnico(tecnico);
            c.setTarifaHora(BigDecimal.ZERO.setScale(2));
            c.setMargenPorcentaje(new BigDecimal("20.00"));
            c.setHorasPorDia(new BigDecimal("6.0"));
            c.setDiasLaborales("LUN,MAR,MIE,JUE,VIE");
            c.setHoraInicio(LocalTime.of(8, 0));
            c.setHoraFin(LocalTime.of(17, 0));
            c.setGarantiaDiasPorDefecto(30);
            return configuraciones.save(c);
        });
    }

    private Tecnico tecnicoDe(AuthenticatedUser usuario) {
        return tecnicos.findByUsuarioId(usuario.id())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Tu usuario no tiene perfil de técnico"));
    }

    /** Valida los códigos, quita repetidos y los deja en el orden de la semana. */
    private static List<String> normalizarDias(List<String> recibidos) {
        List<String> invalidos = new ArrayList<>();
        Set<String> elegidos = new java.util.HashSet<>();
        for (String d : recibidos) {
            String codigo = d == null ? "" : d.trim().toUpperCase();
            if (DIAS.contains(codigo)) {
                elegidos.add(codigo);
            } else {
                invalidos.add(d);
            }
        }
        if (!invalidos.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Días laborales no válidos: " + invalidos,
                    List.of("diasLaborales: usa " + String.join(", ", DIAS)));
        }
        if (elegidos.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Indica al menos un día laboral");
        }
        return DIAS.stream().filter(elegidos::contains).toList();
    }

    private static String vacioANulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }
}
