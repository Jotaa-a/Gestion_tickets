package com.ES.tickets.controller;

import com.ES.tickets.dto.request.AreaActualizarRequest;
import com.ES.tickets.dto.request.AreaCrearRequest;
import com.ES.tickets.dto.response.AreaDetalleResponse;
import com.ES.tickets.dto.response.AreaResumenResponse;
import com.ES.tickets.service.AreaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/areas")
@RequiredArgsConstructor
public class AreaController {

    private final AreaService service;

    @GetMapping
    public List<AreaResumenResponse> listar(){
        return service.listar();
    }

    @GetMapping("/{id}")
    public AreaDetalleResponse obtener (@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping("/crear")
    public AreaResumenResponse crear (@Valid @RequestBody AreaCrearRequest req) {
        return service.crear(req);
    }

    @PutMapping("/actualizar/{id}")
    public AreaResumenResponse actualizar (@PathVariable Long id, @Valid @RequestBody AreaActualizarRequest req) {
        return service.actualizar(id, req);
    }

    @DeleteMapping("/desactivar/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar (@PathVariable Long id) {
        service.desactivar(id);
    }

    @PatchMapping("/activar/{id}")
    @ResponseStatus(HttpStatus.OK)
    public void activar (@PathVariable Long id) {
        service.activar(id);
    }
}
