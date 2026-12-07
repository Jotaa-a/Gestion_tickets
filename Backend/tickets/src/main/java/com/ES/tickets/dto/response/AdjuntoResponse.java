package com.ES.tickets.dto.response;

import java.time.LocalDateTime;

public record AdjuntoResponse(
        Long id,
        Long ticketId,
        String nombreOriginal,
        String mimeType,
        Long tamanoBytes,
        Long subidoPorId,
        String usuarioNombre,
        LocalDateTime createdAt
) {
}
