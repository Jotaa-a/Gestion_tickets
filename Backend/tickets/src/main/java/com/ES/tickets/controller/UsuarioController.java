package com.ES.tickets.controller;

import com.ES.tickets.dto.request.UsuarioActualizarRequest;
import com.ES.tickets.dto.request.UsuarioCrearRequest;
import com.ES.tickets.dto.response.UsuarioResumenResponse;
import com.ES.tickets.service.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {
    private final UsuarioService service;

    @GetMapping
    public List<UsuarioResumenResponse> listar() {return service.listar();}

    @GetMapping("/{id}")
    public UsuarioResumenResponse obtener(@PathVariable Long id) { return service.obtener(id);}

    @PostMapping("/crear")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResumenResponse crear(@Valid @RequestBody UsuarioCrearRequest req) {
        return service.crear(req);
    }

    @PutMapping("/actualizar/{id}")
    public UsuarioResumenResponse actualizar(@PathVariable Long id, @Valid @RequestBody UsuarioActualizarRequest req) {
        return service.actualizar(id, req);
    }

    @DeleteMapping("/desactivar/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desactivar(@PathVariable Long id){
        service.desactivar(id);
    }

    @PutMapping("/activar/{id}")
    @ResponseStatus(HttpStatus.OK)
    public void activar(@PathVariable Long id){ service.activar(id);}

}
