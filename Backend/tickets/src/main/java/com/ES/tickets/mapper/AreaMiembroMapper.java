package com.ES.tickets.mapper;

import com.ES.tickets.dto.response.AreaMiembroResponse;
import com.ES.tickets.entity.AreaMiembro;

public final class AreaMiembroMapper {

    private AreaMiembroMapper () {
    }

    public static AreaMiembroResponse areaMiembroMapper (AreaMiembro a) {

        if (a == null) {
            return null;
        }

        return new AreaMiembroResponse(
                a.getId(),
                AreaMapper.areaResumenMapper(a.getArea()),
                UsuarioMapper.usuarioMapper(a.getUsuario()),
                a.getRolArea(),
                a.isActivo()
        );
    }
}
