package com.ES.tickets.dto.reports;

import java.time.LocalDateTime;
import java.util.List;

public record TicketReporteResponse(
        LocalDateTime desde,
        LocalDateTime hasta,
        long totalTickets,
        long ticketsResueltos,
        Double tiempoMedioSolucionHoras,
        List<AreaReporteItem> porArea,
        List<TicketDurationItem> tickets
) {
}
