package com.ES.tickets.mapper;

import com.ES.tickets.dto.response.AreaResumenResponse;
import com.ES.tickets.dto.response.ComentarioResponse;
import com.ES.tickets.dto.response.TicketResponse;
import com.ES.tickets.dto.response.UsuarioResumenResponse;
import com.ES.tickets.entity.Area;
import com.ES.tickets.entity.Ticket;
import com.ES.tickets.entity.Usuario;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring", uses = {AreaMapper.class, UsuarioMapper.class})
public interface TicketMapper {

    @Mapping(target = "adjuntos", ignore = true)
    TicketResponse toResponse(Ticket ticket);

    default TicketResponse toResponse(Ticket ticket, List<ComentarioResponse> adjuntos){
        if (ticket == null) {
            return null;
        }

        TicketResponse base = toResponse(ticket);

        List<ComentarioResponse> adjuntosDto = adjuntos == null
                ? List.of()
                : adjuntos;
        return new TicketResponse(
                base.id(),
                base.codigo(),
                base.area(),
                base.creadoPor(),
                base.solicitante(),
                base.asignadoA(),
                base.asignadoPor(),
                base.titulo(),
                base.descripcion(),
                base.prioridad(),
                base.estado(),
                base.fechaProgramada(),
                base.horaProgramada(),
                base.duracionMinutos(),
                base.instrucciones(),
                base.asignadoEn(),
                base.iniciadoEn(),
                base.resueltoEn(),
                base.createdAt(),
                base.updatedAt(),
                adjuntosDto
        );
    }
}
