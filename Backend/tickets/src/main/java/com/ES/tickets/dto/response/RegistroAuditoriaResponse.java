package com.ES.tickets.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

public record RegistroAuditoriaResponse (
        Long id,
        Long usuarioId,
        String usuarioNombre,
        String accion,
        String entidad,
        String entidadId,
        Map<String, Object> detalles,
        LocalDateTime createdAt
) {
}
