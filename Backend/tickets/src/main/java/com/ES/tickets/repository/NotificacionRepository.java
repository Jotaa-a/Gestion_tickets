package com.ES.tickets.repository;

import com.ES.tickets.entity.Notificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;


@Repository
public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    @EntityGraph(attributePaths = {"ticket"})
    Page<Notificacion> findByUsuario_IdAndLeidaFalseOrderByCreatedAtDesc(Long usuarioId, Pageable pageable);

    @EntityGraph(attributePaths = {"ticket"})
    Page<Notificacion> findByUsuario_IdOrderByCreatedAtDesc(Long usuarioId, Pageable pageable);

    @EntityGraph(attributePaths = {"ticket"})
    Optional<Notificacion> findByIdAndUsuario_Id(Long id, Long usuarioId);

    long countByUsuario_IdAndLeidaFalse(Long usuarioId);
}
