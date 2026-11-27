package com.ES.tickets.dto.response;

import java.time.LocalDateTime;

public record ComentarioResponse(
        Long id,
        UsuarioResumenResponse autor,
        String comentario,
        LocalDateTime createdAt
) {
}
