package com.ES.tickets.controller;

import com.ES.tickets.dto.request.*;
import com.ES.tickets.dto.response.AdjuntoResponse;
import com.ES.tickets.dto.response.ComentarioResponse;
import com.ES.tickets.dto.response.TicketResponse;
import com.ES.tickets.exception.SolicitudInvalidaException;
import com.ES.tickets.service.TicketService;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {
    private final TicketService service;
    private final ObjectMapper objectMapper;
    private final Validator validator;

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
    public TicketResponse crear(
            @RequestHeader("X-User-Id") Long creadorId,
            @RequestPart("datos") String datosJson,
            @RequestPart(value = "archivo", required = false) MultipartFile archivo
    ) {
        CrearTicketRequest req = parsearYValidarRequest(datosJson);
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

    @PatchMapping("/{id}/estado")
    public TicketResponse cambiarEstado(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long actorId,
            @Valid @RequestBody CambiarEstadoTicketRequest req
    ) {
        return service.cambiarEstado(id, actorId, req);
    }

    @PatchMapping("/{id}/reasignar")
    public TicketResponse reasignar(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long actorId,
            @Valid @RequestBody ReasignarTicketRequest req
    ) {
        return service.reasignar(id, actorId, req);
    }

    @GetMapping("/{id}/comentarios")
    @ResponseStatus(HttpStatus.OK)
    public List<ComentarioResponse> listComentario(@PathVariable Long id) {
        return service.listarComentarios(id);
    }

    @PostMapping("/{id}/comentarios")
    @ResponseStatus(HttpStatus.CREATED)
    public ComentarioResponse agreagarComentario(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long actorId,
            @Valid @RequestBody CrearComentarioRequest req
    ) {
        return service.agregarComentario(id, actorId, req);
    }

    @GetMapping("/{id}/adjuntos")
    @ResponseStatus(HttpStatus.OK)
    public List<AdjuntoResponse> listarAdjuntos(@PathVariable Long id){
        return service.listarAdjuntos(id);
    }

    @PostMapping(value = "/{id}/adjuntos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AdjuntoResponse subirAdjunto(
            @PathVariable Long id,
            @RequestHeader("X-User-Id") Long actorId,
            @RequestPart("archivo") MultipartFile archivo
    ) {
        return service.subirAdjunto(id, actorId, archivo);
    }

    @GetMapping("/{id}/adjuntos/{adjuntoid}/descargar")
    public ResponseEntity<Resource> descargarAdjunto (
            @PathVariable Long id,
            @PathVariable Long adjuntoId
    ) {
        return service.descargarAdjunto(id, adjuntoId);
    }


    private CrearTicketRequest parsearYValidarRequest(String datosJson) {
        if (datosJson == null || datosJson.isBlank()) {
            throw new SolicitudInvalidaException("El campo 'datos' es obligatorio");
        }

        CrearTicketRequest req;
        try {
            req = objectMapper.readValue(datosJson, CrearTicketRequest.class);
        } catch (JacksonException e) {
            throw new SolicitudInvalidaException("El JSON de 'datos' no es válido");
        }

        Set<ConstraintViolation<CrearTicketRequest>> violations = validator.validate(req);
        if (!violations.isEmpty()) {
            String mensaje = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.joining("; "));
            throw new SolicitudInvalidaException(mensaje);
        }

        return req;
    }
}
