package com.ES.tickets.controller;

import com.ES.tickets.dto.response.RegistroAuditoriaResponse;
import com.ES.tickets.repository.RegistroAuditoriaRepository;
import com.ES.tickets.service.RegistroAuditoriaService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/auditoria")
@RequiredArgsConstructor
public class RegistroAuditoriaController {

    private final RegistroAuditoriaService service;

    @GetMapping
    public Page<RegistroAuditoriaResponse> listar (
            @RequestParam(required = false) String entidad,
            @RequestParam(required = false) String entidadId,
            @RequestParam(required = false) Long usuarioId,
            @RequestParam(required = false) String accion,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime hasta,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return service.listar(
                entidad, entidadId,
                usuarioId, accion,
                desde, hasta,
                page, size
        );
    }

    @GetMapping("/{id}")
    public RegistroAuditoriaResponse obtener (@PathVariable Long id) {
        return service.obtener(id);
    }
}
