package com.ES.tickets.service;

import com.ES.tickets.dto.request.UsuarioActualizarRequest;
import com.ES.tickets.dto.request.UsuarioCrearRequest;
import com.ES.tickets.dto.response.UsuarioResumenResponse;

import java.util.List;

public interface UsuarioService {
    List<UsuarioResumenResponse> listar();
    UsuarioResumenResponse obtener(Long id);
    UsuarioResumenResponse crear(UsuarioCrearRequest req);
    UsuarioResumenResponse actualizar (Long id, UsuarioActualizarRequest req);
    void desactivar (Long id);
    void activar (Long id);
}
