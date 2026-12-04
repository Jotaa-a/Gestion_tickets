package com.ES.tickets.mapper;

import com.ES.tickets.dto.response.NotificacionResponse;
import com.ES.tickets.entity.Notificacion;

public final class NotificacionMapper {

    private NotificacionMapper() {
    }

    public static NotificacionResponse notificacionMapper(Notificacion n) {
        if (n == null) {
            return null;
        }

        Long usuarioId = n.getUsuario() != null ? n.getUsuario().getId() : null;
        Long ticketId = n.getTicket() != null ? n.getTicket().getId() : null;
        String ticketCodigo = n.getTicket() != null ? n.getTicket().getCodigo() : null;

        return new NotificacionResponse(
                n.getId(),
                usuarioId,
                ticketId,
                ticketCodigo,
                n.getTipo(),
                n.getMensaje(),
                n.isLeida(),
                n.getCreatedAt()
        );
    }
}