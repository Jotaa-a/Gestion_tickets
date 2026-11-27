package com.ES.tickets.dto.request;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;

public record AsignarTikcetRequest (
        @NotNull(message = "El miembro a asignar es obligatorio")
        Long asigandoId,

        @NotNull(message = "La fecha programada es obligatoria")
        @FutureOrPresent(message = "La fecha programada no puede estar en el pasado")
        LocalDate fechaProgramada,

        @NotNull(message = "La hora programada es obligatoria")
        LocalTime horaProgramada,

        @NotNull(message = "La duracion estimada es obligatoria")
        Integer duracionMinutos,

        @Size(max = 3000, message = "Las intrucciones no puedes superar los 3000 caracteres")
        String instrucciones
) {
}
