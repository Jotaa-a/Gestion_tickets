package com.ES.tickets.mapper;

import com.ES.tickets.dto.reports.TicketDurationItem;
import com.ES.tickets.entity.Ticket;
import com.ES.tickets.entity.enums.EstadoTicket;

import java.time.Duration;

public final class ItemsMapper {

    private ItemsMapper(){

    }

    public static TicketDurationItem mapearItem(Ticket t) {
        if (t == null) {
            return null;
        }

        Double duracionHoras = calcularDuracion(t);

        String areaNombre = t.getArea() != null ? t.getArea().getNombre() : null;
        long areaId = t.getArea() != null ? t.getArea().getId() : null;
        String estado = t.getEstado() != null ? t.getEstado().name() : null;
        String creadoPorNombre = t.getCreadoPor() != null ? t.getCreadoPor().getNombre() : null;
        String solicitanteNombre = t.getSolicitante() != null ? t.getSolicitante().getNombre() : null;
        String asignadoA = t.getAsignadoA() != null ? t.getAsignadoA().getNombre() : null;

        return new TicketDurationItem(
            t.getId(),
            t.getCodigo(),
            t.getTitulo(),
            areaNombre,
            areaId,
            estado,
            creadoPorNombre,
            solicitanteNombre,
            asignadoA,
            t.getCreatedAt(),
            t.getResueltoEn(),
            duracionHoras
        );
    }

    private static Double calcularDuracion(Ticket t) {
        if (t.getCreatedAt() == null || t.getResueltoEn() == null){
            return null;
        }

        if (t.getEstado() != EstadoTicket.RESUELTO && t.getEstado() != EstadoTicket.CERRADO) {
            return null;
        }

        long segundos = Duration.between(t.getIniciadoEn(), t.getResueltoEn()).toSeconds();
        if (segundos < 0) {
            return null;
        }
        return Math.round((segundos / 3600) * 100.0) / 100.0;
    }
}
