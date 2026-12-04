package com.ES.tickets.dto.response;

import com.ES.tickets.entity.Area;
import com.ES.tickets.entity.Usuario;
import com.ES.tickets.entity.enums.RolArea;

public record AreaMiembroResponse(
        Long id,
        AreaResumenResponse area,
        UsuarioResumenResponse usuario,
        RolArea rolArea,
        boolean activo
) {
}
