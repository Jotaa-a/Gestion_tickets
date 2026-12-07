package com.ES.tickets.service;

import com.ES.tickets.dto.response.RegistroAuditoriaResponse;
import org.springframework.data.domain.Page;

import java.time.LocalDateTime;

public interface RegistroAuditoriaService {
    Page<RegistroAuditoriaResponse> listar (
            String entidad,
            String entidadId,
            Long usuarioId,
            String accion,
            LocalDateTime desde,
            LocalDateTime hasta,
            int page,
            int size
    );

    RegistroAuditoriaResponse obtener(Long id);
}
