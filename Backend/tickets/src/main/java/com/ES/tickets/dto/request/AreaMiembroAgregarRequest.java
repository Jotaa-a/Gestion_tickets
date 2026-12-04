package com.ES.tickets.dto.request;

import com.ES.tickets.entity.Area;
import com.ES.tickets.entity.Usuario;
import com.ES.tickets.entity.enums.RolArea;
import jakarta.validation.constraints.NotNull;

public record AreaMiembroAgregarRequest(
        @NotNull(message = "El área no puede ser nula")
        Long areaId,

        @NotNull(message = "El usuario no puede ser nulo")
        Long usuarioId,

        @NotNull(message = "El rol no puede ser nulo")
        RolArea rolArea
) {
}
