package com.repairsystem.api.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.repairsystem.api.domain.ConfiguracionTaller;
import com.repairsystem.api.domain.Rol;
import com.repairsystem.api.domain.Tecnico;
import com.repairsystem.api.domain.Verificacion;
import com.repairsystem.api.presentation.dto.TallerDtos.ConfiguracionRequest;
import com.repairsystem.api.presentation.error.ApiException;
import com.repairsystem.api.repository.ConfiguracionTallerRepository;
import com.repairsystem.api.repository.TecnicoRepository;
import com.repairsystem.api.security.AuthenticatedUser;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ConfiguracionServiceTest {

    private final ConfiguracionTallerRepository configuraciones = mock(ConfiguracionTallerRepository.class);
    private final TecnicoRepository tecnicos = mock(TecnicoRepository.class);
    private final ConfiguracionService servicio = new ConfiguracionService(configuraciones, tecnicos);

    private final AuthenticatedUser tecnicoUsuario = new AuthenticatedUser(20L, "t@demo.com", Rol.TECNICO);
    private final AuthenticatedUser clienteUsuario = new AuthenticatedUser(10L, "c@demo.com", Rol.CLIENTE);

    private Tecnico tecnico() {
        Tecnico t = new Tecnico();
        t.setId(1L);
        t.setVerificacion(Verificacion.APROBADO);
        when(tecnicos.findByUsuarioId(20L)).thenReturn(Optional.of(t));
        when(tecnicos.findFirstByVerificacionOrderByIdAsc(Verificacion.APROBADO)).thenReturn(Optional.of(t));
        return t;
    }

    private ConfiguracionTaller configuracion(Tecnico t) {
        ConfiguracionTaller c = new ConfiguracionTaller();
        c.setTecnico(t);
        c.setTarifaHora(new BigDecimal("30000"));
        c.setMargenPorcentaje(new BigDecimal("20"));
        c.setHorasPorDia(new BigDecimal("6"));
        c.setDiasLaborales("LUN,MAR,MIE,JUE,VIE");
        c.setHoraInicio(LocalTime.of(8, 0));
        c.setHoraFin(LocalTime.of(17, 0));
        c.setTelefonoWhatsapp("573001234567");
        c.setGarantiaDiasPorDefecto(30);
        when(configuraciones.findByTecnicoId(1L)).thenReturn(Optional.of(c));
        return c;
    }

    private static ConfiguracionRequest peticion(String inicio, String fin, String horasPorDia, List<String> dias) {
        return new ConfiguracionRequest(new BigDecimal("35000"), new BigDecimal("15"), new BigDecimal(horasPorDia),
                inicio, fin, dias, "3001234567", " Servi Flash ", "", "  Carrera 9 # 12-34  ", 45);
    }

    @Test
    void elTecnicoVeLaConfiguracionCompleta() {
        configuracion(tecnico());

        var r = servicio.obtener(tecnicoUsuario);

        assertEquals(0, new BigDecimal("30000").compareTo(r.tarifaHora()));
        assertEquals(0, new BigDecimal("20").compareTo(r.margenPorcentaje()));
        assertEquals("08:00", r.horaInicio());
        assertEquals("17:00", r.horaFin());
        assertEquals(List.of("LUN", "MAR", "MIE", "JUE", "VIE"), r.diasLaborales());
    }

    @Test
    void elClienteNoVeTarifaNiMargen() {
        configuracion(tecnico());

        var r = servicio.obtener(clienteUsuario);

        assertNull(r.tarifaHora());
        assertNull(r.margenPorcentaje());
        assertEquals("573001234567", r.telefonoWhatsapp());
        assertEquals(30, r.garantiaDiasPorDefecto());
    }

    @Test
    void siElClienteConsultaYNoHayTallerResponde404() {
        var ex = assertThrows(ApiException.class, () -> servicio.obtener(clienteUsuario));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    void siElTecnicoNoTieneConfiguracionSeCreaConValoresPorDefecto() {
        tecnico();
        when(configuraciones.save(any(ConfiguracionTaller.class))).thenAnswer(i -> i.getArgument(0));

        var r = servicio.obtener(tecnicoUsuario);

        assertEquals(0, BigDecimal.ZERO.compareTo(r.tarifaHora()));
        assertEquals(0, new BigDecimal("20").compareTo(r.margenPorcentaje()));
        assertEquals(0, new BigDecimal("6").compareTo(r.horasPorDia()));
        assertEquals(30, r.garantiaDiasPorDefecto());
    }

    @Test
    void actualizaYNormalizaLosDatos() {
        ConfiguracionTaller c = configuracion(tecnico());
        when(configuraciones.save(any(ConfiguracionTaller.class))).thenAnswer(i -> i.getArgument(0));

        var r = servicio.actualizar(tecnicoUsuario, peticion("07:30", "16:30", "7", List.of("vie", "lun", "LUN", " mar ")));

        assertEquals(List.of("LUN", "MAR", "VIE"), r.diasLaborales());
        assertEquals("07:30", r.horaInicio());
        assertEquals("Servi Flash", r.mensajeriaNombre());
        assertNull(r.mensajeriaWhatsapp());
        assertEquals("Carrera 9 # 12-34", r.direccionTaller());
        assertEquals(45, r.garantiaDiasPorDefecto());
        assertEquals(0, new BigDecimal("35000").compareTo(c.getTarifaHora()));
        assertEquals(0, new BigDecimal("15").compareTo(c.getMargenPorcentaje()));
    }

    @Test
    void rechazaUnHorarioDondeElInicioNoEsAnteriorAlFin() {
        configuracion(tecnico());

        var ex = assertThrows(ApiException.class,
                () -> servicio.actualizar(tecnicoUsuario, peticion("17:00", "08:00", "6", List.of("LUN"))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void rechazaHorasPorDiaQueNoCabenEnLaJornada() {
        configuracion(tecnico());

        var ex = assertThrows(ApiException.class,
                () -> servicio.actualizar(tecnicoUsuario, peticion("08:00", "12:00", "6", List.of("LUN"))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void rechazaDiasQueNoExisten() {
        configuracion(tecnico());

        var ex = assertThrows(ApiException.class,
                () -> servicio.actualizar(tecnicoUsuario, peticion("08:00", "17:00", "6", List.of("LUN", "FUN"))));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertTrue(ex.getMessage().contains("FUN"));
    }

    @Test
    void conviertelosDiasEnDiasDeLaSemana() {
        ConfiguracionTaller c = configuracion(tecnico());
        c.setDiasLaborales("LUN,SAB");

        var dias = ConfiguracionService.diasLaborales(c);

        assertEquals(2, dias.size());
        assertTrue(dias.contains(DayOfWeek.MONDAY));
        assertTrue(dias.contains(DayOfWeek.SATURDAY));
    }
}
