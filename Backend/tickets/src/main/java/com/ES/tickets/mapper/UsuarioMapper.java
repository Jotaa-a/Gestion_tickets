package com.ES.tickets.mapper;

import com.ES.tickets.dto.response.UsuarioResumenResponse;
import com.ES.tickets.entity.Usuario;

import java.util.List;

public final class UsuarioMapper {

    private UsuarioMapper () {
    }

    public static UsuarioResumenResponse usuarioMapper(Usuario u) {

        if (u == null) {
            return null;
        }

        return new UsuarioResumenResponse(
                u.getId(),
                u.getNombre(),
                u.getEmail(),
                u.isActivo()
        );

    }

}
