package com.ES.tickets.dto.response;

import java.time.LocalDateTime;

public record AdjuntoResponse(
        Long id,
        String nombreOriginal,
        String mimeType,
        Long tamanoBytes,
        LocalDateTime createdAt
) {
}
