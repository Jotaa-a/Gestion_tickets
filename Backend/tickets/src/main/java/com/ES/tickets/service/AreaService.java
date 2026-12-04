package com.ES.tickets.service;

import com.ES.tickets.dto.request.AreaActualizarRequest;
import com.ES.tickets.dto.request.AreaCrearRequest;
import com.ES.tickets.dto.response.AreaDetalleResponse;
import com.ES.tickets.dto.response.AreaResumenResponse;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;


public interface AreaService {
    List<AreaResumenResponse> listar();
    AreaDetalleResponse obtener(Long id);
    AreaResumenResponse crear (AreaCrearRequest req);
    AreaResumenResponse actualizar (Long id, AreaActualizarRequest req);
    void desactivar (Long id);
    void activar (Long id);
}
