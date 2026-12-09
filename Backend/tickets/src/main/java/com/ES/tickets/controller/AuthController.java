package com.ES.tickets.controller;

import com.ES.tickets.security.JwtService;
import com.ES.tickets.security.UsuarioPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

public class AuthController {

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record LoginResponse(
            String token,
            String tipo,
            Long usuarioId,
            String nombre,
            String email,
            String rol
    ) {}

    @RestController
    @RequestMapping("/api/auth")
    @RequiredArgsConstructor
    public static class AuthRestController {

        private final AuthenticationManager authManager;
        private final JwtService jwtService;

        @PostMapping("/login")
        public LoginResponse login(@Valid @RequestBody LoginRequest req) {
            Authentication auth = authManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            req.email().trim().toLowerCase(),
                            req.password()
                    )
            );
            UsuarioPrincipal principal = (UsuarioPrincipal) auth.getPrincipal();
            String token = jwtService.generarToken(principal.getUsuario());

            return new LoginResponse(
                    token,
                    "Bearer",
                    principal.getId(),
                    principal.getUsuario().getNombre(),
                    principal.getUsuario().getEmail(),
                    principal.getUsuario().getRolSistema().name()
            );
        }
    }
}
