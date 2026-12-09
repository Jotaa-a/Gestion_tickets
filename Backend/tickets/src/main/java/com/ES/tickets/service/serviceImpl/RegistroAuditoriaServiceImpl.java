package com.ES.tickets.service.serviceImpl;

import com.ES.tickets.dto.response.RegistroAuditoriaResponse;
import com.ES.tickets.entity.RegistroAuditoria;
import com.ES.tickets.exception.RecursoNoEncontradoException;
import com.ES.tickets.exception.SolicitudInvalidaException;
import com.ES.tickets.mapper.RegistroAuditoriaMapper;
import com.ES.tickets.repository.RegistroAuditoriaRepository;
import com.ES.tickets.service.RegistroAuditoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class RegistroAuditoriaServiceImpl implements RegistroAuditoriaService {

    private final RegistroAuditoriaRepository registroRepo;

    @Override
    @Transactional(readOnly = true)
    public Page<RegistroAuditoriaResponse> listar(String entidad, String entidadId, Long usuarioId, String accion, LocalDateTime desde, LocalDateTime hasta, int page, int size) {
        if (page < 0 || size <= 0 || size > 100) {
            throw new SolicitudInvalidaException("Párametros de paginacion no válidos");
        }
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new SolicitudInvalidaException("La fecha 'desde' no puede ser posterior a la fecha 'hasta'");
        }

        String entidadLimpia = (entidad != null && !entidad.isBlank()) ? entidad.trim() : null;
        String entidadIdLimpio = (entidadId != null && !entidadId.isBlank()) ? entidadId.trim() : null;
        String accionLimpia = (accion != null && !accion.isBlank()) ? accion.trim() : null;

        Pageable pageable = PageRequest.of(page, size);

        return registroRepo.buscarConFiltros(
                entidadLimpia,
                entidadIdLimpio,
                usuarioId,
                accionLimpia,
                desde,
                hasta,
                pageable
            )
            .map(RegistroAuditoriaMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public RegistroAuditoriaResponse obtener(Long id) {
        RegistroAuditoria registro = registroRepo.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Registro de auditoría no encontrado"));
        return RegistroAuditoriaMapper.toResponse(registro);
    }
}
