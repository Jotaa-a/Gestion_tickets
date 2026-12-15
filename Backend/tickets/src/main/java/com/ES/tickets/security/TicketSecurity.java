package com.ES.tickets.security;

import com.ES.tickets.entity.Ticket;
import com.ES.tickets.entity.Usuario;
import com.ES.tickets.entity.enums.RolArea;
import com.ES.tickets.repository.AreaMiembroRepository;
import com.ES.tickets.repository.TicketRepository;
import com.ES.tickets.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component("ticketSecurity")
@RequiredArgsConstructor
public class TicketSecurity {

    private final UsuarioRepository usuarioRepo;
    private final TicketRepository ticketRepo;
    private final AreaMiembroRepository areaMiembroRepo;

    public boolean esEncargadoDeArea(Long areaId, Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || areaId == null) {
            return false;
        }

        if (tieneRolAdmin(auth)) {
            return true;
        }

        return resolverUsuario(auth)
                .map(u -> areaMiembroRepo
                        .existsByUsuario_IdAndArea_IdAndRolAreaAndActivoTrue(
                                u.getId(), areaId, RolArea.ENCARGADO))
                .orElse(false);
    }

    public boolean esEncargadoDeTicket(Long ticketId, Authentication auth) {
        if (auth == null || !auth.isAuthenticated() || ticketId == null) {
            return false;
        }

        if (tieneRolAdmin(auth)) {
            return true;
        }

        return ticketRepo.findById(ticketId)
                .map(Ticket::getArea)
                .map(area -> esEncargadoDeArea(area.getId(), auth))
                .orElse(false);
    }

    private boolean tieneRolAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ADMIN"));
    }

    private Optional<Usuario> resolverUsuario(Authentication auth) {
        String principal = auth.getName();
        if (principal == null) return Optional.empty();

        if (principal.contains("@")) {
            return usuarioRepo.findByEmail(principal);
        }
        try {
            Long id = Long.parseLong(principal);
            return usuarioRepo.findById(id);
        } catch (NumberFormatException e) {
            return usuarioRepo.findByEmail(principal);
        }
    }
}