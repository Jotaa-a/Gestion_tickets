package com.ES.tickets.controller;

import com.ES.tickets.dto.request.AsignarTicketRequest;
import com.ES.tickets.dto.request.CambiarEstadoTicketRequest;
import com.ES.tickets.dto.request.CrearTicketRequest;
import com.ES.tickets.dto.response.TicketResponse;
import com.ES.tickets.service.TicketService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {
    private final TicketService service;

    @GetMapping
    public List<TicketResponse> listar(){
        return service.listar();
    }

    @GetMapping("/{id}")
    public TicketResponse obtener(@PathVariable Long id){
        return service.obtener(id);
    }

    @PostMapping(path = "/nuevo-ticket", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse crear(@RequestHeader("X-User-Id") Long creadorId,
                                @Valid @RequestPart("datos") CrearTicketRequest req,
                                @RequestPart(value = "archivo", required =  false) MultipartFile archivo
    ){
        return service.crear(creadorId, req, archivo);
    }

    @PutMapping("/{ticketId}/asignar")
    public TicketResponse asignar(@PathVariable Long ticketId,
                                  @RequestHeader("X-User-Id") Long actorId,
                                  @Valid @RequestBody AsignarTicketRequest req
    ){
        return service.asignar(ticketId, actorId, req);
    }

    @PutMapping("/{ticketId}/actualizar")
    public TicketResponse actualizar(
            @PathVariable Long ticketId,
            @RequestHeader("X-User-Id") Long actorId,
            @Valid @RequestBody CambiarEstadoTicketRequest req
    ){
        return service.actualizar(ticketId, actorId, req);
    }
}
