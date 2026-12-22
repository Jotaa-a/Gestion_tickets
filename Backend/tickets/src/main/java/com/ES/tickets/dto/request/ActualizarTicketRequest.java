package com.ES.tickets.dto.request;

import com.ES.tickets.entity.enums.PrioridadTicket;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ActualizarTicketRequest (
        @NotBlank(message = "El título es obligatorio")
        @Size(max = 180, message = "El título no puede superar los 180 caracteres")
        String titulo,

        @NotBlank(message = "La descripción es obligatoria")
        @Size(max = 5000, message = "La descripción es demasiado larga")
        String descripcion,

        @NotNull(message = "La prioridad es obligatoria")
        PrioridadTicket prioridad,

        Long solicitanteId
) {
}
