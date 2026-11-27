package com.ES.tickets.dto.request;

import com.ES.tickets.entity.enums.EstadoTicket;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CambiarEstadoTicketRequest(
        @NotNull(message = "El nuevo estado es obligatorio")
        EstadoTicket estado,

        @Size(max = 2000, message = "La nota no puede superar los 2000 caracteres")
        String comentario
) {
}
