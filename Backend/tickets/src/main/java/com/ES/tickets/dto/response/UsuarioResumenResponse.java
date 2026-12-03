package com.ES.tickets.dto.response;

public record UsuarioResumenResponse(
        Long id,
        String nombre,
        String email,
        boolean activo
) {
}
