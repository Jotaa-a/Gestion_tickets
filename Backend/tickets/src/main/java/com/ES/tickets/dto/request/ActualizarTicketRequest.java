package com.ES.tickets.dto.request;

import com.ES.tickets.entity.enums.PrioridadTicket;
import jakarta.validation.constraints.Size;

public record ActualizarTicketRequest (
        @Size(max = 180, message = "El título no puede superar los 180 caracteres")
        String titulo,

        @Size(max = 5000, message = "La descripcion es demaciado larga")
        String descripcion,

        PrioridadTicket prioridad,

        Long solicitanteId
) {
}
