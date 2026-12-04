package com.ES.tickets.repository;

import com.ES.tickets.entity.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UsuarioRepository  extends JpaRepository <Usuario, Long> {
    Optional<Usuario> findByEmail (String email);
    List<Usuario> findByActivoTrue();
    Usuario findByIdAndActivoTrue(Long id);
    boolean existsByEmail(String email);
    boolean existsByIdAndActivoTrue(Long id);
}
