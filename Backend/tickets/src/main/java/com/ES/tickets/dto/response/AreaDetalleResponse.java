package com.ES.tickets.dto.response;

public record AreaDetalleResponse(
        Long id,
        String nombre,
        String codigo,
        String descripcion,
        boolean activa
) {
}
