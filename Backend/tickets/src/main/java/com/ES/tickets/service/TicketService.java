package com.ES.tickets.service;

import com.ES.tickets.dto.request.*;
import com.ES.tickets.dto.response.AdjuntoResponse;
import com.ES.tickets.dto.response.ComentarioResponse;
import com.ES.tickets.dto.response.TicketResponse;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface TicketService {
    Page<TicketResponse> listar(Pageable pageable);
    TicketResponse obtener(Long id);
    TicketResponse crear(Long creadorId, CrearTicketRequest req, MultipartFile archivo);
    TicketResponse asignar(Long ticketId, Long actorId, AsignarTicketRequest req);
    TicketResponse actualizar(Long ticketId, Long actorId, ActualizarTicketRequest req);
    TicketResponse cambiarEstado (Long ticketId, Long actorId, CambiarEstadoTicketRequest req);
    TicketResponse reasignar (Long ticketId, Long actorId, ReasignarTicketRequest req);
    List<ComentarioResponse> listarComentarios(Long ticketId);
    ComentarioResponse agregarComentario(Long id, Long actorId, CrearComentarioRequest req);
    List<AdjuntoResponse> listarAdjuntos(Long id);
    AdjuntoResponse subirAdjunto(Long id, Long actorId, MultipartFile archivo);
    ResponseEntity<Resource> descargarAdjunto(Long id, Long adjuntoId);
}
