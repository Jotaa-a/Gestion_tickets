package com.ES.tickets.dto.reports;

import java.time.LocalDateTime;

public record TicketDurationItem(
        Long id,
        String codigo,
        String titulo,
        String areaNombre,
        long areaId,
        String estado,
        String creadoPorNombre,
        String solicitanteNombre,
        String asignadoANombre,
        LocalDateTime createdAt,
        LocalDateTime resueltoEn,
        Double duracionSolucionHoras
) {
}
