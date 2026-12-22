package com.ES.tickets.mapper;

import com.ES.tickets.dto.response.NotificacionResponse;
import com.ES.tickets.entity.Notificacion;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface NotificacionMapper {

    @Mapping(source = "usuario.id", target = "usuarioId")
    @Mapping(source = "ticket.id", target = "ticketId")
    @Mapping(source = "ticket.codigo", target = "ticketCodigo")
    NotificacionResponse toResponse(Notificacion notificacion);
}