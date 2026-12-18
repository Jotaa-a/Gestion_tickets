package com.ES.tickets.dto.reports;

public record AreaReporteItem(
        Long areaId,
        String areaNombre,
        long totalTickets,
        long resueltos,
        Double tiempoMedioSolucionHoras
) {
}
