package com.ES.tickets.service;

import com.ES.tickets.dto.request.AreaMiembroActualizarRequest;
import com.ES.tickets.dto.request.AreaMiembroAgregarRequest;
import com.ES.tickets.dto.response.AreaMiembroResponse;

import java.util.List;

public interface AreaMiembroService {
    List<AreaMiembroResponse> listar();
    AreaMiembroResponse obtener(Long id);
    AreaMiembroResponse crear (AreaMiembroAgregarRequest req);
    AreaMiembroResponse actualizar (Long id, AreaMiembroActualizarRequest req);
    void desactivar (Long id);
    void activar (Long id);
}
