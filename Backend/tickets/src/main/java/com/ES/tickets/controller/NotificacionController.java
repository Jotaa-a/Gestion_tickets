package com.ES.tickets.controller;

import com.ES.tickets.dto.response.NotificacionResponse;
import com.ES.tickets.service.NotificacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notificaciones")
@RequiredArgsConstructor
public class NotificacionController {

    private final NotificacionService service;

    @GetMapping("/usuario/{usuarioId}")
    public List<NotificacionResponse> listarPorUsuario(
            @PathVariable Long usuarioId,
            @RequestParam(defaultValue = "false") boolean soloNoLeidas,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return service.listarPorUsuario(usuarioId, soloNoLeidas, page, size);
    }

    @GetMapping("/usuario/{usuarioId}/no-leidas/count")
    public Map<String, Long> contarNoLeidas(@PathVariable Long usuarioId) {
        return Map.of("noLeidas", service.contarNoLeidas(usuarioId));
    }

    @PatchMapping("/{id}/leer")
    public NotificacionResponse marcarComoLeida(@PathVariable Long id) {
        return service.marcarComoLeida(id);
    }

    @PatchMapping("/usuario/{usuarioId}/leer-todas")
    public Map<String, Integer> marcarTodasComoLeidas(
            @PathVariable Long usuarioId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        int actualizadas = service.marcarTodasComoLeidas(usuarioId, page, size);
        return Map.of("marcadasComoLeidas", actualizadas);
    }
}