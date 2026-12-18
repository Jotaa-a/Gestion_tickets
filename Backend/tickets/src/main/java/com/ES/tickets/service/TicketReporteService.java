package com.ES.tickets.service;

import com.ES.tickets.dto.reports.TicketReporteResponse;
import com.ES.tickets.entity.enums.PeriodoInforme;

import java.time.LocalDateTime;

public interface TicketReporteService {
    TicketReporteResponse generarInforme (PeriodoInforme period, LocalDateTime from,
                                          LocalDateTime to, Long areaId,
                                          Long userId, String sortDuration
    );
}
