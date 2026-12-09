package com.ES.tickets.controller;

import com.ES.tickets.dto.request.AreaMiembroActualizarRequest;
import com.ES.tickets.dto.request.AreaMiembroAgregarRequest;
import com.ES.tickets.dto.response.AreaMiembroResponse;
import com.ES.tickets.service.AreaMiembroService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/area-miembros")
@RequiredArgsConstructor
public class AreaMiembroController {

    private final AreaMiembroService service;

    @GetMapping
    public List<AreaMiembroResponse> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    public AreaMiembroResponse obtener (@PathVariable Long id) {
        return service.obtener(id);
    }

    @PostMapping("/crear")
    public AreaMiembroResponse crear (@RequestBody AreaMiembroAgregarRequest req) {
        return service.crear(req);
    }

    @PutMapping("/actualizar/{id}")
    public AreaMiembroResponse actualizar (@PathVariable Long id, @RequestBody AreaMiembroActualizarRequest req) {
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
