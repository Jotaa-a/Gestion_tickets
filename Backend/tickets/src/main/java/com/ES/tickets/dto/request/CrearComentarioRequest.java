package com.ES.tickets.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CrearComentarioRequest(
        @NotBlank(message = "El comentario no puede estar vacio")
        @Size(max = 2000, message = "El comentario no puede superar los 2000 caracteres")
        String comentario
) {
}
