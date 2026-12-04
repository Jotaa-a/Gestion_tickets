package com.ES.tickets.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AreaActualizarRequest (
        @NotNull(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no puede superar los 120 caracteres")
        String nombre,

        @NotNull(message = "El código es obligatorio")
        @Size(max = 32, message = "El código no puede superar los 32 caracteres")
        String codigo,

        @Size(max = 255, message = "La descripción no puede superar los 255 caracteres")
        String descripcion,

        boolean activa
) {
}
