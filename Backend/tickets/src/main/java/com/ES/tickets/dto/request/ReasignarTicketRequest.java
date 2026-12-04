package com.ES.tickets.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReasignarTicketRequest(
        @NotNull(message = "El nuevo encargado es obligatorio")
        Long nuevoEncargado,

        @Size(max = 1000, message = "El motivo no puede superar los 1000 caracteres")
        String motivo
) {
}
