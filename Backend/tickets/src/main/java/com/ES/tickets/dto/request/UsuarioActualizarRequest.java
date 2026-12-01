package com.ES.tickets.dto.request;

import com.ES.tickets.entity.enums.RolSistema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioActualizarRequest(
        @NotNull(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no puede superar los 120 caracteres ")
        String nombre,

        @NotNull(message = "El correo es obligatorio")
        @Size(max = 160, message = "El correo no puede superar los 160 caracteres")
        @Email
        String email,

        @NotNull(message = "El rol no puede ser nulo")
        RolSistema rolSistema,

        @NotNull
        boolean activo
) {
}
