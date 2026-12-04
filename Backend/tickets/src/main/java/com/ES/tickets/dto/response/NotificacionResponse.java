package com.ES.tickets.dto.response;

import com.ES.tickets.entity.enums.TipoNotificacion;

import java.time.LocalDateTime;

public record NotificacionResponse(
        Long id,
        Long usuarioId,
        Long ticketId,
        String ticketCodigo,
        TipoNotificacion tipo,
        String mensaje,
        boolean leida,
        LocalDateTime createdAt
) {
}
