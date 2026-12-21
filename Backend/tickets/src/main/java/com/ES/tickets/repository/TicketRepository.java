package com.ES.tickets.repository;

import com.ES.tickets.entity.Ticket;
import com.ES.tickets.entity.enums.EstadoTicket;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    boolean existsByCodigo(String codigo);

    boolean existsByAsignadoA_IdAndEstadoIn(Long asignadoAId, Collection<EstadoTicket> estados);

    @EntityGraph(attributePaths = {
            "area",
            "creadoPor",
            "solicitante",
            "asignadoA",
            "asignadoPor"
    })
    @Query("SELECT t FROM Ticket t ORDER BY t.createdAt DESC")
    List<Ticket> findAllConRelaciones();

    @EntityGraph(attributePaths = {
            "area",
            "creadoPor",
            "solicitante",
            "asignadoA",
            "asignadoPor"
    })
    @Query("SELECT t FROM Ticket t WHERE t.id = :id")
    Ticket findDetalleById(@Param("id") Long id);
}
