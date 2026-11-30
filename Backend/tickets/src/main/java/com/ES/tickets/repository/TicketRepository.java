package com.ES.tickets.repository;

import com.ES.tickets.entity.Ticket;
import com.ES.tickets.entity.enums.EstadoTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Long> {
    boolean existsByCodigo (String codigo);
    Page<Ticket> findByArea_IdAndEstado(Long areaId, EstadoTicket estado, Pageable pageable);
    Page<Ticket> findByArea_Id(Long areaId, Pageable pageable);
    Page<Ticket> findByAsignadoA_IdAndEstado (Long asignadoA, EstadoTicket estado, Pageable pageable);
    Page<Ticket> findByCreadoPor_Id (Long creadoPor, Pageable pageable);
    Page<Ticket> findBySolicitante_Id (Long solicitante, Pageable pageable);

    List<Ticket> id(Long id);
}
