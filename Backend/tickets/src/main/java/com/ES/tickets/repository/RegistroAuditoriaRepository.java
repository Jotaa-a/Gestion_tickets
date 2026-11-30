package com.ES.tickets.repository;


import com.ES.tickets.entity.RegistroAuditoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;

@Repository
public interface RegistroAuditoriaRepository extends JpaRepository<RegistroAuditoria, Long> {
    Page<RegistroAuditoria> findByEntidadAndEntidadIdAndCreatedAtBetweenOrderByCreatedAtDesc(
            String entidad,
            String entidadId,
            LocalDateTime desde,
            LocalDateTime hasta,
            Pageable pageable
    );

    Page<RegistroAuditoria> findByUsuario_IdAndCreatedAtBetweenOrderByCreatedAtDesc(
            Long usuarioId,
            LocalDateTime desde,
            LocalDateTime hasta,
            Pageable pageable
    );
}
