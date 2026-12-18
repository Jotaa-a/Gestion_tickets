package com.ES.tickets.dto.response;

import com.ES.tickets.entity.enums.EstadoTicket;
import com.ES.tickets.entity.enums.PrioridadTicket;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public record TicketResponse(
        Long id,
        String codigo,
        AreaResumenResponse area,
        UsuarioResumenResponse creadoPor,
        UsuarioResumenResponse solicitante,
        UsuarioResumenResponse asignadoA,
        UsuarioResumenResponse asignadoPor,
        String titulo,
        String descripcion,
        PrioridadTicket prioridad,
        EstadoTicket estado,
        LocalDate fechaProgramada,
        LocalTime horaProgramada,
        Integer duracionMinutos,
        String instrucciones,
        LocalDateTime asignadoEn,
        LocalDateTime iniciadoEn,
        LocalDateTime resueltoEn,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<ComentarioResponse> adjuntos
) {
}
