package com.repairsystem.api.presentation;

import com.repairsystem.api.presentation.dto.ChatDtos.AbrirConversacionRequest;
import com.repairsystem.api.presentation.dto.ChatDtos.ConversacionResponse;
import com.repairsystem.api.presentation.dto.ChatDtos.EnviarMensajeRequest;
import com.repairsystem.api.presentation.dto.ChatDtos.MensajeResponse;
import com.repairsystem.api.presentation.dto.PageResponse;
import com.repairsystem.api.security.AuthenticatedUser;
import com.repairsystem.api.service.ChatService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ChatController {

    private final ChatService servicio;

    public ChatController(ChatService servicio) {
        this.servicio = servicio;
    }

    @GetMapping("/api/chat/conversaciones")
    public List<ConversacionResponse> conversaciones(@AuthenticationPrincipal AuthenticatedUser usuario) {
        return servicio.conversaciones(usuario);
    }

    @PostMapping("/api/chat/conversaciones")
    public ConversacionResponse abrir(
            @AuthenticationPrincipal AuthenticatedUser usuario, @Valid @RequestBody AbrirConversacionRequest peticion) {
        return servicio.abrir(usuario, peticion.clienteId());
    }

    @GetMapping("/api/chat/conversaciones/{id}/mensajes")
    public PageResponse<MensajeResponse> mensajes(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return servicio.mensajes(usuario, id, page, size);
    }

    @PostMapping("/api/chat/conversaciones/{id}/mensajes")
    public ResponseEntity<MensajeResponse> enviar(
            @AuthenticationPrincipal AuthenticatedUser usuario,
            @PathVariable Long id,
            @Valid @RequestBody EnviarMensajeRequest peticion) {
        return ResponseEntity.status(HttpStatus.CREATED).body(servicio.enviar(usuario, id, peticion.texto()));
    }

    @PatchMapping("/api/chat/conversaciones/{id}/leido")
    public ResponseEntity<Void> marcarLeido(@AuthenticationPrincipal AuthenticatedUser usuario, @PathVariable Long id) {
        servicio.marcarLeido(usuario, id);
        return ResponseEntity.noContent().build();
    }
}
