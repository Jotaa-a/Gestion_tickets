package com.ES.tickets.dto.response;

public record AreaResumenResponse(
        Long id,
        String nombre,
        String codigo,
        boolean activa
) {
}
