package com.ES.tickets.service;

import com.ES.tickets.dto.request.AsignarTicketRequest;
import com.ES.tickets.dto.request.CambiarEstadoTicketRequest;
import com.ES.tickets.dto.request.CrearTicketRequest;
import com.ES.tickets.dto.request.ReasignarTicketRequest;
import com.ES.tickets.dto.response.TicketResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface TicketService {
    List<TicketResponse> listar();
    TicketResponse obtener(Long id);
    TicketResponse crear(Long creadorId, CrearTicketRequest req, MultipartFile archivo);
    TicketResponse asignar(Long ticketId, Long actorId, AsignarTicketRequest req);
    TicketResponse actualizar(Long ticketId, Long actorId, CambiarEstadoTicketRequest req);
    TicketResponse cambiarEstado (Long ticketId, Long actorId, CambiarEstadoTicketRequest req);
    TicketResponse reasignar (Long ticketId, Long actorId, ReasignarTicketRequest req);
}
