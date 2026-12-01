package com.ES.tickets.dto.request;

import com.ES.tickets.entity.enums.RolSistema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UsuarioCrearRequest(
        @NotNull(message = "El nombre es obligatorio")
        @Size(max = 120, message = "El nombre no puede superar los 120 caracteres ")
        String nombre,

        @NotNull(message = "El correo es obligatorio")
        @Size(max = 160, message = "El correo no puede superar los 180 caracteres")
        @Email
        String email,

        @NotNull(message = "La contraseña es obligatoria")
        @Size(max = 72,  min = 8, message = "la contraseña debe contener al menos 8 caracteres y maximo 72")
        String password,

        @NotNull(message = "El rol no puede ser nulo")
        RolSistema rolSistema
) {
}
