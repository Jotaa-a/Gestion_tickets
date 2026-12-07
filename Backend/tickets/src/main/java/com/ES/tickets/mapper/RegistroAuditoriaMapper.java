package com.ES.tickets.mapper;

import com.ES.tickets.dto.response.RegistroAuditoriaResponse;
import com.ES.tickets.entity.RegistroAuditoria;

public final class RegistroAuditoriaMapper {

    public static RegistroAuditoriaResponse toResponse(RegistroAuditoria r){
        Long usuarioId = r.getUsuario() != null ? r.getUsuario().getId() : null;
        String usuarioNombre = r.getUsuario() != null ? r.getUsuario().getNombre() : "SISTEMA";

        return new RegistroAuditoriaResponse(
                r.getId(),
                usuarioId,
                usuarioNombre,
                r.getAccion(),
                r.getEntidad(),
                r.getEntidadId(),
                r.getDetalles(),
                r.getCreatedAt()
        );
    }
}
