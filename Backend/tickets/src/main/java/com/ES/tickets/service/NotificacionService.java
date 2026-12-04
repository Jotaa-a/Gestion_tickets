package com.ES.tickets.service;

import com.ES.tickets.dto.response.NotificacionResponse;

import java.util.List;

public interface NotificacionService {
    List<NotificacionResponse> listarPorUsuario (Long usuarioId, boolean soloNoLeidas, int page, int size);
    long contarNoLeidas (Long usuarioId);
    NotificacionResponse marcarComoLeida (Long id);
    int marcarTodasComoLeidas (Long usuarioId, int page, int size);
}
