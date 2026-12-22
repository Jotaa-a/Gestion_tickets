package com.ES.tickets.security;

import com.ES.tickets.entity.Usuario;
import com.ES.tickets.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailService implements UserDetailsService {
    private final UsuarioRepository usuarioRepo;

    @Override
    @Cacheable(value = "userDetails", key = "#email.toLowerCase()", unless = "#result == null")
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepo.findByEmail(email.trim().toLowerCase())
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        return new UsuarioPrincipal(usuario);
    }

    /**
     * Carga usuario por ID (más eficiente que por email cuando tenemos el ID del token JWT)
     */
    @Cacheable(value = "userDetails", key = "#userId", unless = "#result == null")
    public UserDetails loadUserById(Long userId) throws UsernameNotFoundException {
        Usuario usuario = usuarioRepo.findById(userId)
                .filter(Usuario::isActivo)
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));
        return new UsuarioPrincipal(usuario);
    }
}
