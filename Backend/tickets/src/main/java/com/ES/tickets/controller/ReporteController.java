package com.ES.tickets.controller;

import com.ES.tickets.dto.reports.TicketReporteExcelExporter;
import com.ES.tickets.dto.reports.TicketReporteResponse;
import com.ES.tickets.entity.enums.PeriodoInforme;
import com.ES.tickets.service.TicketReporteService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/reports")
public class ReporteController {

    private final TicketReporteService ticketReporteService;
    private final TicketReporteExcelExporter excelExporter;

    public ReporteController(TicketReporteService ticketReporteService, TicketReporteExcelExporter excelExporter) {
        this.ticketReporteService = ticketReporteService;
        this.excelExporter = excelExporter;
    }

    @GetMapping("/tickets/excel")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<byte[]> descargarInformeExcel(
            @RequestParam(defaultValue = "LAST_MONTH") PeriodoInforme period,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long areaId,
            @RequestParam(required = false) Long userId,
            @RequestParam(defaultValue = "DESC") String sortDuration
    ) {
        TicketReporteResponse reporte = ticketReporteService.generarInforme(period, from, to, areaId, userId, sortDuration);
        byte[] excelBytes = excelExporter.exportar(reporte);

        String filename = "informe-tickets-" + LocalDate.now() + ".xlsx";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                ))
                .contentLength(excelBytes.length)
                .body(excelBytes);
    }
}
