package com.ES.tickets.dto.response;

import java.time.LocalDateTime;

public record ComentarioResponse(
        Long id,
        Long ticketId,
        Long autroId,
        String autroNombre,
        String comentario,
        LocalDateTime createdAt
) {
}
