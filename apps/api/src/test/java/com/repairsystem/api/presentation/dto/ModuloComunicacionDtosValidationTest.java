package com.repairsystem.api.presentation.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.repairsystem.api.domain.CanalNotificacion;
import com.repairsystem.api.domain.CategoriaTienda;
import com.repairsystem.api.presentation.dto.NoticiaDtos.NoticiaRequest;
import com.repairsystem.api.presentation.dto.NotificacionDtos.PreferenciaRequest;
import com.repairsystem.api.presentation.dto.TiendaDtos.EnlaceTiendaRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** Validaciones de entrada de noticias, enlaces de tienda y preferencias de notificación. */
class ModuloComunicacionDtosValidationTest {

    private final Validator validador = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<String> campos(Object objeto) {
        return validador.validate(objeto).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    private static NoticiaRequest noticia(String titulo, String texto, String enlace, String imagen) {
        return new NoticiaRequest(titulo, texto, null, enlace, imagen, null);
    }

    @Test
    void aceptaUnaNoticiaValida() {
        assertTrue(campos(noticia("Promoción", "Texto", null, null)).isEmpty());
        assertTrue(campos(noticia("Promoción", "Texto", "https://tienda.com/ofertas?id=1", "http://img.com/a.png")).isEmpty());
    }

    @Test
    void elEnlaceVacioSeAceptaPeroSeLimpiaEnElServicio() {
        assertTrue(campos(noticia("Promoción", "Texto", "", "")).isEmpty());
    }

    @Test
    void laNoticiaNecesitaTituloYTexto() {
        assertEquals(Set.of("titulo", "texto"), campos(noticia("  ", "", null, null)));
    }

    @Test
    void laNoticiaLimitaElLargoDeSusTextos() {
        assertEquals(Set.of("titulo"), campos(noticia("ab", "Texto", null, null)));
        assertEquals(Set.of("titulo", "texto"), campos(noticia("t".repeat(151), "x".repeat(1001), null, null)));
    }

    @Test
    void losEnlacesDeLaNoticiaDebenSerWeb() {
        assertEquals(Set.of("enlace"), campos(noticia("Promoción", "Texto", "javascript:alert(1)", null)));
        assertEquals(Set.of("imagenUrl"), campos(noticia("Promoción", "Texto", null, "ftp://servidor/a.png")));
        assertEquals(Set.of("enlace"), campos(noticia("Promoción", "Texto", "https://a b.com", null)));
        assertEquals(Set.of("enlace"), campos(noticia("Promoción", "Texto", "www.tienda.com", null)));
    }

    private static EnlaceTiendaRequest enlace(String url) {
        return new EnlaceTiendaRequest("Samsung", null, CategoriaTienda.CABLES, "Cable", url, "Mercado Libre");
    }

    @Test
    void aceptaUnEnlaceDeTiendaValido() {
        assertTrue(campos(enlace("https://tienda.com/cable")).isEmpty());
    }

    @Test
    void elEnlaceDeTiendaNecesitaTodosSusDatosObligatorios() {
        var r = new EnlaceTiendaRequest(" ", null, null, "", "", null);
        assertEquals(Set.of("marca", "categoria", "nombre", "url", "tienda"), campos(r));
    }

    @Test
    void laUrlDeLaTiendaDebeSerWebYNoLlevarEspacios() {
        assertEquals(Set.of("url"), campos(enlace("javascript:alert(1)")));
        assertEquals(Set.of("url"), campos(enlace("www.tienda.com")));
        assertEquals(Set.of("url"), campos(enlace("https://tienda.com/mi cable")));
    }

    @Test
    void elEnlaceDeTiendaLimitaElLargoDeSusTextos() {
        var r = new EnlaceTiendaRequest("m".repeat(51), "x".repeat(81), CategoriaTienda.OTROS, "n".repeat(151),
                "https://t.co/" + "u".repeat(500), "s".repeat(81));
        assertEquals(Set.of("marca", "modelo", "nombre", "url", "tienda"), campos(r));
    }

    @Test
    void elIdDeChatDeTelegramTieneUnLargoMaximo() {
        assertTrue(campos(new PreferenciaRequest(CanalNotificacion.TELEGRAM, true, "123456")).isEmpty());
        assertEquals(Set.of("telegramChatId"),
                campos(new PreferenciaRequest(CanalNotificacion.TELEGRAM, true, "1".repeat(41))));
    }
}
